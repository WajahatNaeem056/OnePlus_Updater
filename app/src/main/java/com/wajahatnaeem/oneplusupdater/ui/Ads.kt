package com.wajahatnaeem.oneplusupdater.ui

import android.app.Activity
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlin.concurrent.thread

// Google's test banner ID: replace with the real one before release.
private const val BANNER_ID = "ca-app-pub-3940256099942544/6300978111"

object Ads {
    var ready by mutableStateOf(false)
        private set
    private var started = false

    /** Asks for consent where the law requires it, then starts the ads SDK. */
    fun start(activity: Activity) {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        fun init() {
            if (started || !consent.canRequestAds()) return
            started = true
            val app = activity.applicationContext
            thread {
                MobileAds.initialize(app) {}
                android.os.Handler(app.mainLooper).post { ready = true }
            }
        }
        consent.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { init() } },
            { init() },
        )
        init()   // consent from an earlier launch
    }
}

/** One banner that survives list scrolling. */
@Composable
fun rememberBanner(): @Composable () -> Unit {
    val context = LocalContext.current
    val view = remember(context) {
        AdView(context).apply { adUnitId = BANNER_ID; setAdSize(AdSize.BANNER) }
    }
    LaunchedEffect(view, Ads.ready) { if (Ads.ready) view.loadAd(AdRequest.Builder().build()) }
    DisposableEffect(view) { onDispose { view.destroy() } }
    return {
        if (Ads.ready) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(factory = { view.also { (it.parent as? ViewGroup)?.removeView(it) } })
        }
    }
}
