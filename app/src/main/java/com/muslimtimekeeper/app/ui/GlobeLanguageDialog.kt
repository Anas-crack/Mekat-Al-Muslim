package com.muslimtimekeeper.app.ui

import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.*
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.core.PrefsStore
import java.util.Locale
import kotlin.math.*

/**
 * Realistic Textured 3D Rotating Earth Globe Language Picker (NASA Blue Marble projection).
 * Supports major world languages across all continents with smooth 3D touch rotation,
 * real continent coastlines, directional 3D sunlight shading, atmospheric glow, and instant search.
 */
object GlobeLanguageDialog {

    data class WorldLanguagePin(
        val langCode: String,
        val langName: String,
        val flag: String,
        val countryAr: String,
        val countryEn: String,
        val latDeg: Double,
        val lonDeg: Double,
        val isPrimary: Boolean = false
    )

    val WORLD_LANGUAGES = listOf(
        WorldLanguagePin("ar", "العربية", "🇪🇬", "مصر / العالم العربي", "Egypt / Arabic", 26.8, 30.8, true),
        WorldLanguagePin("en", "English", "🇬🇧", "بريطانيا / الإنجليزية", "UK / English", 54.0, -2.5, true),
        WorldLanguagePin("fr", "Français", "🇫🇷", "فرنسا", "France", 46.6, 2.2, true),
        WorldLanguagePin("tr", "Türkçe", "🇹🇷", "تركيا", "Turkey", 39.0, 35.2, true),
        WorldLanguagePin("id", "Bahasa Indonesia", "🇮🇩", "إندونيسيا", "Indonesia", -2.5, 118.0, true),
        WorldLanguagePin("ur", "اردو", "🇵🇰", "باكستان", "Pakistan", 30.4, 69.3, true),
        WorldLanguagePin("es", "Español", "🇪🇸", "إسبانيا", "Spain", 40.4, -3.7, true),
        WorldLanguagePin("de", "Deutsch", "🇩🇪", "ألمانيا", "Germany", 51.2, 10.4, true),
        WorldLanguagePin("ms", "Bahasa Melayu", "🇲🇾", "ماليزيا", "Malaysia", 4.2, 102.0),
        WorldLanguagePin("fa", "فارسی", "🇮🇷", "إيران", "Iran", 32.4, 53.7),
        WorldLanguagePin("hi", "हिन्दी", "🇮🇳", "الهند", "India", 21.0, 78.9),
        WorldLanguagePin("bn", "বাংলা", "🇧🇩", "بنغلاديش", "Bangladesh", 23.7, 90.3),
        WorldLanguagePin("ru", "Русский", "🇷🇺", "روسيا", "Russia", 56.0, 48.0),
        WorldLanguagePin("zh", "中文", "🇨🇳", "الصين", "China", 35.0, 104.0),
        WorldLanguagePin("ja", "日本語", "🇯🇵", "اليابان", "Japan", 36.2, 138.2),
        WorldLanguagePin("ko", "한국어", "🇰🇷", "كوريا الجنوبية", "South Korea", 36.5, 127.8),
        WorldLanguagePin("it", "Italiano", "🇮🇹", "إيطاليا", "Italy", 42.5, 12.6),
        WorldLanguagePin("pt", "Português", "🇧🇷", "البرازيل", "Brazil", -14.2, -51.9),
        WorldLanguagePin("nl", "Nederlands", "🇳🇱", "هولندا", "Netherlands", 52.3, 5.3),
        WorldLanguagePin("sv", "Svenska", "🇸🇪", "السويد", "Sweden", 60.1, 18.6),
        WorldLanguagePin("pl", "Polski", "🇵🇱", "بولندا", "Poland", 52.0, 19.1),
        WorldLanguagePin("el", "Ελληνικά", "🇬🇷", "اليونان", "Greece", 39.1, 22.9),
        WorldLanguagePin("sw", "Kiswahili", "🇰🇪", "كينيا / شرق أفريقيا", "Kenya / Swahili", -1.3, 36.8),
        WorldLanguagePin("ha", "Hausa", "🇳🇬", "نيجيريا", "Nigeria", 9.1, 8.7),
        WorldLanguagePin("so", "Soomaali", "🇸🇴", "الصومال", "Somalia", 5.1, 46.2),
        WorldLanguagePin("uz", "Oʻzbekcha", "🇺🇿", "أوزبكستان", "Uzbekistan", 41.3, 64.5),
        WorldLanguagePin("kk", "Қазақша", "🇰🇿", "كازاخستان", "Kazakhstan", 48.0, 67.0),
        WorldLanguagePin("az", "Azərbaycanca", "🇦🇿", "أذربيجان", "Azerbaijan", 40.4, 47.6),
        WorldLanguagePin("th", "ไทย", "🇹🇭", "تايلاند", "Thailand", 15.8, 101.0),
        WorldLanguagePin("vi", "Tiếng Việt", "🇻🇳", "فيتنام", "Vietnam", 14.1, 108.3),
        WorldLanguagePin("tl", "Filipino", "🇵🇭", "الفلبين", "Philippines", 12.8, 121.8),
        WorldLanguagePin("bs", "Bosanski", "🇧🇦", "البوسنة", "Bosnia", 43.9, 17.7),
        WorldLanguagePin("sq", "Shqip", "🇦🇱", "ألبانيا", "Albania", 41.1, 20.1),
        WorldLanguagePin("en_us", "English (US)", "🇺🇸", "أمريكا", "USA", 38.9, -97.0)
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
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#030712")))
        dlg.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
        dlg.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        var selectedCode = store.appLanguage.ifBlank { "ar" }
        var searchQuery = ""

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#030712"))
            setPadding(dp(14), dp(20), dp(14), dp(16))
        }

