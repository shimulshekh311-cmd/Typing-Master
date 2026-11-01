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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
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
                            text = if (isPaperMode) "কাগজ দেখে টাইপিং" else sessionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (selectedLanguage == TypingLanguage.BANGLA) {
                                "বাংলা (বিজয় লেআউট)"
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
                jobPostName = selectedGovtJobPost.titleBn,
                requiredWpm = govtRequiredWpm,
                requiredWordsQuota = govtRequiredWordsQuota,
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
                    Text("পুনরায় শুরু")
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
                    Text("পরীক্ষা শেষ করুন", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Completion Results Dialog & Confetti Celebration
    if (completedResult != null) {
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

        val statusTitle = when {
            isPassedGovt -> "কৃতকার্য (PASSED)"
            isErrorTooHigh -> "ফেল (৫% বা বেশি ভুল)"
            else -> "অকৃতকার্য (গতি অপর্যাপ্ত)"
        }

        val statusIcon = when {
            isPassedGovt -> Icons.Default.CheckCircle
            isErrorTooHigh -> Icons.Default.Cancel
            else -> Icons.Default.Warning
        }

        val statusDescription = when {
            isPassedGovt -> "অভিনন্দন! আপনি ${res.jobPost} পদের জন্য প্রয়োজনীয় গতি (${res.requiredWpm} WPM) ও ৫% ভুলের নিয়ম সফলভাবে উত্তীর্ণ হয়েছেন (পাস)।"
            isSpeedTooLow && isErrorTooHigh -> "গতি (${res.wpm}/${res.requiredWpm} WPM) অর্জিত হয়নি এবং ভুল শব্দ অনুমোদিত ৫% সীমার চেয়ে বেশি (${res.incorrectWords}টি ভুল) — ফেল।"
            isSpeedTooLow -> "ভুল শব্দ ৫% সীমার মধ্যে রয়েছে (${res.incorrectWords}টি), কিন্তু ${res.jobPost} পদের জন্য প্রয়োজনীয় গতি (${res.requiredWpm} WPM) অর্জিত হয়নি — ফেল।"
            isErrorTooHigh -> "প্রয়োজনীয় গতি অর্জিত হলেও ভুল শব্দ অনুমোদিত ৫% সীমার বেশি হয়েছে (ভুল: ${res.incorrectWords}টি, ৫% সর্বোচ্চ সীমা: ${String.format(Locale.US, "%.1f", maxAllowedErrors)}টি) — ফেল।"
            else -> res.failureReason
        }

        AlertDialog(
            onDismissRequest = { viewModel.dismissResultDialog() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = statusTitle,
                        tint = statusColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = statusTitle,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleLarge,
                        color = statusColor
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Government Assessment Verdict Card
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
                                text = if (isPassedGovt) "✅ সরকারি নিয়োগ পরীক্ষায় উত্তীর্ণ" else (if (isErrorTooHigh) "❌ ৫% ভুলের নিয়মে ফেল" else "⚠️ গতি কাঙ্ক্ষিত সীমার নিচে"),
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
                                text = "গতি (Speed)",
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
                                text = "প্রয়োজনীয়: ${res.requiredWpm} WPM",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "নির্ভুলতা (Accuracy)",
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
                                text = if (res.incorrectWords < maxAllowedErrors) "ভুল সীমার মধ্যে" else "ভুল সীমা অতিক্রান্ত",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = if (res.incorrectWords < maxAllowedErrors) EmeraldSuccess else RoseError
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Detailed breakdown card (5 Keystrokes = 1 Word, Error Rate %, Total/Correct/Incorrect Words)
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
                                text = "সরকারি নিয়োগ পরীক্ষার বিশ্লেষণ:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Post Name
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "পদের নাম:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = res.jobPost,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent
                                )
                            }

                            // Required WPM vs Achieved
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "প্রয়োজনীয় গতি:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${res.requiredWpm} WPM (আপনার অর্জিত: ${res.wpm} WPM)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.wpm >= res.requiredWpm) EmeraldSuccess else RoseError
                                )
                            }

                            // Required words quota
                            if (res.requiredWordsQuota > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "প্রয়োজনীয় শব্দ কোটা:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${res.requiredWordsQuota} টি শব্দ",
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
                                        text = "৫% সর্বোচ্চ ভুল সীমা:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", maxAllowedErrors)} টি ভুল শব্দ",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Keystroke count: 5 keystrokes = 1 word
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "মোট কী-স্ট্রোক:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${res.totalCharsTyped} টি (${res.totalCharsTyped / 5} শব্দ)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent
                                )
                            }

                            // Correct vs Incorrect words
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "সঠিক / ভুল শব্দ:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    Text(
                                        text = "${res.correctWords} সঠিক",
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
                                        text = "${res.incorrectWords} ভুল",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (res.incorrectWords >= maxAllowedErrors) RoseError else EmeraldSuccess
                                    )
                                }
                            }

                            // Error percentage vs Allowed 5% threshold
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ভুলের শতকরা হার:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", res.errorRatePercent)}% (অনুমোদিত সর্বোচ্চ ৫%)",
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
                                    text = "সময়কাল:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${res.durationSeconds} সেকেন্ড",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 2024 Gazette Reference Card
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
                                text = "২০২৪ সালের নিয়োগবিধির সংশোধিত গেজেট: ৫টি কী-স্ট্রোক = ১টি শব্দ (২০ WPM = মিনিটে ১০০ কী-স্ট্রোক)। ৫%-এর বেশি ভুল হলে স্বয়ংক্রিয়ভাবে ফেল গণ্য হবে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissResultDialog()
                        onNavigateToScoreboard()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                    modifier = Modifier.testTag("result_dialog_view_scoreboard_button")
                ) {
                    Icon(imageVector = Icons.Default.Leaderboard, contentDescription = "Leaderboard", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("রেকর্ড দেখুন", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        viewModel.dismissResultDialog()
                        viewModel.resetSession()
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.testTag("result_dialog_try_again_button")
                ) {
                    Text("আবার পরীক্ষা দিন")
                }
            }
        )
    }

    if (showInterstitialAd) {
        InterstitialAdDialog(
            onDismiss = {
                viewModel.dismissInterstitialAd()
            }
        )
    }
}
