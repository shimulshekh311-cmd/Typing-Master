package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TypingLanguage
import com.example.ui.components.InterstitialAdDialog
import com.example.ui.components.LiveTypingDisplay
import com.example.ui.components.VirtualKeyboardHelper
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletSecondary
import com.example.ui.viewmodel.TypingViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypingSessionScreen(
    viewModel: TypingViewModel,
    onBack: () -> Unit,
    onNavigateToScoreboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetText by viewModel.targetText.collectAsStateWithLifecycle()
    val sessionTitle by viewModel.sessionTitle.collectAsStateWithLifecycle()
    val userInput by viewModel.userInput.collectAsStateWithLifecycle()
    val isTimerRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val timeLimitSeconds by viewModel.timeLimitSeconds.collectAsStateWithLifecycle()
    val liveWpm by viewModel.liveWpm.collectAsStateWithLifecycle()
    val liveAccuracy by viewModel.liveAccuracy.collectAsStateWithLifecycle()
    val mistakeCount by viewModel.mistakeCount.collectAsStateWithLifecycle()
    val correctWordsCount by viewModel.correctWordsCount.collectAsStateWithLifecycle()
    val incorrectWordsCount by viewModel.incorrectWordsCount.collectAsStateWithLifecycle()
    val liveErrorRatePercent by viewModel.liveErrorRatePercent.collectAsStateWithLifecycle()
    val isLiveFailingGovtRule by viewModel.isLiveFailingGovtRule.collectAsStateWithLifecycle()
    val completedResult by viewModel.lastCompletedResult.collectAsStateWithLifecycle()
    val showInterstitialAd by viewModel.showInterstitialAd.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val inputLayoutMode by viewModel.inputLayoutMode.collectAsStateWithLifecycle()
    val isPaperMode by viewModel.isPaperMode.collectAsStateWithLifecycle()
    val targetScrollWpm by viewModel.targetScrollWpm.collectAsStateWithLifecycle()
    val selectedGovtJobPost by viewModel.selectedGovtJobPost.collectAsStateWithLifecycle()
    val govtRequiredWpm by viewModel.govtRequiredWpm.collectAsStateWithLifecycle()
    val govtRequiredWordsQuota by viewModel.govtRequiredWordsQuota.collectAsStateWithLifecycle()

    val virtualKeyboardEnabled by viewModel.virtualKeyboardEnabled.collectAsStateWithLifecycle()
    val hapticEnabled by viewModel.hapticEnabled.collectAsStateWithLifecycle()
    val isBanglaUi by viewModel.isBanglaUi.collectAsStateWithLifecycle()

    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    BackHandler {
        onBack()
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    val targetChar = if (userInput.length < targetText.length) {
        targetText[userInput.length]
    } else {
        null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isPaperMode) {
                                if (isBanglaUi) "কাগজ দেখে টাইপিং" else "Paper Copy Typing"
                            } else {
                                sessionTitle
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (selectedLanguage == TypingLanguage.BANGLA) {
                                if (isBanglaUi) "বাংলা (বিজয় লেআউট)" else "Bangla (Bijoy Layout)"
                            } else {
                                "English Typing Session"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedLanguage == TypingLanguage.BANGLA) VioletSecondary else CyanAccent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("session_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Toggle Virtual Keyboard
                    IconButton(
                        onClick = {
                            viewModel.virtualKeyboardEnabled.value = !virtualKeyboardEnabled
                        },
                        modifier = Modifier.testTag("toggle_keyboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Toggle Keyboard",
                            tint = if (virtualKeyboardEnabled) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Toggle Haptic
                    IconButton(
                        onClick = {
                            viewModel.hapticEnabled.value = !hapticEnabled
                        },
                        modifier = Modifier.testTag("toggle_haptic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = "Toggle Haptic",
                            tint = if (hapticEnabled) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Typing HUD & Interactive Display
            LiveTypingDisplay(
                targetText = targetText,
                userInput = userInput,
                liveWpm = liveWpm,
                liveAccuracy = liveAccuracy,
                elapsedSeconds = elapsedSeconds,
                timeLimitSeconds = timeLimitSeconds,
                mistakeCount = mistakeCount,
                language = selectedLanguage,
                inputLayoutMode = inputLayoutMode,
                isPaperMode = isPaperMode,
                isTimerRunning = isTimerRunning,
                targetScrollWpm = targetScrollWpm,
                onSetTargetScrollWpm = { viewModel.setTargetScrollWpm(it) },
                onTogglePaperMode = { viewModel.togglePaperMode() },
                correctWordsCount = correctWordsCount,
                incorrectWordsCount = incorrectWordsCount,
                liveErrorRatePercent = liveErrorRatePercent,
                isLiveFailingGovtRule = isLiveFailingGovtRule,
                jobPostName = if (isBanglaUi) selectedGovtJobPost.titleBn else selectedGovtJobPost.titleEn,
                requiredWpm = govtRequiredWpm,
                requiredWordsQuota = govtRequiredWordsQuota,
                isBanglaUi = isBanglaUi,
                focusRequester = focusRequester,
                onValueChange = { viewModel.onUserInputChange(it) },
                onPhysicalKey = { char -> viewModel.handlePhysicalKey(char) },
                onBackspace = { viewModel.handleBackspace() },
                onToggleLayoutMode = {
                    // Always Bijoy layout
                }
            )

            // Optional Virtual Keyboard & Finger Guide (only when enabled and not in paper mode)
            AnimatedVisibility(visible = virtualKeyboardEnabled && !isPaperMode) {
                VirtualKeyboardHelper(
                    targetChar = targetChar,
                    language = selectedLanguage,
                    inputLayoutMode = inputLayoutMode
                )
            }

            // Action Buttons (Restart, Finish Early)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.resetSession()
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_restart_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restart",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBanglaUi) "পুনরায় শুরু" else "Restart")
                }

                Button(
                    onClick = { viewModel.finishSession() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_finish_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Finish",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBanglaUi) "পরীক্ষা শেষ করুন" else "Finish Test",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Completion Results Nearly Full-Screen Popup & Confetti Celebration (after Ad)
    if (completedResult != null && !showInterstitialAd) {
        val res = completedResult!!
        val isPassedGovt = res.isPassedGovtRule
        val maxAllowedErrors = if (res.requiredWordsQuota > 0) res.requiredWordsQuota * 0.05f else 2f
        val isErrorTooHigh = res.incorrectWords >= maxAllowedErrors
        val isSpeedTooLow = res.wpm < res.requiredWpm

        if (isPassedGovt) {
            com.example.ui.components.ConfettiCelebration()
        }

        val statusColor = when {
            isPassedGovt -> EmeraldSuccess
            isErrorTooHigh -> RoseError
            else -> AmberWarning
        }

        val displayJobPost = if (isBanglaUi) {
            res.jobPost
        } else {
            when {
                res.jobPost.contains("সাঁট") -> "Stenographer"
                res.jobPost.contains("কম্পিউটার") -> "Computer Typist"
                else -> res.jobPost
            }
        }

        val statusTitle = if (isBanglaUi) {
            when {
                isPassedGovt -> "কৃতকার্য (PASSED)"
                isErrorTooHigh -> "ফেল (৫% বা বেশি ভুল)"
                else -> "অকৃতকার্য (গতি অপর্যাপ্ত)"
            }
        } else {
            when {
                isPassedGovt -> "PASSED"
                isErrorTooHigh -> "FAILED (5%+ Errors)"
                else -> "FAILED (Speed Below Target)"
            }
        }

        val statusIcon = when {
            isPassedGovt -> Icons.Default.CheckCircle
            isErrorTooHigh -> Icons.Default.Cancel
            else -> Icons.Default.Warning
        }

        val statusDescription = if (isBanglaUi) {
            when {
                isPassedGovt -> "অভিনন্দন! আপনি ${res.jobPost} পদের জন্য প্রয়োজনীয় গতি (${res.requiredWpm} WPM) ও ৫% ভুলের নিয়ম সফলভাবে উত্তীর্ণ হয়েছেন (পাস)।"
                isSpeedTooLow && isErrorTooHigh -> "গতি (${res.wpm}/${res.requiredWpm} WPM) অর্জিত হয়নি এবং ভুল শব্দ অনুমোদিত ৫% সীমার চেয়ে বেশি (${res.incorrectWords}টি ভুল) — ফেল।"
                isSpeedTooLow -> "ভুল শব্দ ৫% সীমার মধ্যে রয়েছে (${res.incorrectWords}টি), কিন্তু ${res.jobPost} পদের জন্য প্রয়োজনীয় গতি (${res.requiredWpm} WPM) অর্জিত হয়নি — ফেল।"
                isErrorTooHigh -> "প্রয়োজনীয় গতি অর্জিত হলেও ভুল শব্দ অনুমোদিত ৫% সীমার বেশি হয়েছে (ভুল: ${res.incorrectWords}টি, ৫% সর্বোচ্চ সীমা: ${String.format(Locale.US, "%.1f", maxAllowedErrors)}টি) — ফেল।"
                else -> res.failureReason
            }
        } else {
            when {
                isPassedGovt -> "Congratulations! You met the target speed (${res.requiredWpm} WPM) and passed the 5% error rule for $displayJobPost."
                isSpeedTooLow && isErrorTooHigh -> "Speed (${res.wpm}/${res.requiredWpm} WPM) is below target and errors (${res.incorrectWords}) exceeded the 5% limit."
                isSpeedTooLow -> "Errors (${res.incorrectWords}) are within the 5% limit, but speed (${res.wpm} WPM) is below the ${res.requiredWpm} WPM target."
                isErrorTooHigh -> "Speed target met, but errors (${res.incorrectWords}) exceeded the 5% limit (${String.format(Locale.US, "%.1f", maxAllowedErrors)} max)."
                else -> res.failureReason
            }
        }

        Dialog(
            onDismissRequest = { viewModel.dismissResultDialog() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
                    .testTag("result_fullscreen_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header Row with Status Icon, Title & Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = statusTitle,
                                tint = statusColor,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusTitle,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleLarge,
                                color = statusColor,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { viewModel.dismissResultDialog() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    // Assessment Verdict Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.12f)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor.copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isBanglaUi) {
                                    if (isPassedGovt) "✅ সরকারি নিয়োগ পরীক্ষায় উত্তীর্ণ" else (if (isErrorTooHigh) "❌ ৫% ভুলের নিয়মে ফেল" else "⚠️ গতি কাঙ্ক্ষিত সীমার নিচে")
                                } else {
                                    if (isPassedGovt) "✅ Passed Assessment" else (if (isErrorTooHigh) "❌ Over 5% Error Limit" else "⚠️ Speed Below Target")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = statusDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Speed & Accuracy Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isBanglaUi) "গতি (Speed)" else "Speed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${res.wpm} WPM",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (res.wpm >= res.requiredWpm) CyanAccent else RoseError
                            )
                            Text(
                                text = if (isBanglaUi) "প্রয়োজনীয়: ${res.requiredWpm} WPM" else "Target: ${res.requiredWpm} WPM",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isBanglaUi) "নির্ভুলতা (Accuracy)" else "Accuracy",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", res.accuracy)}%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                            Text(
                                text = if (isBanglaUi) {
                                    if (res.incorrectWords < maxAllowedErrors) "ভুল সীমার মধ্যে" else "ভুল সীমা অতিক্রান্ত"
                                } else {
                                    if (res.incorrectWords < maxAllowedErrors) "Within error limit" else "Exceeded error limit"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = if (res.incorrectWords < maxAllowedErrors) EmeraldSuccess else RoseError
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Detailed breakdown card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isBanglaUi) "সরকারি নিয়োগ পরীক্ষার বিশ্লেষণ:" else "Detailed Assessment Breakdown:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBanglaUi) "পদের নাম:" else "Role:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = displayJobPost,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBanglaUi) "প্রয়োজনীয় গতি:" else "Target Speed:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isBanglaUi) {
                                        "${res.requiredWpm} WPM (আপনার অর্জিত: ${res.wpm} WPM)"
                                    } else {
                                        "${res.requiredWpm} WPM (Achieved: ${res.wpm} WPM)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.wpm >= res.requiredWpm) EmeraldSuccess else RoseError
                                )
                            }

                            if (res.requiredWordsQuota > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isBanglaUi) "প্রয়োজনীয় শব্দ কোটা:" else "Word Quota:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isBanglaUi) "${res.requiredWordsQuota} টি শব্দ" else "${res.requiredWordsQuota} words",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isBanglaUi) "৫% সর্বোচ্চ ভুল সীমা:" else "5% Max Error Limit:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isBanglaUi) {
                                            "${String.format(Locale.US, "%.1f", maxAllowedErrors)} টি ভুল শব্দ"
                                        } else {
                                            "${String.format(Locale.US, "%.1f", maxAllowedErrors)} error words"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBanglaUi) "মোট কী-স্ট্রোক:" else "Total Keystrokes:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isBanglaUi) {
                                        "${res.totalCharsTyped} টি (${res.totalCharsTyped / 5} শব্দ)"
                                    } else {
                                        "${res.totalCharsTyped} (${res.totalCharsTyped / 5} words)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBanglaUi) "সঠিক / ভুল শব্দ:" else "Correct / Error Words:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    Text(
                                        text = if (isBanglaUi) "${res.correctWords} সঠিক" else "${res.correctWords} OK",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSuccess
                                    )
                                    Text(
                                        text = "  |  ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isBanglaUi) "${res.incorrectWords} ভুল" else "${res.incorrectWords} Err",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (res.incorrectWords >= maxAllowedErrors) RoseError else EmeraldSuccess
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBanglaUi) "ভুলের শতকরা হার:" else "Error Rate:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isBanglaUi) {
                                        "${String.format(Locale.US, "%.1f", res.errorRatePercent)}% (অনুমোদিত সর্বোচ্চ ৫%)"
                                    } else {
                                        "${String.format(Locale.US, "%.1f", res.errorRatePercent)}% (Max 5%)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.incorrectWords >= maxAllowedErrors) RoseError else EmeraldSuccess
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBanglaUi) "সময়কাল:" else "Duration:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isBanglaUi) "${res.durationSeconds} সেকেন্ড" else "${res.durationSeconds} sec",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBanglaUi) {
                                    "২০২৪ সালের নিয়োগবিধির সংশোধিত গেজেট: ৫টি কী-স্ট্রোক = ১টি শব্দ (২০ WPM = মিনিটে ১০০ কী-স্ট্রোক)। ৫%-এর বেশি ভুল হলে স্বয়ংক্রিয়ভাবে ফেল গণ্য হবে।"
                                } else {
                                    "Standard rule: 5 keystrokes = 1 word (20 WPM = 100 keystrokes/min). An error rate of 5% or higher results in failure."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bottom Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.dismissResultDialog()
                                viewModel.resetSession()
                                try {
                                    focusRequester.requestFocus()
                                } catch (_: Exception) {}
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_dialog_try_again_button")
                        ) {
                            Text(if (isBanglaUi) "আবার পরীক্ষা দিন" else "Try Again")
                        }

                        Button(
                            onClick = {
                                viewModel.dismissResultDialog()
                                onNavigateToScoreboard()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_dialog_view_scoreboard_button")
                        ) {
                            Icon(imageVector = Icons.Default.Leaderboard, contentDescription = "Leaderboard", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBanglaUi) "রেকর্ড দেখুন" else "Leaderboard",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInterstitialAd) {
        InterstitialAdDialog(
            viewModel = viewModel,
            onDismiss = {
                viewModel.dismissInterstitialAd()
            }
        )
    }
}
