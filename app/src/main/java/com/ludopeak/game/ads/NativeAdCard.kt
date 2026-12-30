package com.ludopeak.game.ads

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoController
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.ludopeak.game.BuildConfig

/**
 * Policy-compliant, theme-matched AdMob Native Ad card.
 * Always displays a clear "Ad" attribution badge and auto-collapses to 0.dp when offline,
 * in Compose previews, or when loading fails.
 */
@Composable
fun NativeAdCard(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    NativeAdCardInternal(
        isOnline = isOnline,
        showVideoMedia = false,
        startMuted = true,
        testTagName = "native_ad_card",
        modifier = modifier,
    )
}

/**
 * Policy-compliant AdMob Native Video Ad card configured to start muted.
 * Displays a 16:9 MediaView (>= 120.dp height per AdMob video requirements), clear "Ad" badge,
 * icon, headline, body, and CTA button. Auto-collapses when offline, in previews, or on failure.
 */
@Composable
fun NativeVideoAdCard(
    isOnline: Boolean,
    startMuted: Boolean = true,
    modifier: Modifier = Modifier,
) {
    NativeAdCardInternal(
        isOnline = isOnline,
        showVideoMedia = true,
        startMuted = startMuted,
        testTagName = "native_video_ad_card",
        modifier = modifier,
    )
}

