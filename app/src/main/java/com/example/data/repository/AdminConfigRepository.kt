package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.data.datasource.LessonDataSource
import com.example.data.model.Difficulty
import com.example.data.model.DynamicLessonItem
import com.example.data.model.DynamicPassageItem
import com.example.data.model.DynamicSampleTemplate
import com.example.data.model.HouseAdItem
import com.example.data.model.Lesson
import com.example.data.model.RemoteAdsConfig
import com.example.data.model.RemoteContentConfig
import com.example.data.model.TypingLanguage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.random.Random

class AdminConfigRepository private constructor(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _adsConfig = MutableStateFlow(loadAdsConfig())
    val adsConfig: StateFlow<RemoteAdsConfig> = _adsConfig.asStateFlow()

    private val _contentConfig = MutableStateFlow(loadContentConfig())
    val contentConfig: StateFlow<RemoteContentConfig> = _contentConfig.asStateFlow()

    private val _impressionCounts = MutableStateFlow(loadCountMap(KEY_IMPRESSION_COUNTS))
    val impressionCounts: StateFlow<Map<String, Int>> = _impressionCounts.asStateFlow()

    private val _clickCounts = MutableStateFlow(loadCountMap(KEY_CLICK_COUNTS))
    val clickCounts: StateFlow<Map<String, Int>> = _clickCounts.asStateFlow()

    private var adsListener: ListenerRegistration? = null
    private var contentListener: ListenerRegistration? = null

    init {
        startCloudListeners()
    }

    fun isVerifiedAdminUser(user: FirebaseUser?): Boolean {
        val email = user?.email ?: return false
        return email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    // --- Admin PIN Management (Salted SHA-256, zero plaintext stored) ---

    fun hasPinConfigured(): Boolean {
        return !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()
    }

    fun setupPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length !in 4..8) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = sha256(saltB64, clean)
        prefs.edit()
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, hash)
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val candidate = sha256(salt, pin.trim())
        return MessageDigest.isEqual(candidate.toByteArray(), storedHash.toByteArray())
    }

    private fun sha256(salt: String, input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$input".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    // --- Safe URL Validation ---

    fun isSafeHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = Uri.parse(trimmed)
            val scheme = uri.scheme?.lowercase()
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Throwable) {
            false
        }
    }

    // --- House Ad Weighted & Count-Capped Selection ---

    fun shouldForceHouseAd(config: RemoteAdsConfig = _adsConfig.value): Boolean {
        if (!config.houseAdsFallbackEnabled) return false
        if (!config.adMobEnabled) return true
        val pct = config.houseAdForcePercent.coerceIn(0, 100)
        if (pct <= 0) return false
        if (pct >= 100) return true
        return Random.nextInt(100) < pct
    }

    fun pickHouseAd(placement: String): HouseAdItem? {
        val config = _adsConfig.value
        if (!config.houseAdsFallbackEnabled) return null
        val counts = _impressionCounts.value
        val eligible = config.houseAds.filter { ad ->
            ad.isActive &&
                (ad.placement.equals("BOTH", ignoreCase = true) ||
                    ad.placement.equals(placement, ignoreCase = true)) &&
                (ad.maxImpressions <= 0 || (counts[ad.id] ?: 0) < ad.maxImpressions) &&
                isSafeHttpUrl(ad.targetUrl)
        }
        if (eligible.isEmpty()) return null

        val totalWeight = eligible.sumOf { it.weightPercent.coerceAtLeast(1) }
        if (totalWeight <= 0) return eligible.first()
        var roll = Random.nextInt(totalWeight)
        for (ad in eligible) {
            roll -= ad.weightPercent.coerceAtLeast(1)
            if (roll < 0) return ad
        }
        return eligible.first()
    }

    fun recordHouseAdImpression(adId: String) {
        if (adId.isBlank()) return
        val updated = _impressionCounts.value.toMutableMap()
        updated[adId] = (updated[adId] ?: 0) + 1
        _impressionCounts.value = updated
        saveCountMap(KEY_IMPRESSION_COUNTS, updated)
    }

    fun recordHouseAdClick(adId: String) {
        if (adId.isBlank()) return
        val updated = _clickCounts.value.toMutableMap()
        updated[adId] = (updated[adId] ?: 0) + 1
        _clickCounts.value = updated
        saveCountMap(KEY_CLICK_COUNTS, updated)
    }

    fun resetAdCounters() {
        _impressionCounts.value = emptyMap()
        _clickCounts.value = emptyMap()
        prefs.edit().remove(KEY_IMPRESSION_COUNTS).remove(KEY_CLICK_COUNTS).apply()
    }

    // --- Active Dynamic Content Accessors ---

    fun getActiveLessons(language: TypingLanguage): List<Lesson> {
        val cfg = _contentConfig.value
        val active = cfg.lessons.filter {
            it.isActive && it.language.equals(language.name, ignoreCase = true)
        }
        return if (active.isNotEmpty()) {
            active.map { item ->
                val diff = Difficulty.entries.firstOrNull {
                    it.name.equals(item.difficulty, ignoreCase = true)
                } ?: Difficulty.BEGINNER
                Lesson(
                    id = item.id,
                    language = language,
                    category = item.category.ifBlank { "Practice" },
                    categoryBn = item.categoryBn.ifBlank { "অনুশীলন" },
                    title = item.title,
                    titleBn = item.titleBn.ifBlank { item.title },
                    description = item.description,
                    descriptionBn = item.descriptionBn.ifBlank { item.description },
                    targetText = item.targetText,
                    difficulty = diff,
                    targetWpm = item.targetWpm.coerceIn(5, 200)
                )
            }
        } else {
            if (language == TypingLanguage.BANGLA) LessonDataSource.banglaLessons else LessonDataSource.englishLessons
        }
    }

    fun getActiveParagraphs(language: TypingLanguage): List<Pair<String, String>> {
        val cfg = _contentConfig.value
        val dynamicList = if (language == TypingLanguage.BANGLA) {
            cfg.banglaPassages
        } else {
            cfg.englishPassages
        }.filter { it.isActive && it.title.isNotBlank() && it.content.isNotBlank() }

        return if (dynamicList.isNotEmpty()) {
            dynamicList.map { it.title to it.content }
        } else {
            if (language == TypingLanguage.BANGLA) {
                LessonDataSource.speedTestParagraphsBangla
            } else {
                LessonDataSource.speedTestParagraphsEnglish
            }
        }
    }

    fun getActiveSampleTemplates(language: TypingLanguage): List<DynamicSampleTemplate> {
        return _contentConfig.value.sampleTemplates.filter {
            it.isActive && it.language.equals(language.name, ignoreCase = true) && it.content.isNotBlank()
        }
    }

    // --- Save Locally & Sync to Firestore ---

    suspend fun saveAdsConfig(config: RemoteAdsConfig, publishCloud: Boolean): Result<Boolean> {
        val stamped = config.copy(updatedAtMs = System.currentTimeMillis())
        _adsConfig.value = stamped
        prefs.edit().putString(KEY_ADS_CONFIG_JSON, adsConfigToJson(stamped).toString()).apply()

        // Sync AdMob Unit IDs with AdManager
        AdManager.getInstance(appContext).updateCustomAdMobIds(
            bannerId = stamped.bannerAdMobId,
            interstitialId = stamped.interstitialAdMobId
        )

        if (!publishCloud) return Result.success(false)
        return pushAdsConfigToFirestore(stamped)
    }

    suspend fun saveContentConfig(config: RemoteContentConfig, publishCloud: Boolean): Result<Boolean> {
        val stamped = config.copy(updatedAtMs = System.currentTimeMillis())
        _contentConfig.value = stamped
        prefs.edit().putString(KEY_CONTENT_CONFIG_JSON, contentConfigToJson(stamped).toString()).apply()
        if (!publishCloud) return Result.success(false)
        return pushContentConfigToFirestore(stamped)
    }

    suspend fun resetAllToDefaults(publishCloud: Boolean): Result<Boolean> {
        val defaultAds = defaultAdsConfig()
        val defaultContent = defaultContentConfig()
        val r1 = saveAdsConfig(defaultAds, publishCloud)
        val r2 = saveContentConfig(defaultContent, publishCloud)
        return if (r1.isSuccess && r2.isSuccess) Result.success(publishCloud) else (r1.exceptionOrNull()?.let { Result.failure(it) } ?: r2)
    }

    private suspend fun pushAdsConfigToFirestore(config: RemoteAdsConfig): Result<Boolean> = withContext(Dispatchers.IO) {
        val db = FirebaseHelper.getFirestore(appContext)
            ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        val auth = FirebaseHelper.getAuth(appContext)
        if (!isVerifiedAdminUser(auth?.currentUser)) {
            return@withContext Result.failure(IllegalStateException("Sign in as Admin ($ADMIN_EMAIL) to publish globally"))
        }
        return@withContext try {
            val payload = hashMapOf<String, Any>(
                "adMobEnabled" to config.adMobEnabled,
                "houseAdsFallbackEnabled" to config.houseAdsFallbackEnabled,
                "houseAdForcePercent" to config.houseAdForcePercent,
                "bannerAdMobId" to config.bannerAdMobId,
                "interstitialAdMobId" to config.interstitialAdMobId,
                "updatedAtMs" to config.updatedAtMs,
                "houseAds" to config.houseAds.map { ad ->
                    hashMapOf(
                        "id" to ad.id,
                        "title" to ad.title,
                        "subtitle" to ad.subtitle,
                        "imageUrl" to ad.imageUrl,
                        "targetUrl" to ad.targetUrl,
                        "ctaText" to ad.ctaText,
                        "placement" to ad.placement,
                        "weightPercent" to ad.weightPercent,
                        "maxImpressions" to ad.maxImpressions,
                        "isActive" to ad.isActive
                    )
                }
            )
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_ADS_CONFIG)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(true)
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to push ads config: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Cloud publish failed"))
        }
    }

    private suspend fun pushContentConfigToFirestore(config: RemoteContentConfig): Result<Boolean> = withContext(Dispatchers.IO) {
        val db = FirebaseHelper.getFirestore(appContext)
            ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        val auth = FirebaseHelper.getAuth(appContext)
        if (!isVerifiedAdminUser(auth?.currentUser)) {
            return@withContext Result.failure(IllegalStateException("Sign in as Admin ($ADMIN_EMAIL) to publish globally"))
        }
        return@withContext try {
            val payload = hashMapOf<String, Any>(
                "updatedAtMs" to config.updatedAtMs,
                "banglaPassages" to config.banglaPassages.map { p ->
                    hashMapOf(
                        "id" to p.id,
                        "language" to p.language,
                        "title" to p.title,
                        "content" to p.content,
                        "isActive" to p.isActive
                    )
                },
                "englishPassages" to config.englishPassages.map { p ->
                    hashMapOf(
                        "id" to p.id,
                        "language" to p.language,
                        "title" to p.title,
                        "content" to p.content,
                        "isActive" to p.isActive
                    )
                },
                "lessons" to config.lessons.map { l ->
                    hashMapOf(
                        "id" to l.id,
                        "language" to l.language,
                        "category" to l.category,
                        "categoryBn" to l.categoryBn,
                        "title" to l.title,
                        "titleBn" to l.titleBn,
                        "description" to l.description,
                        "descriptionBn" to l.descriptionBn,
                        "targetText" to l.targetText,
                        "difficulty" to l.difficulty,
                        "targetWpm" to l.targetWpm,
                        "isActive" to l.isActive
                    )
                },
                "sampleTemplates" to config.sampleTemplates.map { s ->
                    hashMapOf(
                        "id" to s.id,
                        "language" to s.language,
                        "title" to s.title,
                        "content" to s.content,
                        "isActive" to s.isActive
                    )
                }
            )
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_CONTENT_CONFIG)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(true)
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to push content config: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Cloud publish failed"))
        }
    }

    fun startCloudListeners() {
        val db = FirebaseHelper.getFirestore(appContext) ?: return
        try {
            adsListener?.remove()
            adsListener = db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_ADS_CONFIG)
                .addSnapshotListener { doc, err ->
                    if (err != null || doc == null || !doc.exists()) return@addSnapshotListener
                    try {
                        val remote = doc.toObject(RemoteAdsConfig::class.java)
                        if (remote != null && remote.updatedAtMs >= _adsConfig.value.updatedAtMs) {
                            _adsConfig.value = remote
                            prefs.edit().putString(KEY_ADS_CONFIG_JSON, adsConfigToJson(remote).toString()).apply()
                            AdManager.getInstance(appContext).updateCustomAdMobIds(
                                bannerId = remote.bannerAdMobId,
                                interstitialId = remote.interstitialAdMobId
                            )
                        }
                    } catch (e: Throwable) {
                        Log.w(TAG, "Ads snapshot parse error: ${e.message}")
                    }
                }

            contentListener?.remove()
            contentListener = db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_CONTENT_CONFIG)
                .addSnapshotListener { doc, err ->
                    if (err != null || doc == null || !doc.exists()) return@addSnapshotListener
                    try {
                        val remote = doc.toObject(RemoteContentConfig::class.java)
                        if (remote != null && remote.updatedAtMs >= _contentConfig.value.updatedAtMs) {
                            _contentConfig.value = remote
                            prefs.edit().putString(KEY_CONTENT_CONFIG_JSON, contentConfigToJson(remote).toString()).apply()
                        }
                    } catch (e: Throwable) {
                        Log.w(TAG, "Content snapshot parse error: ${e.message}")
                    }
                }
        } catch (e: Throwable) {
            Log.w(TAG, "Cloud listeners failed: ${e.message}")
        }
    }

    suspend fun syncFromCloudNow(): Result<Boolean> = withContext(Dispatchers.IO) {
        val db = FirebaseHelper.getFirestore(appContext)
            ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        return@withContext try {
            val adsDoc = db.collection(COLLECTION_APP_CONFIG).document(DOC_ADS_CONFIG).get().await()
            if (adsDoc.exists()) {
                adsDoc.toObject(RemoteAdsConfig::class.java)?.let { remote ->
                    _adsConfig.value = remote
                    prefs.edit().putString(KEY_ADS_CONFIG_JSON, adsConfigToJson(remote).toString()).apply()
                }
            }
            val contentDoc = db.collection(COLLECTION_APP_CONFIG).document(DOC_CONTENT_CONFIG).get().await()
            if (contentDoc.exists()) {
                contentDoc.toObject(RemoteContentConfig::class.java)?.let { remote ->
                    _contentConfig.value = remote
                    prefs.edit().putString(KEY_CONTENT_CONFIG_JSON, contentConfigToJson(remote).toString()).apply()
                }
            }
            Result.success(true)
        } catch (e: Throwable) {
            Result.failure(Exception(e.message ?: "Sync failed"))
        }
    }

    // --- JSON Serialization (R8-safe, zero reflection) ---

    private fun loadAdsConfig(): RemoteAdsConfig {
        val raw = prefs.getString(KEY_ADS_CONFIG_JSON, null) ?: return defaultAdsConfig()
        return try {
            val obj = JSONObject(raw)
            val adsArr = obj.optJSONArray("houseAds") ?: JSONArray()
            val ads = (0 until adsArr.length()).mapNotNull { idx ->
                val item = adsArr.optJSONObject(idx) ?: return@mapNotNull null
                HouseAdItem(
                    id = item.optString("id"),
                    title = item.optString("title"),
                    subtitle = item.optString("subtitle"),
                    imageUrl = item.optString("imageUrl"),
                    targetUrl = item.optString("targetUrl"),
                    ctaText = item.optString("ctaText", "Visit Now"),
                    placement = item.optString("placement", "BOTH"),
                    weightPercent = item.optInt("weightPercent", 50),
                    maxImpressions = item.optInt("maxImpressions", 0),
                    isActive = item.optBoolean("isActive", true)
                )
            }
            RemoteAdsConfig(
                adMobEnabled = obj.optBoolean("adMobEnabled", true),
                houseAdsFallbackEnabled = obj.optBoolean("houseAdsFallbackEnabled", true),
                houseAdForcePercent = obj.optInt("houseAdForcePercent", 0),
                bannerAdMobId = obj.optString("bannerAdMobId", AdManager.DEFAULT_BANNER_ID),
                interstitialAdMobId = obj.optString("interstitialAdMobId", AdManager.DEFAULT_INTERSTITIAL_ID),
                houseAds = ads,
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
        } catch (_: Throwable) {
            defaultAdsConfig()
        }
    }

    private fun adsConfigToJson(cfg: RemoteAdsConfig): JSONObject {
        val arr = JSONArray()
        cfg.houseAds.forEach { ad ->
            arr.put(JSONObject().apply {
                put("id", ad.id)
                put("title", ad.title)
                put("subtitle", ad.subtitle)
                put("imageUrl", ad.imageUrl)
                put("targetUrl", ad.targetUrl)
                put("ctaText", ad.ctaText)
                put("placement", ad.placement)
                put("weightPercent", ad.weightPercent)
                put("maxImpressions", ad.maxImpressions)
                put("isActive", ad.isActive)
            })
        }
        return JSONObject().apply {
            put("adMobEnabled", cfg.adMobEnabled)
            put("houseAdsFallbackEnabled", cfg.houseAdsFallbackEnabled)
            put("houseAdForcePercent", cfg.houseAdForcePercent)
            put("bannerAdMobId", cfg.bannerAdMobId)
            put("interstitialAdMobId", cfg.interstitialAdMobId)
            put("updatedAtMs", cfg.updatedAtMs)
            put("houseAds", arr)
        }
    }

    private fun loadContentConfig(): RemoteContentConfig {
        val raw = prefs.getString(KEY_CONTENT_CONFIG_JSON, null) ?: return defaultContentConfig()
        return try {
            val obj = JSONObject(raw)
            fun parsePassages(key: String, defaultLang: String): List<DynamicPassageItem> {
                val arr = obj.optJSONArray(key) ?: JSONArray()
                return (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    DynamicPassageItem(
                        id = o.optString("id"),
                        language = o.optString("language", defaultLang),
                        title = o.optString("title"),
                        content = o.optString("content"),
                        isActive = o.optBoolean("isActive", true)
                    )
                }
            }
            val lessonsArr = obj.optJSONArray("lessons") ?: JSONArray()
            val lessons = (0 until lessonsArr.length()).mapNotNull { i ->
                val o = lessonsArr.optJSONObject(i) ?: return@mapNotNull null
                DynamicLessonItem(
                    id = o.optString("id"),
                    language = o.optString("language", "BANGLA"),
                    category = o.optString("category"),
                    categoryBn = o.optString("categoryBn"),
                    title = o.optString("title"),
                    titleBn = o.optString("titleBn"),
                    description = o.optString("description"),
                    descriptionBn = o.optString("descriptionBn"),
                    targetText = o.optString("targetText"),
                    difficulty = o.optString("difficulty", "BEGINNER"),
                    targetWpm = o.optInt("targetWpm", 30),
                    isActive = o.optBoolean("isActive", true)
                )
            }
            val tmplArr = obj.optJSONArray("sampleTemplates") ?: JSONArray()
            val templates = (0 until tmplArr.length()).mapNotNull { i ->
                val o = tmplArr.optJSONObject(i) ?: return@mapNotNull null
                DynamicSampleTemplate(
                    id = o.optString("id"),
                    language = o.optString("language", "BANGLA"),
                    title = o.optString("title"),
                    content = o.optString("content"),
                    isActive = o.optBoolean("isActive", true)
                )
            }
            RemoteContentConfig(
                banglaPassages = parsePassages("banglaPassages", "BANGLA"),
                englishPassages = parsePassages("englishPassages", "ENGLISH"),
                lessons = lessons,
                sampleTemplates = templates,
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
        } catch (_: Throwable) {
            defaultContentConfig()
        }
    }

    private fun contentConfigToJson(cfg: RemoteContentConfig): JSONObject {
        fun passagesJson(list: List<DynamicPassageItem>): JSONArray {
            val arr = JSONArray()
            list.forEach { p ->
                arr.put(JSONObject().apply {
                    put("id", p.id)
                    put("language", p.language)
                    put("title", p.title)
                    put("content", p.content)
                    put("isActive", p.isActive)
                })
            }
            return arr
        }
        val lessonsArr = JSONArray()
        cfg.lessons.forEach { l ->
            lessonsArr.put(JSONObject().apply {
                put("id", l.id)
                put("language", l.language)
                put("category", l.category)
                put("categoryBn", l.categoryBn)
                put("title", l.title)
                put("titleBn", l.titleBn)
                put("description", l.description)
                put("descriptionBn", l.descriptionBn)
                put("targetText", l.targetText)
                put("difficulty", l.difficulty)
                put("targetWpm", l.targetWpm)
                put("isActive", l.isActive)
            })
        }
        val tmplArr = JSONArray()
        cfg.sampleTemplates.forEach { s ->
            tmplArr.put(JSONObject().apply {
                put("id", s.id)
                put("language", s.language)
                put("title", s.title)
                put("content", s.content)
                put("isActive", s.isActive)
            })
        }
        return JSONObject().apply {
            put("banglaPassages", passagesJson(cfg.banglaPassages))
            put("englishPassages", passagesJson(cfg.englishPassages))
            put("lessons", lessonsArr)
            put("sampleTemplates", tmplArr)
            put("updatedAtMs", cfg.updatedAtMs)
        }
    }

    private fun loadCountMap(key: String): Map<String, Int> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            obj.keys().forEach { k -> map[k] = obj.optInt(k, 0) }
            map
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun saveCountMap(key: String, map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    fun defaultAdsConfig(): RemoteAdsConfig {
        return RemoteAdsConfig(
            adMobEnabled = true,
            houseAdsFallbackEnabled = true,
            houseAdForcePercent = 0,
            bannerAdMobId = AdManager.DEFAULT_BANNER_ID,
            interstitialAdMobId = AdManager.DEFAULT_INTERSTITIAL_ID,
            houseAds = listOf(
                HouseAdItem(
                    id = "brandify_page",
                    title = "Brandify Creative Products",
                    subtitle = "Explore our productivity & learning apps on Play Store",
                    imageUrl = "",
                    targetUrl = "https://www.facebook.com/brandifycreative311/",
                    ctaText = "Explore",
                    placement = "BOTH",
                    weightPercent = 60,
                    maxImpressions = 0,
                    isActive = true
                ),
                HouseAdItem(
                    id = "typing_community",
                    title = "Bangla Typing Community",
                    subtitle = "Join weekly speed typing challenges & govt exam tips",
                    imageUrl = "",
                    targetUrl = "https://www.facebook.com/groups/712399671177659",
                    ctaText = "Join Group",
                    placement = "BOTH",
                    weightPercent = 40,
                    maxImpressions = 0,
                    isActive = true
                )
            ),
            updatedAtMs = 0L
        )
    }

    fun defaultContentConfig(): RemoteContentConfig {
        val bnPassages = LessonDataSource.speedTestParagraphsBangla.mapIndexed { idx, (t, c) ->
            DynamicPassageItem(id = "bn_p_${idx + 1}", language = "BANGLA", title = t, content = c, isActive = true)
        }
        val enPassages = LessonDataSource.speedTestParagraphsEnglish.mapIndexed { idx, (t, c) ->
            DynamicPassageItem(id = "en_p_${idx + 1}", language = "ENGLISH", title = t, content = c, isActive = true)
        }
        val lessons = (LessonDataSource.englishLessons + LessonDataSource.banglaLessons).map { l ->
            DynamicLessonItem(
                id = l.id,
                language = l.language.name,
                category = l.category,
                categoryBn = l.categoryBn,
                title = l.title,
                titleBn = l.titleBn,
                description = l.description,
                descriptionBn = l.descriptionBn,
                targetText = l.targetText,
                difficulty = l.difficulty.name,
                targetWpm = l.targetWpm,
                isActive = true
            )
        }
        val templates = listOf(
            DynamicSampleTemplate(
                id = "tmpl_bn_1",
                language = "BANGLA",
                title = "দাপ্তরিক নমুনা পত্র",
                content = "গণপ্রজাতন্ত্রী বাংলাদেশ সরকারের নির্দেশনা অনুযায়ী প্রতিটি দাপ্তরিক নথি নির্ভুল ও দ্রুততম সময়ে প্রস্তুত করতে হবে।",
                isActive = true
            ),
            DynamicSampleTemplate(
                id = "tmpl_en_1",
                language = "ENGLISH",
                title = "Official Office Memo",
                content = "All office assistants and computer operators are requested to maintain accurate documentation and high typing proficiency.",
                isActive = true
            )
        )
        return RemoteContentConfig(
            banglaPassages = bnPassages,
            englishPassages = enPassages,
            lessons = lessons,
            sampleTemplates = templates,
            updatedAtMs = 0L
        )
    }

    companion object {
        private const val TAG = "AdminConfigRepo"
        private const val PREFS_NAME = "typing_master_admin_config_prefs"
        private const val KEY_ADS_CONFIG_JSON = "ads_config_json"
        private const val KEY_CONTENT_CONFIG_JSON = "content_config_json"
        private const val KEY_IMPRESSION_COUNTS = "house_ad_impressions"
        private const val KEY_CLICK_COUNTS = "house_ad_clicks"
        private const val KEY_PIN_SALT = "admin_pin_salt"
        private const val KEY_PIN_HASH = "admin_pin_hash"

        private const val COLLECTION_APP_CONFIG = "app_config"
        private const val DOC_ADS_CONFIG = "ads_config"
        private const val DOC_CONTENT_CONFIG = "content_config"
        const val ADMIN_EMAIL = "dreamfamily3120@gmail.com"

        @Volatile
        private var instance: AdminConfigRepository? = null

        fun getInstance(context: Context): AdminConfigRepository {
            return instance ?: synchronized(this) {
                instance ?: AdminConfigRepository(context).also { instance = it }
            }
        }
    }
}
