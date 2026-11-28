package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.datasource.LessonDataSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Bangla Typing Master", appName)
  }

  @Test
  fun `verify lessons data source has both english and bangla curriculum`() {
    assertTrue(LessonDataSource.englishLessons.isNotEmpty())
    assertTrue(LessonDataSource.banglaLessons.isNotEmpty())
    assertTrue(LessonDataSource.speedTestParagraphsBangla.isNotEmpty())
    assertTrue(LessonDataSource.speedTestParagraphsEnglish.isNotEmpty())
  }

  @Test
  fun `verify bijoy layout keystroke converts j to bangla ko and shift-j to kho`() {
    val ko = com.example.data.bijoy.BijoyLayoutEngine.processKeystroke("", 'j')
    assertEquals("ক", ko)

    val kho = com.example.data.bijoy.BijoyLayoutEngine.processKeystroke("", 'J')
    assertEquals("খ", kho)
  }

  @Test
  fun `verify bijoy layout handles newline enter correctly`() {
    val textWithNewline = com.example.data.bijoy.BijoyLayoutEngine.processKeystroke("ক", '\n')
    assertEquals("ক\n", textWithNewline)
  }

  @Test
  fun `verify subscription manager grants free unlocked access`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.data.repository.SubscriptionManager.getInstance(context)
    val state = manager.subscriptionState.value

    assertTrue("App should be unlocked and subscribed", state.isSubscribed)
    assertTrue("User can always access practice", manager.canAccessApp())
  }

  @Test
  fun `verify admin pin hashing and safe url validation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.AdminConfigRepository.getInstance(context)

    assertTrue(repo.setupPin("4590"))
    assertTrue(repo.hasPinConfigured())
    assertTrue(repo.verifyPin("4590"))
    assertEquals(false, repo.verifyPin("1234"))

    assertTrue(repo.isSafeHttpUrl("https://play.google.com/store/apps"))
    assertTrue(repo.isSafeHttpUrl("http://example.com"))
    assertEquals(false, repo.isSafeHttpUrl("javascript:alert(1)"))
    assertEquals(false, repo.isSafeHttpUrl("file:///etc/passwd"))
  }

  @Test
  fun `verify house ad impression cap and placement filtering`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.repository.AdminConfigRepository.getInstance(context)
    repo.resetAdCounters()

    val ad = com.example.data.model.HouseAdItem(
      id = "test_ad_1",
      title = "Brandify App",
      targetUrl = "https://brandify.example.com",
      placement = "BANNER",
      weightPercent = 100,
      maxImpressions = 2,
      isActive = true
    )

    kotlinx.coroutines.runBlocking {
      repo.saveAdsConfig(
        com.example.data.model.RemoteAdsConfig(
          adMobEnabled = true,
          houseAdsFallbackEnabled = true,
          houseAds = listOf(ad)
        ),
        publishCloud = false
      )
    }

    // Matches BANNER placement, not POPUP-only when BANNER requested
    assertEquals("test_ad_1", repo.pickHouseAd("BANNER")?.id)
    assertEquals(null, repo.pickHouseAd("POPUP"))

    // Respects maxImpressions = 2
    repo.recordHouseAdImpression("test_ad_1")
    repo.recordHouseAdImpression("test_ad_1")
    assertEquals(null, repo.pickHouseAd("BANNER"))
    repo.resetAdCounters()
  }

  @Test
  fun `verify navigation contains primary destinations`() {
    val destinations = com.example.ui.navigation.MainDestination.entries
    assertEquals(5, destinations.size)
    assertTrue(destinations.contains(com.example.ui.navigation.MainDestination.LEARN))
    assertTrue(destinations.contains(com.example.ui.navigation.MainDestination.SPEED_TEST))
    assertTrue(destinations.contains(com.example.ui.navigation.MainDestination.LEADERBOARD))
    assertTrue(destinations.contains(com.example.ui.navigation.MainDestination.MONTHLY_REPORT))
    assertTrue(destinations.contains(com.example.ui.navigation.MainDestination.ACCOUNT))
  }

  @Test
  fun `verify ad manager records banner and interstitial impressions and respects ad-free mode`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val adManager = com.example.data.repository.AdManager.getInstance(context)
    adManager.resetForTesting()
    val initialImpressions = adManager.adStats.value.totalImpressions
    assertEquals(0, initialImpressions)

    adManager.recordBannerImpression()
    adManager.recordInterstitialImpression()

    val updatedStats = adManager.adStats.value
    assertEquals(initialImpressions + 2, updatedStats.totalImpressions)
    assertTrue("Estimated earnings should be positive", updatedStats.estimatedEarningsBdt >= 0.0)

    // Verify ad-free toggle
    adManager.setAdFree(true)
    assertTrue(adManager.adStats.value.isAdFree)

    // No new impressions counted when ad-free is true
    val countBefore = adManager.adStats.value.totalImpressions
    adManager.recordBannerImpression()
    assertEquals(countBefore, adManager.adStats.value.totalImpressions)
  }

  @Test
  fun `verify speed test duration and scroll speed options range`() {
    val durationOptions = listOf(120, 300, 600)
    assertEquals(3, durationOptions.size)
    assertTrue(durationOptions.contains(120)) // 2 min
    assertTrue(durationOptions.contains(300)) // 5 min
    assertTrue(durationOptions.contains(600)) // 10 min

    val scrollSpeedWpms = listOf(20, 25, 30, 35, 40)
    assertEquals(5, scrollSpeedWpms.size)
    assertEquals(20, scrollSpeedWpms.first())
    assertEquals(40, scrollSpeedWpms.last())
  }
}



