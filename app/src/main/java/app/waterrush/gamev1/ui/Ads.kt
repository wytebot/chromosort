package app.waterrush.gamev1.ui

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener

private const val LEVELS_PER_AD = 3
private const val FIRST_RETRY_MS = 5_000L
private const val MAX_RETRY_MS = 60_000L

/** One preloaded rewarded video and one interstitial. Each Start.io instance is shown once. */
class Ads(private val activity: Activity) {
    private var rewarded: StartAppAd? = null
    private var interstitial: StartAppAd? = null
    private var loadingRewarded = false
    private var loadingInterstitial = false
    private var finished = 0
    private val handler = Handler(Looper.getMainLooper())
    private val retry = Runnable { preload() }
    private var retryDelay = FIRST_RETRY_MS

    var rewardedReady by mutableStateOf(false)
        private set

    fun preload() {
        if (rewarded == null && !loadingRewarded) {
            loadingRewarded = true
            val ad = StartAppAd(activity)
            ad.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                override fun onReceiveAd(a: Ad) {
                    rewarded = ad
                    loadingRewarded = false
                    rewardedReady = true
                    Log.i("ChromoAds", "Rewarded ad loaded")
                }
                override fun onFailedToReceiveAd(a: Ad?) {
                    loadingRewarded = false
                    failed("rewarded", a)
                }
            })
        }
        if (interstitial == null && !loadingInterstitial) {
            loadingInterstitial = true
            val ad = StartAppAd(activity)
            ad.loadAd(StartAppAd.AdMode.AUTOMATIC, object : AdEventListener {
                override fun onReceiveAd(a: Ad) {
                    interstitial = ad
                    loadingInterstitial = false
                    Log.i("ChromoAds", "Interstitial ad loaded")
                }
                override fun onFailedToReceiveAd(a: Ad?) {
                    loadingInterstitial = false
                    failed("interstitial", a)
                }
            })
        }
    }

    /** Logs why Start.io refused the request, then tries again, waiting longer each time. */
    private fun failed(kind: String, ad: Ad?) {
        Log.w("ChromoAds", "$kind failed to load: ${ad?.errorMessage ?: "no SDK error message"}")
        handler.removeCallbacks(retry)
        handler.postDelayed(retry, retryDelay)
        retryDelay = (retryDelay * 2).coerceAtMost(MAX_RETRY_MS)
    }

    /** [reward] runs only if the video is watched to the end. */
    fun showRewarded(reward: () -> Unit) {
        val ad = rewarded ?: return preload()
        rewarded = null
        rewardedReady = false
        ad.setVideoListener(object : VideoListener {
            override fun onVideoCompleted() {
                finished = 0
                reward()
            }
        })
        ad.showAd(object : AdDisplayListener {
            override fun adHidden(a: Ad?) { preload() }
            override fun adDisplayed(a: Ad?) { Log.i("ChromoAds", "Rewarded ad displayed") }
            override fun adClicked(a: Ad?) {}
            override fun adNotDisplayed(a: Ad?) {
                Log.w("ChromoAds", "Rewarded ad was loaded but not displayed: ${a?.errorMessage}")
                preload()
            }
        })
    }

    /** Between levels only: after every third finished level. */
    fun afterLevel(next: () -> Unit) {
        finished++
        val ad = interstitial
        if (ad == null || finished < LEVELS_PER_AD) {
            preload()
            return next()
        }
        interstitial = null
        finished = 0
        ad.showAd(after(next))
    }

    private fun after(next: () -> Unit) = object : AdDisplayListener {
        override fun adHidden(a: Ad?) { preload(); next() }
        override fun adDisplayed(a: Ad?) { Log.i("ChromoAds", "Interstitial ad displayed") }
        override fun adClicked(a: Ad?) {}
        override fun adNotDisplayed(a: Ad?) {
            Log.w("ChromoAds", "Interstitial ad was loaded but not displayed: ${a?.errorMessage}")
            preload()
            next()
        }
    }
}
