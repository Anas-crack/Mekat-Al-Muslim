package com.muslimtimekeeper.app.ui

import com.muslimtimekeeper.app.core.Strings

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.Window
import android.widget.*
import com.muslimtimekeeper.app.core.FamilyCloudSync
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.QrCodeHelper
import com.muslimtimekeeper.app.core.RemoteChildReport
import com.muslimtimekeeper.app.core.RemoteRestrictedApp
import java.util.Locale

/**
 * Full-Screen Executive Parental Command Center (مركز القيادة الأبوية):
 * - Organized into 3 spacious tabs:
 *   0: 📊 القيادة والامتحان (Overview, Custom Phone Lock by min/hr/day/month/year, Remote Exam Mode)
 *   1: 📱 التطبيقات والتقييد (Persistent Locked Apps + Custom Duration App Lock/Limit)
 *   2: 📶 التحكم بالإنترنت (Complete Internet Cut-off + Custom Quota in MB/GB per Day/Month/Year)
 */
object ParentCommandCenterDialog {

    fun show(context: Context, store: PrefsStore, onRelockVault: (() -> Unit)? = null) {
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        fun dpf(v: Float): Float = v * dm.density
        val ar = store.isArabic
        val uiHandler = Handler(Looper.getMainLooper())

        val code = store.familyCode.ifBlank { FamilyCloudSync.generateFamilyCode().also { store.familyCode = it } }

        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)

