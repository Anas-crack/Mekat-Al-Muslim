package com.muslimtimekeeper.app.ui

import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.Strings
import kotlin.math.*

/**
 * Interactive 3D Rotating Earth Globe Language Picker.
 * Shows ONLY the app's main supported languages pinned to their real countries on a 3D spinning globe.
 */
object GlobeLanguageDialog {

    private data class CountryPin(
        val langCode: String,
        val langName: String,
        val flag: String,
        val countryAr: String,
        val countryEn: String,
        val latDeg: Double,
        val lonDeg: Double
    )

    private val PINS = listOf(
        CountryPin("ar", "العربية", "🇪🇬", "مصر", "Egypt", 26.8, 30.8),
        CountryPin("en", "English", "🇬🇧", "بريطانيا", "UK", 54.0, -2.5),
        CountryPin("fr", "Français", "🇫🇷", "فرنسا", "France", 46.6, 2.2),
        CountryPin("tr", "Türkçe", "🇹🇷", "تركيا", "Turkey", 39.0, 35.2),
        CountryPin("id", "Bahasa Indonesia", "🇮🇩", "إندونيسيا", "Indonesia", -2.5, 118.0),
        CountryPin("ur", "اردو", "🇵🇰", "باكستان", "Pakistan", 30.4, 69.3),
        CountryPin("es", "Español", "🇪🇸", "إسبانيا", "Spain", 40.4, -3.7),
        CountryPin("de", "Deutsch", "🇩🇪", "ألمانيا", "Germany", 51.2, 10.4)
    )

    // Simplified continent polygons (lat, lon pairs) for clean 3D globe land rendering
    private val CONTINENTS: List<List<Pair<Double, Double>>> = listOf(
        // Africa & Arabia
        listOf(35.0 to -5.0, 37.0 to 10.0, 31.0 to 32.0, 29.0 to 48.0, 12.0 to 44.0, 11.0 to 51.0, -10.0 to 40.0, -34.0 to 20.0, -18.0 to 12.0, 5.0 to 9.0, 5.0 to -8.0, 15.0 to -17.0),
        // Europe
        listOf(36.0 to -9.0, 44.0 to -9.0, 50.0 to -5.0, 58.0 to -5.0, 62.0 to 6.0, 70.0 to 25.0, 60.0 to 42.0, 46.0 to 38.0, 40.0 to 26.0, 45.0 to 14.0, 42.0 to 3.0),
        // Asia
        listOf(42.0 to 28.0, 56.0 to 48.0, 70.0 to 80.0, 68.0 to 140.0, 52.0 to 142.0, 35.0 to 130.0, 22.0 to 114.0, 10.0 to 106.0, 14.0 to 98.0, 8.0 to 77.0, 24.0 to 67.0, 30.0 to 48.0),
        // Indonesia / SE Asia islands
        listOf(4.0 to 96.0, -6.0 to 106.0, -8.0 to 122.0, 1.0 to 128.0, 5.0 to 116.0),
        // Australia
        listOf(-12.0 to 130.0, -16.0 to 146.0, -37.0 to 149.0, -35.0 to 116.0, -20.0 to 115.0),
        // North America
        listOf(68.0 to -162.0, 70.0 to -95.0, 52.0 to -56.0, 25.0 to -80.0, 16.0 to -94.0, 32.0 to -117.0, 55.0 to -135.0),
        // South America
        listOf(11.0 to -75.0, 5.0 to -52.0, -8.0 to -35.0, -23.0 to -42.0, -54.0 to -68.0, -18.0 to -71.0, 2.0 to -80.0)
    )

    fun show(
        context: Context,
        store: PrefsStore,
        isFirstLaunch: Boolean,
        onLanguageSelected: (String) -> Unit
    ) {
        val ar = store.isArabic
        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setCancelable(!isFirstLaunch)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#040814")))
        dlg.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        var selectedCode = store.appLanguage.ifBlank { "ar" }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#040814"))
            setPadding(dp(16), dp(22), dp(16), dp(18))
        }

