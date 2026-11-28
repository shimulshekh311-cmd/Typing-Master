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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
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
fun AdBannerView(
    viewModel: TypingViewModel,
    modifier: Modifier = Modifier,
    onNavigateToSpeedTest: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val adStats by viewModel.adStats.collectAsStateWithLifecycle()
    val adsConfig by viewModel.adsConfig.collectAsStateWithLifecycle()

    if (adStats.isAdFree) {
        return
    }

    var isAdMobLoaded by remember { mutableStateOf(false) }
    var hasAdMobFailed by remember { mutableStateOf(false) }
    var hasLoadTimedOut by remember { mutableStateOf(false) }

    val forceHouseAd = remember(adsConfig.updatedAtMs, adsConfig.houseAdForcePercent, adsConfig.adMobEnabled) {
        viewModel.shouldForceHouseAd()
    }
    val selectedHouseAd = remember(adsConfig.updatedAtMs, adsConfig.houseAds) {
        viewModel.pickHouseAd("BANNER")
    }

    // Timeout fallback so if Play Store / AdMob has no fill, house ad layers smoothly
    LaunchedEffect(adsConfig.adMobEnabled, adsConfig.updatedAtMs) {
        if (!adsConfig.adMobEnabled || forceHouseAd) {
            hasLoadTimedOut = true
        } else {
            hasLoadTimedOut = false
            delay(4500L)
            if (!isAdMobLoaded) {
                hasLoadTimedOut = true
            }
        }
    }

    val shouldLayerHouseAd = selectedHouseAd != null &&
        adsConfig.houseAdsFallbackEnabled &&
        (forceHouseAd || !adsConfig.adMobEnabled || (!isAdMobLoaded && (hasAdMobFailed || hasLoadTimedOut)))

    LaunchedEffect(shouldLayerHouseAd, selectedHouseAd?.id) {
        if (shouldLayerHouseAd && selectedHouseAd != null) {
            viewModel.recordHouseAdImpression(selectedHouseAd.id)
        }
    }

    // Single outer slot containing two completely separate boxes layered cleanly
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .height(62.dp)
    ) {
        // LAYER 1 (Bottom): Official Google AdMob Banner Box
        Card(
            modifier = Modifier
                .fillMaxSize()
                .testTag("google_admob_banner_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isAdMobLoaded) {
                    EmeraldSuccess.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                }
            )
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
                                    setAdSize(AdSize.BANNER)
                                    adUnitId = adStats.activeBannerId
                                    adListener = object : AdListener() {
                                        override fun onAdLoaded() {
                                            isAdMobLoaded = true
                                            hasAdMobFailed = false
                                            viewModel.recordBannerImpression()
                                            viewModel.setLastAdStatus("Ad Loaded")
                                        }

                                        override fun onAdFailedToLoad(error: LoadAdError) {
                                            isAdMobLoaded = false
                                            hasAdMobFailed = true
                                            val msg = when (error.code) {
                                                3 -> "No fill (Error 3)"
                                                2 -> "Network error (Error 2)"
                                                1 -> "Invalid request (Error 1)"
                                                0 -> "Internal error (Error 0)"
                                                else -> error.message
                                            }
                                            viewModel.setLastAdStatus(msg)
                                        }
                                    }
                                    loadAd(AdRequest.Builder().build())
                                }
                            } catch (_: Throwable) {
                                hasAdMobFailed = true
                                android.view.View(ctx)
                            }
                        },
                        update = { view ->
                            try {
                                if (view is AdView && view.adUnitId != adStats.activeBannerId) {
                                    view.adUnitId = adStats.activeBannerId
                                    view.loadAd(AdRequest.Builder().build())
                                }
                            } catch (_: Throwable) {}
                        }
                    )
                }
            }
        }

        // LAYER 2 (Top Overlay): Separate House Ad Box layered directly on top when AdMob has no fill
        if (shouldLayerHouseAd && selectedHouseAd != null) {
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (viewModel.isSafeAdUrl(selectedHouseAd.targetUrl)) {
                            viewModel.recordHouseAdClick(selectedHouseAd.id)
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(selectedHouseAd.targetUrl.trim()))
                                )
                            } catch (_: Throwable) {}
                        }
                    }
                    .testTag("house_ad_banner_overlay_box"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.2.dp, CyanAccent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    IndigoPrimary.copy(alpha = 0.16f),
                                    VioletSecondary.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Clickable Product Image / Thumbnail
                    if (selectedHouseAd.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = selectedHouseAd.imageUrl,
                            contentDescription = selectedHouseAd.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyanAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = selectedHouseAd.title,
                                tint = CyanAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFFFB300)
                            ) {
                                Text(
                                    text = "Promo",
                                    color = Color.Black,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = selectedHouseAd.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selectedHouseAd.subtitle.isNotBlank()) {
                            Text(
                                text = selectedHouseAd.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CyanAccent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedHouseAd.ctaText.ifBlank { "Open" },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