@Composable
private fun NativeAdCardInternal(
    isOnline: Boolean,
    showVideoMedia: Boolean,
    startMuted: Boolean,
    testTagName: String,
    modifier: Modifier = Modifier,
) {
    if (!isOnline || LocalInspectionMode.current) return

    val context = LocalContext.current
    var loadedAd by remember { mutableStateOf<NativeAd?>(null) }

    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.toArgb()
    val outlineColor = MaterialTheme.colorScheme.outline.toArgb()
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()

    DisposableEffect(context, isOnline, showVideoMedia, startMuted) {
        var activeAd: NativeAd? = null
        var disposed = false
        try {
            val builder = AdLoader.Builder(context, BuildConfig.ADMOB_NATIVE_UNIT_ID)
                .forNativeAd { ad ->
                    if (disposed) {
                        ad.destroy()
                    } else {
                        if (showVideoMedia && startMuted) {
                            runCatching {
                                val vc = ad.mediaContent?.videoController
                                if (vc != null && vc.hasVideoContent()) {
                                    vc.mute(true)
                                }
                            }
                        }
                        activeAd?.destroy()
                        activeAd = ad
                        loadedAd = ad
                    }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        if (!disposed) {
                            loadedAd = null
                        }
                        Log.d("LudoNativeAd", "Native ad failed to load: ${error.message}")
                    }
                })

            if (showVideoMedia) {
                val videoOptions = VideoOptions.Builder()
                    .setStartMuted(startMuted)
                    .setCustomControlsRequested(false)
                    .build()
                val adOptions = NativeAdOptions.Builder()
                    .setMediaAspectRatio(NativeAdOptions.NATIVE_MEDIA_ASPECT_RATIO_LANDSCAPE)
                    .setVideoOptions(videoOptions)
                    .build()
                builder.withNativeAdOptions(adOptions)
            }

            builder.build().loadAd(AdRequest.Builder().build())
        } catch (t: Throwable) {
            Log.w("LudoNativeAd", "Native ad load skipped: ${t.message}")
        }

        onDispose {
            disposed = true
            activeAd?.destroy()
            activeAd = null
            loadedAd = null
        }
    }

    val nativeAd = loadedAd ?: return

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .testTag(testTagName),
        factory = { ctx ->
            fun dp(value: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                ctx.resources.displayMetrics,
            ).toInt()

            val adView = NativeAdView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }

            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(18).toFloat()
                    setColor(surfaceColor)
                    setStroke(dp(1), outlineColor)
                }
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }

            val headerRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val iconView = ImageView(ctx).apply {
                id = View.generateViewId()
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                    marginEnd = dp(10)
                }
            }

            val textColumn = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val badgeAndTitle = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val adBadge = TextView(ctx).apply {
                text = "Ad"
                textSize = 10f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(AndroidColor.parseColor("#281A00"))
                setPadding(dp(5), dp(1), dp(5), dp(1))
                background = GradientDrawable().apply {
                    cornerRadius = dp(4).toFloat()
                    setColor(AndroidColor.parseColor("#FFD54F"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = dp(6) }
            }

            val headlineView = TextView(ctx).apply {
                id = View.generateViewId()
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(onSurfaceColor)
                maxLines = 1
            }

            val bodyView = TextView(ctx).apply {
                id = View.generateViewId()
                textSize = 12f
                setTextColor(onSurfaceVariantColor)
                maxLines = 2
            }

            badgeAndTitle.addView(adBadge)
            badgeAndTitle.addView(headlineView)
            textColumn.addView(badgeAndTitle)
            textColumn.addView(bodyView)

            headerRow.addView(iconView)
            headerRow.addView(textColumn)

            root.addView(headerRow)

            if (showVideoMedia) {
                val mediaView = MediaView(ctx).apply {
                    id = View.generateViewId()
                    setImageScaleType(ImageView.ScaleType.CENTER_CROP)
                    background = GradientDrawable().apply {
                        cornerRadius = dp(12).toFloat()
                        setColor(AndroidColor.parseColor("#11131C"))
                    }
                    clipToOutline = true
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(196),
                    ).apply {
                        topMargin = dp(10)
                    }
                }
                root.addView(mediaView)
                adView.mediaView = mediaView
            }

            val ctaButton = Button(ctx).apply {
                id = View.generateViewId()
                textSize = 13f
                isAllCaps = false
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(AndroidColor.parseColor("#281A00"))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(primaryColor)
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(48),
                ).apply {
                    topMargin = dp(10)
                }
            }

            root.addView(ctaButton)
            adView.addView(root)

            adView.iconView = iconView
            adView.headlineView = headlineView
            adView.bodyView = bodyView
            adView.callToActionView = ctaButton

            adView
        },
        update = { adView ->
            val iconView = adView.iconView as? ImageView
            val headlineView = adView.headlineView as? TextView
            val bodyView = adView.bodyView as? TextView
            val ctaButton = adView.callToActionView as? Button

            headlineView?.text = nativeAd.headline
            if (nativeAd.body.isNullOrBlank()) {
                bodyView?.visibility = View.GONE
            } else {
                bodyView?.visibility = View.VISIBLE
                bodyView?.text = nativeAd.body
            }

            val iconDrawable = nativeAd.icon?.drawable
            if (iconDrawable != null) {
                iconView?.visibility = View.VISIBLE
                iconView?.setImageDrawable(iconDrawable)
            } else {
                iconView?.visibility = View.GONE
            }

            if (showVideoMedia) {
                val mediaView = adView.mediaView
                val mediaContent = nativeAd.mediaContent
                if (mediaView != null && mediaContent != null) {
                    mediaView.visibility = View.VISIBLE
                    mediaView.mediaContent = mediaContent
                    if (startMuted) {
                        runCatching {
                            val vc = mediaContent.videoController
                            if (vc.hasVideoContent()) {
                                vc.mute(true)
                                vc.videoLifecycleCallbacks = object : VideoController.VideoLifecycleCallbacks() {
                                    override fun onVideoStart() {
                                        runCatching { vc.mute(true) }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    mediaView?.visibility = View.GONE
                }
            }

            if (nativeAd.callToAction.isNullOrBlank()) {
                ctaButton?.visibility = View.GONE
            } else {
                ctaButton?.visibility = View.VISIBLE
                ctaButton?.text = nativeAd.callToAction
            }

            adView.setNativeAd(nativeAd)
        },
    )
}
