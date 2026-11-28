package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.UserProfile
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.InstagramStoryGradient
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoOrange
import com.example.ui.theme.VibeoPink
import com.example.ui.theme.liquidGlassPanel

/**
 * Direct 1-Tap UPI Tipping ("Send ₹10 / ₹50 via UPI" - 0% Platform Cut):
 * Allows viewers on Reels, Home Feed, and Creator Profiles to tip creators directly
 * into their bank account via PhonePe, Google Pay, Paytm, or FamPay using Android UPI Intent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpiCreatorTipSheet(
    creator: UserProfile,
    onTipCompleted: (Int, String) -> Unit,
    onDismiss: () -> Unit,
    onTipCompletedWithResult: ((Int, String, String, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val glass = LocalLiquidGlass.current

    val resolvedUpiId = creator.creatorUpiId.trim()
    val hasValidCreatorUpi = com.example.data.repository.PaymentRepository.isValidUpiId(resolvedUpiId)
    val presetAmounts = listOf(10, 20, 50, 100)
    var selectedAmount by remember { mutableIntStateOf(50) }
    var customAmountInput by remember { mutableStateOf("") }
    var tipNote by remember { mutableStateOf("Keep creating fire reels on Vibeo Max! 🔥") }
    var isCustomSelected by remember { mutableStateOf(false) }

    val effectiveAmount = if (isCustomSelected) {
        customAmountInput.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 50000) ?: 50
    } else {
        selectedAmount
    }
    var pendingTipRef by remember { mutableStateOf("") }
    var tipStatusMessage by remember { mutableStateOf<String?>(null) }

    val upiTipLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val rawResponse = result.data?.getStringExtra("response").orEmpty()
        val ref = pendingTipRef.ifBlank { "TIP_${System.currentTimeMillis()}" }
        if (com.example.data.model.isUpiActivityResultVerified(result.resultCode, rawResponse)) {
            if (onTipCompletedWithResult != null) {
                onTipCompletedWithResult(effectiveAmount, tipNote, rawResponse, ref)
            } else {
                onTipCompleted(effectiveAmount, tipNote)
            }
        } else {
            tipStatusMessage = "Tip payment was cancelled or returned unverified status ($rawResponse)."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 28.dp)
                .testTag("upi_creator_tip_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = CloseFriendsGreen
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Direct 1-Tap UPI Tip ⚡",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                        Text(
                            text = "0% Platform Cut • Status stays Pending until server verification",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CloseFriendsGreen
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = glass.primaryTextColor)
                }
            }

            // Creator Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp, extraAlpha = 0.10f)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = creator.avatarUrl,
                        contentDescription = creator.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(2.dp, InstagramStoryGradient, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = creator.fullName.ifBlank { "@${creator.username}" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = glass.primaryTextColor
                            )
                            if (creator.isVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = if (creator.isPremiumMax) Color(0xFFFBBF24) else VerifiedBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = if (hasValidCreatorUpi) {
                                "@${creator.username} • UPI: $resolvedUpiId"
                            } else {
                                "@${creator.username} • Payout UPI ID not configured yet"
                            },
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 11.sp,
                            color = if (hasValidCreatorUpi) glass.secondaryTextColor else VibeoOrange
                        )
                    }
                }

                if (hasValidCreatorUpi) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(resolvedUpiId))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy UPI ID",
                            tint = glass.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 1-Tap Amount Chips (₹10, ₹20, ₹50, ₹100, Custom) with Catchy Super-Fan Perks
            val selectedPerkLabel = when {
                effectiveAmount >= 100 -> "💎 Golden Super-Fan Crown + 5X Gift Stars + Pinned Comment"
                effectiveAmount >= 50 -> "👑 2X Bonus Gift Stars + VIP Creator Shoutout Badge"
                effectiveAmount >= 20 -> "🔥 Priority Comment Highlight + Creator Heart"
                else -> "⚡ Verified Supporter Badge on Post"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Tip Amount (INR ₹)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                Text(
                    text = "🎁 Instant Bonus Perks Included",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFBBF24)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetAmounts.forEach { amt ->
                    val active = !isCustomSelected && selectedAmount == amt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (active) Brush.linearGradient(listOf(CloseFriendsGreen, Color(0xFF059669)))
                                else Brush.linearGradient(listOf(glass.surfaceColor, glass.surfaceColor))
                            )
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) CloseFriendsGreen else glass.borderColor,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                isCustomSelected = false
                                selectedAmount = amt
                            }
                            .padding(vertical = 10.dp)
                            .testTag("upi_tip_chip_$amt"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "₹$amt",
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color.Black else glass.primaryTextColor
                            )
                            Text(
                                text = when (amt) {
                                    10 -> "+10 ★"
                                    20 -> "+25 ★"
                                    50 -> "+75 ★"
                                    else -> "+200 ★"
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.Black.copy(alpha = 0.8f) else Color(0xFFFBBF24)
                            )
                        }
                    }
                }

                val customActive = isCustomSelected
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (customActive) Brush.linearGradient(listOf(VibeoPink, VibeoOrange))
                            else Brush.linearGradient(listOf(glass.surfaceColor, glass.surfaceColor))
                        )
                        .border(
                            width = if (customActive) 1.5.dp else 1.dp,
                            color = if (customActive) VibeoPink else glass.borderColor,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { isCustomSelected = true }
                        .padding(vertical = 12.dp)
                        .testTag("upi_tip_chip_custom"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Custom",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (customActive) Color.White else glass.primaryTextColor
                    )
                }
            }

            if (isCustomSelected) {
                OutlinedTextField(
                    value = customAmountInput,
                    onValueChange = { customAmountInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Enter Custom Amount (₹)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CloseFriendsGreen,
                        unfocusedBorderColor = glass.borderColor,
                        focusedTextColor = glass.primaryTextColor,
                        unfocusedTextColor = glass.primaryTextColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Catchy Bonus Deal & Coupon Banner for Creator Tipping
            var selectedTipPromo by remember { mutableStateOf("SUPERFAN2X") }
            val tipPromos = remember {
                listOf(
                    "SUPERFAN2X" to "🔥 2X Free Gift Stars",
                    "VIPSHOUT" to "👑 Pinned VIP Badge",
                    "ZEROFEES" to "⚡ 100% Direct to Creator"
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141824))
                    .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = selectedPerkLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFDE68A)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tipPromos.forEach { (code, label) ->
                        val isPromoSelected = selectedTipPromo == code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isPromoSelected) Color(0xFFFBBF24).copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = if (isPromoSelected) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedTipPromo = code }
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPromoSelected) Color(0xFFFBBF24) else Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = tipNote,
                onValueChange = { if (it.length <= 80) tipNote = it },
                label = { Text("Add a Super-Fan Shoutout Note") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = glass.accentColor,
                    unfocusedBorderColor = glass.borderColor,
                    focusedTextColor = glass.primaryTextColor,
                    unfocusedTextColor = glass.primaryTextColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Supported UPI Apps Info Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CloseFriendsGreen.copy(alpha = 0.12f))
                    .border(0.8.dp, CloseFriendsGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = CloseFriendsGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PhonePe • Google Pay • Paytm • FamPay",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = glass.primaryTextColor
                    )
                }
                Text(
                    text = "0% Fee • Code: $selectedTipPromo",
                    fontFamily = RobotoMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CloseFriendsGreen
                )
            }

            if (!tipStatusMessage.isNullOrBlank()) {
                Text(
                    text = tipStatusMessage.orEmpty(),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = VibeoOrange
                )
            }

            // Launch Android UPI Intent Button with ActivityResult verification
            Button(
                enabled = hasValidCreatorUpi,
                onClick = {
                    if (!hasValidCreatorUpi) {
                        tipStatusMessage = "@${creator.username} has not configured a valid creator UPI ID yet."
                        return@Button
                    }
                    val txRef = "VIBEOTIP${System.currentTimeMillis()}"
                    pendingTipRef = txRef
                    tipStatusMessage = null
                    val uriString = Uri.Builder()
                        .scheme("upi")
                        .authority("pay")
                        .appendQueryParameter("pa", resolvedUpiId)
                        .appendQueryParameter("pn", creator.fullName.ifBlank { creator.username })
                        .appendQueryParameter("tr", txRef)
                        .appendQueryParameter("tn", tipNote.ifBlank { "Vibeo Max Creator Tip ($selectedTipPromo)" })
                        .appendQueryParameter("am", effectiveAmount.toString())
                        .appendQueryParameter("cu", "INR")
                        .build()
                        .toString()
                    try {
                        val upiIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
                        upiTipLauncher.launch(upiIntent)
                    } catch (_: Exception) {
                        clipboard.setText(AnnotatedString(resolvedUpiId))
                        tipStatusMessage = "No UPI app installed. Copied UPI ID: $resolvedUpiId (Pending Server Verification)."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CloseFriendsGreen),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("launch_upi_tip_intent_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = Color.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasValidCreatorUpi) {
                        "Send ₹$effectiveAmount to @${creator.username} via UPI"
                    } else {
                        "Creator UPI ID not configured"
                    },
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
