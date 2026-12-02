package com.android.launcher3.popup

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AttributeSet
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.android.launcher3.DeviceProfile
import com.android.launcher3.R
import com.android.launcher3.data.wallpaper.Wallpaper
import com.android.launcher3.data.wallpaper.service.WallpaperService
import com.android.launcher3.util.Themes
import com.android.launcher3.views.ActivityContext
import com.android.launcher3.views.IconFrame
import java.io.File
import kotlin.math.max

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wallpaper history previews shown above the long-press options.
 *
 * The applied wallpaper is the expanded card, the rest are collapsed; touching a card animates
 * the expansion and tapping applies that wallpaper.
 */
class WallpaperCarouselView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val deviceProfile: DeviceProfile by lazy {
        (ActivityContext.lookupContext(context) as ActivityContext).deviceProfile
    }
    private var currentItemIndex = 0
    private val iconFrame = IconFrame(context).apply {
        setIcon(R.drawable.ic_tick)
        setBackgroundWithRadius(Themes.getColorAccent(context), 100F)
    }
    private val loadingView = ProgressBar(context).apply { isIndeterminate = true }

    private var scope = newScope()
    // Survives popup dismissal so the wallpaper apply can finish.
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var applyJob: Job? = null
    private var weightAnimator: ValueAnimator? = null

    init {
        orientation = HORIZONTAL
        addView(loadingView)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!scope.isActive) {
            scope = newScope()
        }
        observeWallpapers()
    }

    private fun observeWallpapers() {
        if (loadingView.parent == null && childCount == 0) {
            addView(loadingView)
        }
        loadingView.visibility = VISIBLE
        scope.launch {
            val wallpapers =
                withContext(Dispatchers.IO) {
                    try {
                        WallpaperService.INSTANCE.get(context.applicationContext)
                            .getTopWallpapers()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Unable to load wallpaper history", e)
                        emptyList()
                    }
                }

            if (!isAttachedToWindow) return@launch

            visibility = if (wallpapers.isEmpty()) GONE else VISIBLE
            if (wallpapers.isNotEmpty()) {
                displayWallpapers(wallpapers)
            } else {
                loadingView.visibility = GONE
            }
        }
    }

    private fun displayWallpapers(wallpapers: List<Wallpaper>) {
        weightAnimator?.cancel()
        removeAllViews()

        val appliedIndex = wallpapers.indexOfFirst { it.rank == 0 }.let { if (it >= 0) it else 0 }
        currentItemIndex = appliedIndex

        val margin = (resolveTotalWidth() * GAP_FRACTION).toInt()

        wallpapers.forEachIndexed { index, wallpaper ->
            val cardView = createCardView(index, margin, wallpaper)
            addView(cardView)
            // Add the preview view up front so a card is never an empty surface while (or if)
            // the bitmap fails to decode.
            val imageView = createImageView(cardView)
            loadWallpaperImage(wallpaper, imageView, cardView, index == currentItemIndex)
        }
        loadingView.visibility = GONE
    }

    private fun resolveTotalWidth(): Int =
        width.takeIf { it > 0 } ?: desiredWidth()

    private fun desiredWidth(): Int {
        val props = deviceProfile.deviceProperties
        val fraction = if (props.isLandscape || props.isPhone) 0.5 else 0.8
        return (props.widthPx * fraction).toInt()
    }

    private fun weightFor(index: Int, expandedIndex: Int): Float =
        if (index == expandedIndex) EXPANDED_WEIGHT else COLLAPSED_WEIGHT

    @SuppressLint("ClickableViewAccessibility")
    private fun createCardView(
        index: Int,
        margin: Int,
        wallpaper: Wallpaper,
    ): CardView {
        return CardView(context).apply {
            radius = Themes.getDialogCornerRadius(context) / 2
            // Neutral surface tint so a card still reads as a card if its preview is missing.
            setCardBackgroundColor(ColorUtils.setAlphaComponent(Themes.getColorAccent(context), 0x40))
            layoutParams = LayoutParams(
                0,
                LayoutParams.MATCH_PARENT,
                weightFor(index, currentItemIndex),
            ).apply { setMargins(if (index > 0) margin else 0, 0, 0, 0) }

            setOnTouchListener { _, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> animateExpansion(index)
                    MotionEvent.ACTION_CANCEL -> animateExpansion(currentItemIndex)
                }
                false
            }
            setOnClickListener {
                if (index == currentItemIndex) return@setOnClickListener
                val previousIndex = currentItemIndex
                currentItemIndex = index
                setWallpaper(wallpaper, this, previousIndex)
            }
        }
    }

    private fun createImageView(cardView: CardView): ImageView {
        return ImageView(context).apply {
            layoutParams =
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                )
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_deepshortcut_placeholder))
            alpha = 1f
            cardView.addView(this)
        }
    }

    private fun loadWallpaperImage(
        wallpaper: Wallpaper,
        imageView: ImageView,
        cardView: CardView,
        isCurrent: Boolean,
    ) {
        val path = wallpaper.imagePath
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodePreview(path) }
            // Note: `this` inside launch is the CoroutineScope, so compare against the view.
            if (!isAttachedToWindow || cardView.parent !== this@WallpaperCarouselView) return@launch
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap)
                imageView.alpha = 0f
                imageView.animate().alpha(1f).setDuration(200L).start()
            } else {
                Log.w(TAG, "No preview available for $path")
            }
            if (isCurrent) {
                addIconFrameToCenter(cardView)
            }
        }
    }

    private fun decodePreview(path: String): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            val target =
                max(
                        resources.displayMetrics.widthPixels,
                        resources.displayMetrics.heightPixels,
                    )
                    .coerceAtLeast(1)
            var sample = 1
            while (bounds.outWidth / sample > target || bounds.outHeight / sample > target) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.path, opts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unable to decode wallpaper preview", e)
            null
        }
    }

    private fun setWallpaper(wallpaper: Wallpaper, currentCardView: CardView, previousIndex: Int) {
        val spinner = createLoadingSpinner()

        (iconFrame.parent as? ViewGroup)?.removeView(iconFrame)
        currentCardView.addView(spinner)

        applyJob?.cancel()
        applyJob = persistScope.launch {
            val success =
                try {
                    WallpaperService.INSTANCE.get(context.applicationContext)
                        .applyWallpaper(wallpaper, WallpaperManager.getInstance(context))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Unable to apply wallpaper", e)
                    false
                }

            if (!isAttachedToWindow) return@launch
            currentCardView.removeView(spinner)

            if (success) {
                addIconFrameToCenter(currentCardView)
                observeWallpapers()
            } else {
                currentItemIndex = previousIndex
                animateExpansion(previousIndex)
                addIconFrameToCenter()
            }
        }
    }

    private fun createLoadingSpinner() = ProgressBar(context).apply {
        isIndeterminate = true
        layoutParams = FrameLayout.LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
        ).apply { gravity = Gravity.CENTER }
    }

    private fun addIconFrameToCenter(cardView: CardView? = getChildAt(currentItemIndex) as? CardView) {
        if (cardView == null) return
        (iconFrame.parent as? ViewGroup)?.removeView(iconFrame)
        cardView.addView(
            iconFrame,
            FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
            ).apply { gravity = Gravity.CENTER },
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = resolveSize(desiredWidth(), widthMeasureSpec)
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            heightMeasureSpec,
        )
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        weightAnimator?.cancel()
        scope.cancel()
        // Finish applying even if the menu closes; then release the independent scope.
        val applying = applyJob
        if (applying?.isActive == true) {
            applying.invokeOnCompletion { persistScope.cancel() }
        } else {
            persistScope.cancel()
        }
        removeAllViews()
    }

    private fun animateExpansion(newIndex: Int) {
        val cards = (0 until childCount).mapNotNull { getChildAt(it) as? CardView }
        if (cards.isEmpty()) return

        val from = cards.map { (it.layoutParams as LayoutParams).weight }
        val to = cards.indices.map { weightFor(it, newIndex) }
        if (from == to) return

        weightAnimator?.cancel()
        weightAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 300L
            addUpdateListener { animator ->
                val fraction = animator.animatedFraction
                cards.forEachIndexed { i, card ->
                    (card.layoutParams as LayoutParams).weight =
                        from[i] + (to[i] - from[i]) * fraction
                }
                requestLayout()
            }
            start()
        }
    }

    private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private companion object {
        const val TAG = "WallpaperCarouselView"
        const val GAP_FRACTION = 0.03
        const val EXPANDED_WEIGHT = 2.5f
        const val COLLAPSED_WEIGHT = 1f
    }
}
