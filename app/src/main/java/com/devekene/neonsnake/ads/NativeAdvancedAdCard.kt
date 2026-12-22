package com.devekene.neonsnake.ads

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.neonsnake.R
import com.devekene.neonsnake.SlitherApplication
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

private val AdContainerBg = Color(0xFFF8FAFC)
private val AdHeaderBg = Color(0xFFE2E8F0)
private val AdBorderColor = Color(0xFF64748B)
private val AdLabelColor = Color(0xFF1E293B)
private val AdBadgeColor = Color(0xFFB45309)

/**
 * Google Play Families-compliant Native Advanced Ad card.
 * Visually isolated from app content using neutral slate styling, a prominent
 * "ADVERTISEMENT" header bar, high-contrast "AD" attribution badge, and generous margins
 * so children and all users clearly recognize it as third-party advertising.
 */
@Composable
fun NativeAdvancedAdCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as? SlitherApplication
    val isAdsInitialized = app?.isAdsInitialized?.collectAsStateWithLifecycle()?.value ?: false
    if (!isAdsInitialized) return

    var loadedNativeAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(context) {
        var isDisposed = false
        try {
            val adLoader = AdLoader.Builder(context, AdConfig.NATIVE_ADVANCED_AD_UNIT_ID)
                .forNativeAd { nativeAd ->
                    if (isDisposed) {
                        nativeAd.destroy()
                        return@forNativeAd
                    }
                    loadedNativeAd?.destroy()
                    loadedNativeAd = nativeAd
                    Log.d(TAG, "Native Advanced ad loaded.")
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.d(TAG, "Native Advanced ad failed to load: ${adError.message}")
                    }
                })
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()

            adLoader.loadAd(AdRequest.Builder().build())
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to request Native Advanced ad: ${t.message}")
        }

        onDispose {
            isDisposed = true
            loadedNativeAd?.destroy()
            loadedNativeAd = null
        }
    }

    val nativeAd = loadedNativeAd ?: return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(thickness = 1.dp, color = AdBorderColor.copy(alpha = 0.4f))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AdContainerBg),
            border = BorderStroke(2.dp, AdBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("native_advanced_ad_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AdHeaderBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AdBadgeColor
                        ) {
                            Text(
                                text = stringResource(R.string.ad_badge_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.ad_section_header),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdLabelColor
                        )
                    }
                    Text(
                        text = stringResource(R.string.ad_sponsored_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdBorderColor
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = AdBorderColor.copy(alpha = 0.35f))

                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        LayoutInflater.from(ctx).inflate(R.layout.native_ad_card, null) as NativeAdView
                    },
                    update = { adView ->
                        populateNativeAdView(nativeAd, adView)
                    }
                )
            }
        }
    }
}

private fun populateNativeAdView(nativeAd: NativeAd, adView: NativeAdView) {
    val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
    val bodyView = adView.findViewById<TextView>(R.id.ad_body)
    val callToActionView = adView.findViewById<Button>(R.id.ad_call_to_action)
    val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
    val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
    val starRatingView = adView.findViewById<RatingBar>(R.id.ad_stars)
    val mediaView = adView.findViewById<MediaView>(R.id.ad_media)

    adView.headlineView = headlineView
    adView.bodyView = bodyView
    adView.callToActionView = callToActionView
    adView.iconView = iconView
    adView.advertiserView = advertiserView
    adView.starRatingView = starRatingView
    adView.mediaView = mediaView

    headlineView.text = nativeAd.headline

    if (nativeAd.body.isNullOrBlank()) {
        bodyView.visibility = View.GONE
    } else {
        bodyView.visibility = View.VISIBLE
        bodyView.text = nativeAd.body
    }

    if (nativeAd.callToAction.isNullOrBlank()) {
        callToActionView.visibility = View.GONE
    } else {
        callToActionView.visibility = View.VISIBLE
        callToActionView.text = nativeAd.callToAction
    }

    val icon = nativeAd.icon
    if (icon == null) {
        iconView.visibility = View.GONE
    } else {
        iconView.setImageDrawable(icon.drawable)
        iconView.visibility = View.VISIBLE
    }

    if (nativeAd.advertiser.isNullOrBlank()) {
        advertiserView.visibility = View.GONE
    } else {
        advertiserView.visibility = View.VISIBLE
        advertiserView.text = nativeAd.advertiser
    }

    val stars = nativeAd.starRating
    if (stars == null) {
        starRatingView.visibility = View.GONE
    } else {
        starRatingView.rating = stars.toFloat()
        starRatingView.visibility = View.VISIBLE
    }

    val mediaContent = nativeAd.mediaContent
    if (mediaContent != null) {
        mediaView.mediaContent = mediaContent
        mediaView.visibility = View.VISIBLE
    } else {
        mediaView.visibility = View.GONE
    }

    adView.setNativeAd(nativeAd)
}

private const val TAG = "NativeAdvancedAdCard"
