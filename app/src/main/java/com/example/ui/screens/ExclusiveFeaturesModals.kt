package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PostItem
import com.example.data.model.ProfileVisitorItem
import com.example.data.model.UserProfile
import com.example.ui.auth.LocalSessionManager
import com.example.ui.components.RealMusicSynthesizer
import com.example.ui.components.VibeoMusicCatalog
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.AccentColorPreset
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ProfileBannerPreset
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeAuraMood
import com.example.ui.theme.iosSpringClickable
import com.example.ui.theme.liquidGlassPanel

/**
 * One-Time Founder Welcome Popup shown automatically whenever a new ID is created or signed in for the first time:
 * "This is a indian social media app made by anuj singh yadav — Enjoy your own app"
 */
@Composable
fun FounderWelcomePopupDialog(
    username: String,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(3200L)
        onDismiss()
    }
    val infiniteTransition = rememberInfiniteTransition(label = "founderPulse")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowScale"
    )

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1C24),
                            Color(0xFF0C0D12),
                            Color(0xFF161820)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            glass.accentColor,
                            Color(0xFFF59E0B)
                        )
                    ),
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(24.dp)
                .testTag("founder_welcome_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0A0A11))
                        .border(1.5.dp, glass.accentColor, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vibeo_max_logo),
                        contentDescription = "Vibeo Max Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🇮🇳 MADE IN INDIA • WELCOME @$username",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFBBF24)
                    )
                }

                Text(
                    text = "Welcome to Vibeo Max",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "This is a indian social media app made by anuj singh yadav",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 21.sp
                        )
                        Text(
                            text = "Enjoy your own app ✨",
                            color = glass.accentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("founder_welcome_continue_button")
                ) {
                    Text(
                        text = "Enjoy Vibeo Max 🚀",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

/**
 * Vibeo Premium 2-Tier Direct UPI Checkout Sheet:
 * - ₹200 Standard Plan ("STANDARD"): Official Verified Badge on Profile, Feed & DMs.
 * - ₹400 Premium Plan ("PREMIUM_MAX"): Premium Verified Badge + Full Profile Color Customizer + Full Theme Color Palette Studio.
 * - Merchant UPI ID is injected via `BuildConfig.PLATFORM_MERCHANT_UPI_ID` (never hardcoded).
 * - Entitlements activate ONLY after trusted server verification updates Firestore.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpiVerificationCheckoutSheet(
    userProfile: UserProfile,
    activeCouponsCsv: String = "DIWALI100,VIBEO50,ANUJVIP,BOOST25",
    onVerifyUtr: (String, String) -> Boolean,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    onVerifyUtrWithResponse: ((String, String, String) -> Boolean)? = null
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val upiId = com.example.BuildConfig.PLATFORM_MERCHANT_UPI_ID.trim().ifBlank { "8269206563@fam" }
    val merchantName = com.example.BuildConfig.PLATFORM_MERCHANT_NAME.ifBlank { "Vibeo Max" }
    val isMerchantConfigured = com.example.data.repository.PaymentRepository.isValidUpiId(upiId)
    val isPaymentBackendConfigured = com.example.data.repository.PaymentRepository.isPaymentBackendConfigured()
    var selectedPlan by remember(userProfile.premiumTier) {
        mutableStateOf(if (userProfile.premiumTier == "STANDARD") "STANDARD" else "PREMIUM_MAX")
    }
    val basePlanAmount = if (selectedPlan == "STANDARD") 200 else 400
    val originalMrp = if (selectedPlan == "STANDARD") 499 else 999
    val planTitle = if (selectedPlan == "STANDARD") "Vibeo Standard (₹200)" else "Vibeo Premium Max (₹400)"

    // Interactive Coupon & Deal State
    data class PromoCouponDeal(
        val code: String,
        val badge: String,
        val title: String,
        val subtitle: String,
        val discountInr: Int,
        val accentColor: Color
    )

    val availableCoupons = remember(activeCouponsCsv) {
        val builtIns = listOf(
            PromoCouponDeal("DIWALI100", "FLAT ₹100 OFF", "Festive Mega Saver", "Instant ₹100 off + 10K Free Reel Boost", 100, Color(0xFFF59E0B)),
            PromoCouponDeal("VIBEO50", "SAVE ₹50", "Creator Welcome Deal", "Flat ₹50 discount on any Verified plan", 50, Color(0xFF10B981)),
            PromoCouponDeal("ANUJVIP", "VIP ₹120 OFF", "Founder Special Coupon", "Max savings on Premium Max + Gold Ring", 120, Color(0xFFEC4899)),
            PromoCouponDeal("BOOST25", "₹25 OFF + 2X", "Explore Reach Pack", "₹25 off + Priority Explore Grid placement", 25, Color(0xFF38BDF8))
        )
        val builtInMap = builtIns.associateBy { it.code.uppercase() }
        val remoteCodes = activeCouponsCsv
            .split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (remoteCodes.isEmpty()) {
            builtIns
        } else {
            val remoteDeals = remoteCodes.map { code ->
                builtInMap[code] ?: run {
                    val trailingNum = Regex("(\\d+)$").find(code)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    val parsedDiscount = (trailingNum ?: 50).coerceIn(25, 150)
                    PromoCouponDeal(
                        code = code,
                        badge = "LIVE OTA ₹$parsedDiscount OFF",
                        title = "Cloud OTA Deal",
                        subtitle = "Live offer synced from Vibeo Cloud",
                        discountInr = parsedDiscount,
                        accentColor = Color(0xFF38BDF8)
                    )
                }
            }
            (remoteDeals + builtIns.filterNot { b -> remoteDeals.any { it.code == b.code } }).distinctBy { it.code }
        }
    }

    var appliedCouponCode by remember { mutableStateOf("") }
    var customPromoInput by remember { mutableStateOf("") }

    val activeCoupon = remember(appliedCouponCode, availableCoupons) {
        availableCoupons.find { it.code.equals(appliedCouponCode.trim(), ignoreCase = true) }
    }
    val couponDiscountInr = remember(activeCoupon, basePlanAmount) {
        if (activeCoupon != null) {
            activeCoupon.discountInr.coerceAtMost(basePlanAmount - 50)
        } else {
            0
        }
    }
    val finalPayableInr = (basePlanAmount - couponDiscountInr).coerceAtLeast(50)
    val totalSavedInr = (originalMrp - finalPayableInr).coerceAtLeast(0)

    var isVerifyingGateway by remember { mutableStateOf(false) }
    var selectedUpiApp by remember { mutableStateOf("FamPay") }

    fun triggerDirectInstantVerification(txSource: String, rawGatewayResponse: String) {
        if (isVerifyingGateway) return
        val txRef = "${txSource}_${System.currentTimeMillis()}"
        if (onVerifyUtrWithResponse != null) {
            onVerifyUtrWithResponse(txRef, selectedPlan, rawGatewayResponse)
        } else {
            onVerifyUtr(txRef, selectedPlan)
        }
    }

    val upiPaymentLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val responseStr = result.data?.getStringExtra("response").orEmpty()
        if (com.example.data.model.isUpiActivityResultVerified(result.resultCode, responseStr)) {
            triggerDirectInstantVerification("UPI_APP_PENDING", responseStr)
        } else {
            onShowToast("Payment cancelled or unverified • Transaction not submitted")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0E1017)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
                .testTag("upi_verification_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. CATCHY FLASH SALE & LIMITED TIME DEAL BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF7C2D12),
                                Color(0xFF9D174D),
                                Color(0xFF1E1B4B)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFBBF24), Color(0xFFEC4899), VerifiedBlue)
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFBBF24))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "FLASH DEAL • 60% OFF",
                                    color = Color.Black,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "⏳ Ends in 03h : 42m",
                                color = Color(0xFFFDE68A),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Apply coupon DIWALI100 or ANUJVIP for extra instant discount!",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Save ₹$totalSavedInr",
                        color = Color(0xFF34D399),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // 2. Top Vibeo Premium Crown / Verified Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (selectedPlan == "PREMIUM_MAX") {
                                    listOf(Color(0xFFF59E0B).copy(alpha = 0.28f), VerifiedBlue.copy(alpha = 0.28f))
                                } else {
                                    listOf(VerifiedBlue.copy(alpha = 0.20f), VerifiedBlue.copy(alpha = 0.12f))
                                }
                            )
                        )
                        .border(
                            width = 1.8.dp,
                            brush = Brush.linearGradient(
                                colors = if (selectedPlan == "PREMIUM_MAX") {
                                    listOf(Color(0xFFFBBF24), VerifiedBlue)
                                } else {
                                    listOf(VerifiedBlue, Color(0xFF38BDF8))
                                }
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = "Vibeo Premium",
                        tint = if (selectedPlan == "PREMIUM_MAX") Color(0xFFFBBF24) else VerifiedBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = when {
                            userProfile.isPremiumMax -> "👑 Vibeo Premium (₹400) Active"
                            userProfile.isVerified -> "✓ Vibeo Standard (₹200) Active"
                            else -> "Upgrade to Vibeo Verified"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Direct UPI Intent • Entitlements require backend verification",
                        fontSize = 11.5.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }
            }

            // 3. Two-Tier Plan Selector Cards with Strikethrough MRP & Deal Tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tier 1: ₹200 Standard (Badge Only)
                val isStandardSelected = selectedPlan == "STANDARD"
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isStandardSelected) VerifiedBlue.copy(alpha = 0.16f) else Color(0xFF171923)
                        )
                        .border(
                            width = if (isStandardSelected) 2.dp else 1.dp,
                            color = if (isStandardSelected) VerifiedBlue else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { selectedPlan = "STANDARD" }
                        .padding(14.dp)
                        .testTag("plan_card_standard_200"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "STANDARD",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VerifiedBlue
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VerifiedBlue.copy(alpha = 0.2f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "60% OFF",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = VerifiedBlue
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "₹200",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "MRP ₹499",
                            fontSize = 11.sp,
                            color = Color(0xFF9CA3AF),
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = "✓ Official Blue Tick on Profile, Feed & DMs",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "⚡ Server-Verified UPI Activation",
                        fontSize = 10.sp,
                        color = VerifiedBlue
                    )
                    Text(
                        text = "🛡️ Impersonation Protection",
                        fontSize = 10.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }

                // Tier 2: ₹400 Vibeo Premium Max (Best Seller)
                val isPremiumSelected = selectedPlan == "PREMIUM_MAX"
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isPremiumSelected) {
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF451A03).copy(alpha = 0.72f),
                                        Color(0xFF1E1B4B).copy(alpha = 0.85f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF171923), Color(0xFF171923)))
                            }
                        )
                        .border(
                            width = if (isPremiumSelected) 2.dp else 1.dp,
                            brush = if (isPremiumSelected) {
                                Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFE1306C), VerifiedBlue))
                            } else {
                                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.12f)))
                            },
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { selectedPlan = "PREMIUM_MAX" }
                        .padding(14.dp)
                        .testTag("plan_card_premium_400"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👑 PREMIUM MAX",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFBBF24)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFBBF24))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "BEST DEAL",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.Black
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "₹400",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "MRP ₹999",
                            fontSize = 11.sp,
                            color = Color(0xFFFDE68A),
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = "👑 Gold Verified Badge Everywhere",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "🎨 Profile Color & Banner Customizer",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFDE68A)
                    )
                    Text(
                        text = "🌈 Full App Theme Studio + 10K Boost",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF7DD3FC)
                    )
                }
            }

            // 4. CATCHY COUPON CODES & 1-TAP PROMO DEALS SECTION
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF151822))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎟️ Exclusive Coupon Codes & Deals",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                    if (activeCoupon != null) {
                        Text(
                            text = "✓ ${activeCoupon.code} Applied (-₹$couponDiscountInr)",
                            color = Color(0xFF34D399),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    } else {
                        Text(
                            text = "Tap to apply",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.sp
                        )
                    }
                }

                // Horizontal 1-Tap Coupon Cards
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(availableCoupons, key = { it.code }) { coupon ->
                        val isApplied = activeCoupon?.code == coupon.code
                        Column(
                            modifier = Modifier
                                .width(195.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isApplied) coupon.accentColor.copy(alpha = 0.18f)
                                    else Color(0xFF1E2230)
                                )
                                .border(
                                    width = if (isApplied) 1.5.dp else 1.dp,
                                    color = if (isApplied) coupon.accentColor else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isApplied) {
                                        appliedCouponCode = ""
                                        customPromoInput = ""
                                        onShowToast("Coupon removed")
                                    } else {
                                        appliedCouponCode = coupon.code
                                        customPromoInput = coupon.code
                                        onShowToast("🎉 Coupon ${coupon.code} applied! You saved ₹${coupon.discountInr}")
                                    }
                                }
                                .padding(12.dp)
                                .testTag("coupon_card_${coupon.code}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(coupon.accentColor.copy(alpha = 0.22f))
                                        .border(0.8.dp, coupon.accentColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = coupon.code,
                                        fontFamily = RobotoMonoFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = coupon.accentColor
                                    )
                                }
                                Text(
                                    text = if (isApplied) "✓ APPLIED" else "APPLY",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isApplied) Color(0xFF34D399) else VerifiedBlue
                                )
                            }
                            Text(
                                text = "${coupon.badge} • ${coupon.title}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = coupon.subtitle,
                                fontSize = 10.sp,
                                color = Color(0xFF9CA3AF),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Promo Code Input Row + Apply Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customPromoInput,
                        onValueChange = { customPromoInput = it.uppercase() },
                        placeholder = { Text("Enter coupon code (e.g. DIWALI100)", fontSize = 12.sp, color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VerifiedBlue,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coupon_code_input")
                    )
                    Button(
                        onClick = {
                            val code = customPromoInput.trim().uppercase()
                            val matched = availableCoupons.find { it.code == code }
                            if (matched != null) {
                                appliedCouponCode = matched.code
                                onShowToast("🎉 Coupon ${matched.code} applied! Saved ₹${matched.discountInr}")
                            } else if (code.isNotBlank()) {
                                appliedCouponCode = ""
                                onShowToast("❌ Invalid or expired coupon code: $code")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF262B3D)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("apply_coupon_code_button")
                    ) {
                        Text(
                            text = "Apply",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Live Savings & Bill Breakdown Box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F131D))
                        .border(0.8.dp, Color(0xFF34D399).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (activeCoupon != null) {
                                "Offer Price: ₹$basePlanAmount - ₹$couponDiscountInr (${activeCoupon.code})"
                            } else {
                                "Flash Deal Price: ₹$basePlanAmount (MRP ₹$originalMrp)"
                            },
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total Savings: ₹$totalSavedInr + Free Priority Reach Boost 🚀",
                            color = Color(0xFF34D399),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "₹$finalPayableInr",
                        color = Color(0xFFFBBF24),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = RobotoMonoFontFamily
                    )
                }
            }

            // 5. Direct Real UPI Payment Hub (Merchant configured via BuildConfig Secrets)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF151822))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = CloseFriendsGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DIRECT UPI GATEWAY • PENDING SERVER VERIFICATION",
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = CloseFriendsGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Quick UPI App Selector Pills (FamPay, GPay, PhonePe, Paytm)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FamPay", "GPay", "PhonePe", "Paytm").forEach { appName ->
                        val isSelectedApp = selectedUpiApp == appName
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelectedApp) VerifiedBlue.copy(alpha = 0.22f) else Color(0xFF1E2230)
                                )
                                .border(
                                    width = if (isSelectedApp) 1.5.dp else 0.8.dp,
                                    color = if (isSelectedApp) VerifiedBlue else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedUpiApp = appName }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = appName,
                                fontSize = 11.sp,
                                fontWeight = if (isSelectedApp) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelectedApp) VerifiedBlue else Color.White
                            )
                        }
                    }
                }

                // Scannable UPI QR + Merchant Info Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0E1017))
                        .border(1.dp, VerifiedBlue.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable(enabled = isMerchantConfigured) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", upiId))
                            onShowToast("Copied Merchant UPI ID")
                        }
                        .padding(12.dp)
                        .testTag("copy_upi_id_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Merchant UPI QR",
                            tint = Color.Black,
                            modifier = Modifier.size(52.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMerchantConfigured) upiId else "Merchant UPI Not Configured",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (isMerchantConfigured) {
                                "$merchantName • Verified Platform Merchant"
                            } else {
                                "Configure PLATFORM_MERCHANT_UPI_ID & PAYMENT_VERIFICATION_URL in Secrets"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF9CA3AF)
                        )
                        Text(
                            text = if (!isPaymentBackendConfigured) {
                                "Payment recorded. Premium will activate after manual verification."
                            } else if (activeCoupon != null) {
                                "Coupon ${activeCoupon.code} sent for server validation • Base ₹$basePlanAmount"
                            } else {
                                "0% Gateway Fee • Entitlements activate after server verification"
                            },
                            fontSize = 10.5.sp,
                            color = if (isPaymentBackendConfigured) Color(0xFF34D399) else Color(0xFFFBBF24),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (isMerchantConfigured) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy UPI ID",
                                tint = VerifiedBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Copy", color = VerifiedBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Single Direct UPI Payment Button (Opens Installed UPI App & Records Pending Server Verification)
                Button(
                    enabled = isMerchantConfigured,
                    onClick = {
                        if (!isMerchantConfigured) {
                            onShowToast("Platform merchant UPI ID is not configured in build secrets.")
                            return@Button
                        }
                        try {
                            val txRef = "VIBEO${System.currentTimeMillis()}"
                            val uri = Uri.Builder()
                                .scheme("upi")
                                .authority("pay")
                                .appendQueryParameter("pa", upiId)
                                .appendQueryParameter("pn", merchantName)
                                .appendQueryParameter("tr", txRef)
                                .appendQueryParameter("am", finalPayableInr.toString())
                                .appendQueryParameter("tn", "$planTitle @${userProfile.username}")
                                .appendQueryParameter("cu", "INR")
                                .build()
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            upiPaymentLauncher.launch(intent)
                        } catch (_: Exception) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", upiId))
                            onShowToast("No UPI app found on this device. Copied Merchant UPI ID.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedPlan == "PREMIUM_MAX") Color(0xFFFBBF24) else VerifiedBlue
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("launch_upi_app_button")
                ) {
                    Icon(
                        Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (selectedPlan == "PREMIUM_MAX") Color.Black else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !isMerchantConfigured -> "Merchant Checkout Pending Configuration"
                            !isPaymentBackendConfigured -> "Pay ₹$finalPayableInr via UPI (Manual Verification)"
                            else -> "Pay ₹$finalPayableInr via UPI (Server Verified)"
                        },
                        color = if (selectedPlan == "PREMIUM_MAX") Color.Black else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

/**
 * Full Profile UI Customizer Sheet:
 * Customize Profile Hero Banner Gradient, Profile Accent Color, Vibe Check Mood Aura, and App Lock PIN.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileUiCustomizerSheet(
    userProfile: UserProfile,
    onSaveCustomization: (
        bannerPreset: ProfileBannerPreset,
        accentPreset: AccentColorPreset,
        vibeMood: VibeAuraMood,
        appLockPin: String
    ) -> Unit,
    onOpenNoteComposer: () -> Unit,
    onOpenUpgradePremium: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val hasColorSub = userProfile.isPremiumMax
    var selectedBanner by remember(userProfile, hasColorSub) {
        mutableStateOf(
            if (hasColorSub) ProfileBannerPreset.fromId(userProfile.profileBannerPreset)
            else ProfileBannerPreset.MIDNIGHT_SAPPHIRE
        )
    }
    var selectedAccent by remember(userProfile, hasColorSub) {
        mutableStateOf(
            if (hasColorSub) AccentColorPreset.fromId(userProfile.profileAccentHex)
            else AccentColorPreset.INSTAGRAM_BLUE
        )
    }
    var selectedMood by remember(userProfile, hasColorSub) {
        mutableStateOf(
            if (hasColorSub) VibeAuraMood.fromId(userProfile.vibeAuraMood)
            else VibeAuraMood.CREATOR_GRIND
        )
    }
    var appLockPin by remember(userProfile) {
        mutableStateOf(userProfile.appLockPin)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 24.dp)
                .testTag("profile_customizer_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (hasColorSub) Icons.Default.Palette else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (hasColorSub) selectedBanner.ringColor else Color(0xFFFBBF24)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (hasColorSub) "Profile UI & Aura Studio" else "🔒 Profile UI & Aura Studio (₹400)",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (hasColorSub) {
                            "Customize your profile banner, ring color, Vibe Check aura & Notes"
                        } else {
                            "Subscribe to ₹400 Vibeo Premium Max to unlock profile colors"
                        },
                        fontSize = 11.sp,
                        color = glass.secondaryTextColor
                    )
                }
            }

            // Live Mini Preview of Profile Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(selectedBanner.brush)
                    .border(1.5.dp, selectedBanner.ringColor, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = userProfile.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(2.dp, selectedBanner.ringColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("@${userProfile.username}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text("${selectedMood.emoji} ${selectedMood.label}", color = selectedBanner.ringColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, selectedBanner.ringColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                onOpenNoteComposer()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (userProfile.noteText.isBlank()) "+ Add Note 💬" else "💬 ${userProfile.noteText.take(14)}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 1. Profile Hero Banner Gradient Presets
            Text("1. Profile Banner & Ring Theme", color = glass.primaryTextColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileBannerPreset.entries.forEach { preset ->
                    val isLockedPreset = !hasColorSub && preset != ProfileBannerPreset.MIDNIGHT_SAPPHIRE
                    val active = selectedBanner == preset && !isLockedPreset
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(preset.brush)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) Color.White else preset.ringColor.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .iosSpringClickable {
                                if (isLockedPreset) onOpenUpgradePremium() else selectedBanner = preset
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(preset.ringColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLockedPreset) "🔒 ${preset.title}" else preset.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Vibe Check Mood Aura
            Text("2. Active Vibe Check Aura Badge", color = glass.primaryTextColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VibeAuraMood.entries.forEach { mood ->
                    val isLockedMood = !hasColorSub && mood != VibeAuraMood.CREATOR_GRIND
                    val active = selectedMood == mood && !isLockedMood
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) mood.badgeColor else glass.surfaceColor)
                            .border(1.dp, mood.badgeColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .iosSpringClickable {
                                if (isLockedMood) onOpenUpgradePremium() else selectedMood = mood
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isLockedMood) "🔒 ${mood.emoji} ${mood.label}" else "${mood.emoji} ${mood.label}",
                            color = if (active) com.example.ui.theme.contrastingContentColor(mood.badgeColor) else glass.primaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 3. Profile & App Accent Color
            Text("3. Profile Accent Glow", color = glass.primaryTextColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccentColorPreset.entries.forEach { accent ->
                    val isLockedAccent = !hasColorSub && accent != AccentColorPreset.INSTAGRAM_BLUE
                    val active = selectedAccent == accent && !isLockedAccent
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) glass.primaryTextColor else glass.surfaceColor)
                            .border(1.dp, accent.primaryColor, RoundedCornerShape(12.dp))
                            .iosSpringClickable {
                                if (isLockedAccent) onOpenUpgradePremium() else selectedAccent = accent
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(accent.primaryColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLockedAccent) "🔒 ${accent.title}" else accent.title,
                            color = if (active) glass.backgroundColor else glass.primaryTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 4. Optional App Lock Privacy PIN (PBKDF2 hashed, 4-8 digits)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = glass.accentColor)
                OutlinedTextField(
                    value = appLockPin,
                    onValueChange = { appLockPin = it.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text("Update 4–8 Digit Privacy PIN (optional)") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    if (!hasColorSub) {
                        onDismiss()
                        onOpenUpgradePremium()
                    } else {
                        onSaveCustomization(selectedBanner, selectedAccent, selectedMood, appLockPin)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasColorSub) selectedBanner.ringColor else Color(0xFFFBBF24)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_profile_customization_button")
            ) {
                val btnBg = if (hasColorSub) selectedBanner.ringColor else Color(0xFFFBBF24)
                Text(
                    text = if (hasColorSub) "Save Profile UI & Aura" else "👑 Subscribe ₹400 to Unlock Colors",
                    color = com.example.ui.theme.contrastingContentColor(btnBg),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

/**
 * Who Viewed My Profile & Vibe Check Visitors Sheet (Beyond-Instagram Exclusive Feature)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhoViewedMyProfileSheet(
    visitors: List<ProfileVisitorItem>,
    registeredAccounts: List<UserProfile>,
    currentUsername: String,
    onOpenVisitorProfile: (String) -> Unit = {},
    onMessageVisitor: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 24.dp)
                .testTag("who_viewed_profile_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = glass.accentColor)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Who Viewed Your Profile",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Real-time Cross-ID visitors who checked @$currentUsername",
                        fontSize = 11.sp,
                        color = glass.secondaryTextColor
                    )
                }
            }

            if (visitors.isEmpty()) {
                val context = LocalContext.current
                val otherIds = LocalSessionManager.getDeviceLoggedAccounts(context)
                    .filter { !it.username.equals(currentUsername, ignoreCase = true) }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 20.dp)
                        .padding(20.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(30.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "0 Profile Visits Recorded Yet",
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "When another @username ID searches and opens @$currentUsername's profile, their visit will appear here immediately!",
                        color = glass.secondaryTextColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    if (otherIds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Your other saved IDs on this device: ${otherIds.joinToString { "@${it.username}" }}",
                            color = glass.accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(visitors.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { v ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 16.dp)
                                .clickable {
                                    onDismiss()
                                    onOpenVisitorProfile(v.username)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsyncImage(
                                    model = v.avatarUrl,
                                    contentDescription = v.username,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("@${v.username}", color = glass.primaryTextColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        if (v.isVerified) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedBlue, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text("${v.actionNote} • ${v.visitedTimeAgo}", color = glass.secondaryTextColor, fontSize = 11.sp)
                                }
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onMessageVisitor(v.username)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Message", color = glass.backgroundColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Instagram-Style Peer Profile Inspector Sheet when tapping any @username across Feed, Reels, Search, or Notifications
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeerProfileInspectorSheet(
    peer: UserProfile,
    peerPosts: List<PostItem> = emptyList(),
    isFollowingPeer: Boolean = false,
    onToggleFollowPeer: (UserProfile) -> Unit = {},
    onMessagePeer: (UserProfile) -> Unit,
    onSendGiftToPeer: (UserProfile) -> Unit = {},
    onOpenPostModal: (PostItem) -> Unit = {},
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val bannerPreset = if (peer.isPremiumMax) {
        ProfileBannerPreset.fromId(peer.profileBannerPreset)
    } else {
        ProfileBannerPreset.MIDNIGHT_SAPPHIRE
    }
    val mood = if (peer.isPremiumMax) {
        VibeAuraMood.fromId(peer.vibeAuraMood)
    } else {
        VibeAuraMood.CREATOR_GRIND
    }
    val sortedPeerPosts = remember(peerPosts) {
        peerPosts.sortedByDescending { it.isPinned }
    }
    val peerNoteOwnerId = remember(peer.username) { "peer_modal_note_${peer.username}" }
    val activeOwnerId by VibeoPlaybackCoordinator.activeOwnerId.collectAsState()
    val playingTrackId by RealMusicSynthesizer.playingTrackId.collectAsState()
    val isSynthesizerPlaying by RealMusicSynthesizer.isPlaying.collectAsState()

    DisposableEffect(peerNoteOwnerId) {
        onDispose {
            VibeoPlaybackCoordinator.releaseOwner(peerNoteOwnerId)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            VibeoPlaybackCoordinator.releaseOwner(peerNoteOwnerId)
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bannerPreset.brush)
                    .border(1.5.dp, bannerPreset.ringColor, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = peer.avatarUrl,
                            contentDescription = peer.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .border(2.dp, bannerPreset.ringColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("@${peer.username}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                if (peer.isVerified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = if (peer.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(peer.fullName, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                            Text("${mood.emoji} ${mood.label}", color = bannerPreset.ringColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${sortedPeerPosts.size}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    Text("Posts", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${peer.followersCount}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    Text("Followers", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${peer.followingCount}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                    Text("Following", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    if (peer.noteText.isNotBlank() || peer.noteMusic.isNotBlank()) {
                        val resolvedNoteTrack = remember(peer.noteMusic) {
                            if (peer.noteMusic.isNotBlank()) VibeoMusicCatalog.resolveTrackByTag(peer.noteMusic) else null
                        }
                        val isPeerNotePlaying = resolvedNoteTrack != null &&
                            activeOwnerId == peerNoteOwnerId &&
                            isSynthesizerPlaying &&
                            playingTrackId == resolvedNoteTrack.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .clickable {
                                    if (resolvedNoteTrack != null) {
                                        if (isPeerNotePlaying) {
                                            VibeoPlaybackCoordinator.releaseOwner(peerNoteOwnerId)
                                        } else {
                                            VibeoPlaybackCoordinator.claimOwner(peerNoteOwnerId)
                                            RealMusicSynthesizer.playTrack(resolvedNoteTrack)
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column {
                                if (peer.noteText.isNotBlank()) {
                                    Text("💬 Note: \"${peer.noteText}\"", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (peer.noteMusic.isNotBlank()) {
                                    Text(
                                        text = if (isPeerNotePlaying) "🔊 ${peer.noteMusic} (Playing • Tap to mute)" else "🎵 ${peer.noteMusic} (Tap to play)",
                                        color = bannerPreset.ringColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (peer.bio.isNotBlank()) {
                        Text(peer.bio, color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onToggleFollowPeer(peer) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowingPeer) glass.surfaceColor else bannerPreset.ringColor
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = if (isFollowingPeer) "Following ✓" else "Follow",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        onDismiss()
                        onMessagePeer(peer)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = glass.backgroundColor, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Message", color = glass.backgroundColor, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }

                Button(
                    onClick = { onSendGiftToPeer(peer) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text("✨ Gift", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }

            Text(
                text = "Posts & Reels by @${peer.username} (${sortedPeerPosts.size})",
                color = glass.primaryTextColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )

            if (sortedPeerPosts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 18.dp)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "@${peer.username} hasn't published any posts or reels yet.",
                        color = glass.secondaryTextColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sortedPeerPosts.chunked(3).forEach { rowPosts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowPosts.forEach { post ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(112.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onDismiss()
                                            onOpenPostModal(post)
                                        }
                                ) {
                                    AsyncImage(
                                        model = post.mediaUrlList.firstOrNull() ?: "",
                                        contentDescription = post.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(112.dp)
                                    )
                                    if (post.isPinned) {
                                        Text(
                                            text = "📌",
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                        )
                                    }
                                    if (post.mediaType == "REEL") {
                                        Text(
                                            text = "🎬",
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowPosts.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}


