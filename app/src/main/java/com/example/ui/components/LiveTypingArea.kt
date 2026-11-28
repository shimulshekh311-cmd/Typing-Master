package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.bijoy.BijoyLayoutEngine
import com.example.data.model.InputLayoutMode
import com.example.data.model.TypingLanguage
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletSecondary
import java.util.Locale

@Composable
fun LiveTypingDisplay(
    targetText: String,
    userInput: String,
    liveWpm: Int,
    liveAccuracy: Float,
    elapsedSeconds: Int,
    timeLimitSeconds: Int?,
    mistakeCount: Int,
    language: TypingLanguage,
    inputLayoutMode: InputLayoutMode,
    isPaperMode: Boolean,
    onTogglePaperMode: () -> Unit,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onPhysicalKey: (Char) -> Unit,
    onBackspace: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    modifier: Modifier = Modifier,
    isTimerRunning: Boolean = false,
    targetScrollWpm: Int = 0,
    onSetTargetScrollWpm: (Int) -> Unit = {},
    correctWordsCount: Int = 0,
    incorrectWordsCount: Int = 0,
    liveErrorRatePercent: Float = 0f,
    isLiveFailingGovtRule: Boolean = false,
    jobPostName: String = "Computer Typist",
    requiredWpm: Int = 20,
    requiredWordsQuota: Int = 0,
    isBanglaUi: Boolean = false
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val keyboardController = LocalSoftwareKeyboardController.current

    val sampleScrollState = rememberScrollState()
    val typedScrollState = rememberScrollState()
    val isBanglaBijoy = language == TypingLanguage.BANGLA && inputLayoutMode == InputLayoutMode.BIJOY

    // Soft keyboard enabled by default for English so phone users can type immediately; toggleable for all modes
    var isSoftKeyboardVisible by remember(language) { mutableStateOf(language == TypingLanguage.ENGLISH) }

    LaunchedEffect(isSoftKeyboardVisible) {
        if (!isSoftKeyboardVisible) {
            keyboardController?.hide()
        } else {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {}
            keyboardController?.show()
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(200)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
        if (!isSoftKeyboardVisible) {
            keyboardController?.hide()
        }
    }

    // Target Words and Current Word Index
    val targetWords = remember(targetText) {
        if (targetText.isBlank()) emptyList() else targetText.trim().split(Regex("\\s+"))
    }
    val typedWords = remember(userInput) {
        if (userInput.isEmpty()) emptyList() else userInput.split(Regex("\\s+"))
    }
    val currentWordIndex = (typedWords.size - 1).coerceAtLeast(0)

    // Measured Layout Result and Container Height for Line-by-Line Auto-Scrolling
    var sampleTextLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var sampleBoxHeightPx by remember { mutableStateOf(0) }

    val currentCursorOffset = userInput.length.coerceIn(0, targetText.length)
    val currentLineIndex = remember(currentCursorOffset, sampleTextLayoutResult) {
        sampleTextLayoutResult?.let { layout ->
            if (layout.lineCount > 0) {
                layout.getLineForOffset(currentCursorOffset)
            } else 0
        } ?: 0
    }

    // LINE-BY-LINE SYNCHRONIZED SCROLLING & TARGET WPM PACER SCROLLING:
    // 1. Typing-based scroll: As soon as the rightmost word of the second-to-last visible line (শেষের লাইনের আগের লাইন)
    //    is typed, it immediately scrolls down line-by-line so upcoming lines are always clearly in view.
    // 2. Constant WPM Pacer Scroll: If target WPM > 0 is selected, it steadily scrolls from the beginning at that speed.
    // 3. Both the sample box and typing box stay 100% in sync.
    LaunchedEffect(
        currentLineIndex,
        currentCursorOffset,
        sampleTextLayoutResult,
        sampleBoxHeightPx,
        targetScrollWpm,
        elapsedSeconds,
        isTimerRunning
    ) {
        val layout = sampleTextLayoutResult ?: return@LaunchedEffect
        if (layout.lineCount <= 1) return@LaunchedEffect

        val singleLineHeightPx = (layout.getLineBottom(0) - layout.getLineTop(0)).toInt().coerceAtLeast(1)
        val visibleLinesCount = if (sampleBoxHeightPx > 0) {
            (sampleBoxHeightPx / singleLineHeightPx).coerceAtLeast(2)
        } else {
            if (isLandscape) 4 else 5
        }

        // Second-to-last visible line threshold (নমুনা বক্সের শেষের লাইনের আগের লাইন)
        val thresholdLine = (visibleLinesCount - 2).coerceAtLeast(1)

        // Check if cursor has reached the rightmost word of current line
        val lineEndOffset = if (currentLineIndex < layout.lineCount) layout.getLineEnd(currentLineIndex) else targetText.length
        val isNearEndOfLine = currentCursorOffset >= (lineEndOffset - 3).coerceAtLeast(0)

        // Typing-based target scroll line:
        // As soon as the rightmost word of thresholdLine (or any subsequent line) is reached,
        // it scrolls down so the upcoming line is revealed immediately.
        val typingScrollLine = when {
            currentLineIndex > thresholdLine -> {
                if (isNearEndOfLine) currentLineIndex - thresholdLine + 1 else currentLineIndex - thresholdLine
            }
            currentLineIndex == thresholdLine -> {
                if (isNearEndOfLine) 1 else 0
            }
            else -> 0
        }.coerceAtLeast(0)

        val typingScrollPx = (typingScrollLine * singleLineHeightPx).coerceIn(0, sampleScrollState.maxValue)

        // Constant speed WPM pacer scroll (if targetScrollWpm > 0 and timer has started)
        // First line gently accelerates gradually from the start: "স্ক্রোলিং গতি প্রথমে(প্রথম লাইনের জন্য) হালকা ধীরে ধীরে গতি বাড়বে"
        val pacerScrollPx = if (targetScrollWpm > 0 && isTimerRunning && elapsedSeconds > 0 && targetWords.isNotEmpty()) {
            val totalSecondsForText = (targetWords.size.toFloat() / targetScrollWpm) * 60f
            val firstLineWarmupSec = ((9f / targetScrollWpm) * 60f).coerceIn(6f, 20f)
            val t = elapsedSeconds.toFloat()
            val effectiveElapsed = if (t < firstLineWarmupSec) {
                // Smooth quadratic ease-in for first line
                0.5f * (t * t / firstLineWarmupSec)
            } else {
                0.5f * firstLineWarmupSec + (t - firstLineWarmupSec)
            }
            val ratio = (effectiveElapsed / totalSecondsForText.coerceAtLeast(10f)).coerceIn(0f, 1f)
            (ratio * sampleScrollState.maxValue).toInt()
        } else {
            0
        }

        // Whichever is further down takes priority so the user never runs out of visible text
        val finalTargetScrollPx = if (targetScrollWpm == 0) {
            typingScrollPx
        } else {
            maxOf(typingScrollPx, pacerScrollPx)
        }.coerceIn(0, sampleScrollState.maxValue)

        sampleScrollState.animateScrollTo(finalTargetScrollPx)
        typedScrollState.animateScrollTo(finalTargetScrollPx.coerceIn(0, typedScrollState.maxValue))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 1. Real-time HUD (WPM, Accuracy, Time, Correct / Incorrect Words)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isLandscape) 6.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudStatBadge(
                label = "WPM",
                value = "$liveWpm",
                icon = Icons.Default.Speed,
                tint = CyanAccent,
                modifier = Modifier.weight(1f)
            )

            HudStatBadge(
                label = "Accuracy",
                value = "${String.format(Locale.US, "%.0f", liveAccuracy)}%",
                icon = Icons.Default.Check,
                tint = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )

            val timerText = if (timeLimitSeconds != null) {
                val remaining = if (!isTimerRunning && elapsedSeconds == 0) timeLimitSeconds else (timeLimitSeconds - elapsedSeconds).coerceAtLeast(0)
                String.format(Locale.US, "%02d:%02d", remaining / 60, remaining % 60)
            } else {
                String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
            }

            HudStatBadge(
                label = if (!isTimerRunning && elapsedSeconds == 0) "Timer Ready" else (if (timeLimitSeconds != null) "Time Left" else "Elapsed"),
                value = timerText,
                icon = Icons.Default.Timer,
                tint = if (!isTimerRunning && elapsedSeconds == 0) AmberWarning else IndigoPrimary,
                modifier = Modifier.weight(1f)
            )

            HudStatBadge(
                label = if (isPaperMode) {
                    if (isBanglaUi) "অক্ষর" else "Typed Chars"
                } else {
                    if (isBanglaUi) "সঠিক/ভুল শব্দ" else "OK / Errors"
                },
                value = if (isPaperMode) "${userInput.length}" else "$correctWordsCount / $incorrectWordsCount",
                icon = if (isPaperMode) Icons.Default.Article else Icons.Default.Spellcheck,
                tint = if (isPaperMode) CyanAccent else (if (isLiveFailingGovtRule) RoseError else (if (incorrectWordsCount > 0) AmberWarning else EmeraldSuccess)),
                modifier = Modifier.weight(1.15f)
            )
        }



        // Timer Notification Banner before first keystroke
        AnimatedVisibility(visible = !isTimerRunning && elapsedSeconds == 0) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(10.dp),
                color = AmberWarning.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBanglaUi) {
                            "⌨️ কিবোর্ডের যেকোনো বাটনে চাপ দিলে সময় গণনা শুরু হবে"
                        } else {
                            "⌨️ Timer starts automatically on your first keystroke"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberWarning
                    )
                }
            }
        }

        // Realtime 5% Error Rule Alert Banner
        AnimatedVisibility(visible = isLiveFailingGovtRule) {
            val maxAllowedErrors = if (requiredWordsQuota > 0) requiredWordsQuota * 0.05f else 2f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                shape = RoundedCornerShape(10.dp),
                color = RoseError.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, RoseError.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = RoseError,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBanglaUi) {
                            "⚠️ ভুলের সংখ্যা ৫% সীমা অতিক্রম করেছে (ভুল: ${incorrectWordsCount}টি, কোটা: ${requiredWordsQuota}টি শব্দের ৫% বা ${String.format(Locale.US, "%.1f", maxAllowedErrors)}টি) — ফেল!"
                        } else {
                            "⚠️ Errors exceeded 5% limit (${incorrectWordsCount} errors, max ${String.format(Locale.US, "%.1f", maxAllowedErrors)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = RoseError
                    )
                }
            }
        }

        // 4. Annotated Target Reading Text (Whole-word formatting to prevent script breaks)
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
        val annotatedText = buildAnnotatedString {
            if (targetText.isBlank()) {
                return@buildAnnotatedString
            }
            targetWords.forEachIndexed { index, word ->
                when {
                    index < currentWordIndex -> {
                        val isCorrect = index < typedWords.size && 
                            java.text.Normalizer.normalize(typedWords[index], java.text.Normalizer.Form.NFC) == 
                            java.text.Normalizer.normalize(word, java.text.Normalizer.Form.NFC)
                        val color = if (isCorrect) EmeraldSuccess else RoseError
                        withStyle(
                            SpanStyle(
                                color = color,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (isCorrect) TextDecoration.None else TextDecoration.Underline
                            )
                        ) {
                            append(word)
                        }
                    }
                    index == currentWordIndex -> {
                        // Current word being typed (highlighted intact)
                        withStyle(
                            SpanStyle(
                                color = CyanAccent,
                                background = CyanAccent.copy(alpha = 0.28f),
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append(word)
                        }
                    }
                    else -> {
                        withStyle(
                            SpanStyle(
                                color = onSurfaceColor.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Normal
                            )
                        ) {
                            append(word)
                        }
                    }
                }
                if (index < targetWords.size - 1) {
                    append(" ")
                }
            }
        }

        // Typed text with inline cursor - ensures 100% identical line breaks, spaces, and margins as sample text
        val typedAnnotatedString = buildAnnotatedString {
            append(userInput)
            withStyle(
                SpanStyle(
                    color = if (isBanglaBijoy) IndigoPrimary else CyanAccent,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append("▍")
            }
        }

        // 100% Identical formatting parameters for both Sample Box and Typing Box
        val sharedFontSize = if (isLandscape) 19.sp else 21.sp
        val sharedLineHeight = if (isLandscape) 32.sp else 35.sp
        val sharedLetterSpacing = 0.sp
        val sharedFontFamily = FontFamily.SansSerif
        val sharedFontWeight = FontWeight.Medium

        // Shared Preview Key Event Handler for physical keyboard
        val onKeyModifier = Modifier.onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown) {
                val nativeEvent = keyEvent.nativeKeyEvent
                if (keyEvent.key == Key.Backspace) {
                    onBackspace()
                    return@onPreviewKeyEvent true
                } else if (keyEvent.key == Key.Spacebar) {
                    if (isBanglaBijoy) {
                        onPhysicalKey(' ')
                        return@onPreviewKeyEvent true
                    }
                } else if (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) {
                    onPhysicalKey('\n')
                    return@onPreviewKeyEvent true
                } else {
                    val unicodeChar = nativeEvent.getUnicodeChar(nativeEvent.metaState)
                    if (unicodeChar != 0) {
                        val char = unicodeChar.toChar()
                        val isBengali = char in '\u0980'..'\u09FF'
                        val isPrintable = char in 'a'..'z' || char in 'A'..'Z' || char in "0123456789.,;:'\"/\\`~!@#$%^&*()-=_+[]{}|<>?\n "
                        if (isBengali) {
                            onPhysicalKey(char)
                            return@onPreviewKeyEvent true
                        } else if (isBanglaBijoy && isPrintable) {
                            onPhysicalKey(char)
                            return@onPreviewKeyEvent true
                        }
                    }
                }
            }
            false
        }

        // 5. Layout Rendering: Landscape 50/50 Split OR Paper Mode Fullscreen OR Portrait Stacked
        if (isPaperMode) {
            // ==========================================
            // PAPER COPY MODE: FULLSCREEN TYPING BOX
            // ==========================================
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 250.dp else 360.dp)
                    .clickable {
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {}
                        if (isSoftKeyboardVisible) {
                            keyboardController?.show()
                        } else {
                            keyboardController?.hide()
                        }
                    }
                    .testTag("typing_paper_fullscreen_box"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(2.dp, CyanAccent.copy(alpha = 0.85f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Header inside Paper Box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Article,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBanglaUi) "কাগজ দেখে টাইপিং বক্স" else "Paper Copy Typing Box",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CyanAccent
                            )
                        }

                        Surface(
                            onClick = { isSoftKeyboardVisible = !isSoftKeyboardVisible },
                            shape = RoundedCornerShape(8.dp),
                            color = CyanAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = if (isSoftKeyboardVisible) {
                                    if (isBanglaUi) "📱 মোবাইল কিবোর্ড চালু" else "📱 Mobile KB"
                                } else {
                                    if (isBanglaUi) "⌨️ এক্সটার্নাল মোড" else "⌨️ External KB"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = CyanAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Multi-line auto-scrolling content
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(typedScrollState)
                    ) {
                        if (isSoftKeyboardVisible) {
                            BasicTextField(
                                value = userInput,
                                onValueChange = onValueChange,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(focusRequester)
                                    .then(onKeyModifier),
                                textStyle = TextStyle(
                                    fontSize = if (isLandscape) 20.sp else 22.sp,
                                    lineHeight = if (isLandscape) 32.sp else 36.sp,
                                    fontFamily = sharedFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(CyanAccent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Default
                                ),
                                decorationBox = { innerTextField ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (userInput.isEmpty()) {
                                            Text(
                                                text = if (isBanglaUi) {
                                                    "📄 বাইরে রাখা প্রশ্ন বা কাগজ দেখে এখানে সরাসরি টাইপ করুন..."
                                                } else {
                                                    "📄 Type directly here while reading from your paper..."
                                                },
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                lineHeight = 30.sp
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(focusRequester)
                                    .focusable()
                                    .then(onKeyModifier)
                                    .clickable {
                                        try { focusRequester.requestFocus() } catch (_: Exception) {}
                                        keyboardController?.hide()
                                    }
                            ) {
                                if (userInput.isEmpty()) {
                                    Text(
                                        text = if (isBanglaUi) {
                                            "📄 এক্সটার্নাল কিবোর্ড দিয়ে লিখুন (অথবা উপরে মোবাইল কিবোর্ড চালু করুন)..."
                                        } else {
                                            "📄 Type using external keyboard (or tap Mobile KB above)..."
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        lineHeight = 30.sp
                                    )
                                } else {
                                    Text(
                                        text = typedAnnotatedString,
                                        style = TextStyle(
                                            fontSize = if (isLandscape) 20.sp else 22.sp,
                                            lineHeight = if (isLandscape) 32.sp else 36.sp,
                                            fontFamily = sharedFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (isLandscape) {
            // ==========================================
            // LANDSCAPE MODE: 50/50 MIDDLE EQUAL SPLIT
            // Left: Sample Box (নমুনা বক্স)
            // Right: Typing Box (লেখার বক্স)
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LEFT 50%: নমুনা বক্স (Sample Box)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            try {
                                focusRequester.requestFocus()
                            } catch (_: Exception) {}
                            keyboardController?.hide()
                        }
                        .testTag("typing_display_card"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBanglaUi) "নমুনা অনুচ্ছেদ" else "Sample Passage",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isBanglaUi) "শব্দ: ${currentWordIndex + 1}/${targetWords.size}" else "Word: ${currentWordIndex + 1}/${targetWords.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onSizeChanged { size ->
                                    if (size.height > 0) sampleBoxHeightPx = size.height
                                }
                                .verticalScroll(sampleScrollState)
                        ) {
                            Text(
                                text = annotatedText,
                                fontSize = sharedFontSize,
                                lineHeight = sharedLineHeight,
                                letterSpacing = sharedLetterSpacing,
                                fontFamily = sharedFontFamily,
                                modifier = Modifier.fillMaxWidth(),
                                onTextLayout = { layoutResult ->
                                    sampleTextLayoutResult = layoutResult
                                }
                            )
                        }
                    }
                }

                // RIGHT 50%: Typing Box
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable {
                            try {
                                focusRequester.requestFocus()
                            } catch (_: Exception) {}
                            if (isSoftKeyboardVisible) {
                                keyboardController?.show()
                            } else {
                                keyboardController?.hide()
                            }
                        }
                        .testTag("typing_active_box"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.5.dp,
                        if (isBanglaBijoy) IndigoPrimary.copy(alpha = 0.8f) else CyanAccent.copy(alpha = 0.8f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBanglaUi) "আপনার লেখার বক্স" else "Your Typing Box",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isBanglaBijoy) IndigoPrimary else CyanAccent
                            )
                            Surface(
                                onClick = { isSoftKeyboardVisible = !isSoftKeyboardVisible },
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldSuccess.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (isSoftKeyboardVisible) {
                                        if (isBanglaUi) "📱 মোবাইল কিবোর্ড" else "📱 Mobile KB"
                                    } else {
                                        if (isBanglaUi) "⌨️ এক্সটার্নাল" else "⌨️ External"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(typedScrollState)
                        ) {
                            if (isSoftKeyboardVisible) {
                                BasicTextField(
                                    value = userInput,
                                    onValueChange = onValueChange,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusRequester(focusRequester)
                                        .then(onKeyModifier),
                                    textStyle = TextStyle(
                                        fontSize = sharedFontSize,
                                        lineHeight = sharedLineHeight,
                                        letterSpacing = sharedLetterSpacing,
                                        fontFamily = sharedFontFamily,
                                        fontWeight = sharedFontWeight,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(if (isBanglaBijoy) IndigoPrimary else CyanAccent),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.None,
                                        autoCorrectEnabled = false,
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Default
                                    ),
                                    decorationBox = { innerTextField ->
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            if (userInput.isEmpty()) {
                                                Text(
                                                    text = if (isBanglaBijoy) {
                                                        if (isBanglaUi) "কিবোর্ড দিয়ে লিখুন (J=ক, Shift+J=খ)..." else "Start typing here..."
                                                    } else {
                                                        if (isBanglaUi) "টাইপিং শুরু করুন..." else "Tap & start typing..."
                                                    },
                                                    fontSize = sharedFontSize,
                                                    lineHeight = sharedLineHeight,
                                                    letterSpacing = sharedLetterSpacing,
                                                    fontFamily = sharedFontFamily,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusRequester(focusRequester)
                                        .focusable()
                                        .then(onKeyModifier)
                                        .clickable {
                                            try { focusRequester.requestFocus() } catch (_: Exception) {}
                                            keyboardController?.hide()
                                        }
                                ) {
                                    if (userInput.isEmpty()) {
                                        Text(
                                            text = if (isBanglaBijoy) {
                                                if (isBanglaUi) "এক্সটার্নাল কিবোর্ড দিয়ে লিখুন (J=ক, Shift+J=খ)..." else "Type with external keyboard or tap Mobile KB..."
                                            } else {
                                                if (isBanglaUi) "টাইপিং শুরু করুন..." else "Start typing..."
                                            },
                                            fontSize = sharedFontSize,
                                            lineHeight = sharedLineHeight,
                                            letterSpacing = sharedLetterSpacing,
                                            fontFamily = sharedFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    } else {
                                        Text(
                                            text = typedAnnotatedString,
                                            fontSize = sharedFontSize,
                                            lineHeight = sharedLineHeight,
                                            letterSpacing = sharedLetterSpacing,
                                            fontFamily = sharedFontFamily,
                                            fontWeight = sharedFontWeight,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ==========================================
            // PORTRAIT MODE: VERTICALLY STACKED & ENLARGED
            // Top: Sample Box (Auto-scrolling, 250dp)
            // Bottom: Typing Box (Multi-line, Auto-scrolling, 230dp)
            // ==========================================
            // Sample Box (Enlarged for desktop-grade practice)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clickable {
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {}
                    }
                    .testTag("typing_display_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBanglaUi) "নমুনা অনুচ্ছেদ" else "Sample Passage",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isBanglaUi) "শব্দ: ${currentWordIndex + 1}/${targetWords.size}" else "Word: ${currentWordIndex + 1}/${targetWords.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                if (size.height > 0) sampleBoxHeightPx = size.height
                            }
                            .verticalScroll(sampleScrollState)
                    ) {
                        Text(
                            text = annotatedText,
                            fontSize = sharedFontSize,
                            lineHeight = sharedLineHeight,
                            letterSpacing = sharedLetterSpacing,
                            fontFamily = sharedFontFamily,
                            modifier = Modifier.fillMaxWidth(),
                            onTextLayout = { layoutResult ->
                                sampleTextLayoutResult = layoutResult
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Typing Box (Enlarged for desktop-grade practice)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clickable {
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {}
                        if (isSoftKeyboardVisible) {
                            keyboardController?.show()
                        } else {
                            keyboardController?.hide()
                        }
                    }
                    .testTag("typing_active_box"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.5.dp,
                    if (isBanglaBijoy) IndigoPrimary.copy(alpha = 0.8f) else CyanAccent.copy(alpha = 0.8f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBanglaUi) "আপনার লেখার বক্স" else "Your Typing Box",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isBanglaBijoy) IndigoPrimary else CyanAccent
                        )
                        Surface(
                            onClick = { isSoftKeyboardVisible = !isSoftKeyboardVisible },
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldSuccess.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (isSoftKeyboardVisible) {
                                    if (isBanglaUi) "📱 মোবাইল কিবোর্ড সক্রিয়" else "📱 Mobile KB ON"
                                } else {
                                    if (isBanglaUi) "⌨️ এক্সটার্নাল মোড (ট্যাপ করে বদলান)" else "⌨️ External KB (Tap for Mobile)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(typedScrollState)
                    ) {
                        if (isSoftKeyboardVisible) {
                            BasicTextField(
                                value = userInput,
                                onValueChange = onValueChange,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(focusRequester)
                                    .then(onKeyModifier),
                                textStyle = TextStyle(
                                    fontSize = sharedFontSize,
                                    lineHeight = sharedLineHeight,
                                    letterSpacing = sharedLetterSpacing,
                                    fontFamily = sharedFontFamily,
                                    fontWeight = sharedFontWeight,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(if (isBanglaBijoy) IndigoPrimary else CyanAccent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Default
                                ),
                                decorationBox = { innerTextField ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (userInput.isEmpty()) {
                                            Text(
                                                text = if (isBanglaBijoy) {
                                                    if (isBanglaUi) "কিবোর্ড থেকে সরাসরি টাইপ করুন (J=ক, Shift+J=খ)..." else "Start typing here..."
                                                } else {
                                                    if (isBanglaUi) "টাইপিং শুরু করুন..." else "Tap & start typing..."
                                                },
                                                fontSize = sharedFontSize,
                                                lineHeight = sharedLineHeight,
                                                letterSpacing = sharedLetterSpacing,
                                                fontFamily = sharedFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(focusRequester)
                                    .focusable()
                                    .then(onKeyModifier)
                                    .clickable {
                                        try { focusRequester.requestFocus() } catch (_: Exception) {}
                                        keyboardController?.hide()
                                    }
                            ) {
                                if (userInput.isEmpty()) {
                                    Text(
                                        text = if (isBanglaBijoy) {
                                            if (isBanglaUi) "এক্সটার্নাল কিবোর্ড থেকে লিখুন (অথবা উপরে মোবাইল কিবোর্ড চালু করুন)..." else "Type with external keyboard or tap Mobile KB above..."
                                        } else {
                                            if (isBanglaUi) "টাইপিং শুরু করুন..." else "Start typing..."
                                        },
                                        fontSize = sharedFontSize,
                                        lineHeight = sharedLineHeight,
                                        letterSpacing = sharedLetterSpacing,
                                        fontFamily = sharedFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                } else {
                                    Text(
                                        text = typedAnnotatedString,
                                        fontSize = sharedFontSize,
                                        lineHeight = sharedLineHeight,
                                        letterSpacing = sharedLetterSpacing,
                                        fontFamily = sharedFontFamily,
                                        fontWeight = sharedFontWeight,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStatBadge(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint,
                fontSize = 15.sp
            )
        }
    }
}
