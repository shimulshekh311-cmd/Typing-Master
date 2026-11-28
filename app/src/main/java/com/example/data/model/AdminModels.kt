package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class HouseAdItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val targetUrl: String = "",
    val ctaText: String = "Visit Now",
    val placement: String = "BOTH", // "BANNER", "POPUP", "BOTH"
    val weightPercent: Int = 50,    // 1..100 share among active house ads
    val maxImpressions: Int = 0,    // 0 = unlimited, >0 = max times to display
    val isActive: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class RemoteAdsConfig(
    val adMobEnabled: Boolean = true,
    val houseAdsFallbackEnabled: Boolean = true,
    val houseAdForcePercent: Int = 0, // 0 = show ONLY when AdMob fails/no-fill; >0 = force X%
    val bannerAdMobId: String = "ca-app-pub-2983938252837230/6080632034",
    val interstitialAdMobId: String = "ca-app-pub-2983938252837230/8387939014",
    val houseAds: List<HouseAdItem> = emptyList(),
    val updatedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class DynamicPassageItem(
    val id: String = "",
    val language: String = "BANGLA", // "BANGLA" or "ENGLISH"
    val title: String = "",
    val content: String = "",
    val isActive: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class DynamicLessonItem(
    val id: String = "",
    val language: String = "BANGLA", // "BANGLA" or "ENGLISH"
    val category: String = "",
    val categoryBn: String = "",
    val title: String = "",
    val titleBn: String = "",
    val description: String = "",
    val descriptionBn: String = "",
    val targetText: String = "",
    val difficulty: String = "BEGINNER", // "BEGINNER", "INTERMEDIATE", "ADVANCED"
    val targetWpm: Int = 30,
    val isActive: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class DynamicSampleTemplate(
    val id: String = "",
    val language: String = "BANGLA", // "BANGLA" or "ENGLISH"
    val title: String = "",
    val content: String = "",
    val isActive: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class RemoteContentConfig(
    val banglaPassages: List<DynamicPassageItem> = emptyList(),
    val englishPassages: List<DynamicPassageItem> = emptyList(),
    val lessons: List<DynamicLessonItem> = emptyList(),
    val sampleTemplates: List<DynamicSampleTemplate> = emptyList(),
    val updatedAtMs: Long = 0L
)
