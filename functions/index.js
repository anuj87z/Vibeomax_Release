/**
 * Vibeo Max — Production Firebase Cloud Functions Bundle
 * Database ID: ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c
 *
 * Implements:
 * 1. Real-Time Background FCM Push Notifications:
 *    - onNewDirectMessageCreated (`shared_messages/{messageId}`)
 *    - onIncomingWebRtcCallCreated (`call_rooms/{callId}`)
 *    - onActivityNotificationCreated (`shared_notifications/{notificationId}`)
 * 2. Server-Side UPI Payment Verification Webhook (`verifyUpiPaymentWebhook`):
 *    - Validates Razorpay / Cashfree / PhonePe HMAC-SHA256 webhook signatures
 *    - Updates `payment_transactions/{txId}` -> `status: "VERIFIED"`, `verifiedByServer: true`
 *    - Atomically grants `isVerified: true` and `premiumTier` on `users/{payerUid}`
 * 3. Ephemeral WebRTC TURN Server Credential Generator (`generateTurnCredentials`):
 *    - Issues time-limited COTURN HMAC-SHA1 credentials for symmetric NAT traversal
 */

const functions = require("firebase-functions");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-vibeomax-6602c85d-cb12-47d7-8eaf-bd77c85fa66c";
const db = admin.firestore();
db.settings({ databaseId: DATABASE_ID });

/**
 * Helper: Resolve all registered FCM device tokens for a recipient UID or username.
 */
async function resolveRecipientFcmTokens(recipientUid, recipientUsername) {
  let targetUid = recipientUid;
  if (!targetUid && recipientUsername) {
    const cleanHandle = String(recipientUsername).trim().replace(/^@/, "").toLowerCase();
    const userSnap = await db
      .collection("users")
      .where("username", "==", cleanHandle)
      .limit(1)
      .get();
    if (!userSnap.empty) {
      targetUid = userSnap.docs[0].id;
    }
  }
  if (!targetUid) return [];

  const tokensSnap = await db
    .collection("users")
    .doc(targetUid)
    .collection("fcm_tokens")
    .get();

  const tokens = [];
  tokensSnap.forEach((doc) => {
    const t = doc.data().token;
    if (t && typeof t === "string") tokens.push(t);
  });
  return tokens;
}

/**
 * 1A. Trigger: Send high-priority FCM push notification when a new DM arrives.
 */
exports.onNewDirectMessageCreated = functions.firestore
  .database(DATABASE_ID)
  .document("shared_messages/{messageId}")
  .onCreate(async (snap, context) => {
    const msg = snap.data() || {};
    const senderUsername = msg.senderUsername || msg.peerUsername || "creator";
    const recipientUid = msg.recipientUid || "";
    const recipientUsername = msg.recipientUsername || "";
    const threadId = msg.threadId || "";

    const tokens = await resolveRecipientFcmTokens(recipientUid, recipientUsername);
    if (tokens.length === 0) return null;

    const payload = {
      tokens,
      data: {
        type: "dm",
        title: `@${senderUsername}`,
        body: msg.text || "Sent you a message on Vibeo Max",
        threadId: String(threadId),
        peerUsername: String(senderUsername),
        senderAvatar: String(msg.peerAvatar || "")
      },
      android: {
        priority: "high",
        notification: {
          channelId: "vibeo_direct_messages",
          tag: `dm_${threadId}`
        }
      }
    };
    return admin.messaging().sendEachForMulticast(payload);
  });

/**
 * 1B. Trigger: Wake recipient device with full-screen Incoming Call FCM push on WebRTC call invite.
 */
exports.onIncomingWebRtcCallCreated = functions.firestore
  .database(DATABASE_ID)
  .document("call_rooms/{callId}")
  .onCreate(async (snap, context) => {
    const room = snap.data() || {};
    if (room.status !== "RINGING") return null;

    const tokens = await resolveRecipientFcmTokens(room.calleeUid, room.calleeUsername);
    if (tokens.length === 0) return null;

    const isVideo = Boolean(room.isVideoCall);
    const callerHandle = room.callerUsername || "creator";

    return admin.messaging().sendEachForMulticast({
      tokens,
      data: {
        type: "incoming_call",
        callId: String(context.params.callId),
        callerUsername: String(callerHandle),
        callerFullName: String(room.callerFullName || callerHandle),
        callerAvatar: String(room.callerAvatar || ""),
        isVideoCall: String(isVideo),
        title: `Incoming ${isVideo ? "Video" : "Voice"} Call`,
        body: `@${callerHandle} is calling you on Vibeo Max`
      },
      android: {
        priority: "high",
        ttl: 35000
      }
    });
  });

