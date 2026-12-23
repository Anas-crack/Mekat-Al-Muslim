package com.muslimtimekeeper.app.ui

import com.muslimtimekeeper.app.core.Strings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.icu.util.IslamicCalendar
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import java.util.Calendar
import java.util.Locale

/**
 * Realistic Tear-Off Wall Calendar (نتيجة حائط حقيقية)
 * - Swipe / drag the top paper sheet to tear it off and reveal the next day underneath.
 * - Tap the return arrow (↩) to bring back the torn-off sheet (previous day) with reverse animation.
 * - Toggle freely between Hijri (هجري) and Gregorian (ميلادي) as the primary calendar display.
 */
object TearOffCalendarDialog {

    private val HIJRI_MONTHS_AR = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الثاني", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val HIJRI_MONTHS_EN = arrayOf(
        "Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhul Qi'dah", "Dhul Hijjah"
    )
    private val GREG_MONTHS_AR = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val GREG_MONTHS_EN = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val WEEKDAYS_AR = arrayOf(
        "", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )
    private val WEEKDAYS_EN = arrayOf(
        "", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    private val DAILY_WISDOM_AR = arrayOf(
        "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ»",
        "«مَنْ صَلَّى الْبَرْدَيْنِ دَخَلَ الْجَنَّةَ»",
        "«سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ»",
        "«الدُّعَاءُ هُوَ الْعِبَادَةُ» — رواه الترمذي",
        "«خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ»",
        "«اتَّقِ اللَّهَ حَيْثُمَا كُنْتَ، وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا»",
        "«لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ كَنْزٌ مِنْ كُنُوزِ الْجَنَّةِ»",
        "«الْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ»",
        "«أَكْثِرُوا الصَّلَاةَ عَلَيَّ يَوْمَ الْجُمُعَةِ وَلَيْلَتَهَا»",
        "«يَسِّرُوا وَلَا تُعَسِّرُوا، وَبَشِّرُوا وَلَا تُنَفِّرُوا»",
        "«مَنْ لَزِمَ الِاسْتِغْفَارَ جَعَلَ اللَّهُ لَهُ مِنْ كُلِّ ضِيقٍ مَخْرَجًا»",
        "«إِنَّ مَعَ الْعُسْرِ يُسْرًا»"
    )

    private val DAILY_WISDOM_EN = arrayOf(
        "\"The most beloved deeds to Allah are those done consistently, even if small.\"",
        "\"SubhanAllah wa bihamdihi, SubhanAllahil-Azim.\"",
        "\"The best among you are those who learn the Quran and teach it.\"",
        "\"A good word is charity.\"",
        "\"Verily, with hardship comes ease.\"",
        "\"Make things easy and do not make them difficult.\""
    )

    private data class CalendarDayData(
        val offsetFromToday: Int,
        val isFriday: Boolean,
        val weekdayTitle: String,
        val mainDayNumber: String,
        val mainMonthYear: String,
        val secondaryFullDate: String,
        val headerBadge: String,
        val wisdomText: String,
        val isToday: Boolean
    )

    fun show(context: Context, store: PrefsStore) {
        val ar = store.isArabic
        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#CC080D18")))
        dlg.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        var dayOffset = 0
        var useHijriPrimary = true
        var isAnimating = false

        fun computeDayData(offset: Int): CalendarDayData {
            val gCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            val dow = gCal.get(Calendar.DAY_OF_WEEK).coerceIn(1, 7)
            val isFri = (dow == Calendar.FRIDAY)
            val wkName = if (ar) WEEKDAYS_AR[dow] else WEEKDAYS_EN[dow]

            val gDay = gCal.get(Calendar.DAY_OF_MONTH)
            val gMonth = gCal.get(Calendar.MONTH).coerceIn(0, 11)
            val gYear = gCal.get(Calendar.YEAR)
            val gMonthName = if (ar) GREG_MONTHS_AR[gMonth] else GREG_MONTHS_EN[gMonth]
            val gregFull = Strings.tr(store.appLanguage, "$gDay $gMonthName $gYear م", "$gMonthName $gDay, $gYear")

            val hCal = PrayerCalculator.getUmmAlQuraNow(store.hijriOffsetDays + offset)
            val hDay = hCal.get(IslamicCalendar.DAY_OF_MONTH)
            val hMonth = hCal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
            val hYear = hCal.get(IslamicCalendar.YEAR)
            val hMonthName = if (ar) HIJRI_MONTHS_AR[hMonth] else HIJRI_MONTHS_EN[hMonth]
            val hijriFull = Strings.tr(store.appLanguage, "$hDay $hMonthName $hYear هـ", "$hDay $hMonthName $hYear AH")

            val mainDay = if (useHijriPrimary) hDay.toString() else gDay.toString()
            val mainMY = if (useHijriPrimary) {
                Strings.tr(store.appLanguage, "$hMonthName  $hYear هـ", "$hMonthName $hYear AH")
            } else {
                Strings.tr(store.appLanguage, "$gMonthName  $gYear م", "$gMonthName $gYear")
            }
            val secDate = if (useHijriPrimary) {
                Strings.tr(store.appLanguage, "الموافق: $gregFull", "Gregorian: $gregFull")
            } else {
                Strings.tr(store.appLanguage, "الموافق: $hijriFull", "Hijri: $hijriFull")
            }
            val badge = when {
                offset == 0 -> Strings.tr(store.appLanguage, "✨ اليوم", "✨ Today")
                offset == 1 -> Strings.tr(store.appLanguage, "غداً (+1)", "Tomorrow (+1)")
                offset == -1 -> Strings.tr(store.appLanguage, "أمس (-1)", "Yesterday (-1)")
                offset > 1 -> Strings.tr(store.appLanguage, "بعد $offset أيام", "+$offset days")
                else -> Strings.tr(store.appLanguage, "قبل ${-offset} أيام", "$offset days")
            }
            val wisdomIdx = ((gCal.get(Calendar.DAY_OF_YEAR) + offset) % DAILY_WISDOM_AR.size + DAILY_WISDOM_AR.size) % DAILY_WISDOM_AR.size
            val wisdom = if (ar) DAILY_WISDOM_AR[wisdomIdx] else DAILY_WISDOM_EN[wisdomIdx % DAILY_WISDOM_EN.size]

            return CalendarDayData(
                offsetFromToday = offset,
                isFriday = isFri,
                weekdayTitle = wkName,
                mainDayNumber = mainDay,
                mainMonthYear = mainMY,
                secondaryFullDate = secDate,
                headerBadge = badge,
                wisdomText = wisdom,
                isToday = (offset == 0)
            )
        }

        // Helper to draw a realistic paper sheet view with perforated top edge & curled corner
        class CalendarPaperSheet(ctx: Context) : LinearLayout(ctx) {
            private val weekdayTv: TextView
            private val badgeTv: TextView
            private val dayNumTv: TextView
            private val monthYearTv: TextView
            private val secondaryTv: TextView
            private val wisdomTv: TextView
            private val dragHintTv: TextView
            private val perfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B8A98E")
                style = Paint.Style.FILL
            }
            private val curlPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(1f)
                color = Color.parseColor("#D8CCB4")
            }

            init {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setWillNotDraw(false)
                setPadding(dp(20), dp(22), dp(20), dp(16))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#FDFBF5"), Color.parseColor("#F5EFE0"))
                ).apply {
                    cornerRadii = floatArrayOf(
                        dpf(4f), dpf(4f), dpf(4f), dpf(4f),
                        dpf(18f), dpf(18f), dpf(18f), dpf(18f)
                    )
                }

                // Top row: Weekday ribbon + Today/Offset pill
                val topRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(6)
                    }
                }
                weekdayTv = TextView(ctx).apply {
                    textSize = 18f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F5132"))
                    layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                }
                badgeTv = TextView(ctx).apply {
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    setPadding(dp(10), dp(4), dp(10), dp(4))
                }
                topRow.addView(weekdayTv)
                topRow.addView(badgeTv)
                addView(topRow)

                // Thin ornamental divider
                addView(View(ctx).apply {
                    setBackgroundColor(Color.parseColor("#DFD3BC"))
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(1)).apply {
                        bottomMargin = dp(10)
                    }
                })

                // Huge bold calendar day number
                dayNumTv = TextView(ctx).apply {
                    textSize = 84f
                    setTypeface(Typeface.SERIF, Typeface.BOLD)
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    setPadding(0, dp(2), 0, dp(2))
                }
                addView(dayNumTv)

                // Primary Month & Year
                monthYearTv = TextView(ctx).apply {
                    textSize = 19f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#1E293B"))
                    gravity = Gravity.CENTER
                    setPadding(0, dp(2), 0, dp(8))
                }
                addView(monthYearTv)

                // Secondary calendar date pill
                secondaryTv = TextView(ctx).apply {
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#475569"))
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#EBE3D1"))
                        cornerRadius = dpf(12f)
                    }
                    setPadding(dp(14), dp(6), dp(14), dp(6))
                    layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(14)
                    }
                }
                addView(secondaryTv)

                // Wisdom / Dhikr strip (like authentic wall calendars)
                wisdomTv = TextView(ctx).apply {
                    textSize = 12.5f
                    setTypeface(null, Typeface.ITALIC)
                    setTextColor(Color.parseColor("#5B4636"))
                    gravity = Gravity.CENTER
                    setLineSpacing(dpf(2f), 1.1f)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#F1E9D6"))
                        cornerRadius = dpf(12f)
                        setStroke(dp(1), Color.parseColor("#DFD2B7"))
                    }
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(10)
                    }
                }
                addView(wisdomTv)

                dragHintTv = TextView(ctx).apply {
                    text = Strings.tr(store.appLanguage, "👆 اسحب الورقة لتمزيقها وعرض اليوم التالي", "👆 Swipe or drag sheet to tear off for next day")
                    textSize = 11f
                    setTextColor(Color.parseColor("#8B7E6A"))
                    gravity = Gravity.CENTER
                }
                addView(dragHintTv)
            }

            fun bind(data: CalendarDayData) {
                weekdayTv.text = data.weekdayTitle
                weekdayTv.setTextColor(
                    if (data.isFriday) Color.parseColor("#B91C1C") else Color.parseColor("#0F5132")
                )
                badgeTv.text = data.headerBadge
                badgeTv.background = GradientDrawable().apply {
                    setColor(
                        when {
                            data.isToday -> Color.parseColor("#059669")
                            data.offsetFromToday > 0 -> Color.parseColor("#0284C7")
                            else -> Color.parseColor("#D97706")
                        }
                    )
                    cornerRadius = dpf(10f)
                }
                dayNumTv.text = data.mainDayNumber
                dayNumTv.setTextColor(
                    if (data.isFriday) Color.parseColor("#B91C1C") else Color.parseColor("#0F172A")
                )
                monthYearTv.text = data.mainMonthYear
                secondaryTv.text = data.secondaryFullDate
                wisdomTv.text = data.wisdomText
            }

            override fun dispatchDraw(canvas: Canvas) {
                super.dispatchDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                // Perforated tear-off dots near top edge
                val yPerf = dpf(8f)
                var x = dpf(14f)
                while (x < w - dpf(14f)) {
                    canvas.drawCircle(x, yPerf, dpf(2.2f), perfPaint)
                    x += dpf(10f)
                }
                // Subtle bottom-left / bottom-right curled page corner visual cue
                val foldSize = dpf(26f)
                val curlPath = Path().apply {
                    moveTo(w - foldSize, h)
                    lineTo(w, h - foldSize)
                    lineTo(w - foldSize, h - foldSize)
                    close()
                }
                curlPaint.shader = LinearGradient(
                    w - foldSize, h - foldSize, w, h,
                    Color.parseColor("#E3D7BE"), Color.parseColor("#C7B797"),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(curlPath, curlPaint)
                canvas.drawRoundRect(
                    RectF(dpf(0.5f), dpf(0.5f), w - dpf(0.5f), h - dpf(0.5f)),
                    dpf(16f), dpf(16f), borderPaint
                )
            }
        }

        // Root overlay layout
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#CC070C17"))
            setPadding(dp(18), dp(22), dp(18), dp(20))
        }

        val outerCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        // Top close + title bar
        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        topBar.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🗓️ نتيجة ميقات المسلم", "🗓️ Miqat Al-Muslim Wall Calendar")
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FDE68A"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        topBar.addView(TextView(context).apply {
            text = "✕"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#33FFFFFF"))
                cornerRadius = dpf(14f)
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnClickListener { dlg.dismiss() }
        })
        outerCol.addView(topBar)

        // Wall Calendar Frame (Header Plate + Paper Stack)
        val calendarFrame = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Realistic Metallic / Ornamental Wall Header Plate
        val headerPlate = object : LinearLayout(context) {
            private val rivetPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.5f)
                color = Color.parseColor("#F5D061")
            }

            override fun dispatchDraw(canvas: Canvas) {
                super.dispatchDraw(canvas)
                val w = width.toFloat()
                // Two metallic rivets holding the calendar pad
                val rY = dpf(14f)
                for (rx in floatArrayOf(w * 0.14f, w * 0.86f)) {
                    rivetPaint.shader = RadialGradient(
                        rx - dpf(2f), rY - dpf(2f), dpf(7f),
                        Color.parseColor("#FEF3C7"), Color.parseColor("#92400E"),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(rx, rY, dpf(5.5f), rivetPaint)
                }
                // Center hanging ring at top edge
                canvas.drawCircle(w / 2f, dpf(10f), dpf(5f), ringPaint)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setWillNotDraw(false)
            setPadding(dp(16), dp(22), dp(16), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0F3D2E"), Color.parseColor("#0A281E"))
            ).apply {
                cornerRadii = floatArrayOf(
                    dpf(22f), dpf(22f), dpf(22f), dpf(22f),
                    dpf(4f), dpf(4f), dpf(4f), dpf(4f)
                )
                setStroke(dp(1), Color.parseColor("#99F5D061"))
            }
            elevation = dpf(10f)
        }

        // Calendar Type Switcher (Hijri vs Gregorian) inside the Header Plate
        val modeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#33000000"))
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#44F5D061"))
            }
            setPadding(dp(4), dp(4), dp(4), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val btnHijri = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🌙 التقويم الهجري", "🌙 Hijri")
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        val btnGreg = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "📅 التقويم الميلادي", "📅 Gregorian")
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        modeRow.addView(btnHijri)
        modeRow.addView(btnGreg)
        headerPlate.addView(modeRow)

        val ramadanNoteTv = TextView(context).apply {
            textSize = 11.5f
            setTextColor(Color.parseColor("#FDE68A"))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        headerPlate.addView(ramadanNoteTv)
        calendarFrame.addView(headerPlate)

        // Paper Stack Container (underneath sheets + next sheet + active draggable top sheet)
        val stackHost = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Decorative bottom paper thickness layers (3 stacked edges)
        val padLayer3 = View(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#C7BCA5"))
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, dpf(18f), dpf(18f), dpf(18f), dpf(18f))
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                leftMargin = dp(8); rightMargin = dp(8); topMargin = dp(12)
            }
        }
        val padLayer2 = View(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#DDD3BE"))
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, dpf(18f), dpf(18f), dpf(18f), dpf(18f))
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                leftMargin = dp(4); rightMargin = dp(4); topMargin = dp(6)
            }
        }

        val underSheet = CalendarPaperSheet(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
            elevation = dpf(4f)
        }
        val topSheet = CalendarPaperSheet(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
            elevation = dpf(9f)
        }

        stackHost.addView(padLayer3)
        stackHost.addView(padLayer2)
        stackHost.addView(underSheet)
        stackHost.addView(topSheet)
        calendarFrame.addView(stackHost)
        outerCol.addView(calendarFrame)

        fun refreshVisuals() {
            val activeBg = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#D97706"), Color.parseColor("#F59E0B"))
            ).apply { cornerRadius = dpf(10f) }

            if (useHijriPrimary) {
                btnHijri.background = activeBg
                btnHijri.setTextColor(Color.parseColor("#0A1124"))
                btnGreg.background = null
                btnGreg.setTextColor(Color.parseColor("#CBD5E1"))
            } else {
                btnGreg.background = activeBg
                btnGreg.setTextColor(Color.parseColor("#0A1124"))
                btnHijri.background = null
                btnHijri.setTextColor(Color.parseColor("#CBD5E1"))
            }

            topSheet.bind(computeDayData(dayOffset))
            underSheet.bind(computeDayData(dayOffset + 1))

            val (ramDays, ramCurDay) = PrayerCalculator.getRamadanCountdown(store.hijriOffsetDays)
            ramadanNoteTv.text = if (ramCurDay > 0) {
                Strings.tr(store.appLanguage, "🌙 اليوم $ramCurDay من شهر رمضان المبارك", "🌙 Day $ramCurDay of Ramadan")
            } else {
                Strings.tr(store.appLanguage, "🌙 باقي $ramDays يومًا على شهر رمضان المبارك", "🌙 $ramDays days until Ramadan")
            }
        }

        fun tearOffToNextDay(dirX: Float = 1f) {
            if (isAnimating) return
            isAnimating = true
            underSheet.bind(computeDayData(dayOffset + 1))

            val moveY = ObjectAnimator.ofFloat(topSheet, "translationY", topSheet.translationY, dpf(440f))
            val moveX = ObjectAnimator.ofFloat(topSheet, "translationX", topSheet.translationX, dirX * dpf(120f))
            val rot = ObjectAnimator.ofFloat(topSheet, "rotation", topSheet.rotation, dirX * 22f)
            val fade = ObjectAnimator.ofFloat(topSheet, "alpha", topSheet.alpha, 0f)
            AnimatorSet().apply {
                playTogether(moveY, moveX, rot, fade)
                duration = 340L
                interpolator = AccelerateInterpolator(1.35f)
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        dayOffset++
                        topSheet.translationX = 0f
                        topSheet.translationY = 0f
                        topSheet.rotation = 0f
                        topSheet.alpha = 1f
                        refreshVisuals()
                        isAnimating = false
                    }
                })
                start()
            }
        }

        fun returnPreviousDay() {
            if (isAnimating) return
            isAnimating = true
            // Under sheet stays showing current day while previous day flies back on top!
            underSheet.bind(computeDayData(dayOffset))
            dayOffset--
            topSheet.bind(computeDayData(dayOffset))
            topSheet.translationY = dpf(360f)
            topSheet.translationX = dpf(-70f)
            topSheet.rotation = -16f
            topSheet.alpha = 0.25f

            val moveY = ObjectAnimator.ofFloat(topSheet, "translationY", dpf(360f), 0f)
            val moveX = ObjectAnimator.ofFloat(topSheet, "translationX", dpf(-70f), 0f)
            val rot = ObjectAnimator.ofFloat(topSheet, "rotation", -16f, 0f)
            val fade = ObjectAnimator.ofFloat(topSheet, "alpha", 0.25f, 1f)
            AnimatorSet().apply {
                playTogether(moveY, moveX, rot, fade)
                duration = 360L
                interpolator = DecelerateInterpolator(1.5f)
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        refreshVisuals()
                        isAnimating = false
                    }
                })
                start()
            }
        }

        // Touch drag / swipe physics on topSheet
        var downRawX = 0f
        var downRawY = 0f
        topSheet.setOnTouchListener { v, ev ->
            if (isAnimating) return@setOnTouchListener true
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    v.pivotX = v.width * 0.5f
                    v.pivotY = 0f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downRawX
                    val dy = ev.rawY - downRawY
                    v.translationX = dx * 0.85f
                    v.translationY = dy.coerceAtLeast(-dpf(24f)) * 0.85f
                    v.rotation = (dx / dpf(18f)).coerceIn(-22f, 22f)
                    val dist = kotlin.math.hypot(dx.toDouble(), dy.coerceAtLeast(0f).toDouble()).toFloat()
                    v.alpha = (1f - (dist / dpf(520f))).coerceIn(0.45f, 1f)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = ev.rawX - downRawX
                    val dy = ev.rawY - downRawY
                    val dist = kotlin.math.hypot(dx.toDouble(), dy.coerceAtLeast(0f).toDouble()).toFloat()
                    if (dist >= dpf(85f) || dy >= dpf(75f)) {
                        val dir = if (dx < -dpf(20f)) -1f else 1f
                        tearOffToNextDay(dir)
                    } else {
                        // Snap back softly
                        v.animate().translationX(0f).translationY(0f).rotation(0f).alpha(1f)
                            .setDuration(240L).setInterpolator(OvershootInterpolator(1.2f)).start()
                    }
                    true
                }
                else -> false
            }
        }

        btnHijri.setOnClickListener {
            if (!useHijriPrimary) { useHijriPrimary = true; refreshVisuals() }
        }
        btnGreg.setOnClickListener {
            if (useHijriPrimary) { useHijriPrimary = false; refreshVisuals() }
        }

        // Action Controls Row: Return Arrow (↩), Today (📍), Tear Next (📄)
        val ctrlRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        fun makeActionPill(label: String, c1: String, c2: String, weight: Float, onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = label
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
                ).apply { cornerRadius = dpf(14f) }
                setPadding(dp(10), dp(11), dp(10), dp(11))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                    marginStart = dp(4); marginEnd = dp(4)
                }
                setOnClickListener { onClick() }
            }
        }

        ctrlRow.addView(makeActionPill(
            Strings.tr(store.appLanguage, "↩ إرجاع الورقة", "↩ Undo / Prev"),
            "#B45309", "#D97706", 1.15f
        ) { returnPreviousDay() })

        ctrlRow.addView(makeActionPill(
            Strings.tr(store.appLanguage, "📍 اليوم", "📍 Today"),
            "#334155", "#475569", 0.75f
        ) {
            if (dayOffset != 0 && !isAnimating) {
                dayOffset = 0
                refreshVisuals()
            }
        })

        ctrlRow.addView(makeActionPill(
            Strings.tr(store.appLanguage, "📄 اقطع لليوم التالي", "📄 Tear Next Day"),
            "#059669", "#10B981", 1.25f
        ) { tearOffToNextDay(1f) })

        outerCol.addView(ctrlRow)

        // Hijri Moon-Sighting Adjustment Footer (-1 / Auto / +1)
        val adjRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        fun makeSmallBtn(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
            text = label
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#26FFFFFF"))
                cornerRadius = dpf(10f)
            }
            setPadding(dp(10), dp(7), dp(10), dp(7))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(3); marginEnd = dp(3)
            }
            setOnClickListener { onClick() }
        }
        adjRow.addView(makeSmallBtn(Strings.tr(store.appLanguage, "-1 يوم هجري", "-1d Hijri")) {
            store.hijriOffsetDays = (store.hijriOffsetDays - 1).coerceIn(-2, 2); refreshVisuals()
        })
        adjRow.addView(makeSmallBtn(Strings.tr(store.appLanguage, "أم القرى (0)", "Umm Al-Qura")) {
            store.hijriOffsetDays = 0; refreshVisuals()
        })
        adjRow.addView(makeSmallBtn(Strings.tr(store.appLanguage, "+1 يوم هجري", "+1d Hijri")) {
            store.hijriOffsetDays = (store.hijriOffsetDays + 1).coerceIn(-2, 2); refreshVisuals()
        })
        outerCol.addView(adjRow)

        // Auto tear-off animation when opening the calendar on a new day (rips yesterday's sheet -> reveals today!)
        val todayKey = store.todayStr()
        val prevSeen = store.lastCalendarSeenDate
        val shouldAutoTearNewDay = prevSeen.isNotEmpty() && prevSeen < todayKey
        store.lastCalendarSeenDate = todayKey
        if (shouldAutoTearNewDay) {
            dayOffset = -1
        }

        refreshVisuals()
        root.addView(outerCol)
        dlg.setContentView(root)
        dlg.show()

        if (shouldAutoTearNewDay) {
            outerCol.postDelayed({
                if (dlg.isShowing && dayOffset == -1 && !isAnimating) {
                    tearOffToNextDay(1f)
                }
            }, 420L)
        }
    }
}
