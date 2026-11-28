package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserProfile
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoPink
import com.example.ui.theme.VibeoShimmerAsyncImage
import com.example.ui.theme.liquidGlassPanel

enum class VibeoAppLanguage(
    val code: String,
    val displayName: String,
    val nativeBadge: String,
    val flagEmoji: String
) {
    ENGLISH("EN", "English", "EN • English", "🇬🇧"),
    HINDI("HI", "हिंदी (Hindi)", "अ • हिंदी", "🇮🇳"),
    HINGLISH("HINGLISH", "Hinglish (Desi)", "⚡ Hinglish", "⚡");

    companion object {
        fun fromCode(code: String): VibeoAppLanguage =
            entries.find { it.code.equals(code.trim(), ignoreCase = true) } ?: ENGLISH
    }
}

val LocalVibeoLanguage = compositionLocalOf { VibeoAppLanguage.ENGLISH }

object VibeoLocalization {
    fun tr(
        lang: VibeoAppLanguage,
        en: String,
        hi: String,
        hinglish: String = en
    ): String = when (lang) {
        VibeoAppLanguage.ENGLISH -> en
        VibeoAppLanguage.HINDI -> hi
        VibeoAppLanguage.HINGLISH -> hinglish
    }
}

/**
 * Interactive 3-Step First-Time Onboarding Wizard:
 * Step 1: Select App Language (English | हिंदी | Hinglish) & Local Vibe District
 * Step 2: Pick Creator & Music Interests (triggers AI Taste Profile personalization)
 * Step 3: Follow Verified & Local Creators (1-tap Follow)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeoFirstTimeOnboardingDialog(
    currentLanguage: VibeoAppLanguage,
    selectedDistrict: String,
    suggestedCreators: List<UserProfile>,
    isFollowingCreator: (String) -> Boolean,
    onSelectLanguage: (VibeoAppLanguage) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onToggleFollowCreator: (UserProfile) -> Unit,
    onCompleteOnboarding: (List<String>) -> Unit
) {
    val glass = LocalLiquidGlass.current
    var step by remember { mutableIntStateOf(1) }
    val selectedInterests = remember {
        mutableStateListOf("Bollywood Music", "Reels & Edits", "Phonk & Gym", "Tech & AI")
    }
    val allInterests = remember {
        listOf(
            "Bollywood Music",
            "Reels & Edits",
            "Phonk & Gym",
            "Punjabi Beats",
            "Tech & AI",
            "Cricket & Sports",
            "Desi Comedy",
            "Travel & Vlogs",
            "Lo-Fi Chill",
            "Devotional & Spiritual",
            "Street Photography",
            "Gaming Squad"
        )
    }
    val districts = remember {
        listOf("Satna / Panna", "Rewa / Maihar", "Bhopal / Indore", "Mumbai / Delhi", "All India")
    }

    Dialog(
        onDismissRequest = { onCompleteOnboarding(selectedInterests.toList()) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.84f))
                .padding(20.dp)
                .testTag("first_time_onboarding_dialog"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 26.dp, extraAlpha = 0.2f)
                    .border(1.dp, glass.accentColor.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Step Indicator Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = VibeoPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Welcome to Vibeo Max • Step $step/3",
                                hi = "वाइबियो मैक्स में स्वागत है • चरण $step/3",
                                hinglish = "Vibeo Max Setup • Step $step/3"
                            ),
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = VibeoLocalization.tr(currentLanguage, "Skip", "छोड़ें", "Skip"),
                        color = glass.secondaryTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { onCompleteOnboarding(selectedInterests.toList()) }
                            .padding(4.dp)
                            .testTag("onboarding_skip_button")
                    )
                }

                when (step) {
                    1 -> {
                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Choose Your Language & Local Vibe Hub",
                                hi = "अपनी भाषा और लोकल जिला चुनें",
                                hinglish = "Apni Bhasha aur Local District Chunein"
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Switch between English, हिंदी, or Desi Hinglish anytime in Settings.",
                                hi = "आप सेटिंग्स में कभी भी भाषा बदल सकते हैं।",
                                hinglish = "Settings me aap kabhi bhi language switch kar sakte ho."
                            ),
                            color = glass.secondaryTextColor,
                            fontSize = 12.sp
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            VibeoAppLanguage.entries.forEach { lang ->
                                val isSelected = currentLanguage == lang
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isSelected) glass.accentColor.copy(alpha = 0.22f)
                                            else glass.surfaceColor
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.8.dp,
                                            color = if (isSelected) glass.accentColor else glass.borderColor,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectLanguage(lang) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("onboarding_lang_${lang.code}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Language,
                                            contentDescription = null,
                                            tint = if (isSelected) glass.accentColor else glass.secondaryTextColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = lang.displayName,
                                                color = glass.primaryTextColor,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp
                                            )
                                            Text(
                                                text = lang.nativeBadge,
                                                color = glass.secondaryTextColor,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = glass.accentColor
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Local District / Tehsil Radar:",
                                hi = "आपका लोकल जिला / तहसील:",
                                hinglish = "Aapka Local District / Tehsil:"
                            ),
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            districts.forEach { dist ->
                                val active = selectedDistrict == dist
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) glass.accentColor else glass.surfaceColor)
                                        .clickable { onSelectDistrict(dist) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = dist,
                                        color = if (active) glass.onAccentColor else glass.primaryTextColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Tune Your AI For You Feed & Music Taste",
                                hi = "अपनी पसंद के टॉपिक्स और म्यूजिक चुनें",
                                hinglish = "Apna AI Feed aur Music Taste Select Karein"
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Pick 3+ topics so our Hybrid AI ranks the best Reels and songs for you.",
                                hi = "कम से कम 3 विषय चुनें ताकि AI आपके लिए बेहतरीन रील्स दिखाए।",
                                hinglish = "3+ topics chunein taki AI aapke liye best Reels aur songs rank kare."
                            ),
                            color = glass.secondaryTextColor,
                            fontSize = 12.sp
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            allInterests.forEach { topic ->
                                val picked = topic in selectedInterests
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (picked) VibeoPink.copy(alpha = 0.24f) else glass.surfaceColor
                                        )
                                        .border(
                                            width = if (picked) 1.4.dp else 0.7.dp,
                                            color = if (picked) VibeoPink else glass.borderColor,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            if (picked) selectedInterests.remove(topic) else selectedInterests.add(topic)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (picked) "✓ $topic" else topic,
                                        color = if (picked) Color.White else glass.primaryTextColor,
                                        fontSize = 12.sp,
                                        fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = VibeoLocalization.tr(
                                currentLanguage,
                                en = "Follow Creators & Start Exploring",
                                hi = "क्रिएटर्स को फॉलो करें और शुरू करें",
                                hinglish = "Creators ko Follow Karein aur Start Karein"
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (suggestedCreators.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.surfaceColor)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = VibeoLocalization.tr(
                                        currentLanguage,
                                        en = "You're all set! Create your first Reel with CameraX Multi-Clip Recorder or explore trending songs.",
                                        hi = "सब तैयार है! अपनी पहली रील बनाएं या ट्रेंडिंग गाने सुनें।",
                                        hinglish = "Sab ready hai! CameraX se apni pehli Reel banayein ya songs explore karein."
                                    ),
                                    color = glass.secondaryTextColor,
                                    fontSize = 12.5.sp
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                suggestedCreators.take(4).forEach { creator ->
                                    val following = isFollowingCreator(creator.username)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(glass.surfaceColor)
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            VibeoShimmerAsyncImage(
                                                model = creator.avatarUrl,
                                                contentDescription = creator.username,
                                                contentScale = ContentScale.Crop,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = creator.fullName.ifBlank { creator.username },
                                                        color = glass.primaryTextColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (creator.isVerified) {
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.Verified,
                                                            contentDescription = null,
                                                            tint = VerifiedBlue,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "@${creator.username} • ${creator.districtOrTehsil}",
                                                    color = glass.secondaryTextColor,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (following) glass.cardColor else glass.accentColor)
                                                .clickable { onToggleFollowCreator(creator) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (following) "Following" else "Follow",
                                                color = if (following) glass.primaryTextColor else glass.onAccentColor,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 1) {
                        Button(
                            onClick = { step -= 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = VibeoLocalization.tr(currentLanguage, "Back", "पीछे", "Back"),
                                color = glass.primaryTextColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (step < 3) {
                                step += 1
                            } else {
                                onCompleteOnboarding(selectedInterests.toList())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accentColor),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = if (step < 3) {
                                VibeoLocalization.tr(currentLanguage, "Next →", "आगे बढ़ें →", "Next →")
                            } else {
                                VibeoLocalization.tr(currentLanguage, "Start Vibeo Max ✨", "शुरू करें ✨", "Start Vibeo Max ✨")
                            },
                            color = glass.onAccentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
