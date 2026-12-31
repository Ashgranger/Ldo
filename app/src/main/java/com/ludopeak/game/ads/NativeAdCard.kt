package com.ludopeak.game.ads

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.util.Locale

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
 * Adaptive Opera-style AdMob Native Video Ad card configured to start muted.
 * - Portrait / square ads: 2-column split card (full-bleed video left; icon, title, rating/store, pill Install CTA right).
 * - Landscape ads: full-bleed edge-to-edge rounded media with dynamic aspect-ratio height and slim single-row footer.
 * Always keeps AdChoices top-right, clear "Ad" badge, muted video playback, and auto-collapses when offline or unavailable.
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
    val outlineCompose = MaterialTheme.colorScheme.outline
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val ctaBlueColor = AndroidColor.parseColor("#1A73E8")
    val ctaTextColor = AndroidColor.WHITE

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
                    .setMediaAspectRatio(NativeAdOptions.NATIVE_MEDIA_ASPECT_RATIO_ANY)
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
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
    val cardShape = RoundedCornerShape(16.dp)

    if (showVideoMedia) {
        val rawAspect = remember(nativeAd) {
            runCatching { nativeAd.mediaContent?.aspectRatio ?: 0f }.getOrDefault(0f)
        }
        val isSplitPortrait = rawAspect > 0f && rawAspect < 1.15f

        key(nativeAd, isSplitPortrait) {
            AndroidView(
                modifier = modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clip(cardShape)
                    .border(1.dp, outlineCompose.copy(alpha = 0.65f), cardShape)
                    .testTag(testTagName),
                factory = { ctx ->
                    fun dp(value: Int): Int = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        value.toFloat(),
                        ctx.resources.displayMetrics,
                    ).toInt()

                    if (isSplitPortrait) {
                        // ── Split 2-column Opera-style layout (portrait & square creatives) ──
                        val adView = NativeAdView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                            setBackgroundColor(surfaceColor)
                        }

                        val row = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            setPadding(0, 0, 0, 0)
                            setBackgroundColor(surfaceColor)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(248),
                            )
                        }

                        val mediaFrame = FrameLayout(ctx).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                1f,
                            )
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                        }

                        val mediaView = MediaView(ctx).apply {
                            id = View.generateViewId()
                            setImageScaleType(ImageView.ScaleType.CENTER_CROP)
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                        mediaFrame.addView(mediaView)
                        row.addView(mediaFrame)
                        adView.mediaView = mediaView

                        val infoPanel = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(14), dp(12), dp(14), dp(12))
                            layoutParams = LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                1f,
                            )
                        }

                        // Top-left "Ad" badge (leaves top-right completely clear for AdChoices (i))
                        val adBadge = TextView(ctx).apply {
                            text = "Ad"
                            textSize = 9.5f
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(AndroidColor.parseColor("#281A00"))
                            setPadding(dp(6), dp(1), dp(6), dp(1))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(4).toFloat()
                                setColor(AndroidColor.parseColor("#FFD54F"))
                            }
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { bottomMargin = dp(10) }
                        }

                        val iconView = ImageView(ctx).apply {
                            id = View.generateViewId()
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = GradientDrawable().apply {
                                cornerRadius = dp(12).toFloat()
                                setColor(AndroidColor.TRANSPARENT)
                            }
                            clipToOutline = true
                            elevation = dp(3).toFloat()
                            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)).apply {
                                bottomMargin = dp(10)
                            }
                        }

                        val headlineView = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 15.5f
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(onSurfaceColor)
                            maxLines = 2
                            ellipsize = TextUtils.TruncateAt.END
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                        }

                        val metaRow = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { topMargin = dp(4) }
                        }

                        val starRatingView = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 12f
                            setTextColor(onSurfaceVariantColor)
                            maxLines = 1
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { marginEnd = dp(8) }
                        }

                        val storeView = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 12f
                            setTextColor(onSurfaceVariantColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        }

                        metaRow.addView(starRatingView)
                        metaRow.addView(storeView)

                        val bodyView = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 11.5f
                            setTextColor(onSurfaceVariantColor)
                            maxLines = 2
                            ellipsize = TextUtils.TruncateAt.END
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { topMargin = dp(4) }
                        }

                        val flexSpacer = View(ctx).apply {
                            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
                        }

                        val pillDrawable = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(ctaBlueColor)
                        }
                        val ctaButton = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 13.5f
                            gravity = Gravity.CENTER
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(ctaTextColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            isClickable = true
                            isFocusable = true
                            minHeight = dp(48)
                            minimumHeight = dp(48)
                            setPadding(dp(18), 0, dp(18), 0)
                            background = InsetDrawable(pillDrawable, 0, dp(4), 0, dp(4))
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(48),
                            )
                        }

                        infoPanel.addView(adBadge)
                        infoPanel.addView(iconView)
                        infoPanel.addView(headlineView)
                        infoPanel.addView(metaRow)
                        infoPanel.addView(bodyView)
                        infoPanel.addView(flexSpacer)
                        infoPanel.addView(ctaButton)
                        row.addView(infoPanel)
                        adView.addView(row)

                        adView.iconView = iconView
                        adView.headlineView = headlineView
                        adView.starRatingView = starRatingView
                        adView.storeView = storeView
                        adView.bodyView = bodyView
                        adView.callToActionView = ctaButton
                        adView
                    } else {
                        // ── Full-bleed landscape Opera-style layout ──
                        val adView = NativeAdView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                            setBackgroundColor(surfaceColor)
                        }

                        val root = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(0, 0, 0, 0)
                            setBackgroundColor(surfaceColor)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                        }

                        val mediaFrame = FrameLayout(ctx).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                        }

                        val mediaView = MediaView(ctx).apply {
                            id = View.generateViewId()
                            setImageScaleType(ImageView.ScaleType.CENTER_CROP)
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(200),
                            )
                        }
                        mediaFrame.addView(mediaView)
                        root.addView(mediaFrame)
                        adView.mediaView = mediaView

                        val footerRow = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(12), dp(8), dp(12), dp(8))
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            )
                        }

                        val iconView = ImageView(ctx).apply {
                            id = View.generateViewId()
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = GradientDrawable().apply {
                                cornerRadius = dp(9).toFloat()
                                setColor(AndroidColor.TRANSPARENT)
                            }
                            clipToOutline = true
                            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                                marginEnd = dp(10)
                            }
                        }

                        val textColumn = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                                marginEnd = dp(10)
                            }
                        }

                        val badgeAndTitle = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                        }

                        val adBadge = TextView(ctx).apply {
                            text = "Ad"
                            textSize = 9.5f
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
                            textSize = 13.5f
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(onSurfaceColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        }

                        val bodyView = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 11.5f
                            setTextColor(onSurfaceVariantColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { topMargin = dp(1) }
                        }

                        badgeAndTitle.addView(adBadge)
                        badgeAndTitle.addView(headlineView)
                        textColumn.addView(badgeAndTitle)
                        textColumn.addView(bodyView)

                        val pillDrawable = GradientDrawable().apply {
                            cornerRadius = dp(999).toFloat()
                            setColor(ctaBlueColor)
                        }
                        val ctaButton = TextView(ctx).apply {
                            id = View.generateViewId()
                            textSize = 12.5f
                            gravity = Gravity.CENTER
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(ctaTextColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            isClickable = true
                            isFocusable = true
                            minWidth = dp(78)
                            minimumWidth = dp(78)
                            minHeight = dp(48)
                            minimumHeight = dp(48)
                            setPadding(dp(16), 0, dp(16), 0)
                            background = InsetDrawable(pillDrawable, 0, dp(6), 0, dp(6))
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                dp(48),
                            )
                        }

                        footerRow.addView(iconView)
                        footerRow.addView(textColumn)
                        footerRow.addView(ctaButton)
                        root.addView(footerRow)
                        adView.addView(root)

                        adView.iconView = iconView
                        adView.headlineView = headlineView
                        adView.bodyView = bodyView
                        adView.callToActionView = ctaButton
                        adView
                    }
                },
                update = { adView ->
                    fun dp(value: Int): Int = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        value.toFloat(),
                        adView.resources.displayMetrics,
                    ).toInt()

                    val iconView = adView.iconView as? ImageView
                    val headlineView = adView.headlineView as? TextView
                    val bodyView = adView.bodyView as? TextView
                    val starRatingView = adView.starRatingView as? TextView
                    val storeView = adView.storeView as? TextView
                    val ctaButton = adView.callToActionView as? TextView
                    val mediaView = adView.mediaView

                    headlineView?.text = nativeAd.headline

                    val iconDrawable = nativeAd.icon?.drawable
                    if (iconDrawable != null) {
                        iconView?.visibility = View.VISIBLE
                        iconView?.setImageDrawable(iconDrawable)
                    } else {
                        iconView?.visibility = View.GONE
                    }

                    if (isSplitPortrait) {
                        val rating = nativeAd.starRating
                        val hasRating = rating != null && rating > 0.0
                        if (hasRating) {
                            starRatingView?.visibility = View.VISIBLE
                            starRatingView?.text = String.format(Locale.US, "%.1f ★", rating)
                        } else {
                            starRatingView?.visibility = View.GONE
                        }

                        val store = nativeAd.store
                        val hasStore = !store.isNullOrBlank()
                        if (hasStore) {
                            storeView?.visibility = View.VISIBLE
                            storeView?.text = store
                        } else {
                            storeView?.visibility = View.GONE
                        }

                        // Show body copy only when rating & store aren't both shown, keeping the right panel airy
                        if (!hasRating && !hasStore && !nativeAd.body.isNullOrBlank()) {
                            bodyView?.visibility = View.VISIBLE
                            bodyView?.text = nativeAd.body
                        } else {
                            bodyView?.visibility = View.GONE
                        }
                    } else {
                        if (nativeAd.body.isNullOrBlank()) {
                            bodyView?.visibility = View.GONE
                        } else {
                            bodyView?.visibility = View.VISIBLE
                            bodyView?.text = nativeAd.body
                        }
                    }

                    val mediaContent = nativeAd.mediaContent
                    if (mediaView != null && mediaContent != null) {
                        mediaView.visibility = View.VISIBLE
                        mediaView.mediaContent = mediaContent

                        if (isSplitPortrait) {
                            // Keep split card height nicely matched to half-width creative without letterbox bars
                            val splitRow = mediaView.parent?.parent as? View
                            val applySplitHeight: (Int) -> Unit = { totalWidthPx ->
                                if (totalWidthPx > 0 && splitRow != null) {
                                    val halfW = totalWidthPx / 2f
                                    val safeRatio = rawAspect.coerceIn(0.56f, 1.15f)
                                    val targetH = (halfW / safeRatio).toInt().coerceIn(dp(196), dp(290))
                                    val lp = splitRow.layoutParams
                                    if (lp != null && lp.height != targetH) {
                                        lp.height = targetH
                                        splitRow.layoutParams = lp
                                    }
                                }
                            }
                            if (splitRow != null && splitRow.width > 0) {
                                applySplitHeight(splitRow.width)
                            } else {
                                splitRow?.post { applySplitHeight(splitRow.width) }
                            }
                        } else {
                            val safeRatio = if (rawAspect > 0f) rawAspect.coerceIn(1.25f, 2.2f) else (16f / 9f)
                            val applyAspectHeight: (Int) -> Unit = { widthPx ->
                                if (widthPx > 0) {
                                    val targetH = (widthPx / safeRatio).toInt().coerceAtLeast(dp(120))
                                    val lp = mediaView.layoutParams
                                    if (lp != null && lp.height != targetH) {
                                        lp.height = targetH
                                        mediaView.layoutParams = lp
                                    }
                                }
                            }
                            if (mediaView.width > 0) {
                                applyAspectHeight(mediaView.width)
                            } else {
                                mediaView.post { applyAspectHeight(mediaView.width) }
                            }
                            val prevListener = mediaView.tag as? View.OnLayoutChangeListener
                            if (prevListener != null) {
                                mediaView.removeOnLayoutChangeListener(prevListener)
                            }
                            val layoutListener = View.OnLayoutChangeListener { v, left, _, right, _, oldLeft, _, oldRight, _ ->
                                val newW = right - left
                                val oldW = oldRight - oldLeft
                                if (newW > 0 && newW != oldW) {
                                    v.post { applyAspectHeight(newW) }
                                }
                            }
                            mediaView.tag = layoutListener
                            mediaView.addOnLayoutChangeListener(layoutListener)
                        }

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
        return
    }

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

            val pillDrawable = GradientDrawable().apply {
                cornerRadius = dp(999).toFloat()
                setColor(ctaBlueColor)
            }
            val ctaButton = TextView(ctx).apply {
                id = View.generateViewId()
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ctaTextColor)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                isClickable = true
                isFocusable = true
                minHeight = dp(48)
                minimumHeight = dp(48)
                setPadding(dp(20), 0, dp(20), 0)
                background = InsetDrawable(pillDrawable, 0, dp(4), 0, dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(48),
                ).apply {
                    topMargin = dp(8)
                }
            }

            root.addView(headerRow)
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
            val ctaButton = adView.callToActionView as? TextView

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