        // Top header bar
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) }
        }
        topRow.addView(TextView(context).apply {
            text = if (ar) "🌍 كوكب اللغات — اختر لغتك" else "🌍 World Globe — Choose Language"
            textSize = 16.5f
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

        // Search bar for any world language
        val searchIn = EditText(context).apply {
            hint = if (ar) "🔍 ابحث عن أي لغة أو دولة (عربي، تركي، فرنسي، ياباني...)" else "🔍 Search any language or country..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111B2E"))
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#334155"))
            }
            setPadding(dp(14), dp(9), dp(14), dp(9))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        root.addView(searchIn)

        val selectedLabelTv = TextView(context).apply {
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FDE68A"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#142038"))
                cornerRadius = dpf(16f)
                setStroke(dp(1), Color.parseColor("#66F5D061"))
            }
            setPadding(dp(14), dp(6), dp(14), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(4) }
        }
        root.addView(selectedLabelTv)

        fun updateSelectedBanner() {
            val pin = WORLD_LANGUAGES.firstOrNull { it.langCode == selectedCode } ?: WORLD_LANGUAGES.first()
            selectedLabelTv.text = "${pin.flag}  ${pin.langName}  •  ${if (ar) pin.countryAr else pin.countryEn}"
        }
        updateSelectedBanner()

        // High-Resolution Realistic 3D Textured Earth Sphere View
        val globeView = object : View(context) {
            // Earth texture pixels (1024x512 equirectangular NASA Blue Marble)
            private var texW = 0
            private var texH = 0
            private var texPixels: IntArray? = null

            // Precomputed orthographic sphere buffer (184x184 for crisp 60fps real-time texture mapping)
            private val sphSize = 256
            private val sphHalf = sphSize / 2f
            private val sphPixels = IntArray(sphSize * sphSize)
            private val sphBitmap = Bitmap.createBitmap(sphSize, sphSize, Bitmap.Config.ARGB_8888)
            private val nxLut = FloatArray(sphSize * sphSize)
            private val nyLut = FloatArray(sphSize * sphSize)
            private val nzLut = FloatArray(sphSize * sphSize)
            private val lightLut = FloatArray(sphSize * sphSize)
            private val insideLut = BooleanArray(sphSize * sphSize)

            var rotLonDeg = -(WORLD_LANGUAGES.firstOrNull { it.langCode == selectedCode }?.lonDeg ?: 30.8)
            var rotLatDeg = 22.0
            private var isUserDragging = false
            private var lastX = 0f
            private var lastY = 0f
            private var movedDist = 0f
            private var dirtySphere = true

            private val visiblePinRects = mutableListOf<Pair<RectF, WorldLanguagePin>>()
            private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(1.6f)
                color = Color.parseColor("#6638BDF8")
            }
            private val pinDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val pinBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val pinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(1.1f)
            }
            private val pinTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            private val stars = List(55) { i ->
                val a = ((i * 73 + 17) % 1000) / 1000f
                val b = ((i * 197 + 41) % 1000) / 1000f
                val r = dpf(0.7f + (i % 3) * 0.55f)
                Triple(a, b, r)
            }

            init {
                // Load real Earth texture from drawable-nodpi/earth_texture.jpg
                try {
                    val opts = BitmapFactory.Options().apply { inScaled = false }
                    val rawBmp = BitmapFactory.decodeResource(resources, R.drawable.earth_texture, opts)
                    if (rawBmp != null) {
                        texW = rawBmp.width
                        texH = rawBmp.height
                        texPixels = IntArray(texW * texH)
                        rawBmp.getPixels(texPixels!!, 0, texW, 0, 0, texW, texH)
                        rawBmp.recycle()
                    }
                } catch (_: Exception) { }

                // Precompute unit sphere normals & realistic directional sunlight
                val lx = -0.38f; val ly = 0.36f; val lz = 0.85f
                val lLen = sqrt(lx * lx + ly * ly + lz * lz)
                val nlx = lx / lLen; val nly = ly / lLen; val nlz = lz / lLen

                for (py in 0 until sphSize) {
                    val ny = -(py - sphHalf + 0.5f) / sphHalf
                    for (px in 0 until sphSize) {
                        val nx = (px - sphHalf + 0.5f) / sphHalf
                        val r2 = nx * nx + ny * ny
                        val idx = py * sphSize + px
                        if (r2 <= 1.0f) {
                            val nz = sqrt(1.0f - r2)
                            insideLut[idx] = true
                            nxLut[idx] = nx
                            nyLut[idx] = ny
                            nzLut[idx] = nz
                            val diff = (nx * nlx + ny * nly + nz * nlz).coerceIn(0f, 1f)
                            // Warm ambient + bright sunlight + soft limb darkening
                            lightLut[idx] = (0.42f + 0.76f * diff) * (0.78f + 0.22f * nz)
                        }
                    }
                }
            }

            private fun renderTexturedSphere() {
                val tp = texPixels ?: return
                val tw = texW
                val th = texH
                val pitchRad = Math.toRadians(rotLatDeg)
                val cosP = cos(pitchRad).toFloat()
                val sinP = sin(pitchRad).toFloat()
                val lonShift = Math.toRadians(-rotLonDeg).toFloat()
                val invTwoPi = (1.0 / (2.0 * Math.PI)).toFloat()
                val invPi = (1.0 / Math.PI).toFloat()

                for (idx in 0 until sphSize * sphSize) {
                    if (!insideLut[idx]) {
                        sphPixels[idx] = 0
                        continue
                    }
                    val nx = nxLut[idx]
                    val ny = nyLut[idx]
                    val nz = nzLut[idx]

                    // Rotate around X by pitch
                    val y1 = (ny * cosP + nz * sinP).coerceIn(-1f, 1f)
                    val z1 = -ny * sinP + nz * cosP

                    val lat = asin(y1)
                    var lon = atan2(nx, z1) + lonShift
                    // Wrap lon into [-PI, PI]
                    if (lon > Math.PI.toFloat()) lon -= (2.0 * Math.PI).toFloat()
                    else if (lon < -Math.PI.toFloat()) lon += (2.0 * Math.PI).toFloat()

                    // Fast 2x2 bilinear texture sampling for crisp, smooth medium-HD continents
                    val uf = (((lon + Math.PI.toFloat()) * invTwoPi) * (tw - 1)).coerceIn(0f, (tw - 1).toFloat())
                    val vf = (((Math.PI.toFloat() * 0.5f - lat) * invPi) * (th - 1)).coerceIn(0f, (th - 1).toFloat())
                    val u0 = uf.toInt()
                    val v0 = vf.toInt()
                    val u1 = if (u0 + 1 < tw) u0 + 1 else 0
                    val v1 = (v0 + 1).coerceAtMost(th - 1)
                    val fu = uf - u0
                    val fv = vf - v0
                    val w00 = (1f - fu) * (1f - fv)
                    val w10 = fu * (1f - fv)
                    val w01 = (1f - fu) * fv
                    val w11 = fu * fv
                    val c00 = tp[v0 * tw + u0]
                    val c10 = tp[v0 * tw + u1]
                    val c01 = tp[v1 * tw + u0]
                    val c11 = tp[v1 * tw + u1]

                    val rawR = ((c00 shr 16) and 0xFF) * w00 + ((c10 shr 16) and 0xFF) * w10 + ((c01 shr 16) and 0xFF) * w01 + ((c11 shr 16) and 0xFF) * w11
                    val rawG = ((c00 shr 8) and 0xFF) * w00 + ((c10 shr 8) and 0xFF) * w10 + ((c01 shr 8) and 0xFF) * w01 + ((c11 shr 8) and 0xFF) * w11
                    val rawB = (c00 and 0xFF) * w00 + (c10 and 0xFF) * w10 + (c01 and 0xFF) * w01 + (c11 and 0xFF) * w11

                    val light = lightLut[idx]
                    val r = (rawR * light).toInt().coerceIn(0, 255)
                    val g = (rawG * light).toInt().coerceIn(0, 255)
                    val b = (rawB * light).toInt().coerceIn(0, 255)

                    // Subtle atmospheric blue Fresnel scatter near edges
                    val rim = (1f - nz) * (1f - nz) * 0.26f
                    val fr = (r + (56f * rim)).toInt().coerceIn(0, 255)
                    val fg = (g + (189f * rim)).toInt().coerceIn(0, 255)
                    val fb = (b + (248f * rim)).toInt().coerceIn(0, 255)
                    sphPixels[idx] = (0xFF shl 24) or (fr shl 16) or (fg shl 8) or fb
                }
                sphBitmap.setPixels(sphPixels, 0, sphSize, 0, 0, sphSize, sphSize)
                dirtySphere = false
            }

            private val autoSpinRunnable = object : Runnable {
                override fun run() {
                    if (!isUserDragging) {
                        rotLonDeg -= 0.24
                        if (rotLonDeg < -180.0) rotLonDeg += 360.0
                        dirtySphere = true
                        invalidate()
                    }
                    postDelayed(this, 36L)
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

            fun animateToPin(pin: WorldLanguagePin) {
                val targetLon = -pin.lonDeg
                val targetLat = pin.latDeg.coerceIn(-48.0, 52.0)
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
                        dirtySphere = true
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
                val y1 = y0 * cos(pitch) - z0 * sin(pitch)
                val z1 = y0 * sin(pitch) + z0 * cos(pitch)
                return Triple(cx + (x0 * radius).toFloat(), cy - (y1 * radius).toFloat(), z1.toFloat())
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                if (w <= 0f || h <= 0f) return

                // Starfield
                for ((fx, fy, sr) in stars) {
                    starPaint.alpha = 85 + ((fx * 145).toInt() % 145)
                    canvas.drawCircle(fx * w, fy * h, sr, starPaint)
                }

                val cx = w / 2f
                val cy = h / 2f
                val radius = minOf(w, h) * 0.43f

                // Outer atmospheric glow halo
                haloPaint.shader = RadialGradient(
                    cx, cy, radius * 1.24f,
                    intArrayOf(Color.parseColor("#6638BDF8"), Color.parseColor("#240284C7"), Color.TRANSPARENT),
                    floatArrayOf(0.76f, 0.90f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radius * 1.24f, haloPaint)

                // Render textured 3D Earth bitmap
                if (dirtySphere) renderTexturedSphere()
                val dstRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
                canvas.drawBitmap(sphBitmap, null, dstRect, bmpPaint)
                canvas.drawCircle(cx, cy, radius, rimPaint)

                // Draw pins on front hemisphere with smart non-overlapping layout
                visiblePinRects.clear()
                val activePins = if (searchQuery.isNotBlank()) {
                    val q = searchQuery.lowercase(Locale.US)
                    WORLD_LANGUAGES.filter {
                        it.langName.lowercase(Locale.US).contains(q) ||
                            it.countryAr.lowercase(Locale.US).contains(q) ||
                            it.countryEn.lowercase(Locale.US).contains(q) ||
                            it.langCode.lowercase(Locale.US).contains(q)
                    }
                } else {
                    WORLD_LANGUAGES
                }

                val projected = activePins.map { pin ->
                    pin to project(pin.latDeg, pin.lonDeg, cx, cy, radius)
                }.filter { it.second.third > 0.14f }
                    .sortedWith(compareByDescending<Pair<WorldLanguagePin, Triple<Float, Float, Float>>> { it.first.langCode == selectedCode }
                        .thenByDescending { it.first.isPrimary }
                        .thenByDescending { it.second.third })

                val drawnLabelRects = mutableListOf<RectF>()

                for ((pin, pos) in projected) {
                    val (sx, sy, z) = pos
                    val isSel = (pin.langCode == selectedCode)
                    val depthScale = (0.78f + 0.25f * z).coerceIn(0.78f, 1.04f)
                    val alphaInt = ((z * 1.35f).coerceIn(0.35f, 1f) * 255).toInt()

                    // Always draw small country dot
                    pinDotPaint.color = if (isSel) Color.parseColor("#F5D061") else Color.parseColor("#38BDF8")
                    pinDotPaint.alpha = alphaInt
                    canvas.drawCircle(sx, sy, dpf(if (isSel) 5f else 3.2f) * depthScale, pinDotPaint)

                    val label = "${pin.flag} ${pin.langName}"
                    pinTextPaint.textSize = dpf(if (isSel) 11.5f else 9.8f) * depthScale
                    val textW = pinTextPaint.measureText(label)
                    val padH = dpf(7f) * depthScale
                    val pillW = textW + padH * 2f
                    val pillH = dpf(22f) * depthScale
                    val pillLeft = (sx - pillW / 2f).coerceIn(dpf(4f), w - pillW - dpf(4f))
                    val pillTop = sy - pillH - dpf(6f) * depthScale
                    val rect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)

                    // Avoid cluttering overlapping pills unless selected
                    val overlaps = !isSel && drawnLabelRects.any { RectF.intersects(it, rect) }
                    if (!overlaps) {
                        drawnLabelRects.add(rect)
                        pinBgPaint.color = if (isSel) Color.parseColor("#E6D97706") else Color.parseColor("#CC0B1324")
                        pinBgPaint.alpha = alphaInt
                        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pinBgPaint)

                        pinBorderPaint.color = if (isSel) Color.parseColor("#FDE68A") else Color.parseColor("#8838BDF8")
                        pinBorderPaint.alpha = alphaInt
                        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pinBorderPaint)

                        pinTextPaint.color = Color.WHITE
                        pinTextPaint.alpha = alphaInt
                        val baseline = rect.centerY() - (pinTextPaint.descent() + pinTextPaint.ascent()) / 2f
                        canvas.drawText(label, rect.centerX(), baseline, pinTextPaint)

                        val hitRect = RectF(rect.left - dpf(6f), rect.top - dpf(6f), rect.right + dpf(6f), sy + dpf(10f))
                        visiblePinRects.add(hitRect to pin)
                    } else {
                        val dotHit = RectF(sx - dpf(14f), sy - dpf(14f), sx + dpf(14f), sy + dpf(14f))
                        visiblePinRects.add(dotHit to pin)
                    }
                }
            }

            override fun onTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        isUserDragging = true
                        lastX = ev.x; lastY = ev.y
                        movedDist = 0f
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.x - lastX
                        val dy = ev.y - lastY
                        movedDist += hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        rotLonDeg += dx * 0.36
                        rotLatDeg = (rotLatDeg + dy * 0.28).coerceIn(-62.0, 62.0)
                        lastX = ev.x; lastY = ev.y
                        dirtySphere = true
                        invalidate()
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        isUserDragging = false
                        if (movedDist < dpf(14f)) {
                            val hit = visiblePinRects.firstOrNull { it.first.contains(ev.x, ev.y) }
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

        // Scrollable world language chips row (filters live with search!)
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
        quickScroll.addView(quickRow)
        root.addView(quickScroll)

        fun rebuildChips() {
            quickRow.removeAllViews()
            val q = searchQuery.lowercase(Locale.US)
            val list = if (q.isBlank()) WORLD_LANGUAGES else WORLD_LANGUAGES.filter {
                it.langName.lowercase(Locale.US).contains(q) ||
                    it.countryAr.lowercase(Locale.US).contains(q) ||
                    it.countryEn.lowercase(Locale.US).contains(q) ||
                    it.langCode.lowercase(Locale.US).contains(q)
            }
            for (pin in list) {
                val isSel = (pin.langCode == selectedCode)
                quickRow.addView(TextView(context).apply {
                    text = "${pin.flag} ${pin.langName}"
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(if (isSel) Color.parseColor("#0A1124") else Color.WHITE)
                    background = if (isSel) {
                        GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            intArrayOf(Color.parseColor("#F5D061"), Color.parseColor("#D97706"))
                        ).apply { cornerRadius = dpf(14f) }
                    } else {
                        GradientDrawable().apply {
                            setColor(Color.parseColor("#182238"))
                            cornerRadius = dpf(14f)
                            setStroke(dp(1), Color.parseColor("#4438BDF8"))
                        }
                    }
                    setPadding(dp(12), dp(7), dp(12), dp(7))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(6) }
                    setOnClickListener {
                        selectedCode = pin.langCode
                        updateSelectedBanner()
                        rebuildChips()
                        globeView.animateToPin(pin)
                    }
                })
            }
        }
        rebuildChips()

        searchIn.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString()?.trim() ?: ""
                rebuildChips()
                globeView.invalidate()
            }
        })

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
                val normalizedCode = if (selectedCode == "en_us") "en" else selectedCode
                onLanguageSelected(normalizedCode)
            }
        }
        root.addView(confirmBtn)

        dlg.setContentView(root)
        dlg.show()
    }
}