        fun cardBg(strokeHex: String, fillHex: String = "#111C2E") = GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = dpf(16f)
            setStroke(dp(1), Color.parseColor(strokeHex))
        }

        fun gradBtn(c1: String, c2: String, rad: Float = 12f) = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dpf(rad) }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#060D1A"), Color.parseColor("#0B1628"), Color.parseColor("#08101E"))
            )
            setPadding(dp(14), dp(14), dp(14), dp(12))
        }

        // Executive Top Header Bar
        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🛡️ مركز القيادة الأبوية", "🛡️ Parental Command Center")
            textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        })
        titleCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "كود العائلة السحابي: $code", "Cloud Family Code: $code")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
        })
        val refreshBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🔄 تحديث", "🔄 Sync")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradBtn("#0284C7", "#0EA5E9", 10f)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
        }
        val closeBtn = TextView(context).apply {
            text = "✕"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = gradBtn("#475569", "#334155", 10f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { dlg.dismiss() }
        }
        val relockBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🔒 إغلاق الخزنة مجدداً", "🔒 Lock Vault")
            textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradBtn("#D97706", "#F59E0B", 10f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                dlg.dismiss()
                onRelockVault?.invoke()
            }
        }
        val rewardsBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🎁 الجوائز", "🎁 Rewards")
            textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#06382B"))
            background = gradBtn("#F3E5AB", "#D4AF37", 10f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                com.muslimtimekeeper.app.ui.compose.screens.MonthlyRewardsDialog.show(context, store, startOnParentTab = true)
            }
        }
        val qrBtn = TextView(context).apply {
            text = "📱 QR"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = gradBtn("#059669", "#10B981", 10f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                showFamilyQrDialog(context, store, code)
            }
        }
        topBar.addView(titleCol)
        topBar.addView(rewardsBtn)
        topBar.addView(qrBtn)
        topBar.addView(relockBtn)
        topBar.addView(refreshBtn)
        topBar.addView(closeBtn)
        root.addView(topBar)

        // Child Switcher Row
        val childSelectorScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        val childSelectorRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        childSelectorScroll.addView(childSelectorRow)
        root.addView(childSelectorScroll)

        // 3 Executive Menu Tabs
        var activeTab = 0
        val tabBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }
        val tabLabels = if (ar) {
            listOf("📊 القيادة والامتحان", "📱 التطبيقات", "📶 الإنترنت")
        } else {
            listOf("📊 Control & Exam", "📱 Apps", "📶 Internet")
        }
        val tabBtns = mutableListOf<TextView>()

        val contentScroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val contentCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        contentScroll.addView(contentCol)

        var loadedChildren: List<RemoteChildReport> = emptyList()
        var selectedChildId: String? = null
        val sessionBlockedByChild = mutableMapOf<String, MutableMap<String, RemoteRestrictedApp>>()
        val sessionUnblockedByChild = mutableMapOf<String, MutableSet<String>>()
        val sessionExamByChild = mutableMapOf<String, Boolean>()

        fun effectiveRestrictedApps(ch: RemoteChildReport): List<RemoteRestrictedApp> {
            val map = LinkedHashMap<String, RemoteRestrictedApp>()
            val unblocked = sessionUnblockedByChild[ch.childId].orEmpty()
            for (r in ch.restrictedApps) {
                if (r.packageName.lowercase(Locale.US) !in unblocked) {
                    map[r.packageName.lowercase(Locale.US)] = r
                }
            }
            sessionBlockedByChild[ch.childId]?.forEach { (k, v) ->
                if (k !in unblocked) map[k] = v
            }
            return map.values.toList()
        }

        fun convertToMinutes(amount: Int, unitIdx: Int): Int {
            val safeAmt = amount.coerceAtLeast(1)
            val minsLong = when (unitIdx) {
                0 -> safeAmt.toLong()                    // Minutes
                1 -> safeAmt.toLong() * 60L              // Hours
                2 -> safeAmt.toLong() * 1440L            // Days
                3 -> safeAmt.toLong() * 43_200L          // Months (30 days)
                else -> safeAmt.toLong() * 525_600L      // Years (365 days)
            }
            return minsLong.coerceIn(1L, 5_256_000L).toInt()
        }

        fun updateTabStyles() {
            tabBtns.forEachIndexed { idx, tv ->
                val sel = (idx == activeTab)
                tv.background = if (sel) gradBtn("#059669", "#10B981", 12f) else cardBg("#334155", "#1E293B")
                tv.setTextColor(if (sel) Color.WHITE else Color.parseColor("#CBD5E1"))
            }
        }

        lateinit var renderContent: () -> Unit

        tabLabels.forEachIndexed { idx, lbl ->
            val tb = TextView(context).apply {
                text = lbl; textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                setPadding(dp(6), dp(10), dp(6), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < tabLabels.lastIndex) marginEnd = dp(5)
                }
                setOnClickListener {
                    activeTab = idx
                    updateTabStyles()
                    renderContent()
                }
            }
            tabBtns.add(tb)
            tabBar.addView(tb)
        }
        updateTabStyles()
        root.addView(tabBar)
        root.addView(contentScroll)

        renderContent = {
            contentCol.removeAllViews()
            childSelectorRow.removeAllViews()

            if (loadedChildren.isEmpty()) {
                contentCol.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "⏳ لا يوجد أبناء مربوطون بهذا الكود ($code) بعد.\nافتح التطبيق على هاتف ابنك وأدخل الكود $code واضغط «مزامنة الآن».", "No linked children yet for code $code.")
                    textSize = 14f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER
                    setPadding(dp(16), dp(48), dp(16), dp(24))
                })
            } else {
                if (selectedChildId == null || loadedChildren.none { it.childId == selectedChildId }) {
                    selectedChildId = loadedChildren.first().childId
                }
                for (childItem in loadedChildren) {
                    val isSel = (childItem.childId == selectedChildId)
                    childSelectorRow.addView(TextView(context).apply {
                        text = "👦 ${childItem.name}"
                        textSize = 13f; setTypeface(null, Typeface.BOLD)
                        setTextColor(if (isSel) Color.WHITE else Color.parseColor("#CBD5E1"))
                        background = if (isSel) gradBtn("#0284C7", "#0EA5E9", 14f) else cardBg("#334155", "#1E293B")
                        setPadding(dp(14), dp(8), dp(14), dp(8))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                            marginEnd = dp(6)
                        }
                        setOnClickListener {
                            selectedChildId = childItem.childId
                            renderContent()
                        }
                    })
                }

                val ch = loadedChildren.firstOrNull { it.childId == selectedChildId }
                if (ch != null) {
                    val restrictedList = effectiveRestrictedApps(ch)
                    val restrictedPkgSet = restrictedList.map { it.packageName.lowercase(Locale.US) }.toSet()

                    fun sendUnblockApp(pkg: String, appName: String) {
                        Thread {
                            val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "UNBLOCK_APP", pkg = pkg, appName = appName, minutes = 0)
                            uiHandler.post {
                                if (ok) {
                                    val key = pkg.lowercase(Locale.US)
                                    sessionUnblockedByChild.getOrPut(ch.childId) { mutableSetOf() }.add(key)
                                    sessionBlockedByChild[ch.childId]?.remove(key)
                                    renderContent()
                                    Toast.makeText(context, Strings.tr(store.appLanguage, "🔓 تم فتح تطبيق $appName على هاتف ${ch.name}!", "🔓 Unblocked $appName!"), Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    }

                    when (activeTab) {
                        // TAB 0: Overview, Custom Phone Lock & Remote Exam Mode
                        0 -> {
                            val agoMin = maxOf(0L, (System.currentTimeMillis() - ch.lastSeenMs) / 60_000L)
                            val tH = ch.todayTotalMinutes / 60; val tM = ch.todayTotalMinutes % 60
                            val wH = ch.weeklyTotalMinutes / 60; val wM = ch.weeklyTotalMinutes % 60
                            val pSummary = listOf("Fajr" to "الفجر", "Dhuhr" to "الظهر", "Asr" to "العصر", "Maghrib" to "المغرب", "Isha" to "العشاء")
                                .joinToString("  •  ") { (k, lbl) ->
                                    val st = ch.prayers[k] ?: ""
                                    "$lbl: ${if (st == "DONE") "✅" else if (st == "MISSED") "❌" else "⏳"}"
                                }

                            val statCard = LinearLayout(context).apply {
                                orientation = LinearLayout.VERTICAL; background = cardBg(if (ch.isBanned) "#EF4444" else "#10B981")
                                setPadding(dp(14), dp(14), dp(14), dp(14))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                            }
                            statCard.addView(TextView(context).apply {
                                text = "👦 ${ch.name} (${ch.age} سنة)  •  آخر اتصال منذ $agoMin د"
                                textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399"))
                            })
                            statCard.addView(TextView(context).apply {
                                text = "⏱️ استخدام اليوم: ${tH}س ${tM}د   |   الأسبوع: ${wH}س ${wM}د\n🕌 الصلوات: $pSummary"
                                textSize = 12.5f; setTextColor(Color.parseColor("#E2E8F0")); setPadding(0, dp(6), 0, dp(6))
                                setLineSpacing(dpf(3f), 1.15f)
                            })
                            if (ch.isBanned) {
                                statCard.addView(TextView(context).apply {
                                    text = "⛔ الهاتف مقفول حالياً (المتبقي ${ch.banRemainingMinutes} دقيقة)"
                                    textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5"))
                                })
                            }
                            statCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "🗑️ حذف ${ch.name} من المراقبة", "🗑️ Remove ${ch.name} from Monitoring")
                                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5"))
                                gravity = Gravity.CENTER
                                background = cardBg("#EF4444", "#2A1215")
                                setPadding(dp(10), dp(8), dp(10), dp(8))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                                    topMargin = dp(8)
                                }
                                setOnClickListener {
                                    AlertDialog.Builder(context)
                                        .setTitle(Strings.tr(store.appLanguage, "حذف الابن من المراقبة", "Remove Child"))
                                        .setMessage(Strings.tr(store.appLanguage, "هل أنت متأكد من حذف «${ch.name}» وإزالة جهازه من قائمة المراقبة؟", "Are you sure you want to remove ${ch.name} from monitoring?"))
                                        .setPositiveButton(Strings.tr(store.appLanguage, "نعم، حذف", "Yes, Remove")) { _, _ ->
                                            Thread {
                                                val ok = FamilyCloudSync.removeChild(code, ch.childId)
                                                uiHandler.post {
                                                    if (ok) {
                                                        loadedChildren = loadedChildren.filterNot { it.childId == ch.childId }
                                                        if (selectedChildId == ch.childId) {
                                                            selectedChildId = loadedChildren.firstOrNull()?.childId
                                                        }
                                                        renderContent()
                                                        Toast.makeText(context, Strings.tr(store.appLanguage, "✅ تم حذف ${ch.name} من المراقبة بنجاح", "✅ Removed ${ch.name}"), Toast.LENGTH_LONG).show()
                                                    } else {
                                                        Toast.makeText(context, Strings.tr(store.appLanguage, "⚠️ تعذر الحذف، تحقق من الاتصال بالإنترنت", "⚠️ Could not remove child"), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }.start()
                                        }
                                        .setNegativeButton(Strings.tr(store.appLanguage, "إلغاء", "Cancel"), null)
                                        .show()
                                }
                            })
                            contentCol.addView(statCard)

                            // Custom Phone Lock Card (Minutes / Hours / Days / Months / Years)
                            val lockCard = LinearLayout(context).apply {
                                orientation = LinearLayout.VERTICAL; background = cardBg("#EF4444")
                                setPadding(dp(14), dp(14), dp(14), dp(14))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                            }
                            lockCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "🔒 قفل هاتف ${ch.name} بالكامل لمدة مخصصة", "🔒 Lock ${ch.name}'s Phone for Custom Duration")
                                textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5"))
                                setPadding(0, 0, 0, dp(8))
                            })
                            val lockRow = LinearLayout(context).apply {
                                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                            }
                            val durIn = EditText(context).apply {
                                setText("30"); inputType = InputType.TYPE_CLASS_NUMBER
                                gravity = Gravity.CENTER; setTextColor(Color.WHITE); textSize = 14f
                                background = cardBg("#64748B", "#1E293B"); setPadding(dp(8), dp(8), dp(8), dp(8))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                            }
                            val unitLabels = if (ar) arrayOf("دقيقة", "ساعة", "يوم", "شهر", "سنة") else arrayOf("Minutes", "Hours", "Days", "Months", "Years")
                            var selectedUnitIdx = 0
                            val unitBtn = TextView(context).apply {
                                text = "${unitLabels[0]} ▾"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = cardBg("#38BDF8", "#1E293B"); setPadding(dp(12), dp(10), dp(12), dp(10))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                                setOnClickListener {
                                    AlertDialog.Builder(context)
                                        .setTitle(Strings.tr(store.appLanguage, "اختر وحدة المدة", "Choose Unit"))
                                        .setItems(unitLabels) { _, w -> selectedUnitIdx = w; text = "${unitLabels[w]} ▾" }
                                        .show()
                                }
                            }
                            val lockNowBtn = TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "🔒 قفل الآن", "🔒 Lock Now")
                                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = gradBtn("#B91C1C", "#EF4444", 10f); setPadding(dp(14), dp(10), dp(14), dp(10))
                                setOnClickListener {
                                    val amt = (durIn.text.toString().toIntOrNull() ?: 30).coerceAtLeast(1)
                                    val totalMins = convertToMinutes(amt, selectedUnitIdx)
                                    Thread {
                                        val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "LOCK_PHONE_CUSTOM", minutes = totalMins)
                                        uiHandler.post {
                                            Toast.makeText(context, if (ok) "✅ تم إرسال أمر قفل الهاتف لمدة $amt ${unitLabels[selectedUnitIdx]}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show()
                                        }
                                    }.start()
                                }
                            }
                            lockRow.addView(durIn); lockRow.addView(unitBtn); lockRow.addView(lockNowBtn)
                            lockCard.addView(lockRow)

                            val quickRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                            quickRow.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "🔓 فك قفل الهاتف", "🔓 Unlock Phone")
                                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = gradBtn("#059669", "#10B981", 10f); setPadding(dp(10), dp(10), dp(10), dp(10))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                                setOnClickListener {
                                    Thread {
                                        val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "UNBAN")
                                        uiHandler.post { Toast.makeText(context, if (ok) "✅ تم إرسال أمر فك القفل لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                                    }.start()
                                }
                            })
                            quickRow.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "➕ منح +30 دقيقة", "➕ Grant +30m")
                                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = gradBtn("#0284C7", "#0EA5E9", 10f); setPadding(dp(10), dp(10), dp(10), dp(10))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                                setOnClickListener {
                                    Thread {
                                        val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "ADD_30_MIN", minutes = 30)
                                        uiHandler.post { Toast.makeText(context, if (ok) "✅ تم منح +30 دقيقة لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                                    }.start()
                                }
                            })
                            lockCard.addView(quickRow)
                            contentCol.addView(lockCard)

                            // Remote Exam Mode Card
                            val childExamOn = sessionExamByChild[ch.childId] ?: ch.examModeActive
                            val examCard = LinearLayout(context).apply {
                                orientation = LinearLayout.VERTICAL; background = cardBg("#8B5CF6")
                                setPadding(dp(14), dp(14), dp(14), dp(14))
                            }
                            examCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "📚 وضع الامتحان عن بعد", "📚 Remote Exam Mode")
                                textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#C4B5FD"))
                                setPadding(0, 0, 0, dp(6))
                            })
                            examCard.addView(TextView(context).apply {
                                text = if (childExamOn) {
                                    Strings.tr(store.appLanguage, "📚 وضع الامتحان: مفعّل حالياً ✅ (اضغط لإيقافه عن بعد)", "📚 Exam Mode: ACTIVE (Tap to Turn Off)")
                                } else {
                                    Strings.tr(store.appLanguage, "📚 تفعيل وضع الامتحان عن بعد لهاتف ${ch.name}", "📚 Activate Exam Mode Remotely")
                                }
                                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = if (childExamOn) gradBtn("#B91C1C", "#EF4444", 12f) else gradBtn("#7C3AED", "#6366F1", 12f)
                                setPadding(dp(12), dp(11), dp(12), dp(11))
                                setOnClickListener {
                                    if (childExamOn) {
                                        Thread {
                                            val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "DISABLE_EXAM_MODE", minutes = 0)
                                            uiHandler.post {
                                                if (ok) {
                                                    sessionExamByChild[ch.childId] = false
                                                    renderContent()
                                                    Toast.makeText(context, "✅ تم إيقاف وضع الامتحان لهاتف ${ch.name}!", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }.start()
                                    } else {
                                        val boxIn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(10), dp(18), dp(4)) }
                                        val gradesArr = if (ar) ExamModeDialog.GRADE_OPTIONS_AR else ExamModeDialog.GRADE_OPTIONS_EN
                                        var chosenGradeIdx = gradesArr.indexOfFirst { it.equals(ch.examGrade, ignoreCase = true) }.let { if (it >= 0) it else 0 }

                                        boxIn.addView(TextView(context).apply {
                                            text = Strings.tr(store.appLanguage, "🎓 اختر الصف الدراسي:", "🎓 Select Grade:")
                                            textSize = 13f; setTypeface(null, Typeface.BOLD); setPadding(0, dp(4), 0, dp(4))
                                        })
                                        val gradeSpinner = Spinner(context).apply {
                                            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, gradesArr)
                                            setSelection(chosenGradeIdx)
                                            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                                                override fun onItemSelected(p: AdapterView<*>?, v: android.view.View?, pos: Int, id: Long) { chosenGradeIdx = pos }
                                                override fun onNothingSelected(p: AdapterView<*>?) {}
                                            }
                                        }
                                        boxIn.addView(gradeSpinner)

                                        boxIn.addView(TextView(context).apply {
                                            text = Strings.tr(store.appLanguage, "📅 عدد أيام الامتحان:", "📅 Number of Exam Days:")
                                            textSize = 13f; setTypeface(null, Typeface.BOLD); setPadding(0, dp(10), 0, dp(4))
                                        })
                                        val daysIn = EditText(context).apply { hint = Strings.tr(store.appLanguage, "عدد أيام الامتحان (1 إلى 30)", "Exam days (1-30)"); setText("7"); inputType = InputType.TYPE_CLASS_NUMBER }
                                        boxIn.addView(daysIn)

                                        AlertDialog.Builder(context)
                                            .setTitle(Strings.tr(store.appLanguage, "📚 تفعيل وضع الامتحان لـ ${ch.name}", "📚 Activate Exam Mode for ${ch.name}"))
                                            .setView(boxIn)
                                            .setPositiveButton(Strings.tr(store.appLanguage, "تفعيل الآن", "Activate Now")) { _, _ ->
                                                val d = (daysIn.text.toString().toIntOrNull() ?: 7).coerceIn(1, 30)
                                                val gr = gradesArr[chosenGradeIdx.coerceIn(0, gradesArr.lastIndex)]
                                                Thread {
                                                    val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "ENABLE_EXAM_MODE", appName = gr, minutes = d)
                                                    uiHandler.post {
                                                        if (ok) {
                                                            sessionExamByChild[ch.childId] = true
                                                            renderContent()
                                                            Toast.makeText(context, "✅ تم تفعيل وضع الامتحان ($gr - $d أيام) على هاتف ${ch.name}!", Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                }.start()
                                            }
                                            .setNegativeButton(Strings.tr(store.appLanguage, "إلغاء", "Cancel"), null)
                                            .show()
                                    }
                                }
                            })
                            contentCol.addView(examCard)
                        }

                        // TAB 1: Apps & Custom Duration Restrictions
                        1 -> {
                            if (restrictedList.isNotEmpty()) {
                                val blkCard = LinearLayout(context).apply {
                                    orientation = LinearLayout.VERTICAL; background = cardBg("#EF4444", "#2A1215")
                                    setPadding(dp(14), dp(12), dp(14), dp(12))
                                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                                }
                                blkCard.addView(TextView(context).apply {
                                    text = Strings.tr(store.appLanguage, "🔒 التطبيقات المحظورة / المقيّدة حالياً (${restrictedList.size}):", "🔒 Blocked / Restricted Apps (${restrictedList.size}):")
                                    textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5"))
                                    setPadding(0, 0, 0, dp(8))
                                })
                                for (rApp in restrictedList) {
                                    val rRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(4), 0, dp(4)) }
                                    val stTxt = if (rApp.isFullyBlocked) (Strings.tr(store.appLanguage, "محظور بالكامل", "Blocked")) else (Strings.tr(store.appLanguage, "حد ${rApp.limitMinutes} د", "${rApp.limitMinutes}m"))
                                    rRow.addView(TextView(context).apply {
                                        text = "• ${rApp.appName} ($stTxt)"; textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                                    })
                                    rRow.addView(TextView(context).apply {
                                        text = Strings.tr(store.appLanguage, "🔓 فتح التطبيق", "🔓 Unblock")
                                        textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                        background = gradBtn("#059669", "#10B981", 10f); setPadding(dp(10), dp(6), dp(10), dp(6))
                                        setOnClickListener { sendUnblockApp(rApp.packageName, rApp.appName) }
                                    })
                                    blkCard.addView(rRow)
                                }
                                contentCol.addView(blkCard)
                            }

                            val appsCard = LinearLayout(context).apply {
                                orientation = LinearLayout.VERTICAL; background = cardBg("#38BDF8")
                                setPadding(dp(14), dp(12), dp(14), dp(12))
                            }
                            appsCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "📱 كل تطبيقات وألعاب ${ch.name} (${ch.apps.size} تطبيق):", "📱 All Apps & Games on ${ch.name}'s Phone (${ch.apps.size}):")
                                textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
                                setPadding(0, 0, 0, dp(8))
                            })
                            val appsSearchIn = EditText(context).apply {
                                hint = Strings.tr(store.appLanguage, "🔍 ابحث عن لعبة أو تطبيق لحظرها فوراً...", "🔍 Search any app or game...")
                                setHintTextColor(Color.parseColor("#94A3B8"))
                                setTextColor(Color.WHITE); textSize = 13f
                                background = cardBg("#475569", "#0F172A")
                                setPadding(dp(12), dp(8), dp(12), dp(8))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                            }
                            appsCard.addView(appsSearchIn)
                            val appsListHolder = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                            appsCard.addView(appsListHolder)
                            val maxMin = maxOf(1, ch.apps.maxOfOrNull { it.todayMinutes } ?: 1)

                            fun populateFilteredApps(query: String) {
                                appsListHolder.removeAllViews()
                                val q = query.trim().lowercase(Locale.US)
                                val filtered = if (q.isEmpty()) ch.apps else ch.apps.filter {
                                    it.appName.lowercase(Locale.US).contains(q) || it.packageName.lowercase(Locale.US).contains(q)
                                }
                                if (filtered.isEmpty()) {
                                    appsListHolder.addView(TextView(context).apply {
                                        text = Strings.tr(store.appLanguage, "لا توجد تطبيقات مطابقة لبحثك.", "No matching apps.")
                                        textSize = 12.5f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, dp(8), 0, dp(8))
                                    })
                                    return
                                }
                                for (ap in filtered) {
                                val isRest = ap.packageName.lowercase(Locale.US) in restrictedPkgSet
                                val aRow = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(5), 0, dp(5)) }
                                val hdr = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                                val usageSub = if (ap.todayMinutes == 0 && ap.weeklyMinutes == 0) {
                                    Strings.tr(store.appLanguage, "مثبّت على الهاتف (لم يُستخدم اليوم)", "Installed (0m today)")
                                } else {
                                    "اليوم: ${ap.todayMinutes} د  |  الأسبوع: ${ap.weeklyMinutes} د"
                                }
                                hdr.addView(TextView(context).apply {
                                    text = "• ${ap.appName}\n   $usageSub"
                                    textSize = 12.5f; setTextColor(Color.parseColor("#E2E8F0"))
                                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                                })
                                hdr.addView(TextView(context).apply {
                                    text = if (isRest) (Strings.tr(store.appLanguage, "🔓 فتح / تعديل", "🔓 Edit")) else (Strings.tr(store.appLanguage, "🚫 قفل / تقييد", "🚫 Control"))
                                    textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                    background = if (isRest) gradBtn("#059669", "#10B981", 10f) else gradBtn("#DC2626", "#EF4444", 10f)
                                    setPadding(dp(10), dp(6), dp(10), dp(6))
                                    setOnClickListener {
                                        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(10), dp(18), dp(4)) }
                                        val customIn = EditText(context).apply {
                                            hint = Strings.tr(store.appLanguage, "اكتب المدة المخصصة (مثلاً: 30 أو 2)", "Custom duration")
                                            setText("30"); inputType = InputType.TYPE_CLASS_NUMBER
                                        }
                                        val units = if (ar) arrayOf("دقيقة (حد يومي)", "ساعة", "يوم", "شهر", "سنة") else arrayOf("Minutes", "Hours", "Days", "Months", "Years")
                                        var uIdx = 0
                                        val uSpinner = Spinner(context).apply {
                                            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, units)
                                            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                                                override fun onItemSelected(p: AdapterView<*>?, v: android.view.View?, pos: Int, id: Long) { uIdx = pos }
                                                override fun onNothingSelected(p: AdapterView<*>?) {}
                                            }
                                        }
                                        box.addView(customIn); box.addView(uSpinner)
                                        AlertDialog.Builder(context)
                                            .setTitle(Strings.tr(store.appLanguage, "التحكم في ${ap.appName}", "Control ${ap.appName}"))
                                            .setMessage(Strings.tr(store.appLanguage, "يمكنك حظر التطبيق بالكامل، أو كتابة أي مدة مخصصة، أو فك الحظر عنه.", "Block completely, set custom time, or unblock."))
                                            .setView(box)
                                            .setPositiveButton(Strings.tr(store.appLanguage, "تطبيق المدة المخصصة", "Apply Custom")) { _, _ ->
                                                val amt = (customIn.text.toString().toIntOrNull() ?: 30).coerceAtLeast(1)
                                                val mins = convertToMinutes(amt, uIdx)
                                                Thread {
                                                    val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "LIMIT_APP", pkg = ap.packageName, appName = ap.appName, minutes = mins)
                                                    uiHandler.post {
                                                        if (ok) {
                                                            val k = ap.packageName.lowercase(Locale.US)
                                                            sessionUnblockedByChild[ch.childId]?.remove(k)
                                                            sessionBlockedByChild.getOrPut(ch.childId) { mutableMapOf() }[k] = RemoteRestrictedApp(ap.appName, ap.packageName, mins, false)
                                                            renderContent()
                                                            Toast.makeText(context, "✅ تم تقييد ${ap.appName} لمدة $amt ${units[uIdx]}!", Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                }.start()
                                            }
                                            .setNeutralButton(Strings.tr(store.appLanguage, "🚫 حظر كامل", "🚫 Block All")) { _, _ ->
                                                Thread {
                                                    val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "LIMIT_APP", pkg = ap.packageName, appName = ap.appName, minutes = 0)
                                                    uiHandler.post {
                                                        if (ok) {
                                                            val k = ap.packageName.lowercase(Locale.US)
                                                            sessionUnblockedByChild[ch.childId]?.remove(k)
                                                            sessionBlockedByChild.getOrPut(ch.childId) { mutableMapOf() }[k] = RemoteRestrictedApp(ap.appName, ap.packageName, 1, true)
                                                            renderContent()
                                                            Toast.makeText(context, "🔒 تم حظر ${ap.appName} بالكامل!", Toast.LENGTH_LONG).show()
                                                        }
                                                    }
                                                }.start()
                                            }
                                            .setNegativeButton(Strings.tr(store.appLanguage, "🔓 فتح التطبيق", "🔓 Unblock")) { _, _ ->
                                                sendUnblockApp(ap.packageName, ap.appName)
                                            }
                                            .show()
                                    }
                                })
                                aRow.addView(hdr)
                                aRow.addView(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                                    max = maxMin; progress = ap.todayMinutes
                                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(5))
                                })
                                appsListHolder.addView(aRow)
                            }
                            }
                            populateFilteredApps("")
                            appsSearchIn.addTextChangedListener(object : TextWatcher {
                                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {
                                    populateFilteredApps(s?.toString() ?: "")
                                }
                                override fun afterTextChanged(s: Editable?) {}
                            })
                            contentCol.addView(appsCard)
                        }

                        // TAB 2: Internet Cut-off & Custom Data Quota (MB / GB per Day / Month / Year)
                        else -> {
                            val netCard = LinearLayout(context).apply {
                                orientation = LinearLayout.VERTICAL; background = cardBg("#0EA5E9")
                                setPadding(dp(14), dp(14), dp(14), dp(14))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                            }
                            netCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "📶 التحكم الكامل بالإنترنت على هاتف ${ch.name}", "📶 Full Internet Control for ${ch.name}")
                                textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
                                setPadding(0, 0, 0, dp(10))
                            })

                            // Instant Cut-Off / Restore Row
                            val cutRow = LinearLayout(context).apply {
                                orientation = LinearLayout.HORIZONTAL
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) }
                            }
                            cutRow.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "🚫 قفل الإنترنت بالكامل", "🚫 Cut Off Internet")
                                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = gradBtn("#B91C1C", "#EF4444", 12f); setPadding(dp(10), dp(11), dp(10), dp(11))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                                setOnClickListener {
                                    Thread {
                                        val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "BLOCK_INTERNET", minutes = 0)
                                        uiHandler.post { Toast.makeText(context, if (ok) "🚫 تم إرسال أمر قفل الإنترنت بالكامل لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                                    }.start()
                                }
                            })
                            cutRow.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "✅ فتح الإنترنت", "✅ Restore Internet")
                                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = gradBtn("#059669", "#10B981", 12f); setPadding(dp(10), dp(11), dp(10), dp(11))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                                setOnClickListener {
                                    Thread {
                                        val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "UNBLOCK_INTERNET", minutes = 0)
                                        uiHandler.post { Toast.makeText(context, if (ok) "✅ تم فتح الإنترنت وإلغاء التقييد لهاتف ${ch.name}!" else "⚠️ تعذر الإرسال", Toast.LENGTH_LONG).show() }
                                    }.start()
                                }
                            })
                            netCard.addView(cutRow)

                            // Custom Quota Builder (Amount + MB/GB + Day/Month/Year)
                            netCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "📊 تحديد كمية إنترنت مخصصة (بالميجابايت أو الجيجابايت):", "📊 Set Custom Internet Quota (MB or GB):")
                                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                                setPadding(0, 0, 0, dp(8))
                            })
                            val quotaIn = EditText(context).apply {
                                setText("2"); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                                gravity = Gravity.CENTER; setTextColor(Color.WHITE); textSize = 15f
                                background = cardBg("#64748B", "#1E293B"); setPadding(dp(10), dp(10), dp(10), dp(10))
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                            }
                            netCard.addView(quotaIn)

                            var isGbUnit = true
                            var periodIdx = 0 // 0=Day, 1=Month, 2=Year
                            val periodLabels = if (ar) arrayOf("باليوم", "بالشهر", "بالسنة") else arrayOf("Per Day", "Per Month", "Per Year")

                            val optRow = LinearLayout(context).apply {
                                orientation = LinearLayout.HORIZONTAL
                                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                            }
                            val unitToggle = TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "الوحدة: جيجابايت (GB) ▾", "Unit: GB ▾")
                                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = cardBg("#38BDF8", "#1E293B"); setPadding(dp(10), dp(10), dp(10), dp(10))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                                setOnClickListener {
                                    isGbUnit = !isGbUnit
                                    text = if (isGbUnit) (Strings.tr(store.appLanguage, "الوحدة: جيجابايت (GB) ▾", "Unit: GB ▾"))
                                    else (Strings.tr(store.appLanguage, "الوحدة: ميجابايت (MB) ▾", "Unit: MB ▾"))
                                }
                            }
                            val periodBtn = TextView(context).apply {
                                text = "${Strings.tr(store.appLanguage, "الفترة", "Period")}: ${periodLabels[0]} ▾"
                                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = cardBg("#F59E0B", "#1E293B"); setPadding(dp(10), dp(10), dp(10), dp(10))
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                                setOnClickListener {
                                    periodIdx = (periodIdx + 1) % periodLabels.size
                                    text = "${Strings.tr(store.appLanguage, "الفترة", "Period")}: ${periodLabels[periodIdx]} ▾"
                                }
                            }
                            optRow.addView(unitToggle); optRow.addView(periodBtn)
                            netCard.addView(optRow)

                            netCard.addView(TextView(context).apply {
                                text = Strings.tr(store.appLanguage, "💾 تطبيق حد الإنترنت المخصص على هاتف ${ch.name}", "💾 Apply Custom Internet Quota")
                                textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                background = gradBtn("#0284C7", "#0EA5E9", 12f); setPadding(dp(12), dp(12), dp(12), dp(12))
                                setOnClickListener {
                                    val numVal = quotaIn.text.toString().trim().toDoubleOrNull() ?: 1.0
                                    val totalMb = (if (isGbUnit) numVal * 1024.0 else numVal).toInt().coerceIn(50, 500_000)
                                    val periodCode = when (periodIdx) { 0 -> "DAY"; 1 -> "MONTH"; else -> "YEAR" }
                                    Thread {
                                        val ok = FamilyCloudSync.sendRemoteCommand(code, ch.childId, "SET_DATA_LIMIT", appName = periodCode, minutes = totalMb)
                                        uiHandler.post {
                                            val uStr = if (isGbUnit) "GB" else "MB"
                                            Toast.makeText(
                                                context,
                                                if (ok) "✅ تم تحديد باقة ${ch.name} بـ $numVal $uStr (${periodLabels[periodIdx]})!" else "⚠️ تعذر الإرسال",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }.start()
                                }
                            })
                            contentCol.addView(netCard)
                        }
                    }
                }
            }
        }

        fun loadData() {
            contentCol.removeAllViews()
            contentCol.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "⏳ جاري الاتصال بالسحابة وجلب بيانات الأبناء...", "⏳ Syncing with cloud...")
                textSize = 14f; setTextColor(Color.parseColor("#94A3B8")); gravity = Gravity.CENTER
                setPadding(dp(16), dp(48), dp(16), dp(24))
            })
            Thread {
                val kids = FamilyCloudSync.fetchLinkedChildren(code)
                uiHandler.post {
                    loadedChildren = kids
                    renderContent()
                }
            }.start()
        }

        refreshBtn.setOnClickListener { loadData() }
        dlg.setContentView(root)
        dlg.show()
        loadData()
    }

    fun showFamilyQrDialog(context: Context, store: PrefsStore, familyCode: String) {
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        val isDark = store.isDarkMode
        val ar = store.isArabic
        val bmp = QrCodeHelper.generateFamilyQrBitmap(familyCode, dp(220).coerceAtLeast(440))

        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor(if (isDark) "#071C16" else "#F8FBF9"))
            cornerRadius = dp(24).toFloat()
            setStroke(dp(2), Color.parseColor("#D4AF37"))
        }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardBg
            setPadding(dp(22), dp(20), dp(22), dp(18))
            layoutDirection = if (Strings.isRtl(store.appLanguage)) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR
        }

        // Modern Islamic Emerald & Gold Header Pill
        box.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "📱 رمز QR لربط هاتف الابن", "📱 Family Pairing QR Code")
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#F5D77A" else "#064E3B"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8))
        })

        box.addView(TextView(context).apply {
            text = Strings.tr(
                store.appLanguage,
                "افتح تطبيق «ميقات المسلم» على هاتف ابنك واضغط «📷 مسح QR Code للربط الفوري» وامسح هذا الرمز:",
                "Open Miqat Al-Muslim on your child's phone, tap '📷 Scan QR Code', and scan this code:"
            )
            textSize = 13f
            setTextColor(Color.parseColor(if (isDark) "#CBE3DA" else "#334155"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(14))
        })

        if (bmp != null) {
            val qrFrame = FrameLayout(context).apply {
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(2), Color.parseColor("#D4AF37"))
                }
                setPadding(dp(12), dp(12), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(14) }
            }
            qrFrame.addView(ImageView(context).apply {
                setImageBitmap(bmp)
                layoutParams = FrameLayout.LayoutParams(dp(215), dp(215))
            })
            box.addView(qrFrame)
        }

        // Gold-bordered Family Code Badge
        val codeBadge = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "كود العائلة: $familyCode", "Family Code: $familyCode")
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (isDark) "#34D399" else "#065F46"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isDark) "#0E2F26" else "#ECFDF5"))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#10B981"))
            }
            setPadding(dp(18), dp(10), dp(18), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }
        box.addView(codeBadge)

        val dlg = AlertDialog.Builder(context).setView(box).setCancelable(true).create()
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val copyBtn = TextView(context).apply {
            text = if (ar) "📋 نسخ الكود" else "📋 Copy Code"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#B45309"), Color.parseColor("#D4AF37"))
            ).apply { cornerRadius = dp(14).toFloat() }
            setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            setOnClickListener {
                try {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("Family Code", familyCode))
                    Toast.makeText(context, if (ar) "✅ تم نسخ كود العائلة: $familyCode" else "✅ Copied: $familyCode", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) { }
            }
        }
        val closeBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "إغلاق", "Close")
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#064E3B"), Color.parseColor("#10B981"))
            ).apply { cornerRadius = dp(14).toFloat() }
            setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
            setOnClickListener { dlg.dismiss() }
        }
        btnRow.addView(copyBtn)
        btnRow.addView(closeBtn)
        box.addView(btnRow)
        dlg.show()
    }

}
