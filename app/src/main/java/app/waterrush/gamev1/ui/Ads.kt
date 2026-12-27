package app.waterrush.gamev1.ui

import android.app.Activity
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener

private const val LEVELS_PER_AD = 3
private const val MIN_GAP_MS = 120_000L

/** One preloaded rewarded video and one interstitial. Each Start.io instance is shown once. */
class Ads(private val activity: Activity) {
    private var rewarded: StartAppAd? = null
    private var interstitial: StartAppAd? = null
    private var loadingRewarded = false
    private var loadingInterstitial = false
    private var finished = 0
    private var lastAd = SystemClock.elapsedRealtime()

    var rewardedReady by mutableStateOf(false)
        private set

    fun preload() {
        if (rewarded == null && !loadingRewarded) {
            loadingRewarded = true
            val ad = StartAppAd(activity)
            ad.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                override fun onReceiveAd(a: Ad) { rewarded = ad; loadingRewarded = false; rewardedReady = true }
                override fun onFailedToReceiveAd(a: Ad?) { loadingRewarded = false }
            })
        }
        if (interstitial == null && !loadingInterstitial) {
            loadingInterstitial = true
            val ad = StartAppAd(activity)
            ad.loadAd(StartAppAd.AdMode.AUTOMATIC, object : AdEventListener {
                override fun onReceiveAd(a: Ad) { interstitial = ad; loadingInterstitial = false }
                override fun onFailedToReceiveAd(a: Ad?) { loadingInterstitial = false }
            })
        }
    }

    /** [reward] runs only if the video is watched to the end. */
    fun showRewarded(reward: () -> Unit) {
        val ad = rewarded ?: return preload()
        rewarded = null
        rewardedReady = false
        ad.setVideoListener(object : VideoListener {
            override fun onVideoCompleted() {
                lastAd = SystemClock.elapsedRealtime()
                finished = 0
                reward()
            }
        })
        ad.showAd(after {})
    }

    /** Between levels only: every third finished level, at least two minutes apart. */
    fun afterLevel(next: () -> Unit) {
        finished++
        val ad = interstitial
        if (ad == null || finished < LEVELS_PER_AD || SystemClock.elapsedRealtime() - lastAd < MIN_GAP_MS) {
            preload()
            return next()
        }
        interstitial = null
        finished = 0
        lastAd = SystemClock.elapsedRealtime()
        ad.showAd(after(next))
    }

    private fun after(next: () -> Unit) = object : AdDisplayListener {
        override fun adHidden(a: Ad?) { preload(); next() }
        override fun adDisplayed(a: Ad?) {}
        override fun adClicked(a: Ad?) {}
        override fun adNotDisplayed(a: Ad?) { preload(); next() }
    }
}
