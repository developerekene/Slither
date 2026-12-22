package com.devekene.neonsnake.ads

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.neonsnake.R
import com.devekene.neonsnake.SlitherApplication
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private val BannerSurfaceBg = Color(0xFFF8FAFC)
private val BannerHeaderBg = Color(0xFFE2E8F0)
private val BannerBorderColor = Color(0xFF64748B)
private val BannerLabelColor = Color(0xFF1E293B)
private val BannerBadgeColor = Color(0xFFB45309)

/**
 * Google Play Families-compliant Banner Ad bar.
 * Placed cleanly outside active gameplay areas with an explicit "ADVERTISEMENT" header bar,
 * neutral slate border distinct from app chrome, and generous vertical margins to prevent
 * inadvertent taps near bottom navigation controls.
 */
@Composable
fun BannerAdBar(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as? SlitherApplication
    val isAdsInitialized = app?.isAdsInitialized?.collectAsStateWithLifecycle()?.value ?: false
    if (!isAdsInitialized) return

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAdLoaded by remember { mutableStateOf(false) }

    val adView = remember {
        try {
            AdView(context).apply {
                adUnitId = AdConfig.BANNER_AD_UNIT_ID
                setAdSize(AdSize.BANNER)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isAdLoaded = true
                        Log.d(TAG, "Banner ad loaded.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isAdLoaded = false
                        Log.d(TAG, "Banner ad failed to load: ${error.message}")
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to initialize AdView: ${t.message}")
            null
        }
    }

    DisposableEffect(adView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView?.resume()
                Lifecycle.Event.ON_PAUSE -> adView?.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView?.destroy()
        }
    }

    if (adView == null) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = if (isAdLoaded) 6.dp else 0.dp,
                bottom = if (isAdLoaded) 10.dp else 0.dp
            )
            .testTag("banner_ad_container"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isAdLoaded) BannerSurfaceBg else Color.Transparent,
            border = if (isAdLoaded) BorderStroke(1.5.dp, BannerBorderColor) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isAdLoaded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BannerHeaderBg)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = BannerBadgeColor
                        ) {
                            Text(
                                text = stringResource(R.string.ad_badge_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.ad_section_header),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BannerLabelColor
                        )
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = BannerBorderColor.copy(alpha = 0.35f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isAdLoaded) 4.dp else 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private const val TAG = "BannerAdBar"
