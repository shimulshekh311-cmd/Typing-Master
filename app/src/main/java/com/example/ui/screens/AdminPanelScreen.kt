package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.DynamicLessonItem
import com.example.data.model.DynamicPassageItem
import com.example.data.model.DynamicSampleTemplate
import com.example.data.model.HouseAdItem
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.TypingViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: TypingViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val adsConfig by viewModel.adsConfig.collectAsStateWithLifecycle()
    val contentConfig by viewModel.contentConfig.collectAsStateWithLifecycle()
    val impressions by viewModel.houseAdImpressions.collectAsStateWithLifecycle()
    val clicks by viewModel.houseAdClicks.collectAsStateWithLifecycle()
    val statusMessage by viewModel.adminStatusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isAdminBusy.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isVerifiedAdmin = viewModel.isVerifiedAdminUser()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Ads", "Passages", "Practice", "Security")

    // Editable local mirrors of Ads settings
    var adMobEnabled by remember(adsConfig) { mutableStateOf(adsConfig.adMobEnabled) }
    var houseFallbackEnabled by remember(adsConfig) { mutableStateOf(adsConfig.houseAdsFallbackEnabled) }
    var houseForcePct by remember(adsConfig) { mutableFloatStateOf(adsConfig.houseAdForcePercent.toFloat()) }
    var bannerIdInput by remember(adsConfig) { mutableStateOf(adsConfig.bannerAdMobId) }
    var interstitialIdInput by remember(adsConfig) { mutableStateOf(adsConfig.interstitialAdMobId) }

    // Dialog states
    var editingHouseAd by remember { mutableStateOf<HouseAdItem?>(null) }
    var showAddHouseAdDialog by remember { mutableStateOf(false) }

    var selectedPassageLang by remember { mutableStateOf("BANGLA") }
    var editingPassage by remember { mutableStateOf<DynamicPassageItem?>(null) }
    var showAddPassageDialog by remember { mutableStateOf(false) }

    var editingLesson by remember { mutableStateOf<DynamicLessonItem?>(null) }
    var showAddLessonDialog by remember { mutableStateOf(false) }

    var editingTemplate by remember { mutableStateOf<DynamicSampleTemplate?>(null) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }

    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Security PIN change state
    var oldPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var pinStatusText by remember { mutableStateOf<String?>(null) }
    var pinStatusIsError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.clearAdminStatusMessage()
    }

    fun openSafeUrl(url: String) {
        if (!viewModel.isSafeAdUrl(url)) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()))
            context.startActivity(intent)
        } catch (_: Throwable) {}
    }

    fun buildCurrentAdsConfig(houseAds: List<HouseAdItem> = adsConfig.houseAds) = adsConfig.copy(
        adMobEnabled = adMobEnabled,
        houseAdsFallbackEnabled = houseFallbackEnabled,
        houseAdForcePercent = houseForcePct.roundToInt().coerceIn(0, 100),
        bannerAdMobId = bannerIdInput.trim().ifBlank { adsConfig.bannerAdMobId },
        interstitialAdMobId = interstitialIdInput.trim().ifBlank { adsConfig.interstitialAdMobId },
        houseAds = houseAds
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Admin Control Panel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isVerifiedAdmin) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (isVerifiedAdmin) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isVerifiedAdmin) {
                                    "Cloud Admin Verified"
                                } else {
                                    "Local Mode (Sign in with Admin Google Account to Publish)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isVerifiedAdmin) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.syncAdminConfigFromCloud() },
                        modifier = Modifier.testTag("admin_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Sync from Cloud",
                            tint = CyanAccent
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CyanAccent)
            }

            if (statusMessage != null) {
                Surface(
                    color = CyanAccent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusMessage ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearAdminStatusMessage() }) {
                            Text("OK", color = CyanAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                tabTitles.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase()}")
                    )
                }
            }

            when (selectedTab) {
                // TAB 0: ADS & HOUSE ADS LAYER CONTROL
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "AdMob & House Ad Layer Control",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Play Store AdMob Enabled", fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "When ON, AdMob loads in the base layer",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = adMobEnabled,
                                            onCheckedChange = { adMobEnabled = it }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("House Ad Overlay Layer", fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Shows your own product ad box directly on top when AdMob gets no fill or fails",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = houseFallbackEnabled,
                                            onCheckedChange = { houseFallbackEnabled = it }
                                        )
                                    }

                                    val pctInt = houseForcePct.roundToInt().coerceIn(0, 100)
                                    Column {
                                        Text(
                                            text = when (pctInt) {
                                                0 -> "House Ad Share: 0% (Fallback Only when AdMob fails)"
                                                100 -> "House Ad Share: 100% (Always show House Ads)"
                                                else -> "House Ad Share: $pctInt% direct + AdMob fallback"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = IndigoPrimary
                                        )
                                        Slider(
                                            value = houseForcePct,
                                            onValueChange = { houseForcePct = it },
                                            valueRange = 0f..100f,
                                            steps = 19,
                                            colors = SliderDefaults.colors(
                                                thumbColor = CyanAccent,
                                                activeTrackColor = CyanAccent
                                            )
                                        )
                                    }

                                    OutlinedTextField(
                                        value = bannerIdInput,
                                        onValueChange = { bannerIdInput = it },
                                        label = { Text("AdMob Banner Unit ID") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = interstitialIdInput,
                                        onValueChange = { interstitialIdInput = it },
                                        label = { Text("AdMob Interstitial / Popup Unit ID") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.saveAdminAdsConfig(buildCurrentAdsConfig(), publishCloud = false)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Save Local", maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.saveAdminAdsConfig(buildCurrentAdsConfig(), publishCloud = true)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Publish Cloud", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, tint = CyanAccent)
                                    Text(
                                        text = "Own Product House Ads (${adsConfig.houseAds.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.resetAdminAdCounters() }
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset Counts", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(
                                        onClick = {
                                            editingHouseAd = null
                                            showAddHouseAdDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                                        modifier = Modifier.testTag("admin_add_house_ad_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        if (adsConfig.houseAds.isEmpty()) {
                            item {
                                Text(
                                    text = "No house ads configured yet. Tap Add to promote your own app, course, or product when AdMob has no fill.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }

                        itemsIndexed(adsConfig.houseAds, key = { idx, item -> "${item.id}_$idx" }) { index, ad ->
                            val impCount = impressions[ad.id] ?: 0
                            val clkCount = clicks[ad.id] ?: 0
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (ad.imageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = ad.imageUrl,
                                                contentDescription = ad.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { openSafeUrl(ad.targetUrl) }
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(CyanAccent.copy(alpha = 0.14f))
                                                    .clickable { openSafeUrl(ad.targetUrl) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Campaign, contentDescription = null, tint = CyanAccent)
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ad.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (ad.subtitle.isNotBlank()) {
                                                Text(
                                                    text = ad.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${ad.placement} • ${ad.weightPercent}% • Shown: $impCount/${if (ad.maxImpressions <= 0) "∞" else ad.maxImpressions} • Clicks: $clkCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IndigoPrimary
                                            )
                                        }

                                        Switch(
                                            checked = ad.isActive,
                                            onCheckedChange = { checked ->
                                                val updated = adsConfig.houseAds.toMutableList()
                                                updated[index] = ad.copy(isActive = checked)
                                                viewModel.saveAdminAdsConfig(
                                                    buildCurrentAdsConfig(updated),
                                                    publishCloud = isVerifiedAdmin
                                                )
                                            }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { openSafeUrl(ad.targetUrl) }
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Test Ad Link",
                                                tint = CyanAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = ad.targetUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingHouseAd = ad
                                                    showAddHouseAdDialog = true
                                                }
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Ad", tint = CyanAccent)
                                            }
                                            IconButton(
                                                onClick = {
                                                    val updated = adsConfig.houseAds.filterIndexed { i, _ -> i != index }
                                                    viewModel.saveAdminAdsConfig(
                                                        buildCurrentAdsConfig(updated),
                                                        publishCloud = isVerifiedAdmin
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete Ad", tint = RoseError)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: PASSAGES (অনুচ্ছেদ)
                1 -> {
                    val activeList = if (selectedPassageLang == "BANGLA") {
                        contentConfig.banglaPassages
                    } else {
                        contentConfig.englishPassages
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("BANGLA", "ENGLISH").forEach { lang ->
                                    val selected = selectedPassageLang == lang
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedPassageLang = lang },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) CyanAccent else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (lang == "BANGLA") "বাংলা অনুচ্ছেদ (${contentConfig.banglaPassages.size})" else "English Passages (${contentConfig.englishPassages.size})",
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        editingPassage = null
                                        showAddPassageDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Passage", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveAdminContentConfig(contentConfig, publishCloud = true)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Publish Cloud", maxLines = 1)
                                }
                            }
                        }

                        itemsIndexed(activeList, key = { idx, p -> "${p.id}_$idx" }) { index, item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${index + 1} • ${item.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = item.isActive,
                                        onCheckedChange = { checked ->
                                            val updatedList = activeList.toMutableList().apply {
                                                this[index] = item.copy(isActive = checked)
                                            }
                                            val newConfig = if (selectedPassageLang == "BANGLA") {
                                                contentConfig.copy(banglaPassages = updatedList)
                                            } else {
                                                contentConfig.copy(englishPassages = updatedList)
                                            }
                                            viewModel.saveAdminContentConfig(newConfig, publishCloud = isVerifiedAdmin)
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            editingPassage = item
                                            showAddPassageDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Passage", tint = CyanAccent)
                                    }
                                    IconButton(
                                        onClick = {
                                            val updatedList = activeList.filterIndexed { i, _ -> i != index }
                                            val newConfig = if (selectedPassageLang == "BANGLA") {
                                                contentConfig.copy(banglaPassages = updatedList)
                                            } else {
                                                contentConfig.copy(englishPassages = updatedList)
                                            }
                                            viewModel.saveAdminContentConfig(newConfig, publishCloud = isVerifiedAdmin)
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Passage", tint = RoseError)
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: PRACTICE LESSONS (প্রাক্টিস লেখা) & SAMPLE TEMPLATES (নমুনা লেখা)
                2 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Practice Lessons (${contentConfig.lessons.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            editingLesson = null
                                            showAddLessonDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Lesson", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.saveAdminContentConfig(contentConfig, publishCloud = true) }
                                    ) {
                                        Text("Publish", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        itemsIndexed(contentConfig.lessons, key = { idx, l -> "${l.id}_$idx" }) { index, lesson ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "[${lesson.language.take(2)}] ${lesson.titleBn.ifBlank { lesson.title }}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${lesson.difficulty} • ${lesson.targetWpm} WPM • ${lesson.targetText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = lesson.isActive,
                                        onCheckedChange = { checked ->
                                            val updated = contentConfig.lessons.toMutableList().apply {
                                                this[index] = lesson.copy(isActive = checked)
                                            }
                                            viewModel.saveAdminContentConfig(
                                                contentConfig.copy(lessons = updated),
                                                publishCloud = isVerifiedAdmin
                                            )
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            editingLesson = lesson
                                            showAddLessonDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Lesson", tint = CyanAccent)
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = contentConfig.lessons.filterIndexed { i, _ -> i != index }
                                            viewModel.saveAdminContentConfig(
                                                contentConfig.copy(lessons = updated),
                                                publishCloud = isVerifiedAdmin
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Lesson", tint = RoseError)
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sample Text Templates (${contentConfig.sampleTemplates.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoPrimary
                                )
                                Button(
                                    onClick = {
                                        editingTemplate = null
                                        showAddTemplateDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sample", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        itemsIndexed(contentConfig.sampleTemplates, key = { idx, t -> "${t.id}_$idx" }) { index, tmpl ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "[${tmpl.language.take(2)}] ${tmpl.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tmpl.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = tmpl.isActive,
                                        onCheckedChange = { checked ->
                                            val updated = contentConfig.sampleTemplates.toMutableList().apply {
                                                this[index] = tmpl.copy(isActive = checked)
                                            }
                                            viewModel.saveAdminContentConfig(
                                                contentConfig.copy(sampleTemplates = updated),
                                                publishCloud = isVerifiedAdmin
                                            )
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            editingTemplate = tmpl
                                            showAddTemplateDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Sample", tint = CyanAccent)
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = contentConfig.sampleTemplates.filterIndexed { i, _ -> i != index }
                                            viewModel.saveAdminContentConfig(
                                                contentConfig.copy(sampleTemplates = updated),
                                                publishCloud = isVerifiedAdmin
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Sample", tint = RoseError)
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 3: SECURITY & CLOUD SYNC
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.LockReset, contentDescription = null, tint = CyanAccent)
                                        Text(
                                            text = "Change Secret Admin PIN",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedTextField(
                                        value = oldPinInput,
                                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) oldPinInput = it },
                                        label = { Text("Current PIN") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newPinInput,
                                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPinInput = it },
                                        label = { Text("New PIN (4-8 digits)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = confirmPinInput,
                                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPinInput = it },
                                        label = { Text("Confirm New PIN") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (pinStatusText != null) {
                                        Text(
                                            text = pinStatusText!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (pinStatusIsError) RoseError else EmeraldSuccess
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            when {
                                                !viewModel.verifyAdminPin(oldPinInput) -> {
                                                    pinStatusIsError = true
                                                    pinStatusText = "Current PIN is incorrect"
                                                }
                                                newPinInput.length !in 4..8 -> {
                                                    pinStatusIsError = true
                                                    pinStatusText = "New PIN must be 4 to 8 digits"
                                                }
                                                newPinInput != confirmPinInput -> {
                                                    pinStatusIsError = true
                                                    pinStatusText = "New PIN confirmation does not match"
                                                }
                                                viewModel.setupAdminPin(newPinInput) -> {
                                                    oldPinInput = ""
                                                    newPinInput = ""
                                                    confirmPinInput = ""
                                                    pinStatusIsError = false
                                                    pinStatusText = "Admin PIN updated securely"
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Update Secret PIN", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Cloud Sync & Defaults",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Signed in as: ${currentUser?.email ?: "Guest / Not Signed In"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Authorized Cloud Publisher: dreamfamily3120@gmail.com",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isVerifiedAdmin) EmeraldSuccess else IndigoPrimary
                                    )

                                    OutlinedButton(
                                        onClick = { viewModel.syncAdminConfigFromCloud() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sync Latest Config from Cloud")
                                    }

                                    Button(
                                        onClick = { showResetConfirmDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restore Built-in Defaults", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showAddHouseAdDialog) {
        HouseAdEditorDialog(
            initial = editingHouseAd,
            onDismiss = { showAddHouseAdDialog = false },
            onSave = { saved ->
                val list = adsConfig.houseAds.toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) list[idx] = saved else list.add(0, saved)
                viewModel.saveAdminAdsConfig(
                    buildCurrentAdsConfig(list),
                    publishCloud = isVerifiedAdmin
                )
                showAddHouseAdDialog = false
            }
        )
    }

    if (showAddPassageDialog) {
        PassageEditorDialog(
            language = selectedPassageLang,
            initial = editingPassage,
            onDismiss = { showAddPassageDialog = false },
            onSave = { saved ->
                val isBangla = saved.language.equals("BANGLA", ignoreCase = true)
                val list = (if (isBangla) contentConfig.banglaPassages else contentConfig.englishPassages).toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) list[idx] = saved else list.add(0, saved)
                val updated = if (isBangla) {
                    contentConfig.copy(banglaPassages = list)
                } else {
                    contentConfig.copy(englishPassages = list)
                }
                viewModel.saveAdminContentConfig(updated, publishCloud = isVerifiedAdmin)
                showAddPassageDialog = false
            }
        )
    }

    if (showAddLessonDialog) {
        LessonEditorDialog(
            initial = editingLesson,
            onDismiss = { showAddLessonDialog = false },
            onSave = { saved ->
                val list = contentConfig.lessons.toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) list[idx] = saved else list.add(0, saved)
                viewModel.saveAdminContentConfig(
                    contentConfig.copy(lessons = list),
                    publishCloud = isVerifiedAdmin
                )
                showAddLessonDialog = false
            }
        )
    }

    if (showAddTemplateDialog) {
        SampleTemplateEditorDialog(
            initial = editingTemplate,
            onDismiss = { showAddTemplateDialog = false },
            onSave = { saved ->
                val list = contentConfig.sampleTemplates.toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) list[idx] = saved else list.add(0, saved)
                viewModel.saveAdminContentConfig(
                    contentConfig.copy(sampleTemplates = list),
                    publishCloud = isVerifiedAdmin
                )
                showAddTemplateDialog = false
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Restore Defaults?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will restore all passages, practice lessons, sample templates, and ad settings to the built-in defaults.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAdminDefaults(publishCloud = isVerifiedAdmin)
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError)
                ) {
                    Text("Restore", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
