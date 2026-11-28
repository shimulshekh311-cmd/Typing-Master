package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletSecondary
import com.example.ui.viewmodel.TypingViewModel
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

@Composable
fun InterstitialAdDialog(
    viewModel: TypingViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val adStats by viewModel.adStats.collectAsStateWithLifecycle()
    val adsConfig by viewModel.adsConfig.collectAsStateWithLifecycle()
    val isBanglaUi by viewModel.isBanglaUi.collectAsStateWithLifecycle()

    var countdown by remember { mutableIntStateOf(5) }
    var isAdMobLoaded by remember { mutableStateOf(false) }
    var hasAdMobFailed by remember { mutableStateOf(false) }
    var hasTimedOut by remember { mutableStateOf(false) }

    val forceHouseAd = remember(adsConfig.updatedAtMs) { viewModel.shouldForceHouseAd() }
    val selectedHouseAd = remember(adsConfig.updatedAtMs) { viewModel.pickHouseAd("POPUP") }

    // Countdown timer (auto-opens result after 5s)
    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000L)
            countdown--
        }
        onDismiss()
    }

    // Timeout check for AdMob fill
    LaunchedEffect(adsConfig.adMobEnabled) {
        if (!adsConfig.adMobEnabled || forceHouseAd) {
            hasTimedOut = true
        } else {
            delay(3200L)
            if (!isAdMobLoaded) {
                hasTimedOut = true
            }
        }
    }

    val shouldLayerHouseAd = selectedHouseAd != null &&
        adsConfig.houseAdsFallbackEnabled &&
        (forceHouseAd || !adsConfig.adMobEnabled || (!isAdMobLoaded && (hasAdMobFailed || hasTimedOut)))

    LaunchedEffect(shouldLayerHouseAd, selectedHouseAd?.id) {
        if (shouldLayerHouseAd && selectedHouseAd != null) {
            viewModel.recordHouseAdImpression(selectedHouseAd.id)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .testTag("interstitial_ad_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar: Ad Badge + Skip Countdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFFFB300)
                    ) {
                        Text(
                            text = if (isBanglaUi) "বিজ্ঞাপন (Ad)" else "Sponsored Ad",
                            color = Color.Black,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onDismiss() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (isBanglaUi) "স্কিপ: $countdown সে." else "Skip: ${countdown}s",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Skip Ad",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Center Ad Area: Two completely separate boxes layered in the same container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // LAYER 1 (Bottom): Google AdMob Box
                    Card(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("popup_admob_box"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (adsConfig.adMobEnabled && !forceHouseAd) {
                                AndroidView(
                                    modifier = Modifier.fillMaxWidth(),
                                    factory = { ctx ->
                                        try {
                                            AdView(ctx).apply {
                                                setAdSize(AdSize.MEDIUM_RECTANGLE)
                                                adUnitId = adStats.activeBannerId
                                                adListener = object : AdListener() {
                                                    override fun onAdLoaded() {
                                                        isAdMobLoaded = true
                                                        hasAdMobFailed = false
                                                    }

                                                    override fun onAdFailedToLoad(error: LoadAdError) {
                                                        isAdMobLoaded = false
                                                        hasAdMobFailed = true
                                                    }
                                                }
                                                loadAd(AdRequest.Builder().build())
                                            }
                                        } catch (_: Throwable) {
                                            hasAdMobFailed = true
                                            android.view.View(ctx)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // LAYER 2 (Top Overlay): House Ad Box with clickable product image + link
                    if (shouldLayerHouseAd && selectedHouseAd != null) {
                        fun openHouseAdLink() {
                            if (viewModel.isSafeAdUrl(selectedHouseAd.targetUrl)) {
                                viewModel.recordHouseAdClick(selectedHouseAd.id)
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(selectedHouseAd.targetUrl.trim()))
                                    )
                                } catch (_: Throwable) {}
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { openHouseAdLink() }
                                .testTag("popup_house_ad_overlay_box"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.5.dp, CyanAccent.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                IndigoPrimary.copy(alpha = 0.14f),
                                                VioletSecondary.copy(alpha = 0.12f)
                                            )
                                        )
                                    )
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Large Clickable Product Image Banner
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        .clickable { openHouseAdLink() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selectedHouseAd.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = selectedHouseAd.imageUrl,
                                            contentDescription = selectedHouseAd.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(20.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Campaign,
                                                contentDescription = selectedHouseAd.title,
                                                tint = CyanAccent,
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Text(
                                                text = if (isBanglaUi) "আমাদের নিজস্ব প্রোডাক্ট" else "Featured Product",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CyanAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = selectedHouseAd.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (selectedHouseAd.subtitle.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = selectedHouseAd.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = { openHouseAdLink() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = selectedHouseAd.ctaText.ifBlank {
                                            if (isBanglaUi) "বিস্তারিত দেখুন" else "Learn More"
                                        },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Continue to Result Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("interstitial_skip_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                ) {
                    Text(
                        text = if (isBanglaUi) {
                            "ফলাফল দেখুন (স্কিপ: $countdown সে.)"
                        } else {
                            "View Result (${countdown}s)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