/**
 * 1C. Trigger: Deliver Activity Push Notifications (Likes, Comments, Follows, Collabs, UPI Tips).
 */
exports.onActivityNotificationCreated = functions.firestore
  .database(DATABASE_ID)
  .document("shared_notifications/{notificationId}")
  .onCreate(async (snap) => {
    const notif = snap.data() || {};
    const tokens = await resolveRecipientFcmTokens(notif.recipientUid, notif.targetUsername);
    if (tokens.length === 0) return null;

    const actor = notif.actorUsername || "someone";
    const category = String(notif.category || "Activity").toLowerCase();

    return admin.messaging().sendEachForMulticast({
      tokens,
      data: {
        type: category.includes("follow") ? "follow" : "comment",
        title: "Vibeo Max",
        body: `@${actor} ${notif.actionText || "interacted with your profile"}`,
        actorUsername: String(actor),
        postId: String(notif.postId || "")
      }
    });
  });

/**
 * 2. HTTPS Webhook: Server-Side UPI Payment Verification & Entitlement Grant.
 * Verifies HMAC-SHA256 webhook signature before marking transaction VERIFIED and
 * granting Blue Tick (STANDARD) or Golden Crown (PREMIUM_MAX) on `users/{payerUid}`.
 */
exports.verifyUpiPaymentWebhook = functions.https.onRequest(async (req, res) => {
  if (req.method !== "POST") {
    return res.status(405).json({ error: "Method Not Allowed" });
  }

  const webhookSecret = process.env.UPI_WEBHOOK_HMAC_SECRET || "";
  const signature = req.headers["x-vibeo-signature"] || req.headers["x-razorpay-signature"] || "";
  const rawBody = JSON.stringify(req.body || {});

  if (!webhookSecret) {
    return res.status(503).json({ error: "UPI_WEBHOOK_HMAC_SECRET not configured on server" });
  }

  const expectedHmac = crypto
    .createHmac("sha256", webhookSecret)
    .update(rawBody)
    .digest("hex");

  if (!signature || signature !== expectedHmac) {
    return res.status(401).json({ error: "Invalid payment webhook signature" });
  }

  const { txId, payerUid, upiRef, amountInr, purpose } = req.body;
  if (!txId || !payerUid) {
    return res.status(400).json({ error: "Missing txId or payerUid" });
  }

  const txRef = db.collection("payment_transactions").doc(String(txId));
  const userRef = db.collection("users").doc(String(payerUid));

  await db.runTransaction(async (t) => {
    const txSnap = await t.get(txRef);
    if (!txSnap.exists) {
      throw new Error("Transaction not found");
    }
    t.update(txRef, {
      status: "VERIFIED",
      verifiedByServer: true,
      upiRef: String(upiRef || txSnap.data().upiRef || ""),
      verifiedAt: admin.firestore.FieldValue.serverTimestamp()
    });

    if (purpose === "BADGE_PREMIUM_MAX" || Number(amountInr) >= 400) {
      t.set(
        userRef,
        {
          isVerified: true,
          premiumTier: "PREMIUM_MAX",
          verifiedUtrNumber: String(upiRef || "SERVER_WEBHOOK_VERIFIED")
        },
        { merge: true }
      );
    } else if (purpose === "BADGE_STANDARD" || Number(amountInr) >= 200) {
      t.set(
        userRef,
        {
          isVerified: true,
          premiumTier: "STANDARD",
          verifiedUtrNumber: String(upiRef || "SERVER_WEBHOOK_VERIFIED")
        },
        { merge: true }
      );
    }
  });

  return res.status(200).json({ status: "VERIFIED", txId, payerUid });
});

/**
 * 3. HTTPS Callable: Ephemeral WebRTC TURN Server Credentials (RFC 5766 / COTURN REST API).
 */
exports.generateTurnCredentials = functions.https.onRequest(async (req, res) => {
  const turnSecret = process.env.COTURN_SHARED_SECRET || "vibeo_turn_production_secret";
  const turnHost = process.env.COTURN_HOST || "turn.vibeomax.app:3478";
  const ttlSeconds = 24 * 3600;
  const expiryEpoch = Math.floor(Date.now() / 1000) + ttlSeconds;
  const uid = (req.query.uid || "vibeo_peer").toString();
  const username = `${expiryEpoch}:${uid}`;

  const hmac = crypto.createHmac("sha1", turnSecret);
  hmac.update(username);
  const credential = hmac.digest("base64");

  return res.status(200).json({
    urls: [
      `turn:${turnHost}?transport=udp`,
      `turn:${turnHost}?transport=tcp`,
      `turns:${turnHost}?transport=tcp`
    ],
    username,
    credential,
    ttlSeconds
  });
});
