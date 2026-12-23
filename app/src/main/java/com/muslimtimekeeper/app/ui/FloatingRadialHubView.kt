package com.muslimtimekeeper.app.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class RadialActionItem(
    val id: String,
    val icon: String,
    val labelAr: String,
    val labelEn: String,
    val accentHex: String,
    val children: List<RadialActionItem> = emptyList()
)

class FloatingRadialHubView(
    context: Context,
    private val isArabic: Boolean,
    private val seasonTheme: String,
    private val isDarkMode: Boolean,
    private val rootItems: List<RadialActionItem>,
    private val onLeafSelected: (RadialActionItem) -> Unit,
    private val onCenterExamClick: (() -> Unit)? = null
) : FrameLayout(context) {

    private val d = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * d).toInt()
    private fun dpf(v: Float): Float = v * d

    private val isRamadan = (seasonTheme == "RAMADAN")
    private val isEid = (seasonTheme == "EID")
    private val ringAccent = when {
        isRamadan -> Color.parseColor("#F5D061")
        isEid -> Color.parseColor("#34D399")
        else -> Color.parseColor("#D4AF37")
    }

    private var isExpanded = false
    private var activeParent: RadialActionItem? = null
    private val orbViews = mutableListOf<View>()

    // Dimmed backdrop scrim (only visible when expanded)
    private val scrimView = View(context).apply {
        setBackgroundColor(Color.parseColor("#9904140F"))
        alpha = 0f
        visibility = View.GONE
        isClickable = true
        setOnClickListener { collapseMenu() }
    }

    // Subtle frosted outer ring drawn around the expanded radial menu (matching video)
    private val radialHaloView = object : View(context) {
        private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpf(1.6f)
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val outerR = minOf(cx, cy) - dpf(4f)
            haloPaint.shader = RadialGradient(
                cx, cy, outerR,
                intArrayOf(
                    Color.argb(42, Color.red(ringAccent), Color.green(ringAccent), Color.blue(ringAccent)),
                    Color.argb(26, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, outerR, haloPaint)
            strokePaint.color = Color.argb(95, Color.red(ringAccent), Color.green(ringAccent), Color.blue(ringAccent))
            canvas.drawCircle(cx, cy, outerR * 0.78f, strokePaint)
        }
    }.apply {
        alpha = 0f
        scaleX = 0.25f
        scaleY = 0.25f
        visibility = View.GONE
    }

    // Header pill shown above the expanded ring (displays active section name or Quick Access)
    private val sectionHeaderTv = TextView(context).apply {
        textSize = 14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor("#F3E5AB"))
        gravity = Gravity.CENTER
        setPadding(dp(18), dp(8), dp(18), dp(8))
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#EE06382B"))
            cornerRadius = dpf(20f)
            setStroke(dp(1), Color.argb(140, Color.red(ringAccent), Color.green(ringAccent), Color.blue(ringAccent)))
        }
        alpha = 0f
        visibility = View.GONE
    }

    // Center hub container (floating orb when collapsed -> center ✕ / ↩ button when expanded)
    private val centerOrbContainer = FrameLayout(context)
    private val outerPulseRing = View(context).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(48, Color.red(ringAccent), Color.green(ringAccent), Color.blue(ringAccent)))
            setStroke(dp(1), Color.argb(120, Color.red(ringAccent), Color.green(ringAccent), Color.blue(ringAccent)))
        }
    }
    private val centerOrbBtn = TextView(context).apply {
        text = "✦"
        textSize = 22f
        setTextColor(Color.parseColor("#F3E5AB"))
        gravity = Gravity.CENTER
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#06382B"), Color.parseColor("#0C5944"))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(2), Color.parseColor("#D4AF37"))
        }
        elevation = dpf(8f)
    }

    private var pulseAnim: ValueAnimator? = null

    // Draggable position state (collapsed floating orb)
    private var restingX = -1f
    private var restingY = -1f
    private var downRawX = 0f
    private var downRawY = 0f
    private var startOrbX = 0f
    private var startOrbY = 0f
    private var isDragging = false

    init {
        clipChildren = false
        clipToPadding = false

        // 1. Dimmed backdrop scrim
        addView(scrimView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // 2. Frosted radial halo ring (centered)
        val haloSize = dp(296)
        addView(radialHaloView, LayoutParams(haloSize, haloSize, Gravity.CENTER))

        // 3. Section header pill (above center ring)
        addView(sectionHeaderTv, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            bottomMargin = dp(330)
        })

        // 4. Floating draggable center hub orb
        val containerSize = dp(74)
        centerOrbContainer.apply {
            clipChildren = false
            addView(outerPulseRing, LayoutParams(containerSize, containerSize, Gravity.CENTER))
            addView(centerOrbBtn, LayoutParams(dp(56), dp(56), Gravity.CENTER))
        }
        addView(centerOrbContainer, LayoutParams(containerSize, containerSize))

        setupTouchAndDrag()
        startSubtlePulse()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val w = right - left
        val h = bottom - top
        if (w > 0 && h > 0 && restingX < 0f && !isExpanded) {
            // Default resting spot: bottom-end (left side in RTL, right side in LTR) safely above the bottom nav bar
            restingX = if (isArabic) dp(14).toFloat() else (w - centerOrbContainer.width - dp(14)).toFloat()
            restingY = (h - centerOrbContainer.height - dp(92)).toFloat().coerceAtLeast(dp(100).toFloat())
            centerOrbContainer.x = restingX
            centerOrbContainer.y = restingY
        }
    }

    private fun startSubtlePulse() {
        pulseAnim?.cancel()
        pulseAnim = ValueAnimator.ofFloat(0.92f, 1.08f).apply {
            duration = 1600L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                val v = it.animatedValue as Float
                outerPulseRing.scaleX = v
                outerPulseRing.scaleY = v
                outerPulseRing.alpha = if (isExpanded) 0.45f else (1.2f - v).coerceIn(0.3f, 0.85f)
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        pulseAnim?.cancel()
        super.onDetachedFromWindow()
    }

    private fun setupTouchAndDrag() {
        centerOrbContainer.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    startOrbX = centerOrbContainer.x
                    startOrbY = centerOrbContainer.y
                    isDragging = false
                    centerOrbBtn.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90L).start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!isExpanded) {
                        val dx = ev.rawX - downRawX
                        val dy = ev.rawY - downRawY
                        if (hypot(dx.toDouble(), dy.toDouble()) > dp(10)) {
                            isDragging = true
                        }
                        if (isDragging) {
                            val maxX = (width - centerOrbContainer.width - dp(6)).toFloat().coerceAtLeast(0f)
                            val maxY = (height - centerOrbContainer.height - dp(84)).toFloat().coerceAtLeast(dp(64).toFloat())
                            centerOrbContainer.x = (startOrbX + dx).coerceIn(dp(6).toFloat(), maxX)
                            centerOrbContainer.y = (startOrbY + dy).coerceIn(dp(64).toFloat(), maxY)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    centerOrbBtn.animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
                    if (isDragging && !isExpanded) {
                        // Snap horizontally to nearest screen edge so it stays tidy!
                        val mid = width / 2f
                        val snapX = if (centerOrbContainer.x + centerOrbContainer.width / 2f < mid) {
                            dp(12).toFloat()
                        } else {
                            (width - centerOrbContainer.width - dp(12)).toFloat()
                        }
                        restingX = snapX
                        restingY = centerOrbContainer.y
                        centerOrbContainer.animate().x(snapX).setDuration(220L).setInterpolator(OvershootInterpolator(1.1f)).start()
                    } else if (ev.actionMasked == MotionEvent.ACTION_UP) {
                        onCenterHubTapped()
                    }
                    isDragging = false
                    true
                }
                else -> false
            }
        }
    }

    private fun onCenterHubTapped() {
        if (!isExpanded) {
            expandMenu(null)
        } else if (activeParent != null) {
            // Go back from Level 2 to Level 1 with smooth morph
            switchRadialItems(null)
        } else {
            collapseMenu()
            if (onCenterExamClick != null) {
                onCenterExamClick.invoke()
            }
        }
    }

    fun isMenuOpen(): Boolean = isExpanded

    fun collapseMenu() {
        if (!isExpanded) return
        isExpanded = false
        activeParent = null

        val cx = (width - centerOrbContainer.width) / 2f
        val cy = (height - centerOrbContainer.height) / 2f

        // Collapse all orbs back into the center (Always-on 60fps SmoothFrameAnim)
        val oldOrbs = orbViews.toList()
        orbViews.clear()
        for (v in oldOrbs) {
            val sx = v.translationX; val sy = v.translationY
            val sSc = v.scaleX; val sAl = v.alpha
            SmoothFrameAnim.run(v, 210L, onUpdate = { raw ->
                val e = SmoothFrameAnim.easeInCubic(raw)
                v.translationX = sx * (1f - e)
                v.translationY = sy * (1f - e)
                val sc = sSc + (0.15f - sSc) * e
                v.scaleX = sc; v.scaleY = sc
                v.alpha = sAl * (1f - e)
            }, onEnd = { removeView(v) })
        }

        // Fade out scrim, halo, header smoothly
        val sScrim = scrimView.alpha
        SmoothFrameAnim.run(scrimView, 220L, onUpdate = { raw ->
            scrimView.alpha = sScrim * (1f - SmoothFrameAnim.easeOutCubic(raw))
        }, onEnd = { scrimView.visibility = View.GONE })

        val sHaloA = radialHaloView.alpha; val sHaloS = radialHaloView.scaleX
        SmoothFrameAnim.run(radialHaloView, 220L, onUpdate = { raw ->
            val e = SmoothFrameAnim.easeOutCubic(raw)
            radialHaloView.alpha = sHaloA * (1f - e)
            val sc = sHaloS + (0.25f - sHaloS) * e
            radialHaloView.scaleX = sc; radialHaloView.scaleY = sc
        }, onEnd = { radialHaloView.visibility = View.GONE })

        val sHdrA = sectionHeaderTv.alpha
        SmoothFrameAnim.run(sectionHeaderTv, 180L, onUpdate = { raw ->
            sectionHeaderTv.alpha = sHdrA * (1f - SmoothFrameAnim.easeOutCubic(raw))
        }, onEnd = { sectionHeaderTv.visibility = View.GONE })

        // Morph center button back to ✦ and glide back to resting spot
        centerOrbBtn.rotation = 0f
        centerOrbBtn.text = "✦"
        centerOrbBtn.textSize = 22f
        val startX = centerOrbContainer.x; val startY = centerOrbContainer.y
        val endX = if (restingX >= 0f) restingX else cx
        val endY = if (restingY >= 0f) restingY else cy
        SmoothFrameAnim.run(centerOrbContainer, 280L, onUpdate = { raw ->
            val e = SmoothFrameAnim.easeOutCubic(raw)
            centerOrbContainer.x = startX + (endX - startX) * e
            centerOrbContainer.y = startY + (endY - startY) * e
        })
    }

    private fun expandMenu(parent: RadialActionItem?) {
        isExpanded = true
        activeParent = parent

        val cx = (width - centerOrbContainer.width) / 2f
        val cy = (height - centerOrbContainer.height) / 2f

        // Show scrim + frosted halo ring (Always-on 60fps SmoothFrameAnim)
        scrimView.visibility = View.VISIBLE
        scrimView.alpha = 0f
        SmoothFrameAnim.run(scrimView, 220L, onUpdate = { raw ->
            scrimView.alpha = SmoothFrameAnim.easeOutCubic(raw)
        })

        radialHaloView.visibility = View.VISIBLE
        radialHaloView.alpha = 0f; radialHaloView.scaleX = 0.25f; radialHaloView.scaleY = 0.25f
        SmoothFrameAnim.run(radialHaloView, 300L, onUpdate = { raw ->
            val e = SmoothFrameAnim.easeOutBack(raw, 1.1f)
            radialHaloView.alpha = SmoothFrameAnim.easeOutCubic(raw)
            val sc = 0.25f + 0.75f * e
            radialHaloView.scaleX = sc; radialHaloView.scaleY = sc
        })

        // Glide center button to middle of screen smoothly
        centerOrbContainer.bringToFront()
        val sX = centerOrbContainer.x; val sY = centerOrbContainer.y
        SmoothFrameAnim.run(centerOrbContainer, 270L, onUpdate = { raw ->
            val e = SmoothFrameAnim.easeOutBack(raw, 0.9f)
            centerOrbContainer.x = sX + (cx - sX) * e
            centerOrbContainer.y = sY + (cy - sY) * e
        })

        if (onCenterExamClick != null) {
            if (onCenterExamClick != null) {
                centerOrbBtn.text = if (isArabic) "📚\nالامتحان" else "📚\nExam"
                centerOrbBtn.textSize = 10.5f
            } else {
                centerOrbBtn.text = "✕"
                centerOrbBtn.textSize = 22f
            }
        } else {
            centerOrbBtn.text = "✕"
            centerOrbBtn.textSize = 22f
        }
        centerOrbBtn.setTypeface(null, Typeface.BOLD)
        centerOrbBtn.animate().rotation(0f).setDuration(260L).start()

        sectionHeaderTv.visibility = View.VISIBLE
        sectionHeaderTv.text = if (isArabic) "✦ الوصول السريع للأقسام" else "✦ Quick Access Hub"
        sectionHeaderTv.animate().alpha(1f).setDuration(240L).start()

        spawnOrbs(rootItems)
    }

    private fun switchRadialItems(parent: RadialActionItem?) {
        activeParent = parent
        val nextItems = parent?.children ?: rootItems

        // Shrink old orbs inward
        val oldOrbs = orbViews.toList()
        orbViews.clear()
        for (v in oldOrbs) {
            v.animate()
                .translationX(0f).translationY(0f)
                .scaleX(0.15f).scaleY(0.15f).alpha(0f)
                .setDuration(170L)
                .setInterpolator(AccelerateInterpolator())
                .setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        removeView(v)
                    }
                })
                .start()
        }

        // Morph center button: ↩ when inside a sub-section, ✕ on Level 1
        if (parent != null) {
            centerOrbBtn.text = "↩"
            centerOrbBtn.textSize = 22f
            ObjectAnimator.ofFloat(centerOrbBtn, "rotation", 90f, 0f).apply { duration = 220L; start() }
            sectionHeaderTv.text = "${parent.icon}  ${if (isArabic) parent.labelAr else parent.labelEn}"
        } else {
            centerOrbBtn.text = if (isArabic) "📚\nالامتحان" else "📚\nExam"
            centerOrbBtn.textSize = 10.5f
            centerOrbBtn.setTypeface(null, Typeface.BOLD)
            ObjectAnimator.ofFloat(centerOrbBtn, "rotation", 0f, 0f).apply { duration = 180L; start() }
            sectionHeaderTv.text = if (isArabic) "✦ الوصول السريع للأقسام" else "✦ Quick Access Hub"
        }

        postDelayed({
            if (isExpanded) spawnOrbs(nextItems)
        }, 120L)
    }

    private fun spawnOrbs(items: List<RadialActionItem>) {
        if (items.isEmpty()) return
        val radiusPx = dpf(114f)
        val orbContainerW = dp(78)
        val orbContainerH = dp(80)
        val startAngleDeg = -90.0 // Start cleanly at top (12 o'clock) like the video!
        val stepDeg = 360.0 / items.size

        items.forEachIndexed { idx, item ->
            val angleRad = Math.toRadians(startAngleDeg + idx * stepDeg)
            val tx = (cos(angleRad) * radiusPx).toFloat()
            val ty = (sin(angleRad) * radiusPx).toFloat()

            val accent = try { Color.parseColor(item.accentHex) } catch (_: Exception) { ringAccent }
            val orbHolder = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                scaleX = 0.1f
                scaleY = 0.1f
                alpha = 0f
                isClickable = true
                setOnClickListener {
                    if (item.children.isNotEmpty()) {
                        switchRadialItems(item)
                    } else {
                        collapseMenu()
                        postDelayed({ onLeafSelected(item) }, 160L)
                    }
                }
            }

            // Glass circular orb matching video's glowing frosted circles
            val circleView = TextView(context).apply {
                text = item.icon
                textSize = 22f
                gravity = Gravity.CENTER
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    if (isDarkMode) intArrayOf(Color.parseColor("#F00E2A22"), Color.parseColor("#F006382B"))
                    else intArrayOf(Color.parseColor("#FAFFFFFF"), Color.parseColor("#FAF7F3EB"))
                ).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(2), Color.parseColor("#D4AF37"))
                }
                elevation = dpf(6f)
            }
            val labelTv = TextView(context).apply {
                text = if (isArabic) item.labelAr else item.labelEn
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 1
                setShadowLayer(4f, 0f, 1.5f, Color.BLACK)
                setPadding(dp(2), dp(4), dp(2), 0)
            }

            orbHolder.addView(circleView, LinearLayout.LayoutParams(dp(56), dp(56)))
            orbHolder.addView(labelTv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

            val lp = LayoutParams(orbContainerW, orbContainerH, Gravity.CENTER)
            addView(orbHolder, lp)
            orbViews.add(orbHolder)

            orbHolder.translationX = 0f
            orbHolder.translationY = 0f
            orbHolder.scaleX = 0.18f
            orbHolder.scaleY = 0.18f
            orbHolder.alpha = 0f
            SmoothFrameAnim.run(orbHolder, 310L, delayMs = idx * 32L, onUpdate = { raw ->
                val e = SmoothFrameAnim.easeOutBack(raw, 1.35f)
                val a = SmoothFrameAnim.easeOutCubic(raw)
                orbHolder.translationX = tx * e
                orbHolder.translationY = ty * e
                val sc = 0.18f + 0.82f * e
                orbHolder.scaleX = sc; orbHolder.scaleY = sc
                orbHolder.alpha = a
            })
        }
        centerOrbContainer.bringToFront()
    }
}