        // Top header bar
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(4) }
        }
        topRow.addView(TextView(context).apply {
            text = if (ar) "🌍 اختر لغتك من كوكب الأرض" else "🌍 Spin the Globe & Pick Your Language"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (!isFirstLaunch) {
            topRow.addView(TextView(context).apply {
                text = "✕"
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#94A3B8"))
                setPadding(dp(12), dp(4), dp(12), dp(4))
                setOnClickListener { dlg.dismiss() }
            })
        }
        root.addView(topRow)

        root.addView(TextView(context).apply {
            text = if (ar) "لفّ الكرة الأرضية بإصبعك واضغط على دولتك أو لغتك" else "Drag to rotate Earth and tap your country or language"
            textSize = 12.5f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        })

        // Status pill showing currently focused/selected language
        val selectedLabelTv = TextView(context).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FDE68A"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#182640"))
                cornerRadius = dpf(16f)
                setStroke(dp(1), Color.parseColor("#66F5D061"))
            }
            setPadding(dp(16), dp(7), dp(16), dp(7))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        root.addView(selectedLabelTv)

        fun updateSelectedBanner() {
            val pin = PINS.firstOrNull { it.langCode == selectedCode } ?: PINS.first()
            selectedLabelTv.text = "${pin.flag}  ${pin.langName}  •  ${if (ar) pin.countryAr else pin.countryEn}"
        }
        updateSelectedBanner()

        // Interactive 3D Rotating Earth Globe View
        val globeView = object : View(context) {
            // Yaw (longitude center in degrees) & Pitch (latitude tilt in degrees)
            var rotLonDeg = -(PINS.firstOrNull { it.langCode == selectedCode }?.lonDeg ?: 30.8)
            var rotLatDeg = 22.0
            private var isUserDragging = false
            private var lastX = 0f
            private var lastY = 0f
            private var downX = 0f
            private var downY = 0f
            private var movedDist = 0f

            // Hit-test cache of front-facing pins drawn on last frame
            private val visiblePinRects = mutableListOf<Pair<RectF, CountryPin>>()

            private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val landPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#1D6B52")
            }
            private val landStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(1f)
                color = Color.parseColor("#34D399")
            }
            private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(0.7f)
                color = Color.parseColor("#3360A5FA")
            }
            private val specPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(1.8f)
                color = Color.parseColor("#8838BDF8")
            }
            private val pinDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val pinBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val pinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(1.2f)
            }
            private val pinTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            // Deterministic stars
            private val stars = List(48) { i ->
                val a = ((i * 73) % 1000) / 1000f
                val b = ((i * 197 + 41) % 1000) / 1000f
                val r = dpf(0.8f + (i % 3) * 0.6f)
                Triple(a, b, r)
            }

            private val autoSpinRunnable = object : Runnable {
                override fun run() {
                    if (!isUserDragging) {
                        rotLonDeg -= 0.28
                        if (rotLonDeg < -180.0) rotLonDeg += 360.0
                        invalidate()
                    }
                    postDelayed(this, 24L)
                }
            }

            override fun onAttachedToWindow() {
                super.onAttachedToWindow()
                post(autoSpinRunnable)
            }

            override fun onDetachedFromWindow() {
                removeCallbacks(autoSpinRunnable)
                super.onDetachedFromWindow()
            }

            fun animateToPin(pin: CountryPin) {
                val targetLon = -pin.lonDeg
                val targetLat = pin.latDeg.coerceIn(-42.0, 48.0)
                var deltaLon = targetLon - rotLonDeg
                while (deltaLon > 180.0) deltaLon -= 360.0
                while (deltaLon < -180.0) deltaLon += 360.0
                val startLon = rotLonDeg
                val startLat = rotLatDeg
                ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 520L
                    interpolator = DecelerateInterpolator(1.6f)
                    addUpdateListener {
                        val t = it.animatedValue as Float
                        rotLonDeg = startLon + deltaLon * t
                        rotLatDeg = startLat + (targetLat - startLat) * t
                        invalidate()
                    }
                    start()
                }
            }

            private fun project(latDeg: Double, lonDeg: Double, cx: Float, cy: Float, radius: Float): Triple<Float, Float, Float> {
                val lat = Math.toRadians(latDeg)
                val lon = Math.toRadians(lonDeg + rotLonDeg)
                val pitch = Math.toRadians(rotLatDeg)

                val x0 = cos(lat) * sin(lon)
                val y0 = sin(lat)
                val z0 = cos(lat) * cos(lon)

                // Rotate around X axis by pitch
                val y1 = y0 * cos(pitch) - z0 * sin(pitch)
                val z1 = y0 * sin(pitch) + z0 * cos(pitch)

                val sx = cx + (x0 * radius).toFloat()
                val sy = cy - (y1 * radius).toFloat()
                return Triple(sx, sy, z1.toFloat())
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                if (w <= 0f || h <= 0f) return

                // 1. Subtle starfield
                for ((fx, fy, sr) in stars) {
                    starPaint.alpha = 90 + ((fx * 130).toInt() % 130)
                    canvas.drawCircle(fx * w, fy * h, sr, starPaint)
                }

                val cx = w / 2f
                val cy = h / 2f
                val radius = minOf(w, h) * 0.41f

                // 2. Outer atmospheric glow halo
                haloPaint.shader = RadialGradient(
                    cx, cy, radius * 1.24f,
                    intArrayOf(
                        Color.parseColor("#5538BDF8"),
                        Color.parseColor("#220284C7"),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0.75f, 0.90f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radius * 1.24f, haloPaint)

                // Clip inside sphere for oceans, grid, continents
                canvas.save()
                val sphereClip = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
                canvas.clipPath(sphereClip)

                // 3. 3D Ocean base shading
                oceanPaint.shader = RadialGradient(
                    cx - radius * 0.32f, cy - radius * 0.30f, radius * 1.35f,
                    intArrayOf(
                        Color.parseColor("#0EA5E9"),
                        Color.parseColor("#0B4F8A"),
                        Color.parseColor("#072247"),
                        Color.parseColor("#030F24")
                    ),
                    floatArrayOf(0f, 0.42f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radius, oceanPaint)

                // 4. Graticule lines (parallels & meridians)
                for (lat in -60..60 step 30) {
                    val p = Path()
                    var started = false
                    for (lon in -180..180 step 12) {
                        val (sx, sy, z) = project(lat.toDouble(), lon.toDouble(), cx, cy, radius)
                        if (z > 0f) {
                            if (!started) { p.moveTo(sx, sy); started = true } else p.lineTo(sx, sy)
                        } else {
                            started = false
                        }
                    }
                    canvas.drawPath(p, gridPaint)
                }
                for (lon in -180 until 180 step 30) {
                    val p = Path()
                    var started = false
                    for (lat in -84..84 step 12) {
                        val (sx, sy, z) = project(lat.toDouble(), lon.toDouble(), cx, cy, radius)
                        if (z > 0f) {
                            if (!started) { p.moveTo(sx, sy); started = true } else p.lineTo(sx, sy)
                        } else {
                            started = false
                        }
                    }
                    canvas.drawPath(p, gridPaint)
                }

                // 5. Continents projected onto front hemisphere
                for (poly in CONTINENTS) {
                    val path = Path()
                    var frontCount = 0
                    var first = true
                    for ((lat, lon) in poly) {
                        val (sx, sy, z) = project(lat, lon, cx, cy, radius)
                        if (z > -0.15f) {
                            frontCount++
                            if (first) { path.moveTo(sx, sy); first = false } else path.lineTo(sx, sy)
                        }
                    }
                    if (frontCount >= 3) {
                        path.close()
                        canvas.drawPath(path, landPaint)
                        canvas.drawPath(path, landStrokePaint)
                    }
                }

                // 6. Specular 3D gloss dome
                specPaint.shader = RadialGradient(
                    cx - radius * 0.35f, cy - radius * 0.35f, radius * 0.85f,
                    intArrayOf(Color.argb(72, 255, 255, 255), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radius, specPaint)
                canvas.restore()

                // Sphere rim highlight
                canvas.drawCircle(cx, cy, radius, rimPaint)

                // 7. Draw ONLY the 8 supported language country pins (sorted back-to-front by z)
                visiblePinRects.clear()
                val projectedPins = PINS.map { pin ->
                    val (sx, sy, z) = project(pin.latDeg, pin.lonDeg, cx, cy, radius)
                    Pair(pin, Triple(sx, sy, z))
                }.sortedBy { it.second.third }

                for ((pin, pos) in projectedPins) {
                    val (sx, sy, z) = pos
                    if (z < 0.05f) continue // Behind the Earth
                    val isSel = (pin.langCode == selectedCode)
                    val depthScale = (0.76f + 0.28f * z).coerceIn(0.76f, 1.05f)
                    val alphaInt = ((z * 1.4f).coerceIn(0.25f, 1f) * 255).toInt()

                    // Glowing pin dot on the country
                    pinDotPaint.color = if (isSel) Color.parseColor("#F5D061") else Color.parseColor("#38BDF8")
                    pinDotPaint.alpha = alphaInt
                    canvas.drawCircle(sx, sy, dpf(if (isSel) 5.5f else 4f) * depthScale, pinDotPaint)

                    // Floating pill label right above the pin
                    val label = "${pin.flag} ${pin.langName}"
                    pinTextPaint.textSize = dpf(if (isSel) 12f else 10.5f) * depthScale
                    val textW = pinTextPaint.measureText(label)
                    val padH = dpf(8f) * depthScale
                    val pillW = textW + padH * 2f
                    val pillH = dpf(24f) * depthScale
                    val pillLeft = (sx - pillW / 2f).coerceIn(dpf(6f), w - pillW - dpf(6f))
                    val pillTop = sy - pillH - dpf(8f) * depthScale
                    val rect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)

                    pinBgPaint.color = if (isSel) Color.parseColor("#E6D97706") else Color.parseColor("#CC0F172A")
                    pinBgPaint.alpha = alphaInt
                    canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pinBgPaint)

                    pinBorderPaint.color = if (isSel) Color.parseColor("#FDE68A") else Color.parseColor("#8838BDF8")
                    pinBorderPaint.alpha = alphaInt
                    canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pinBorderPaint)

                    pinTextPaint.color = Color.WHITE
                    pinTextPaint.alpha = alphaInt
                    val baseline = rect.centerY() - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                    canvas.drawText(label, rect.centerX(), baseline, pinTextPaint)

                    // Expand touch target slightly for effortless tapping
                    val hitRect = RectF(rect.left - dpf(8f), rect.top - dpf(8f), rect.right + dpf(8f), sy + dpf(14f))
                    visiblePinRects.add(hitRect to pin)
                }
            }

            override fun onTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        isUserDragging = true
                        downX = ev.x; downY = ev.y
                        lastX = ev.x; lastY = ev.y
                        movedDist = 0f
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.x - lastX
                        val dy = ev.y - lastY
                        movedDist += hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        rotLonDeg += dx * 0.38
                        rotLatDeg = (rotLatDeg + dy * 0.30).coerceIn(-58.0, 58.0)
                        lastX = ev.x; lastY = ev.y
                        invalidate()
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        isUserDragging = false
                        if (movedDist < dpf(14f)) {
                            // Tap: check front-most pins first (reverse order)
                            val hit = visiblePinRects.asReversed().firstOrNull { it.first.contains(ev.x, ev.y) }
                            if (hit != null) {
                                selectedCode = hit.second.langCode
                                updateSelectedBanner()
                                animateToPin(hit.second)
                            }
                        }
                        return true
                    }
                }
                return super.onTouchEvent(ev)
            }
        }

        root.addView(globeView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        // Compact quick-spin flag row for the 8 supported languages (spins the 3D globe directly to that country!)
        val quickScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6); bottomMargin = dp(10) }
        }
        val quickRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        for (pin in PINS) {
            quickRow.addView(TextView(context).apply {
                text = "${pin.flag} ${pin.langName}"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#182238"))
                    cornerRadius = dpf(14f)
                    setStroke(dp(1), Color.parseColor("#4438BDF8"))
                }
                setPadding(dp(12), dp(7), dp(12), dp(7))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(6) }
                setOnClickListener {
                    selectedCode = pin.langCode
                    updateSelectedBanner()
                    globeView.animateToPin(pin)
                }
            })
        }
        quickScroll.addView(quickRow)
        root.addView(quickScroll)

        // Confirm button
        val confirmBtn = TextView(context).apply {
            text = if (ar) "✅ تأكيد اختيار اللغة" else "✅ Confirm Language"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0A1124"))
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#38BDF8"), Color.parseColor("#10B981"))
            ).apply { cornerRadius = dpf(16f) }
            setPadding(dp(16), dp(13), dp(16), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                dlg.dismiss()
                onLanguageSelected(selectedCode)
            }
        }
        root.addView(confirmBtn)

        dlg.setContentView(root)
        dlg.show()
    }
}
