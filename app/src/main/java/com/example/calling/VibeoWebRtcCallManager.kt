package com.example.calling

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraEnumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

/**
 * Production WebRTC + Hardware Audio/Camera2 Calling Engine for Vibeo Max.
 *
 * Uses Google / Cloudflare public STUN servers + Firestore real-time signaling (zero external paid API keys).
 * Safely degrades if native WebRTC libs are absent in JVM unit test environments.
 */
class VibeoWebRtcCallManager(private val appContext: Context) {

    companion object {
        private const val TAG = "VibeoWebRtcCallMgr"
        const val ICE_FAILURE_TIMEOUT_MS: Long = 10_000L

        fun isTurnConfigured(endpoint: String = BuildConfig.TURN_CREDENTIAL_ENDPOINT): Boolean {
            val trimmed = endpoint.trim()
            return trimmed.startsWith("https://", ignoreCase = true) &&
                trimmed.length > "https://".length
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootEglBase: EglBase? = null
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var cameraCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var ringtonePlayer: Ringtone? = null
    private var ringbackJob: Job? = null
    private var micMeterJob: Job? = null
    private var iceFailureTimeoutJob: Job? = null
    private var previousAudioMode: Int? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var isFrontCameraActive = true
    private var localVideoActive = false

    private val iceCandidatesLock = Any()
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    @Volatile
    private var remoteDescriptionSet = false
    private var lastRemoteOfferSdp: String? = null
    private var lastRemoteAnswerSdp: String? = null
    private var onRenegotiateOfferCallback: ((String) -> Unit)? = null
    private var onCallStateChangedCallback: ((CallState) -> Unit)? = null
    private var cachedDynamicIceServers: List<PeerConnection.IceServer> = defaultStunServers()
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var activeNetworkHandle: Long? = null

    private fun defaultStunServers(): List<PeerConnection.IceServer> = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
    )

    /**
     * Fetches short-lived ICE/TURN credentials from [BuildConfig.TURN_CREDENTIAL_ENDPOINT]
     * over HTTPS if configured via Secrets, never embedding static TURN credentials in APK code.
     */
    suspend fun refreshTurnCredentialsIfConfigured(): List<PeerConnection.IceServer> = withContext(Dispatchers.IO) {
        val endpoint = BuildConfig.TURN_CREDENTIAL_ENDPOINT.trim()
        if (!isTurnConfigured(endpoint)) {
            cachedDynamicIceServers = defaultStunServers()
            return@withContext cachedDynamicIceServers
        }
        try {
            val token = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
            val client = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url(endpoint)
                .apply {
                    if (token.isNotBlank()) header("Authorization", "Bearer $token")
                }
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext cachedDynamicIceServers
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("iceServers") ?: return@withContext cachedDynamicIceServers
                val parsed = buildList {
                    for (i in 0 until arr.length()) {
                        val entry = arr.optJSONObject(i) ?: continue
                        val url = entry.optString("url").takeIf { it.isNotBlank() }
                            ?: entry.optJSONArray("urls")?.optString(0).orEmpty()
                        if (url.isBlank()) continue
                        val builder = PeerConnection.IceServer.builder(url)
                        val username = entry.optString("username")
                        val credential = entry.optString("credential")
                        if (username.isNotBlank()) builder.setUsername(username)
                        if (credential.isNotBlank()) builder.setPassword(credential)
                        add(builder.createIceServer())
                    }
                }
                if (parsed.isNotEmpty()) {
                    cachedDynamicIceServers = (defaultStunServers() + parsed).distinctBy { it.urls }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Exception) {
            Log.w(TAG, "TURN credential fetch fell back to STUN: ${t.javaClass.simpleName}")
        }
        cachedDynamicIceServers
    }

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrackFlow: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val remoteVideoTrackFlow: StateFlow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    private val _iceState = MutableStateFlow("IDLE")
    val iceState: StateFlow<String> = _iceState.asStateFlow()

    private val _liveMicLevel = MutableStateFlow(0f)
    val liveMicLevel: StateFlow<Float> = _liveMicLevel.asStateFlow()

    val eglBaseContext: EglBase.Context?
        get() = rootEglBase?.eglBaseContext

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureFactoryInitialized(): Boolean {
        if (peerConnectionFactory != null && rootEglBase != null) return true
        return try {
            val egl = EglBase.create()
            rootEglBase = egl
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )
            peerConnectionFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
                .setOptions(PeerConnectionFactory.Options())
                .createPeerConnectionFactory()
            true
        } catch (t: Throwable) {
            Log.w(TAG, "WebRTC native layer unavailable in current runtime: ${t.message}")
            false
        }
    }

    fun startIncomingRingtone() {
        stopRingAndTone()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtonePlayer = RingtoneManager.getRingtone(appContext, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
            vibratePulse()
        } catch (_: Throwable) {}
    }

    fun startOutgoingRingbackTone() {
        stopRingAndTone()
        ringbackJob = scope.launch(Dispatchers.IO) {
            var toneGen: ToneGenerator? = null
            try {
                toneGen = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 55)
                while (isActive) {
                    toneGen.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1100)
                    delay(3200)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    toneGen?.stopTone()
                    toneGen?.release()
                } catch (_: Throwable) {}
            }
        }
    }

    fun stopRingAndTone() {
        ringbackJob?.cancel()
        ringbackJob = null
        try {
            ringtonePlayer?.stop()
        } catch (_: Throwable) {}
        ringtonePlayer = null
    }

    private fun vibratePulse() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(220L)
            }
        } catch (_: Throwable) {}
    }

    fun configureCallAudioHardware(audioRoute: String, isMuted: Boolean) {
        try {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (previousAudioMode == null) {
                previousAudioMode = am.mode
            }
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            am.isMicrophoneMute = isMuted

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val targetDevice = when (audioRoute) {
                    "BLUETOOTH" -> devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    "EARPIECE" -> devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    }
                    else -> devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                }
                if (targetDevice != null) {
                    am.setCommunicationDevice(targetDevice)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest == null) {
                val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                audioFocusRequest = focusReq
                am.requestAudioFocus(focusReq)
            }
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = (audioRoute == "SPEAKER")
        } catch (_: Throwable) {}
    }

    fun startSession(
        isVideoCall: Boolean,
        noiseSuppression: Boolean,
        audioRoute: String,
        isMuted: Boolean,
        onLocalIceCandidate: (sdpMid: String, sdpMLineIndex: Int, candidateSdp: String) -> Unit,
        onRemoteConnected: () -> Unit,
        onOfferCreated: ((String) -> Unit)? = null,
        onCallStateChanged: ((CallState) -> Unit)? = null
    ) {
        stopSession(keepRing = false)
        configureCallAudioHardware(audioRoute, isMuted)
        remoteDescriptionSet = false
        lastRemoteOfferSdp = null
        lastRemoteAnswerSdp = null
        onRenegotiateOfferCallback = onOfferCreated
        onCallStateChangedCallback = onCallStateChanged
        synchronized(iceCandidatesLock) {
            pendingRemoteCandidates.clear()
        }
        localVideoActive = isVideoCall

        startMicStatsLoop(isMuted)
        registerNetworkChangeMonitor()

        if (!ensureFactoryInitialized()) {
            _iceState.value = "UNAVAILABLE"
            return
        }
        val factory = peerConnectionFactory ?: return

        try {
            val iceServers = cachedDynamicIceServers.ifEmpty { defaultStunServers() }
            val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }

            peerConnection = factory.createPeerConnection(
                rtcConfig,
                object : PeerConnection.Observer {
                    override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}
                    override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                        _iceState.value = newState?.name ?: "UNKNOWN"
                        when (newState) {
                            PeerConnection.IceConnectionState.CONNECTED,
                            PeerConnection.IceConnectionState.COMPLETED -> {
                                iceFailureTimeoutJob?.cancel()
                                iceFailureTimeoutJob = null
                                stopRingAndTone()
                                onCallStateChangedCallback?.invoke(CallState.CONNECTED)
                                onRemoteConnected()
                            }
                            PeerConnection.IceConnectionState.DISCONNECTED -> {
                                onCallStateChangedCallback?.invoke(CallState.RECONNECTING)
                                onRenegotiateOfferCallback?.let { cb ->
                                    triggerIceRestart(cb)
                                }
                            }
                            PeerConnection.IceConnectionState.FAILED -> {
                                val renegotiateCb = onRenegotiateOfferCallback
                                if (renegotiateCb != null) {
                                    onCallStateChangedCallback?.invoke(CallState.RECONNECTING)
                                    triggerIceRestart(renegotiateCb)
                                    iceFailureTimeoutJob?.cancel()
                                    iceFailureTimeoutJob = scope.launch {
                                        delay(ICE_FAILURE_TIMEOUT_MS)
                                        if (_iceState.value == PeerConnection.IceConnectionState.FAILED.name ||
                                            _iceState.value == PeerConnection.IceConnectionState.DISCONNECTED.name
                                        ) {
                                            Log.w(TAG, "ICE failed to recover within ${ICE_FAILURE_TIMEOUT_MS}ms; ending call as FAILED")
                                            onCallStateChangedCallback?.invoke(CallState.FAILED)
                                        }
                                    }
                                } else {
                                    onCallStateChangedCallback?.invoke(CallState.FAILED)
                                }
                            }
                            PeerConnection.IceConnectionState.CLOSED -> {
                                iceFailureTimeoutJob?.cancel()
                                iceFailureTimeoutJob = null
                                onCallStateChangedCallback?.invoke(CallState.ENDED)
                            }
                            else -> Unit
                        }
                    }
                    override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                    override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
                    override fun onIceCandidate(candidate: IceCandidate?) {
                        if (candidate != null) {
                            onLocalIceCandidate(
                                candidate.sdpMid ?: "0",
                                candidate.sdpMLineIndex,
                                candidate.sdp
                            )
                        }
                    }
                    override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                    override fun onAddStream(stream: MediaStream?) {
                        val remoteTrack = stream?.videoTracks?.firstOrNull()
                        if (remoteTrack != null) {
                            _remoteVideoTrack.value = remoteTrack
                        }
                    }
                    override fun onRemoveStream(stream: MediaStream?) {
                        _remoteVideoTrack.value = null
                    }
                    override fun onDataChannel(dataChannel: DataChannel?) {}
                    override fun onRenegotiationNeeded() {}
                    override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                        val track = receiver?.track() as? VideoTrack
                        if (track != null) {
                            _remoteVideoTrack.value = track
                        }
                    }
                    override fun onTrack(transceiver: RtpTransceiver?) {
                        val track = transceiver?.receiver?.track() as? VideoTrack
                        if (track != null) {
                            _remoteVideoTrack.value = track
                        }
                    }
                }
            )

            // 1. Attach Real Microphone Audio Track (if RECORD_AUDIO granted)
            if (hasPermission(Manifest.permission.RECORD_AUDIO)) {
                val audioConstraints = MediaConstraints().apply {
                    val nsVal = if (noiseSuppression) "true" else "false"
                    mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", nsVal))
                    mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", nsVal))
                    mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", nsVal))
                    mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", nsVal))
                }
                audioSource = factory.createAudioSource(audioConstraints)
                localAudioTrack = factory.createAudioTrack("VIBEO_AUDIO_TRACK", audioSource).apply {
                    setEnabled(!isMuted)
                }
                localAudioTrack?.let { peerConnection?.addTrack(it, listOf("VIBEO_STREAM")) }
            }

            // 2. Attach Real Camera2 Video Track (when Video Call & CAMERA granted)
            if (isVideoCall && hasPermission(Manifest.permission.CAMERA)) {
                attachLocalCameraTrack(factory)
            }

            if (onOfferCreated != null) {
                createAndSetLocalOffer(onOfferCreated)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Error starting WebRTC session: ${t.message}")
        }
    }

    private fun attachLocalCameraTrack(factory: PeerConnectionFactory) {
        val eglCtx = rootEglBase?.eglBaseContext ?: return
        if (localVideoTrack != null) {
            localVideoTrack?.setEnabled(true)
            return
        }
        try {
            val capturer = createCameraCapturer(Camera2Enumerator(appContext)) ?: return
            cameraCapturer = capturer
            surfaceTextureHelper = SurfaceTextureHelper.create("VibeoCaptureThread", eglCtx)
            videoSource = factory.createVideoSource(capturer.isScreencast)
            capturer.initialize(surfaceTextureHelper, appContext, videoSource?.capturerObserver)
            capturer.startCapture(1280, 720, 30)
            localVideoTrack = factory.createVideoTrack("VIBEO_VIDEO_TRACK", videoSource).apply {
                setEnabled(true)
            }
            _localVideoTrack.value = localVideoTrack
            localVideoTrack?.let { peerConnection?.addTrack(it, listOf("VIBEO_STREAM")) }
        } catch (t: Throwable) {
            Log.w(TAG, "Camera capture init error: ${t.message}")
        }
    }

    private fun createCameraCapturer(enumerator: CameraEnumerator): CameraVideoCapturer? {
        val devices = enumerator.deviceNames
        val targetFront = isFrontCameraActive
        for (deviceName in devices) {
            if (enumerator.isFrontFacing(deviceName) == targetFront) {
                val capturer = enumerator.createCapturer(deviceName, null)
                if (capturer != null) return capturer
            }
        }
        for (deviceName in devices) {
            val capturer = enumerator.createCapturer(deviceName, null)
            if (capturer != null) return capturer
        }
        return null
    }

    private fun createAndSetLocalOffer(onOfferCreated: (String) -> Unit) {
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
        }
        pc.createOffer(object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) return
                pc.setLocalDescription(object : SdpObserver {
                    override fun onCreateSuccess(p0: SessionDescription?) {}
                    override fun onSetSuccess() {
                        onOfferCreated(desc.description)
                    }
                    override fun onCreateFailure(p0: String?) {}
                    override fun onSetFailure(p0: String?) {}
                }, desc)
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(p0: String?) {}
            override fun onSetFailure(p0: String?) {}
        }, constraints)
    }

    fun applyRemoteOfferAndCreateAnswer(
        offerSdp: String,
        onAnswerCreated: (String) -> Unit
    ) {
        val pc = peerConnection ?: return
        if (offerSdp.isBlank() || offerSdp == lastRemoteOfferSdp) return
        val remoteOffer = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        pc.setRemoteDescription(object : SdpObserver {
            override fun onCreateSuccess(p0: SessionDescription?) {}
            override fun onSetSuccess() {
                lastRemoteOfferSdp = offerSdp
                remoteDescriptionSet = true
                flushPendingRemoteCandidates()
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                }
                pc.createAnswer(object : SdpObserver {
                    override fun onCreateSuccess(answerDesc: SessionDescription?) {
                        if (answerDesc == null) return
                        pc.setLocalDescription(object : SdpObserver {
                            override fun onCreateSuccess(p0: SessionDescription?) {}
                            override fun onSetSuccess() {
                                onAnswerCreated(answerDesc.description)
                            }
                            override fun onCreateFailure(p0: String?) {}
                            override fun onSetFailure(p0: String?) {}
                        }, answerDesc)
                    }
                    override fun onSetSuccess() {}
                    override fun onCreateFailure(p0: String?) {}
                    override fun onSetFailure(p0: String?) {}
                }, constraints)
            }
            override fun onCreateFailure(p0: String?) {}
            override fun onSetFailure(p0: String?) {}
        }, remoteOffer)
    }

    private fun triggerIceRestart(onOfferCreated: (String) -> Unit) {
        val pc = peerConnection ?: return
        if (pc.signalingState() != PeerConnection.SignalingState.STABLE) return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
        }
        pc.createOffer(object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) return
                pc.setLocalDescription(object : SdpObserver {
                    override fun onCreateSuccess(p0: SessionDescription?) {}
                    override fun onSetSuccess() {
                        onOfferCreated(desc.description)
                    }
                    override fun onCreateFailure(p0: String?) {}
                    override fun onSetFailure(p0: String?) {}
                }, desc)
            }
            override fun onSetSuccess() {}
            override fun onCreateFailure(p0: String?) {}
            override fun onSetFailure(p0: String?) {}
        }, constraints)
    }

    fun applyRemoteAnswer(answerSdp: String) {
        val pc = peerConnection ?: return
        if (answerSdp.isBlank() || answerSdp == lastRemoteAnswerSdp) return
        if (pc.signalingState() != PeerConnection.SignalingState.HAVE_LOCAL_OFFER) return
        val remoteAnswer = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
        pc.setRemoteDescription(object : SdpObserver {
            override fun onCreateSuccess(p0: SessionDescription?) {}
            override fun onSetSuccess() {
                lastRemoteAnswerSdp = answerSdp
                remoteDescriptionSet = true
                flushPendingRemoteCandidates()
            }
            override fun onCreateFailure(p0: String?) {}
            override fun onSetFailure(p0: String?) {}
        }, remoteAnswer)
    }

    fun addRemoteIceCandidate(sdpMid: String, sdpMLineIndex: Int, candidateSdp: String) {
        val candidate = IceCandidate(sdpMid, sdpMLineIndex, candidateSdp)
        val shouldApplyNow = synchronized(iceCandidatesLock) {
            if (!remoteDescriptionSet) {
                pendingRemoteCandidates.add(candidate)
                false
            } else {
                true
            }
        }
        if (shouldApplyNow) {
            peerConnection?.addIceCandidate(candidate)
        }
    }

    private fun flushPendingRemoteCandidates() {
        val pc = peerConnection ?: return
        val snapshot = synchronized(iceCandidatesLock) {
            val copy = pendingRemoteCandidates.toList()
            pendingRemoteCandidates.clear()
            copy
        }
        snapshot.forEach { pc.addIceCandidate(it) }
    }

    private fun registerNetworkChangeMonitor() {
        unregisterNetworkChangeMonitor()
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            activeNetworkHandle = cm.activeNetwork?.networkHandle
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val newHandle = network.networkHandle
                    val prevHandle = activeNetworkHandle
                    activeNetworkHandle = newHandle
                    if (prevHandle != null && prevHandle != newHandle) {
                        val cb = onRenegotiateOfferCallback ?: return
                        scope.launch {
                            if (peerConnection != null) {
                                Log.i(TAG, "Active network changed; initiating ICE restart")
                                onCallStateChangedCallback?.invoke(CallState.RECONNECTING)
                                triggerIceRestart(cb)
                            }
                        }
                    }
                }
            }
            cm.registerNetworkCallback(req, callback)
            networkCallback = callback
        } catch (t: Throwable) {
            Log.w(TAG, "Network change monitor unavailable: ${t.javaClass.simpleName}")
        }
    }

    private fun unregisterNetworkChangeMonitor() {
        val cb = networkCallback ?: return
        networkCallback = null
        activeNetworkHandle = null
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.unregisterNetworkCallback(cb)
        } catch (_: Throwable) {}
    }

    fun setMicMuted(muted: Boolean, audioRoute: String) {
        try {
            localAudioTrack?.setEnabled(!muted)
            configureCallAudioHardware(audioRoute, muted)
        } catch (_: Throwable) {}
    }

    fun setVideoEnabled(enabled: Boolean) {
        localVideoActive = enabled
        try {
            val hadTrack = localVideoTrack != null
            if (enabled && !hadTrack && hasPermission(Manifest.permission.CAMERA)) {
                peerConnectionFactory?.let { attachLocalCameraTrack(it) }
                onRenegotiateOfferCallback?.let { cb ->
                    createAndSetLocalOffer(cb)
                }
            }
            localVideoTrack?.setEnabled(enabled)
        } catch (_: Throwable) {}
    }

    fun flipCamera(isFront: Boolean) {
        isFrontCameraActive = isFront
        try {
            cameraCapturer?.switchCamera(null)
        } catch (_: Throwable) {}
    }

    private fun startMicStatsLoop(initiallyMuted: Boolean) {
        micMeterJob?.cancel()
        micMeterJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                val am = try {
                    appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                } catch (t: Throwable) {
                    Log.w(TAG, "AudioManager read failed: ${t.message}")
                    null
                }
                val muted = am?.isMicrophoneMute ?: initiallyMuted
                if (muted) {
                    _liveMicLevel.value = 0f
                } else {
                    val pc = peerConnection
                    if (pc != null) {
                        pc.getStats { report ->
                            var realLevel = 0f
                            for (stats in report.statsMap.values) {
                                if (stats.type == "media-source" && stats.members["kind"] == "audio") {
                                    val audioLevel = (stats.members["audioLevel"] as? Number)?.toFloat()
                                    if (audioLevel != null && audioLevel >= 0f) {
                                        realLevel = (audioLevel * 3.5f).coerceIn(0f, 1f)
                                    }
                                }
                            }
                            _liveMicLevel.value = realLevel
                        }
                    } else {
                        _liveMicLevel.value = 0f
                    }
                }
                delay(200)
            }
        }
    }

    fun stopSession(keepRing: Boolean = false) {
        if (!keepRing) stopRingAndTone()
        unregisterNetworkChangeMonitor()
        iceFailureTimeoutJob?.cancel()
        iceFailureTimeoutJob = null
        micMeterJob?.cancel()
        micMeterJob = null
        _liveMicLevel.value = 0f
        _localVideoTrack.value = null
        _remoteVideoTrack.value = null
        _iceState.value = "IDLE"
        remoteDescriptionSet = false
        synchronized(iceCandidatesLock) {
            pendingRemoteCandidates.clear()
        }

        try { cameraCapturer?.stopCapture() } catch (_: Throwable) {}
        try { cameraCapturer?.dispose() } catch (_: Throwable) {}
        cameraCapturer = null

        try { localVideoTrack?.dispose() } catch (_: Throwable) {}
        localVideoTrack = null
        try { videoSource?.dispose() } catch (_: Throwable) {}
        videoSource = null
        try { surfaceTextureHelper?.dispose() } catch (_: Throwable) {}
        surfaceTextureHelper = null

        try { localAudioTrack?.dispose() } catch (_: Throwable) {}
        localAudioTrack = null
        try { audioSource?.dispose() } catch (_: Throwable) {}
        audioSource = null

        try { peerConnection?.close() } catch (_: Throwable) {}
        try { peerConnection?.dispose() } catch (_: Throwable) {}
        peerConnection = null

        // Restore device audio mode and abandon AudioFocus
        try {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                    audioFocusRequest = null
                }
                am.isMicrophoneMute = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    am.clearCommunicationDevice()
                }
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = false
                previousAudioMode?.let { am.mode = it }
                previousAudioMode = null
            }
        } catch (_: Throwable) {}
        lastRemoteOfferSdp = null
        lastRemoteAnswerSdp = null
        onRenegotiateOfferCallback = null
        onCallStateChangedCallback = null
    }

    fun release() {
        stopSession()
        scope.cancel()
        try { peerConnectionFactory?.dispose() } catch (t: Throwable) {
            Log.w(TAG, "PeerConnectionFactory dispose failed: ${t.message}")
        }
        peerConnectionFactory = null
        try { rootEglBase?.release() } catch (t: Throwable) {
            Log.w(TAG, "EglBase release failed: ${t.message}")
        }
        rootEglBase = null
    }
}
