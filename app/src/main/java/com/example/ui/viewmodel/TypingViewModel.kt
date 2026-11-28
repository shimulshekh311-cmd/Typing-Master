package com.example.ui.viewmodel

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.TypingDatabase
import com.example.data.datasource.LessonDataSource
import com.example.data.model.Lesson
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.TypingLanguage
import com.example.data.model.TypingMode
import com.example.data.model.TypingResult
import com.example.data.repository.AdCreative
import com.example.data.repository.AdManager
import com.example.data.repository.AdStats
import com.example.data.repository.SubscriptionManager
import com.example.data.repository.SubscriptionState
import com.example.data.repository.TypingRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class TypingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TypingRepository
    private val subscriptionManager = SubscriptionManager.getInstance(application)
    private val adManager = AdManager.getInstance(application)
    private val adminConfigRepository = com.example.data.repository.AdminConfigRepository.getInstance(application)
    private val authRepository = com.example.data.repository.AuthRepository(application)
    private val leaderboardRepository = com.example.data.repository.LeaderboardRepository(application)
    private val userDataSyncRepository = com.example.data.repository.UserDataSyncRepository(application)
    private val updateRepository = com.example.data.repository.AppUpdateRepository(application)
    private val vibrator = application.getSystemService(Vibrator::class.java)

    val subscriptionState: StateFlow<SubscriptionState> = subscriptionManager.subscriptionState
    val adStats: StateFlow<AdStats> = adManager.adStats
    val currentBannerCreative: StateFlow<AdCreative> = adManager.currentBannerCreative
    val adsConfig: StateFlow<com.example.data.model.RemoteAdsConfig> = adminConfigRepository.adsConfig
    val contentConfig: StateFlow<com.example.data.model.RemoteContentConfig> = adminConfigRepository.contentConfig
    val houseAdImpressions: StateFlow<Map<String, Int>> = adminConfigRepository.impressionCounts
    val houseAdClicks: StateFlow<Map<String, Int>> = adminConfigRepository.clickCounts
    val adminStatusMessage = MutableStateFlow<String?>(null)
    val isAdminBusy = MutableStateFlow(false)

    val showSubscriptionDialog = MutableStateFlow(false)
    val showInterstitialAd = MutableStateFlow(false)

    // Guest Mode for Fire OS & offline access
    val isGuestUser = MutableStateFlow(false)

    // App UI Language (defaults to English for non-Bengali locales, Bangla for Bengali locales)
    val isBanglaUi = MutableStateFlow(Locale.getDefault().language == "bn")

    fun toggleUiLanguage() {
        isBanglaUi.value = !isBanglaUi.value
    }

    fun setBanglaUi(enabled: Boolean) {
        isBanglaUi.value = enabled
    }

    // App Update Status
    val appUpdateInfo = MutableStateFlow<com.example.data.model.AppUpdateInfo?>(null)
    val isCheckingForUpdate = MutableStateFlow(false)
    val updateCheckStatusMessage = MutableStateFlow<String?>(null)

    // Firebase Auth State
    val currentUser: StateFlow<com.google.firebase.auth.FirebaseUser?> = authRepository.getAuthStateFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = authRepository.currentUser
    )

    val isSigningIn = MutableStateFlow(false)
    val authMessage = MutableStateFlow<String?>(null)

    // Online Leaderboard State
    val leaderboardFilter = MutableStateFlow("ALL")

    val leaderboardEntries: StateFlow<List<com.example.data.model.LeaderboardEntry>> = combine(
        currentUser,
        leaderboardFilter
    ) { user, filter ->
        Pair(user, filter)
    }.flatMapLatest { (user, filter) ->
        if (user == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            leaderboardRepository.observeLeaderboard(filter)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun signInWithGoogle(context: android.content.Context) {
        viewModelScope.launch {
            isSigningIn.value = true
            authMessage.value = null
            val result = authRepository.signInWithGoogle(context)
            isSigningIn.value = false
            val bn = isBanglaUi.value
            result.onSuccess { user ->
                val name = user.displayName ?: if (bn) "ব্যবহারকারী" else "User"
                authMessage.value = if (bn) "$name হিসেবে সফলভাবে লগইন হয়েছে!" else "Signed in as $name"
                val toastText = if (bn) "স্বাগতম, $name! সফলভাবে লগইন হয়েছে।" else "Welcome, $name! Signed in successfully."
                try {
                    android.widget.Toast.makeText(context, toastText, android.widget.Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {}
            }.onFailure { err ->
                val fallback = if (bn) "লগইন সম্পন্ন হয়নি" else "Sign-in was not completed"
                val errorMsg = err.localizedMessage ?: err.message ?: fallback
                authMessage.value = errorMsg
                try {
                    android.widget.Toast.makeText(context, errorMsg, android.widget.Toast.LENGTH_LONG).show()
                } catch (_: Throwable) {}
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            authMessage.value = if (isBanglaUi.value) "লগআউট সম্পন্ন হয়েছে" else "Signed out successfully"
            try {
                repository.clearAll()
            } catch (_: Throwable) {}
        }
    }

    fun setLeaderboardFilter(filter: String) {
        leaderboardFilter.value = filter
    }

    fun syncBestLocalScoreToLeaderboard() {
        viewModelScope.launch {
            try {
                val user = authRepository.currentUser ?: return@launch
                val localResults = allResults.value
                if (localResults.isNotEmpty()) {
                    val peakResult = localResults.maxByOrNull { it.wpm }
                    if (peakResult != null && peakResult.wpm > 0) {
                        leaderboardRepository.recordPersonalBest(
                            wpm = peakResult.wpm,
                            accuracy = peakResult.accuracy,
                            language = peakResult.language
                        )
                    }
                }
            } catch (e: Throwable) {
                android.util.Log.e("TypingViewModel", "syncBestLocalScore error: ${e.message}")
            }
        }
    }

    fun openSubscriptionDialog() {
        showSubscriptionDialog.value = true
    }

    fun closeSubscriptionDialog() {
        showSubscriptionDialog.value = false
    }

    fun canAccessPractice(): Boolean {
        // App is 100% free and unlocked for all users with ads!
        return true
    }

    fun recordBannerImpression() = adManager.recordBannerImpression()

    fun recordInterstitialImpression() = adManager.recordInterstitialImpression()

    fun setAdFree(enabled: Boolean) = adManager.setAdFree(enabled)

    fun setUseGoogleTestUnits(enabled: Boolean) = adManager.setUseGoogleTestUnits(enabled)

    fun setLastAdStatus(status: String) = adManager.setLastAdStatus(status)

    fun updateCustomAdMobIds(bannerId: String?, interstitialId: String?) =
        adManager.updateCustomAdMobIds(bannerId, interstitialId)

    fun dismissInterstitialAd() {
        showInterstitialAd.value = false
    }

    // --- House Ads & Dynamic Admin Config Helpers ---

    fun shouldForceHouseAd(): Boolean = adminConfigRepository.shouldForceHouseAd()

    fun pickHouseAd(placement: String): com.example.data.model.HouseAdItem? =
        adminConfigRepository.pickHouseAd(placement)

    fun recordHouseAdImpression(adId: String) = adminConfigRepository.recordHouseAdImpression(adId)

    fun recordHouseAdClick(adId: String) = adminConfigRepository.recordHouseAdClick(adId)

    fun isSafeAdUrl(url: String): Boolean = adminConfigRepository.isSafeHttpUrl(url)

    fun getActiveLessons(language: TypingLanguage): List<Lesson> =
        adminConfigRepository.getActiveLessons(language)

    fun getActiveParagraphs(language: TypingLanguage): List<Pair<String, String>> =
        adminConfigRepository.getActiveParagraphs(language)

    fun getActiveSampleTemplates(language: TypingLanguage): List<com.example.data.model.DynamicSampleTemplate> =
        adminConfigRepository.getActiveSampleTemplates(language)

    fun hasAdminPinConfigured(): Boolean = adminConfigRepository.hasPinConfigured()

    fun setupAdminPin(pin: String): Boolean = adminConfigRepository.setupPin(pin)

    fun verifyAdminPin(pin: String): Boolean = adminConfigRepository.verifyPin(pin)

    fun isVerifiedAdminUser(): Boolean = adminConfigRepository.isVerifiedAdminUser(currentUser.value)

    fun clearAdminStatusMessage() {
        adminStatusMessage.value = null
    }

    fun saveAdminAdsConfig(config: com.example.data.model.RemoteAdsConfig, publishCloud: Boolean) {
        viewModelScope.launch {
            isAdminBusy.value = true
            val res = adminConfigRepository.saveAdsConfig(config, publishCloud)
            isAdminBusy.value = false
            adminStatusMessage.value = res.fold(
                onSuccess = { published ->
                    if (published) "Ads config saved locally & published to Cloud"
                    else "Ads config saved locally (Sign in as Admin to publish globally)"
                },
                onFailure = { "Saved locally, cloud publish failed: ${it.message}" }
            )
        }
    }

    fun saveAdminContentConfig(config: com.example.data.model.RemoteContentConfig, publishCloud: Boolean) {
        viewModelScope.launch {
            isAdminBusy.value = true
            val res = adminConfigRepository.saveContentConfig(config, publishCloud)
            isAdminBusy.value = false
            adminStatusMessage.value = res.fold(
                onSuccess = { published ->
                    if (published) "Content saved locally & published to Cloud"
                    else "Content saved locally (Sign in as Admin to publish globally)"
                },
                onFailure = { "Saved locally, cloud publish failed: ${it.message}" }
            )
        }
    }

    fun syncAdminConfigFromCloud() {
        viewModelScope.launch {
            isAdminBusy.value = true
            val res = adminConfigRepository.syncFromCloudNow()
            isAdminBusy.value = false
            adminStatusMessage.value = res.fold(
                onSuccess = { "Synced latest ads & content from Cloud" },
                onFailure = { "Cloud sync error: ${it.message}" }
            )
        }
    }

    fun resetAdminAdCounters() {
        adminConfigRepository.resetAdCounters()
        adminStatusMessage.value = "Ad impression & click counters reset"
    }

    fun resetAdminDefaults(publishCloud: Boolean) {
        viewModelScope.launch {
            isAdminBusy.value = true
            val res = adminConfigRepository.resetAllToDefaults(publishCloud)
            isAdminBusy.value = false
            adminStatusMessage.value = res.fold(
                onSuccess = { "Restored built-in default passages, lessons & ads" },
                onFailure = { "Restored locally; cloud sync note: ${it.message}" }
            )
        }
    }

    fun continueAsGuest() {
        isGuestUser.value = true
    }

    init {
        val db = TypingDatabase.getDatabase(application)
        repository = TypingRepository(db.typingResultDao())

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            currentUser.collect { user ->
                if (user != null) {
                    userDataSyncRepository.syncCloudToLocal(user.uid)
                    syncBestLocalScoreToLeaderboard()
                }
            }
        }
    }

    // App Navigation & Selected Language
    private val _selectedLanguage = MutableStateFlow(
        if (Locale.getDefault().language == "bn") TypingLanguage.BANGLA else TypingLanguage.ENGLISH
    )
    val selectedLanguage: StateFlow<TypingLanguage> = _selectedLanguage.asStateFlow()

    private val _selectedMode = MutableStateFlow(TypingMode.LESSON)
    val selectedMode: StateFlow<TypingMode> = _selectedMode.asStateFlow()

    // Session State
    private val _targetText = MutableStateFlow("")
    val targetText: StateFlow<String> = _targetText.asStateFlow()

    private val _sessionTitle = MutableStateFlow("")
    val sessionTitle: StateFlow<String> = _sessionTitle.asStateFlow()

    private val _userInput = MutableStateFlow("")
    val userInput: StateFlow<String> = _userInput.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _timeLimitSeconds = MutableStateFlow<Int?>(null)
    val timeLimitSeconds: StateFlow<Int?> = _timeLimitSeconds.asStateFlow()

    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _isSessionFinished = MutableStateFlow(false)
    val isSessionFinished: StateFlow<Boolean> = _isSessionFinished.asStateFlow()

    private val _liveWpm = MutableStateFlow(0)
    val liveWpm: StateFlow<Int> = _liveWpm.asStateFlow()

    private val _liveAccuracy = MutableStateFlow(100f)
    val liveAccuracy: StateFlow<Float> = _liveAccuracy.asStateFlow()

    private val _mistakeCount = MutableStateFlow(0)
    val mistakeCount: StateFlow<Int> = _mistakeCount.asStateFlow()

    private val _correctWordsCount = MutableStateFlow(0)
    val correctWordsCount: StateFlow<Int> = _correctWordsCount.asStateFlow()

    private val _incorrectWordsCount = MutableStateFlow(0)
    val incorrectWordsCount: StateFlow<Int> = _incorrectWordsCount.asStateFlow()

    // Bangladesh Govt Job Post & 5% Error Rule
    val selectedGovtJobPost = MutableStateFlow(com.example.data.model.GovtJobPost.OFFICE_ASSISTANT)

    fun setGovtJobPost(post: com.example.data.model.GovtJobPost) {
        selectedGovtJobPost.value = post
        _govtRequiredWpm.value = post.getRequiredWpm(_selectedLanguage.value)
    }

    private val _govtRequiredWordsQuota = MutableStateFlow(40)
    val govtRequiredWordsQuota: StateFlow<Int> = _govtRequiredWordsQuota.asStateFlow()

    private val _govtRequiredWpm = MutableStateFlow(20)
    val govtRequiredWpm: StateFlow<Int> = _govtRequiredWpm.asStateFlow()

    private val _govtMaxAllowedErrors = MutableStateFlow(2f)
    val govtMaxAllowedErrors: StateFlow<Float> = _govtMaxAllowedErrors.asStateFlow()

    private val _liveErrorRatePercent = MutableStateFlow(0f)
    val liveErrorRatePercent: StateFlow<Float> = _liveErrorRatePercent.asStateFlow()

    private val _isLiveFailingGovtRule = MutableStateFlow(false)
    val isLiveFailingGovtRule: StateFlow<Boolean> = _isLiveFailingGovtRule.asStateFlow()

    // Input layout for Bangla: Bijoy (PC / External Keyboard) or Avro / System
    val inputLayoutMode = MutableStateFlow(com.example.data.model.InputLayoutMode.BIJOY)

    // Paper Copy / Blind Typing Mode (typing from external physical paper with full-screen typing box)
    val isPaperMode = MutableStateFlow(false)

    fun togglePaperMode() {
        isPaperMode.value = !isPaperMode.value
    }

    fun setPaperMode(enabled: Boolean) {
        isPaperMode.value = enabled
    }

    private val _lastCompletedResult = MutableStateFlow<TypingResult?>(null)
    val lastCompletedResult: StateFlow<TypingResult?> = _lastCompletedResult.asStateFlow()

    // Preferences
    val hapticEnabled = MutableStateFlow(true)
    val virtualKeyboardEnabled = MutableStateFlow(false)

    // Target Scrolling Mode / Speed (0 = Auto by typing, > 0 = Constant WPM Pacer Scroll)
    val targetScrollWpm = MutableStateFlow(0)

    fun setTargetScrollWpm(wpm: Int) {
        targetScrollWpm.value = wpm
    }

    // Scoreboard Filtering
    private val _filterLanguage = MutableStateFlow("ALL")
    val filterLanguage: StateFlow<String> = _filterLanguage.asStateFlow()

    val allResults: StateFlow<List<TypingResult>> = repository.allResults.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val filteredResults: StateFlow<List<TypingResult>> = combine(allResults, _filterLanguage) { results, filter ->
        when (filter) {
            "ENGLISH" -> results.filter { it.language == "ENGLISH" }
            "BANGLA" -> results.filter { it.language == "BANGLA" }
            else -> results
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Monthly Report Date Selection (Default: Current Year and Month)
    private val calendar = Calendar.getInstance()
    private val _reportYear = MutableStateFlow(calendar.get(Calendar.YEAR))
    val reportYear: StateFlow<Int> = _reportYear.asStateFlow()

    private val _reportMonth = MutableStateFlow(calendar.get(Calendar.MONTH) + 1)
    val reportMonth: StateFlow<Int> = _reportMonth.asStateFlow()

    val monthlyReport: StateFlow<MonthlyReportSummary> = combine(_reportYear, _reportMonth) { y, m ->
        Pair(y, m)
    }.flatMapLatest { (y, m) ->
        repository.getMonthlyReport(y, m)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MonthlyReportSummary(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            totalSessions = 0,
            averageWpm = 0f,
            highestWpm = 0,
            averageAccuracy = 0f,
            totalTimeSeconds = 0,
            englishSessionsCount = 0,
            banglaSessionsCount = 0,
            dailyStats = emptyList()
        )
    )

    private var timerJob: Job? = null
    private var sessionStartTimeMs: Long = 0

    fun setSelectedLanguage(lang: TypingLanguage) {
        _selectedLanguage.value = lang
        _govtRequiredWpm.value = selectedGovtJobPost.value.getRequiredWpm(lang)
    }

    fun setSelectedMode(mode: TypingMode) {
        _selectedMode.value = mode
    }

    fun setFilterLanguage(filter: String) {
        _filterLanguage.value = filter
    }

    fun changeReportMonth(offset: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _reportYear.value)
            set(Calendar.MONTH, _reportMonth.value - 1)
            add(Calendar.MONTH, offset)
        }
        _reportYear.value = cal.get(Calendar.YEAR)
        _reportMonth.value = cal.get(Calendar.MONTH) + 1
    }

    fun startLesson(lesson: Lesson) {
        _selectedLanguage.value = lesson.language
        _selectedMode.value = TypingMode.LESSON
        startSession(
            title = if (lesson.language == TypingLanguage.BANGLA) lesson.titleBn else lesson.title,
            text = lesson.targetText,
            timeLimitSecs = null
        )
    }

    fun startSpeedTest(durationSecs: Int, difficulty: String = "Medium", chosenTitle: String? = null, scrollWpm: Int? = null) {
        if (scrollWpm != null) {
            targetScrollWpm.value = scrollWpm
        }
        val lang = _selectedLanguage.value
        val paragraphs = adminConfigRepository.getActiveParagraphs(lang)
        val chosen = if (chosenTitle != null && chosenTitle.isNotBlank() && chosenTitle != "RANDOM") {
            paragraphs.find { it.first == chosenTitle } ?: paragraphs.first()
        } else {
            paragraphs.random()
        }
        _selectedMode.value = TypingMode.SPEED_TEST
        startSession(
            title = chosen.first,
            text = chosen.second,
            timeLimitSecs = durationSecs
        )
    }

    fun startCustomPractice(title: String, customText: String, timeLimitSecs: Int?) {
        _selectedMode.value = TypingMode.CUSTOM
        startSession(
            title = title.ifBlank { "Custom Practice" },
            text = customText.trim(),
            timeLimitSecs = timeLimitSecs
        )
    }

    fun startSession(title: String, text: String, timeLimitSecs: Int?) {
        timerJob?.cancel()
        _isTimerRunning.value = false
        _sessionTitle.value = title
        _targetText.value = text.replace("\r\n", " ").replace("\n", " ").trim()
        _userInput.value = ""
        com.example.data.bijoy.BijoyLayoutEngine.resetState()
        _elapsedSeconds.value = 0
        _timeLimitSeconds.value = timeLimitSecs
        _isSessionActive.value = true
        _isSessionFinished.value = false
        _liveWpm.value = 0
        _liveAccuracy.value = 100f
        _mistakeCount.value = 0
        _correctWordsCount.value = 0
        _incorrectWordsCount.value = 0
        _liveErrorRatePercent.value = 0f
        _isLiveFailingGovtRule.value = false
        _lastCompletedResult.value = null
        sessionStartTimeMs = 0L

        val post = selectedGovtJobPost.value
        val reqWpm = post.getRequiredWpm(_selectedLanguage.value)
        _govtRequiredWpm.value = reqWpm
        val durMin = if (timeLimitSecs != null) (timeLimitSecs / 60.0f) else 1.0f
        val reqWordsQuota = (reqWpm * durMin).toInt().coerceAtLeast(1)
        _govtRequiredWordsQuota.value = reqWordsQuota
        _govtMaxAllowedErrors.value = reqWordsQuota * 0.05f

        // Timer will start on candidate's first keypress
    }

    fun ensureTimerStarted() {
        if (!_isTimerRunning.value && _isSessionActive.value && !_isSessionFinished.value) {
            _isTimerRunning.value = true
            sessionStartTimeMs = System.currentTimeMillis()
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_isSessionActive.value && !_isSessionFinished.value) {
                delay(1000)
                _elapsedSeconds.value += 1

                val limit = _timeLimitSeconds.value
                if (limit != null && _elapsedSeconds.value >= limit) {
                    finishSession()
                    break
                }
                updateLiveMetrics()
            }
        }
    }

    fun onUserInputChange(incoming: String) {
        if (!_isSessionActive.value || _isSessionFinished.value) return
        ensureTimerStarted()

        val current = _userInput.value
        val isBijoyBangla = _selectedLanguage.value == TypingLanguage.BANGLA &&
                inputLayoutMode.value == com.example.data.model.InputLayoutMode.BIJOY

        val resolvedText = if (isBijoyBangla) {
            when {
                // If user deleted characters (backspace on software keyboard)
                incoming.length < current.length -> {
                    val dropCount = current.length - incoming.length
                    var temp = current
                    repeat(dropCount) {
                        if (temp.isNotEmpty()) {
                            temp = temp.dropLast(1)
                            com.example.data.bijoy.BijoyLayoutEngine.onBackspace()
                        }
                    }
                    temp
                }
                // If user added characters (via software keyboard or IME)
                incoming.length > current.length -> {
                    val added = incoming.substring(current.length)
                    var temp = current
                    for (ch in added) {
                        temp = if (ch in '\u0980'..'\u09FF') {
                            // Direct Bengali character (e.g. from Gboard Bangla or Voice IME)
                            temp + ch
                        } else if (ch == '\n') {
                            temp + "\n"
                        } else {
                            // ASCII key (e.g. 'j' -> 'ক', 'k' -> 'ত', 'f' -> 'া', etc.)
                            com.example.data.bijoy.BijoyLayoutEngine.processKeystroke(temp, ch)
                        }
                    }
                    temp
                }
                else -> incoming
            }
        } else {
            incoming
        }

        val target = _targetText.value
        // If in Paper Mode, do not cap by target.length - allow full continuous transcription from physical paper
        val sanitized = if (isPaperMode.value || target.isEmpty()) {
            resolvedText
        } else {
            if (resolvedText.length > target.length) resolvedText.take(target.length) else resolvedText
        }

        // Play subtle haptic feedback on keypress
        if (hapticEnabled.value && sanitized.length > current.length) {
            triggerKeyHaptic()
        }

        _userInput.value = sanitized
        updateLiveMetrics()

        // Check if finished by reaching full text length (only in standard on-screen sample mode)
        if (!isPaperMode.value && target.isNotEmpty() && sanitized.length >= target.length) {
            finishSession()
        }
    }

    fun handlePhysicalKey(keyChar: Char) {
        if (!_isSessionActive.value || _isSessionFinished.value) return
        ensureTimerStarted()

        if (keyChar == '\n') {
            onUserInputChange(_userInput.value + "\n")
            return
        }

        // If the character is already a Bengali Unicode character (from soft keyboard, IME, or Bengali physical layout)
        if (keyChar in '\u0980'..'\u09FF') {
            onUserInputChange(_userInput.value + keyChar)
            return
        }

        if (_selectedLanguage.value == TypingLanguage.BANGLA && inputLayoutMode.value == com.example.data.model.InputLayoutMode.BIJOY) {
            val newText = com.example.data.bijoy.BijoyLayoutEngine.processKeystroke(_userInput.value, keyChar)
            val target = _targetText.value
            val sanitized = if (isPaperMode.value || target.isEmpty()) {
                newText
            } else {
                if (newText.length > target.length) newText.take(target.length) else newText
            }
            if (hapticEnabled.value && sanitized.length > _userInput.value.length) {
                triggerKeyHaptic()
            }
            _userInput.value = sanitized
            updateLiveMetrics()
            if (!isPaperMode.value && target.isNotEmpty() && sanitized.length >= target.length) {
                finishSession()
            }
        } else {
            onUserInputChange(_userInput.value + keyChar)
        }
    }

    fun handleBackspace() {
        if (!_isSessionActive.value || _isSessionFinished.value) return
        ensureTimerStarted()
        if (_userInput.value.isNotEmpty()) {
            _userInput.value = _userInput.value.dropLast(1)
            com.example.data.bijoy.BijoyLayoutEngine.onBackspace()
            updateLiveMetrics()
            if (hapticEnabled.value) {
                triggerKeyHaptic()
            }
        }
    }

    fun onPhysicalKeyEvent(event: android.view.KeyEvent): Boolean {
        if (!_isSessionActive.value || _isSessionFinished.value) return false
        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
            ensureTimerStarted()
        }

        val keyCode = event.keyCode

        if (keyCode == android.view.KeyEvent.KEYCODE_DEL) {
            handleBackspace()
            return true
        }

        if (keyCode == android.view.KeyEvent.KEYCODE_SPACE) {
            if (_selectedLanguage.value == TypingLanguage.BANGLA && inputLayoutMode.value == com.example.data.model.InputLayoutMode.BIJOY) {
                handlePhysicalKey(' ')
            } else {
                onUserInputChange(_userInput.value + " ")
            }
            return true
        }

        if (keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER) {
            onUserInputChange(_userInput.value + "\n")
            return true
        }

        val unicodeChar = event.getUnicodeChar(event.metaState)
        if (unicodeChar != 0) {
            val char = unicodeChar.toChar()
            val isBengali = char in '\u0980'..'\u09FF'
            val isAsciiOrSymbol = char in 'a'..'z' || char in 'A'..'Z' || char in "0123456789.,;:'\"/\\`~!@#$%^&*()-=_+[]{}|<>?\n "
            if (isBengali || isAsciiOrSymbol || (!Character.isISOControl(char) && char != '\u0000')) {
                if (isBengali) {
                    onUserInputChange(_userInput.value + char)
                } else if (_selectedLanguage.value == TypingLanguage.BANGLA && inputLayoutMode.value == com.example.data.model.InputLayoutMode.BIJOY) {
                    handlePhysicalKey(char)
                } else {
                    onUserInputChange(_userInput.value + char)
                }
                return true
            }
        }

        return false
    }

    private fun triggerKeyHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(12)
            }
        } catch (_: Exception) { }
    }

    private fun updateLiveMetrics() {
        val target = _targetText.value
        val input = _userInput.value
        val totalTyped = input.length
        val elapsedSec = _elapsedSeconds.value.coerceAtLeast(1)
        val minutes = elapsedSec / 60.0f

        val normTarget = java.text.Normalizer.normalize(target, java.text.Normalizer.Form.NFC)
        val normInput = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFC)

        // 1. Word Analysis: ONLY analyze words typed so far (never penalize untyped text)
        val targetWords = if (normTarget.isBlank()) emptyList() else normTarget.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val typedWords = if (normInput.isBlank()) emptyList() else normInput.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

        var correctWords = 0
        var incorrectWords = 0

        for (i in typedWords.indices) {
            val typedW = typedWords[i]
            if (i < targetWords.size) {
                val targetW = targetWords[i]
                if (typedW == targetW) {
                    correctWords++
                } else {
                    val isLastWordBeingTyped = (i == typedWords.size - 1) && !input.endsWith(" ") && !input.endsWith("\n")
                    if (isLastWordBeingTyped && targetW.startsWith(typedW)) {
                        // Word in progress of being typed correctly
                    } else {
                        incorrectWords++
                    }
                }
            } else {
                incorrectWords++
            }
        }

        _correctWordsCount.value = correctWords
        _incorrectWordsCount.value = incorrectWords

        // Bangladesh Govt 5% Error Rule calculation based on the post's required words quota:
        // "ঐ পদের প্রয়োজনীয় WPM অনুযায়ী কতগুলো শব্দ লেখার কথা ততগুলো শব্দের ৫ % ভুল হয়ছে কিনা।"
        val quota = _govtRequiredWordsQuota.value.coerceAtLeast(1)
        val maxAllowedErrors = quota * 0.05f
        val errorRate = ((incorrectWords.toFloat() / quota.toFloat()) * 100f).coerceIn(0f, 100f)
        _liveErrorRatePercent.value = errorRate
        // Failing if incorrect words equal or exceed 5% of the quota
        _isLiveFailingGovtRule.value = (incorrectWords >= maxAllowedErrors && incorrectWords > 0)

        // 2. Character mistakes analysis (strictly for typed portion)
        var mistakes = 0
        val evalLen = minOf(normTarget.length, normInput.length)
        for (i in 0 until evalLen) {
            if (normTarget[i] != normInput[i]) {
                mistakes++
            }
        }
        if (normInput.length > normTarget.length) {
            mistakes += (normInput.length - normTarget.length)
        }
        _mistakeCount.value = mistakes

        // 3. WPM calculation: Pure typing pace, mistakes have NO negative effect on WPM
        // "শব্দ ভুল থাকলেও WPM বিশ্লেষণে কোনো প্রভাব পড়বে না"
        val wpm = if (minutes > 0f && totalTyped > 0) {
            ((totalTyped / 5.0f) / minutes).toInt().coerceAtLeast(0)
        } else {
            0
        }
        _liveWpm.value = wpm

        // 4. Accuracy calculation: based strictly on what has been typed so far
        val correctChars = (totalTyped - mistakes).coerceAtLeast(0)
        val accuracy = if (totalTyped > 0) {
            ((correctChars.toFloat() / totalTyped.toFloat()) * 100f).coerceIn(0f, 100f)
        } else {
            100f
        }
        _liveAccuracy.value = accuracy
    }

    fun finishSession() {
        if (_isSessionFinished.value) return
        timerJob?.cancel()
        _isTimerRunning.value = false
        _isSessionActive.value = false
        _isSessionFinished.value = true

        updateLiveMetrics()

        val duration = _elapsedSeconds.value.coerceAtLeast(1)
        val totalChars = _userInput.value.length
        val mistakes = _mistakeCount.value
        val correctChars = (totalChars - mistakes).coerceAtLeast(0)
        val cpm = ((correctChars / duration.toFloat()) * 60f).toInt()
        val wpm = _liveWpm.value
        val accuracy = _liveAccuracy.value
        val correctWords = _correctWordsCount.value
        val incorrectWords = _incorrectWordsCount.value

        // Official Bangladesh Govt Typing Test Rules (পদভিত্তিক ও ২০২৪ গেজেট বিধি):
        // ১. কোন পদ সিলেক্ট করা হয়েছে প্রথমে দেখবা ঐ WPM পার হয়েছে কিনা।
        // ২. তারপর দেখবা ঐ পদের প্রয়োজনীয় WPM অনুযায়ী কতগুলো শব্দ লেখার কথা ততগুলো শব্দের ৫% ভুল হয়েছে কিনা।
        // ৩. ৫% বা তার বেশি ভুল হলে ফেল। আর যদি সিলেক্ট করা WPM অর্জিত হয় বা পার হয় এবং ভুল শব্দ ৫% এর কম হয় তাহলে পাস।
        val post = selectedGovtJobPost.value
        val requiredTargetWpm = post.getRequiredWpm(_selectedLanguage.value)
        val quota = _govtRequiredWordsQuota.value.coerceAtLeast(1)
        val maxAllowedErrors = quota * 0.05f
        val errorRate = ((incorrectWords.toFloat() / quota.toFloat()) * 100f).coerceIn(0f, 100f)

        val isSpeedPassed = (wpm >= requiredTargetWpm)
        val isErrorPassed = (incorrectWords < maxAllowedErrors) // ৫% এর কম ভুল হলে পাস
        val isPassed = isSpeedPassed && isErrorPassed

        val failureReason = when {
            !isSpeedPassed && !isErrorPassed ->
                "গতি অর্জিত হয়নি (${wpm}/${requiredTargetWpm} WPM) এবং অনুমোদিত ৫% ভুলের বেশি (${incorrectWords}টি ভুল, সর্বোচ্চ অনুমোদিত ${String.format(Locale.US, "%.1f", maxAllowedErrors)}টি) — ফেল"
            !isSpeedPassed ->
                "প্রয়োজনীয় গতি অর্জন হয়নি (আপনার গতি ${wpm} WPM, ${post.titleBn} পদের জন্য ন্যূনতম ${requiredTargetWpm} WPM প্রয়োজন) — ফেল"
            !isErrorPassed ->
                "অনুমোদিত ৫% ভুলের সীমা অতিক্রম করেছে (ভুল: ${incorrectWords}টি, ${quota}টি শব্দের ৫% সর্বোচ্চ অনুমোদিত সীমা ${String.format(Locale.US, "%.1f", maxAllowedErrors)}টি) — ফেল"
            else -> ""
        }

        val result = TypingResult(
            timestamp = System.currentTimeMillis(),
            language = _selectedLanguage.value.name,
            mode = _selectedMode.value.name,
            title = _sessionTitle.value,
            wpm = wpm,
            cpm = cpm,
            accuracy = accuracy,
            durationSeconds = duration,
            totalCharsTyped = totalChars,
            correctChars = correctChars,
            mistakeCount = mistakes,
            correctWords = correctWords,
            incorrectWords = incorrectWords,
            errorRatePercent = errorRate,
            isPassedGovtRule = isPassed,
            failureReason = failureReason,
            jobPost = post.titleBn,
            requiredWpm = requiredTargetWpm,
            requiredWordsQuota = quota
        )

        _lastCompletedResult.value = result

        // Trigger Interstitial Ad if not Ad-Free
        if (!adManager.adStats.value.isAdFree) {
            showInterstitialAd.value = true
            adManager.recordInterstitialImpression()
        }

        // Save into Room Database and sync to Firestore Leaderboard & User Storage
        viewModelScope.launch {
            try {
                repository.saveResult(result)
            } catch (e: Throwable) {
                android.util.Log.e("TypingViewModel", "saveResult error: ${e.message}")
            }
            try {
                val user = authRepository.currentUser
                if (user != null) {
                    userDataSyncRepository.uploadResult(user.uid, result)
                    if (result.wpm > 0) {
                        leaderboardRepository.recordPersonalBest(
                            wpm = result.wpm,
                            accuracy = result.accuracy,
                            language = result.language
                        )
                    }
                }
            } catch (e: Throwable) {
                android.util.Log.e("TypingViewModel", "sync cloud error: ${e.message}")
            }
        }
    }

    fun dismissResultDialog() {
        _lastCompletedResult.value = null
    }

    fun resetSession() {
        startSession(_sessionTitle.value, _targetText.value, _timeLimitSeconds.value)
    }

    fun deleteResult(id: Long) {
        viewModelScope.launch {
            repository.deleteResult(id)
        }
    }

    fun clearAllResults() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun getCurrentAppVersion(): Pair<Long, String> {
        return updateRepository.getCurrentVersion()
    }

    fun checkForUpdate(isManual: Boolean = false) {
        viewModelScope.launch {
            try {
                isCheckingForUpdate.value = true
                if (isManual) {
                    updateCheckStatusMessage.value = "আপডেট চেক করা হচ্ছে..."
                }
                val info = updateRepository.fetchUpdateInfo()
                if (info.isUpdateAvailable) {
                    appUpdateInfo.value = info
                    val formattedLatest = if (info.latestVersionName.startsWith("v", ignoreCase = true) || info.latestVersionName.startsWith("Build", ignoreCase = true)) {
                        info.latestVersionName
                    } else {
                        "v${info.latestVersionName}"
                    }
                    updateCheckStatusMessage.value = "নতুন ভার্সন পাওয়া গেছে: $formattedLatest"
                } else {
                    if (isManual) {
                        updateCheckStatusMessage.value = "আপনার অ্যাপটি আপ-টু-ডেট আছে (ভার্সন v${info.currentVersionName}, বিল্ড ${info.currentVersionCode})"
                    }
                }
            } catch (e: Exception) {
                if (isManual) {
                    updateCheckStatusMessage.value = "আপডেট চেক করতে সমস্যা হয়েছে: ইন্টারনেট সংযোগ চেক করুন"
                }
            } finally {
                isCheckingForUpdate.value = false
            }
        }
    }

    fun dismissUpdateDialog() {
        appUpdateInfo.value = null
    }
}
