package com.muslimtimekeeper.app.core

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AiKnowledgeEntry(
    val topic: ChatTopic,
    val matchGroups: List<List<String>>,
    val answerAr: String,
    val answerEn: String,
    val followUpAr: String = ""
)

enum class ChatTopic {
    PRAYER,
    WUDU_TAHARAH,
    FASTING,
    ZAKAT,
    GAMES_DICE,
    MUSIC,
    RIBA_FINANCE,
    REPENTANCE,
    PARENTS,
    OATH,
    QURAN,
    HADITH,
    SEERAH,
    GENERAL
}

/**
 * مسلم AI (Muslim AI) v4 — Dynamic Conversational Islamic Assistant.
 * 1. Multi-turn topic memory & Egyptian/Modern Arabic conversational understanding ("ياخد ويدي").
 * 2. Instant offline authentic Fiqh, Halal/Haram, Worship, Aqeedah, Seerah & Hadith Knowledge Base.
 * 3. Real AI Model integration (Gemini / ChatGPT / Groq / OpenRouter) + clean Dar al-Ifta, BinBaz & Dorar.net synthesis
 *    (never dumps off-topic hadiths or unrelated fatwas).
 * 4. Strictly NO Wikipedia definitions for religious rulings.
 */
object MuslimAiEngine {

    @Volatile
    private var customApiKey: String = ""

    fun setApiKey(key: String) {
        customApiKey = key.trim()
    }

    fun hasCustomApiKey(): Boolean = customApiKey.isNotBlank()

    fun activeProviderLabel(isAr: Boolean): String {
        val k = customApiKey
        return when {
            k.startsWith("AIza") -> if (isAr) "Gemini AI متصل ✨" else "Gemini AI Connected ✨"
            k.startsWith("gsk_") -> if (isAr) "Groq AI متصل ✨" else "Groq AI Connected ✨"
            k.startsWith("sk-or-") -> if (isAr) "OpenRouter AI متصل ✨" else "OpenRouter Connected ✨"
            k.startsWith("sk-") -> if (isAr) "ChatGPT متصل ✨" else "ChatGPT Connected ✨"
            else -> if (isAr) "ذكاء شرعي فوري ✨" else "Smart Islamic AI ✨"
        }
    }

    private fun httpPostJson(
        urlStr: String,
        jsonBody: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 18000
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MiqatAlMuslim/5.3")
                for ((hk, hv) in headers) setRequestProperty(hk, hv)
            }
            conn.outputStream.use { os ->
                os.write(jsonBody.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            } else null
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    private fun cleanAiOutput(raw: String): String {
        return raw
            .replace("", "")
            .replace(Regex("(?m)^#{1,6}\\s*"), "")
            .replace("`", "")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun normalize(text: String): String {
        val sb = StringBuilder()
        for (ch in text.lowercase()) {
            when (ch) {
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0640' -> continue
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                '؟', '?', '.', ',', '،', '!', ':', ';', '"', '\'', '(', ')', '-', '_' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun stripHtml(html: String): String {
        return html
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n")
            .trim()
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 8500): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "application/json, text/html, text/plain, */*")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            } else null
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    private val arabicStopWords = setOf(
        "انا", "انت", "انتي", "احنا", "نحن", "هو", "هي", "هم", "طب", "طيب", "يعني", "بسبب",
        "مثلا", "ببقي", "ابقي", "بقيت", "عشان", "علشان", "بس", "لكن", "اني", "انني", "انه",
        "في", "علي", "من", "الي", "عن", "مع", "بعد", "قبل", "عند", "لما", "لو", "اذا", "ان",
        "ما", "هل", "كيف", "ازاي", "ليه", "لماذا", "ايه", "اي", "فين", "امتي", "متي", "كم",
        "هذا", "هذه", "ذلك", "تلك", "اللي", "الذي", "التي", "كان", "يكون", "كنت", "كده", "هكذا",
        "جدا", "خالص", "اوي", "كتير", "كثير", "شويه", "حكم", "حرام", "حلال", "يجوز", "ينفع",
        "الاسلام", "الدين", "شرع", "شرعا", "قول", "قولي", "سؤال", "اجابه", "رد"
    )

    private fun extractContentKeywords(raw: String): List<String> {
        val norm = normalize(raw)
        return norm.split(" ")
            .map { token ->
                var t = token
                if (t.length > 4 && t.startsWith("ال")) t = t.substring(2)
                else if (t.length > 5 && (t.startsWith("وال") || t.startsWith("بال") || t.startsWith("فال") || t.startsWith("كال"))) t = t.substring(3)
                else if (t.length > 4 && (t.startsWith("ب") || t.startsWith("ف") || t.startsWith("و") || t.startsWith("ل"))) t = t.substring(1)
                t
            }
            .filter { it.length >= 3 && it !in arabicStopWords }
            .distinct()
    }

    private fun isRelevantResult(query: String, candidateText: String): Boolean {
        val kws = extractContentKeywords(query)
        if (kws.isEmpty()) return false
        val normCand = normalize(candidateText)
        val matched = kws.count { kw ->
            normCand.contains(kw) || (kw.length >= 4 && normCand.contains(kw.substring(0, kw.length - 1)))
        }
        val required = if (kws.size <= 2) 1 else 2
        return matched >= required
    }

    private fun detectTopic(norm: String): ChatTopic {
        return when {
            listOf("صلاه", "الصلاه", "اصلي", "بصلي", "بصليها", "اصليها", "ركعه", "الظهر", "العصر", "المغرب", "العشاء", "الفجر", "الجمعه", "مسجد", "جماعه", "قضاء", "فوائت", "سجود", "prayer", "salah").any { norm.contains(it) } -> ChatTopic.PRAYER
            listOf("وضوء", "اتوضا", "جنابه", "غسل", "تيمم", "طهاره", "نجاسه", "جوارب", "خفين", "شراب", "wudu", "ghusl").any { norm.contains(it) } -> ChatTopic.WUDU_TAHARAH
            listOf("صيام", "صوم", "رمضان", "افطار", "مفطرات", "مبطلات الصيام", "fasting").any { norm.contains(it) } -> ChatTopic.FASTING
            listOf("زكاه", "نصاب", "صدقه", "zakat").any { norm.contains(it) } -> ChatTopic.ZAKAT
            listOf("نرد", "نرده", "لودو", "طاوله", "شطرنج", "العاب", "ببجي", "قمار", "رهان", "dice", "ludo", "chess").any { norm.contains(it) } -> ChatTopic.GAMES_DICE
            listOf("اغاني", "موسيقي", "غناء", "معازف", "music", "songs").any { norm.contains(it) } -> ChatTopic.MUSIC
            listOf("ربا", "فوائد", "بنك", "تداول", "فوركس", "كريبتو", "اسهم", "قرض", "riba", "forex").any { norm.contains(it) } -> ChatTopic.RIBA_FINANCE
            listOf("توبه", "اتوب", "ذنب", "ذنوب", "معصيه", "استغفار", "مغفره", "تبت", "repent").any { norm.contains(it) } -> ChatTopic.REPENTANCE
            listOf("والدين", "امي", "ابي", "ابويا", "ماما", "بابا", "عقوق", "بر", "parents").any { norm.contains(it) } -> ChatTopic.PARENTS
            listOf("يمين", "حلفت", "حلف", "كفاره", "نذر", "oath").any { norm.contains(it) } -> ChatTopic.OATH
            listOf("قران", "مصحف", "تلاوه", "سوره", "ايه", "حفظ", "quran").any { norm.contains(it) } -> ChatTopic.QURAN
            listOf("حديث", "صحه حديث", "راوي", "بخاري", "مسلم", "موضوع", "ضعيف", "hadith").any { norm.contains(it) } -> ChatTopic.HADITH
            listOf("اول من اسلم", "غزوه", "سيره", "صحابي", "النبي", "الرسول", "هجره", "seerah").any { norm.contains(it) } -> ChatTopic.SEERAH
            else -> ChatTopic.GENERAL
        }
    }

    private fun inferConversationTopic(currentNorm: String, history: List<Pair<Boolean, String>>): ChatTopic {
        val direct = detectTopic(currentNorm)
        if (direct != ChatTopic.GENERAL) return direct
        // Look back over the last 4 messages (user & assistant) to keep the active thread topic
        for ((_, msg) in history.takeLast(4).reversed()) {
            val t = detectTopic(normalize(msg))
            if (t != ChatTopic.GENERAL) return t
        }
        return ChatTopic.GENERAL
    }

    /**
     * Dynamic multi-turn conversational handler ("ياخد ويدي في الإجابات")
     * Understands Egyptian colloquial phrasing, follow-up excuses, personal situations, and clarifications.
     */
    private fun resolveDynamicConversation(
        question: String,
        history: List<Pair<Boolean, String>>,
        isAr: Boolean
    ): String? {
        val norm = normalize(question)
        val activeTopic = inferConversationTopic(norm, history)
        val prevUserQ = history.lastOrNull { it.first }?.second.orEmpty()

        // 0. Polite thanks / acknowledgement
        if (norm in listOf("شكرا", "شكراً", "جزاك الله خيرا", "جزاك الله خير", "تسلم", "تمام", "ماشي", "فهمت", "بارك الله فيك", "thanks", "thank you", "ok")) {
            return if (isAr) {
                "وإياكم وبارك الله فيك! 🤍\nلو عندك أي تفصيل تاني أو سؤال متفرّع عن نفس الموضوع أو أي مسألة شرعية أخرى، اسألني مباشرة وأنا معاك."
            } else {
                "You're very welcome! 🤍 If you have any follow-up details or another Islamic question, just ask."
            }
        }

        // 1. PRAYER FOLLOW-UPS & REAL-LIFE SITUATIONS (درس / شغل / نوم / قضاء / كسل / وسواس)
        if (activeTopic == ChatTopic.PRAYER) {
            val isDelayOrMiss = listOf(
                "باخر", "اخر", "تاخير", "بتاخر", "اتاخرت", "باجل", "تاجيل", "بصليها بعد", "اصليها بعد",
                "فاتتني", "تفوتني", "تفوت", "بفوت", "بجمع", "اجمع", "اخرجها عن وقتها", "delay", "miss"
            ).any { norm.contains(it) }

            val isStudyOrLesson = listOf(
                "درس", "دروس", "حصه", "محاضره", "جامعه", "كليه", "مدرسه", "امتحان", "مذاكره", "سنتر", "استاذ", "مدرس",
                "class", "lesson", "lecture", "school", "exam", "study"
            ).any { norm.contains(it) }

            val isWork = listOf(
                "شغل", "عمل", "ورديه", "مصنع", "شركه", "مدير", "مكتب", "محل", "رزق", "work", "job", "shift"
            ).any { norm.contains(it) }

            val isSleepOrForgot = listOf(
                "نوم", "نايم", "نمت", "بنوم", "راحت عليا نومه", "نسيان", "نسيت", "بنسي", "سرحت", "sleep", "slept", "forgot"
            ).any { norm.contains(it) }

            val isMakeupPast = listOf(
                "قضاء", "اقضي", "اقضيها", "فوائت", "فاتتني زمان", "سنين", "سنوات", "ايام", "صلوات فائته", "makeup", "missed prayers"
            ).any { norm.contains(it) }

            val isLazinessOrConsistency = listOf(
                "كسل", "كسلان", "فتور", "مش بقدر", "بقطع", "بصلي وابط", "بصلي واسيب", "اواظب", "احافظ", "التزم", "ثبات", "lazy", "consistent"
            ).any { norm.contains(it) }

            val isWaswas = listOf(
                "وسواس", "بشك", "شاكك", "اعيد", "بعيد الصلاه", "مش متاكد", "waswas", "doubt"
            ).any { norm.contains(it) }

            // 1A. Delaying prayer because of a lesson / class / school / exam
            if (isStudyOrLesson) {
                return if (isAr) {
                    "📚 حكم تأخير الصلاة بسبب الدرس أو المحاضرة (حسب حالتك بالضبط):\n\n" +
                        "1️⃣ إذا كان الدرس ينتهي قبل خروج وقت الصلاة (مثلاً أذّن العصر وأنت في الدرس، وانتهى الدرس قبل المغرب بوقت يكفي للوضوء والصلاة):\n" +
                        "• صلاتك صحيحة ولا إثم عليك في تأخيرها عن أول الوقت، لأن الوقت كله وقت أداء، وإن كان الأفضل دائماً الصلاة في أول الوقت.\n\n" +
                        "2️⃣ إذا كان وقت الصلاة سيخرج تماماً وأنت ما زلت داخل الدرس (مثلاً أذّن الظهر وسيدخل العصر قبل انتهاء الدرس):\n" +
                        "• لا يجوز إخراج الصلاة عن وقتها اختياراً بسبب الدرس؛ لقوله تعالى: ﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾ [النساء: 103].\n\n" +
                        "💡 الحلول العملية والشرعية لحالتك:\n" +
                        "• اذهب للدرس وأنت متوضئ مسبقاً حتى لا تضيع وقتاً في الوضوء.\n" +
                        "• استأذن المدرس بأدب لمدة 5 دقائق فقط لأداء الفرض في أي مكان طاهر قريب (ومعظم المدرسين يقدّرون ذلك).\n" +
                        "• في الامتحانات الرسمية أو الظرف القهري الذي يستحيل فيه الخروج وتخشى خروج وقت الظهر أو المغرب: رخّص بعض العلماء للحاجة الشديدة غير المعتادة بالجمع بين الظهر والعصر أو المغرب والعشاء (بدون قصر)، استناداً لحديث ابن عباس في صحيح مسلم: «جمع رسول الله ﷺ بالمدينة من غير خوف ولا مطر — أراد ألا يُحرج أمته»، بشرط ألا يصبح ذلك عادة يومية.\n" +
                        "• وإذا فاتتك بالفعل، صلّها فور خروجك من الدرس مع الاستغفار، وحاول مستقبلاً اختيار مواعيد دروس لا تتعارض مع خروج وقت الصلاة.\n\n" +
                        "💬 هل ده بيحصل معاك في صلاة معينة (زي الظهر أو العصر) ولا وقت الامتحانات بس؟ قولّي عشان أساعدك بأفضل ترتيب عملي."
                } else {
                    "📚 Delaying Prayer Due to a Class / Lesson:\n\n" +
                        "1) If the class ends BEFORE the prayer's time expires: your prayer is valid with no sin, though praying early is best.\n" +
                        "2) If the prayer's time will expire during class: it is not permissible to let the time pass intentionally (Quran 4:103). Go to class with Wudu and politely ask for a 5-minute break.\n" +
                        "3) For strict official exams where leaving is impossible, some scholars permit combining Dhuhr+Asr or Maghrib+Isha (without shortening) for genuine, non-habitual hardship (Sahih Muslim).\n\n" +
                        "💬 Does this happen with a specific prayer like Dhuhr/Asr, or mainly during exams?"
                }
            }

            // 1B. Delaying prayer because of work / job / shift
            if (isWork) {
                return if (isAr) {
                    "💼 حكم تأخير الصلاة بسبب العمل أو الوردية:\n\n" +
                        "• لا يجوز إخراج الصلاة عن وقتها بسبب العمل؛ قال تعالى: ﴿رِجَالٌ لَّا تُلْهِيهِمْ تِجَارَةٌ وَلَا بَيْعٌ عَن ذِكْرِ اللَّهِ وَإِقَامِ الصَّلَاةِ﴾ [النور: 37].\n" +
                        "• إذا كان العمل يسمح بأدائها قبل خروج الوقت (ولو في آخره) فالصلاة صحيحة ولا إثم عليك.\n" +
                        "• أما إن كان مدير العمل يمنعك نهائياً وتخشى خروج الوقت: فحافظ على الوضوء قبل بدء الوردية، وصلّ الفرض فقط (يستغرق 4 دقائق) في استراحتك أو مكان عملك، ولا طاعة لمخلوق في معصية الخالق.\n" +
                        "• وفي حالات الطوارئ الحرجة جداً (كطبيب في عملية جراحية لا يمكن قطعها): يجوز الجمع بين الظهر والعصر أو المغرب والعشاء للحاجة القصوى.\n\n" +
                        "💬 هل طبيعة شغلك فيها أوقات راحة قصيرة ولا ساعات متواصلة بدون توقف؟"
                } else {
                    "💼 Delaying Prayer Due to Work:\n\n" +
                        "Work does not justify letting a prayer's time expire (Quran 24:37). Praying before the window closes is valid. Keep Wudu beforehand and pray the fard (~4 minutes) during a short break. In critical emergencies (e.g., an ongoing surgery), combining Dhuhr+Asr or Maghrib+Isha is permitted."
                }
            }

            // 1C. Missing prayer due to unintentional sleep or forgetfulness
            if (isSleepOrForgot) {
                return if (isAr) {
                    "😴 حكم تأخير الصلاة بسبب النوم أو النسيان:\n\n" +
                        "• إذا نمت دون تفريط متعمد (أخذت بالأسباب وضبطت المنبه) أو نسيت فعلاً: فلا إثم عليك، وعليك المبادرة بقضائها فور الاستيقاظ أو التذكر.\n" +
                        "📖 الدليل (متفق عليه في البخاري ومسلم): قال النبي ﷺ: «مَنْ نَسِيَ صَلَاةً أَوْ نَامَ عَنْهَا، فَكَفَّارَتُهَا أَنْ يُصَلِّيَهَا إِذَا ذَكَرَهَا، لَا كَفَّارَةَ لَهَا إِلَّا ذَلِكَ».\n" +
                        "• أما السهر المتعمد طوال الليل مع العلم أنه سيضيع صلاة الفجر فهو تفريط يُلام عليه الإنسان؛ فاجعل النوم مبكراً وضبط منبه قوي (أو تنبيه الفجر في التطبيق) سبباً لإعانتك.\n\n" +
                        "💬 هل المشكلة معاك غالباً في صلاة الفجر ولا صلاة تانية؟"
                } else {
                    "😴 Missing Prayer Due to Sleep or Forgetfulness:\n\n" +
                        "If unintentional (after taking reasonable means like setting an alarm), there is no sin—simply pray it immediately upon waking or remembering (Bukhari & Muslim)."
                }
            }

            // 1D. Making up missed prayers (قضاء الفوائت)
            if (isMakeupPast) {
                return if (isAr) {
                    "🔄 كيفية قضاء الصلوات الفائتة:\n\n" +
                        "• إذا كانت الصلوات الفائتة قليلة (صلاة أو يوم أو يومين): تقضيها بالترتيب فوراً (مثلاً الظهر ثم العصر ثم المغرب...).\n" +
                        "• إذا كانت فوائت كثيرة من فترة طويلة أو سنوات: اختلف أهل العلم، فذهب الجمهور إلى وجوب قضائها تدريجياً بقدر استطاعتك (مثلاً تصلي مع كل فرض حاضر فرضاً مثله من الفائت حتى يغلب على ظنك براءة ذمتك)، وذهب بعض المحققين (كابن تيمية) إلى أن المتعمد تركها زماناً ثم تاب تلزمه التوبة النصوح والإكثار من النوافل والمحافظة التامة على الصلوات الحاضرة.\n" +
                        "• والأحوط والأريح للقلب: التوبة الصادقة + المحافظة على الصلوات الحالية + قضاء صلاة فائتة مع كل صلاة حاضرة بيسر وبدون مشقة.\n\n" +
                        "💬 هل الفوائت اللي بتسأل عنها صلوات اليوم فقط ولا فترة قديمة؟"
                } else {
                    "🔄 Making Up Missed Prayers:\n\n" +
                        "For a few missed prayers, make them up in order right away. For long past periods, the majority recommend praying one makeup prayer alongside each current prayer until you feel your obligation is fulfilled, alongside sincere repentance."
                }
            }

            // 1E. Laziness / struggling to stay consistent with prayer
            if (isLazinessOrConsistency) {
                return if (isAr) {
                    "💪 خطوات عملية مجرّبة للمواظبة على الصلاة والتغلب على الكسل:\n\n" +
                        "1) قاعدة الـ 5 دقائق: لا تقل «لسه هقوم أتوضأ وأصلي»، فقط قم وتوضأ فور سماع الأذان، وبمجرد الوضوء ستجد نفسك تصلي بسهولة.\n" +
                        "2) ابدأ بالفرائض فقط أولاً حتى يثبت قلبك وتعتاد عليها، ثم أضف السنن تدريجياً.\n" +
                        "3) ادعُ بدعاء نبي الله إبراهيم عليه السلام: ﴿رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي ۚ رَبَّنَا وَتَقَبَّلْ دُعَاءِ﴾ [إبراهيم: 40].\n" +
                        "4) لا تستسلم إذا قصّرت في فرض: الشيطان يريد أن يقول لك «أنت فوتّ الظهر فسيب العصر كمان»، بل صلّ العصر فوراً وارجع، فالحسنات يذهبن السيئات.\n\n" +
                        "💬 إيه أكتر وقت بتحس فيه بالكسل عن الصلاة عشان نركز عليه سوا؟"
                } else {
                    "💪 Practical Steps to Stay Consistent in Prayer:\n\n" +
                        "1) Make Wudu immediately when Adhan sounds. 2) Focus on the 5 fard prayers first to build momentum. 3) Make Prophet Ibrahim's dua (Quran 14:40). 4) Never let one missed prayer make you skip the next."
                }
            }

            // 1F. Waswas (obsessive doubts) in prayer
            if (isWaswas) {
                return if (isAr) {
                    "🧠 علاج الوسواس والشك في الصلاة:\n\n" +
                        "• إذا كان الشك نادراً: ابْنِ على اليقين (العدد الأقل) وأتمّ صلاتك ثم اسجد سجدتين للسهو قبل السلام (رواه مسلم).\n" +
                        "• أما إذا كان الشك كثيراً ومتكرراً (وسواس): فالعلاج الشرعي والنبوي هو الإعراض التام عنه وعدم الالتفات إليه وعدم إعادة الصلاة أو الوضوء أبداً، لأن الاستجابة للوسواس تزيده قوة؛ وقد أرشدنا النبي ﷺ للاستعاذة بالله من الشيطان والنفث عن اليسار ثلاثاً عند الوسوسة في الصلاة (رواه مسلم).\n\n" +
                        "💬 هل الوسواس عندك في عدد الركعات ولا في النية وتكبيرة الإحرام؟"
                } else {
                    "🧠 Dealing with Waswas (Doubts) in Prayer:\n\n" +
                        "For occasional doubt, build on the lesser certain count and do Sujud as-Sahw before Salam. For frequent/obsessive doubts (Waswas), ignore them completely and do not repeat the prayer; seek refuge in Allah (Sahih Muslim)."
                }
            }

            // 1G. General delay of prayer in colloquial phrasing ("باخر الصلاه / بصليها بعد ...")
            if (isDelayOrMiss) {
                return if (isAr) {
                    "⏰ حكم تأخير الصلاة:\n\n" +
                        "• التأخير داخل وقت الصلاة (قبل دخول وقت الصلاة التالية): الصلاة صحيحة ولا إثم فيه، لكن الأفضل والأعظم أجراً أداؤها في أول وقتها (ما عدا صلاة العشاء فيُستحب تأخيرها قليلاً ما لم يشق).\n" +
                        "• تأخير الصلاة حتى يخرج وقتها عمداً بلا عذر شرعي: حرام ومن كبائر الذنوب؛ لقوله تعالى: ﴿فَوَيْلٌ لِّلْمُصَلِّينَ * الَّذِينَ هُمْ عَن صَلَاتِهِمْ سَاهُونَ﴾ [الماعون: 4-5].\n" +
                        "• الأعذار المعتبرة: النوم غير المتعمد، النسيان، الإغماء أو المرض الشديد، أو الضرورة القصوى كالامتحان أو الجراحة التي يجوز فيها الجمع عند الحاجة.\n\n" +
                        "💬 لو حابب تشرح لي السبب أو الظرف اللي بيخليك تتأخر عنها، قولّي وهجاوبك بحكم حالتك بالتفصيل."
                } else {
                    "⏰ Delaying Prayer:\n\n" +
                        "Praying before the prayer's time window closes is valid (though early is best). Intentionally letting the time expire without a valid excuse is a major sin (Quran 107:4-5). Share your specific situation if you'd like tailored guidance."
                }
            }
        }

        // 2. REPENTANCE FOLLOW-UPS ("برجع للذنب تاني / هل ربنا هيغفرلي؟")
        if (activeTopic == ChatTopic.REPENTANCE && listOf("برجع", "رجعت", "تاني", "مرات", "هيغفر", "يغفرلي", "ذنب", "معصيه", "ياس", "يئست").any { norm.contains(it) }) {
            return if (isAr) {
                "🤍 إذا تبت ثم ضعفت وعدت للذنب — لا تيأس أبداً من رحمة الله:\n\n" +
                    "• كلما وقعت في الذنب بادر بتجديد التوبة فوراً، فالله تعالى لا يملّ من المغفرة حتى يملّ العبد من الاستغفار.\n" +
                    "📖 في الحديث القدسي الصحيح (متفق عليه): «أذنب عبدٌ ذنباً فقال: اللهم اغفر لي ذنبي، فقال الله: أذنب عبدي ذنباً فعلم أن له رباً يغفر الذنب ويأخذ بالذنب... قد غفرتُ لعبدي» — وتكرر ذلك ثلاث مرات!\n" +
                    "• أهم خطوة عملية لعدم العودة: ابتعد عن أسباب وبيئة الذنب (المكان، التطبيقات، أو أوقات الفراغ والخلوة)، واستبدلها بصحبة صالحة وورد يومي.\n\n" +
                    "💬 تذكر دائماً: ﴿إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا﴾ [الزمر: 53]. هل تحتاج خطوات عملية للثبات على التوبة؟"
            } else {
                "🤍 Returning to a Sin After Repenting:\n\n" +
                    "Never despair of Allah's mercy (Quran 39:53). Renew your repentance every single time (Bukhari & Muslim), and remove the triggers/environment that lead back to the sin."
            }
        }

        // 3. SHORT CONTEXTUAL FOLLOW-UP QUESTIONS ("والدليل؟", "طيب والحل؟", "أعمل إيه؟", "اشرح ببساطة")
        val isShortFollowUp = norm.length <= 36 && history.isNotEmpty()
        if (isShortFollowUp) {
            if (listOf("والدليل", "الدليل", "دليل", "اثبات", "الايه", "الحديث").any { norm.contains(it) } && prevUserQ.isNotBlank()) {
                val dorar = searchDorarHadith(prevUserQ)
                if (!dorar.isNullOrBlank()) return dorar
            }
            if (listOf("والحل", "الحل", "اعمل ايه", "ايه الحل", "اتصرف ازاي", "انصحني").any { norm.contains(it) }) {
                return when (activeTopic) {
                    ChatTopic.PRAYER -> if (isAr) {
                        "💡 الحل العملي السريع للمحافظة على الصلاة:\n1) توضأ قبل انشغالك بوقت قصير.\n2) فعّل تنبيهات الأذان والإقامة في التطبيق.\n3) صلّ الفرض في وقته مهما كان انشغالك (5 دقائق فقط)، واستغفر عما مضى."
                    } else "💡 Practical tip: Keep Wudu ready, enable Adhan alerts, and pray the 5-minute fard before the window closes."
                    ChatTopic.REPENTANCE -> if (isAr) {
                        "💡 الحل العملي للثبات على التوبة:\n1) احذف أو ابتعد فوراً عن السبب الذي يوقعك في الذنب.\n2) صلّ ركعتي توبة واستغفر الله بصدق.\n3) اشغل وقت فراغك بالقرآن أو عمل نافع."
                    } else "💡 Remove triggers, pray 2 rak'ahs of repentance, and fill free time with beneficial habits."
                    ChatTopic.GAMES_DICE -> if (isAr) {
                        "💡 البديل الحلال والممتع:\nاستبدل ألعاب النرد والقمار بألعاب الألغاز، الذاكرة، السباقات النظيفة، أو الرياضة المفيدة مع الحفاظ على أوقات الصلاة."
                    } else "💡 Replace dice/gambling games with clean puzzle, trivia, or sports games that don't distract from prayer."
                    else -> null
                }
            }
        }

        return null
    }

    private val knowledgeBase: List<AiKnowledgeEntry> = listOf(
        // 1. النرد / النردشير / اللودو / الطاولة / الزهر
        AiKnowledgeEntry(
            ChatTopic.GAMES_DICE,
            listOf(listOf("نرد"), listOf("نرده"), listOf("النرد"), listOf("النرده"), listOf("نردشير"), listOf("الزهر"), listOf("لودو"), listOf("الطاوله"), listOf("طاوله الزهر"), listOf("dice"), listOf("ludo")),
            "⚖️ حكم اللعب بالنرد (الزهر / النردشير / الطاولة / اللودو):\n\n" +
                "• ذهب جمهور العلماء (الأئمة الأربعة: أبو حنيفة ومالك وأحمد والشافعي في المعتمد) إلى تحريم اللعب بالنرد حتى لو كان بغير مال (بغير قمار)، سواء كان حقيقياً أو إلكترونياً؛ لورود النهي الصريح والوعيد الشديد فيه.\n\n" +
                "📖 الدليل من السنة الصحيحة:\n" +
                "1) عن بريدة رضي الله عنه أن النبي ﷺ قال: «مَنْ لَعِبَ بِالنَّرْدَشِيرِ فَكَأَنَّمَا صَبَغَ يَدَهُ فِي لَحْمِ خِنْزِيرٍ وَدَمِهِ» (رواه مسلم).\n" +
                "2) عن أبي موسى الأشعري رضي الله عنه أن النبي ﷺ قال: «مَنْ لَعِبَ بِالنَّرْدِ فَقَدْ عَصَى اللَّهَ وَرَسُولَهُ» (رواه أبو داود وأحمد وصححه الألباني).\n\n" +
                "• أما إذا اقترن بمال أو رهان (قمار) فهو محرم بالإجماع وأشد إثماً. والأولى للمسلم استبداله بألعاب مباحة تنفع العقل ولا تعتمد على النرد.",
            "⚖️ Ruling on Dice Games (Nard / Ludo / Backgammon):\n\n" +
                "The majority of scholars (the four major schools) rule that playing with dice is Haram even without gambling, based on the authentic Hadith in Sahih Muslim and Abu Dawud."
        ),
        // 2. الشطرنج
        AiKnowledgeEntry(
            ChatTopic.GAMES_DICE,
            listOf(listOf("شطرنج"), listOf("chess")),
            "⚖️ حكم لعب الشطرنج:\n\n" +
                "• إذا كان بعوض (قمار أو رهان مالي) أو صدّ عن ذكر الله والصلاة فهو حرام بالإجماع.\n" +
                "• أما إذا خلا من القمار ولم يشغل عن واجب أو صلاة ولم يحتوي على تماثيل مجسمة واضحة، فقد اختلف فيه العلماء: كرهه الشافعية وأباحه بعضهم للترويح وتنشيط الذهن، بينما حرّمه جمهور الحنفية والمالكية والحنابلة سداً للذريعة. والورع تركه إذا ألهى عن الطاعات.",
            "⚖️ Ruling on Chess:\n\n" +
                "If it involves gambling or causes neglect of prayer/obligations, it is Haram by consensus. If free of gambling, statues, and neglect of duties, scholars differed between disliked/permissible (some Shafi'is) and prohibited (majority)."
        ),
        // 3. الألعاب الإلكترونية / ببجي / فري فاير
        AiKnowledgeEntry(
            ChatTopic.GAMES_DICE,
            listOf(listOf("العاب", "الكترونيه"), listOf("العاب", "فيديو"), listOf("ببجي"), listOf("فري فاير"), listOf("بلايستيشن"), listOf("العاب", "حرام"), listOf("video games")),
            "⚖️ حكم الألعاب الإلكترونية:\n\n" +
                "الأصل في الألعاب الإباحة ما لم تتضمن محرماً، وتُباح بالضوابط الشرعية التالية:\n" +
                "1) ألا تُشغل عن الصلاة أو بر الوالدين أو المذاكرة والواجبات.\n" +
                "2) ألا تحتوي على قمار أو مراهنات مالية (مثل صناديق الحظ المدفوعة).\n" +
                "3) ألا تتضمن شركيات أو استهزاء بالدين أو مشاهد محرمة أو موسيقى صاخبة (تُكتم الموسيقى).\n" +
                "4) ألا تؤدي للسبّ والشتم أو الإدمان وإضاعة العمر.",
            "⚖️ Ruling on Video Games:\n\n" +
                "Permissible in principle provided they do not distract from prayer or duties, do not involve gambling/loot-box wagering, contain no shirk or indecent imagery, and are played in moderation."
        ),
        // 4. الأغاني والموسيقى
        AiKnowledgeEntry(
            ChatTopic.MUSIC,
            listOf(listOf("اغاني"), listOf("موسيقي"), listOf("الموسيقي"), listOf("الغناء"), listOf("المعازف"), listOf("music"), listOf("songs")),
            "⚖️ حكم سماع الأغاني والموسيقى:\n\n" +
                "• ذهب جمهور أهل العلم (الأئمة الأربعة) إلى تحريم آلات المعازف والموسيقى، باستثناء الدف للنساء في الأعياد والأفراح.\n\n" +
                "📖 الدليل:\n" +
                "• قال تعالى: ﴿وَمِنَ النَّاسِ مَن يَشْتَرِي لَهْوَ الْحَدِيثِ لِيُضِلَّ عَن سَبِيلِ اللَّهِ﴾ [لقمان: 6]، وفسّرها ابن مسعود رضي الله عنه بالغناء.\n" +
                "• وفي صحيح البخاري قال النبي ﷺ: «لَيَكُونَنَّ مِنْ أُمَّتِي أَقْوَامٌ يَسْتَحِلُّونَ الْحِرَ وَالْحَرِيرَ وَالْخَمْرَ وَالْمَعَازِفَ».\n\n" +
                "• أما الأناشيد الإسلامية الخالية من الموسيقى والكلمات المحرمة فجائزة.",
            "⚖️ Ruling on Music & Songs:\n\n" +
                "The majority of scholars (all four madhhabs) hold that musical instruments are prohibited (except the daff for women on Eid/weddings), citing Sahih al-Bukhari. Clean acapella nasheeds without instruments are permissible."
        ),
        // 5. الربا والفوائد البنكية
        AiKnowledgeEntry(
            ChatTopic.RIBA_FINANCE,
            listOf(listOf("ربا"), listOf("الربا"), listOf("فوائد", "بنك"), listOf("شهادات", "ادخار"), listOf("قرض", "فائده"), listOf("riba"), listOf("interest")),
            "⚖️ حكم الربا والفوائد الربوية:\n\n" +
                "• الربا من أكبر الكبائر وحرام بالكتاب والسنة والإجماع.\n" +
                "📖 قال تعالى: ﴿وَأَحَلَّ اللَّهُ الْبَيْعَ وَحَرَّمَ الرِّبَا﴾ [البقرة: 275].\n" +
                "• وفي صحيح مسلم: «لَعَنَ رَسُولُ اللَّهِ ﷺ آكِلَ الرِّبَا، وَمُوكِلَهُ، وَكَاتِبَهُ، وَشَاهِدَيْهِ».\n" +
                "• والبديل الشرعي هو التعاملات الإسلامية المنضبطة كالمرابحة الشرعية والمضاربة الحقيقية والمشاركة في الأصول المباحة.",
            "⚖️ Ruling on Riba (Usury / Interest):\n\n" +
                "Riba is a major sin strictly forbidden by the Quran (2:275) and Sahih Muslim."
        ),
        // 6. التدخين والفيب والشيشة
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("تدخين"), listOf("سجائر"), listOf("سجاير"), listOf("فيب"), listOf("شيشه"), listOf("smoking"), listOf("vape")),
            "⚖️ حكم التدخين والسجائر الإلكترونية (الفيب) والشيشة:\n\n" +
                "• التدخين بجميع أنواعه حرام شرعاً لما ثبت طبياً من ضرره البالغ بالصحة والمال وإيذاء الآخرين.\n" +
                "📖 قال تعالى: ﴿وَلَا تُلْقُوا بِأَيْدِيكُمْ إِلَى التَّهْلُكَةِ﴾ [البقرة: 195]، وقال النبي ﷺ: «لا ضَرَرَ ولا ضِرارَ» (حديث صحيح).",
            "⚖️ Ruling on Smoking & Vaping:\n\n" +
                "Prohibited (Haram) due to proven severe harm to health, wasting wealth, and harming others (Quran 2:195)."
        ),
        // 7. القمار والمراهنات
        AiKnowledgeEntry(
            ChatTopic.GAMES_DICE,
            listOf(listOf("قمار"), listOf("ميسر"), listOf("رهان"), listOf("مراهنات"), listOf("gambling"), listOf("betting")),
            "⚖️ حكم القمار والمراهنات:\n\n" +
                "• القمار (الميسر) بجميع صوره التقليدية والإلكترونية حرام ومن الكبائر.\n" +
                "📖 قال تعالى: ﴿إِنَّمَا الْخَمْرُ وَالْمَيْسِرُ وَالْأَنصَابُ وَالْأَزْلَامُ رِجْسٌ مِّنْ عَمَلِ الشَّيْطَانِ فَاجْتَنِبُوهُ﴾ [المائدة: 90].",
            "⚖️ Ruling on Gambling & Betting:\n\n" +
                "Strictly Haram and a major sin (Quran 5:90), including all online betting and paid chance-based wagering."
        ),
        // 8. الغيبة والنميمة
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("غيبه"), listOf("نميمه"), listOf("backbiting"), listOf("gossip")),
            "⚖️ حكم الغيبة والنميمة:\n\n" +
                "• الغيبة (ذكرك أخاك بما يكره في غيبته) والنميمة (نقل الكلام للإفساد بين الناس) من كبائر الذنوب.\n" +
                "📖 قال تعالى: ﴿وَلَا يَغْتَب بَّعْضُكُم بَعْضًا﴾ [الحجرات: 12]، وفي الصحيحين: «لا يَدْخُلُ الجَنَّةَ قَتَّاتٌ» (أي نمّام).\n" +
                "• وكفارتها التوبة النصوح، والاستغفار لمن اغتبته، وذكره بالخير في المجالس التي ذكرته فيها بسوء.",
            "⚖️ Ruling on Backbiting & Gossip:\n\n" +
                "Both are major sins explicitly forbidden in Quran (49:12) and Sahih al-Bukhari/Muslim."
        ),
        // 9. حكم ترك الصلاة / تارك الصلاة
        AiKnowledgeEntry(
            ChatTopic.PRAYER,
            listOf(listOf("ترك", "الصلاه"), listOf("تارك", "الصلاه"), listOf("تاخير", "الصلاه"), listOf("نسيان", "الصلاه"), listOf("leaving prayer")),
            "⚖️ حكم ترك الصلاة أو تأخيرها:\n\n" +
                "• الصلاة عمود الإسلام وهي أول ما يُحاسب عليه العبد يوم القيامة، وتعمد تركها من أعظم الكبائر.\n" +
                "• من تركها جحوداً لوجوبها فقد كفر بالإجماع، ومن تركها تكاسلاً وتهاوناً فقد ارتكب إثماً عظيماً واختلف العلماء في كفره كفراً أكبر أم أصغر، وهو على خطر عظيم ما لم يتب.\n" +
                "📖 قال تعالى: ﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾ [النساء: 103].\n" +
                "• وفي صحيح مسلم قال ﷺ: «بَيْنَ الرَّجُلِ وَبَيْنَ الشِّرْكِ وَالْكُفْرِ تَرْكُ الصَّلَاةِ».\n" +
                "• ومن نام عنها أو نسيها فليصلّها فور تذكرها (متفق عليه).\n\n" +
                "💬 لو عندك ظرف معين بيخليك تتأخر عن الصلاة (زي درس أو شغل أو نوم)، احكي لي عنه وهجاوبك بحكم حالتك بالتفصيل.",
            "⚖️ Ruling on Abandoning or Delaying Prayer:\n\n" +
                "Prayer is the pillar of Islam (Quran 4:103). Deliberately abandoning it is among the gravest sins (Sahih Muslim). If missed due to unintentional sleep or forgetfulness, pray it immediately upon remembering (Bukhari & Muslim)."
        ),
        // 10. قصر وجمع الصلاة للمسافر
        AiKnowledgeEntry(
            ChatTopic.PRAYER,
            listOf(listOf("قصر", "الصلاه"), listOf("جمع", "الصلاه"), listOf("صلاه", "المسافر"), listOf("traveler prayer")),
            "⚖️ حكم قصر وجمع الصلاة للمسافر:\n\n" +
                "• يُسن للمسافر (مسافة تقارب 80 كم فأكثر عند الجمهور) قصر الصلاة الرباعية (الظهر والعصر والعشاء) إلى ركعتين، ولا تُقصر الفجر ولا المغرب.\n" +
                "• ويجوز له الجمع بين الظهر والعصر، وبين المغرب والعشاء (جمع تقديم أو تأخير) عند الحاجة أو المشقة.\n" +
                "📖 قال تعالى: ﴿وَإِذَا ضَرَبْتُمْ فِي الْأَرْضِ فَلَيْسَ عَلَيْكُمْ جُنَاحٌ أَن تَقْصُرُوا مِنَ الصَّلَاةِ﴾ [النساء: 101].",
            "⚖️ Traveler's Prayer (Qasr & Jam'):\n\n" +
                "A traveler (~80 km+) shortens 4-rak'ah prayers (Dhuhr, Asr, Isha) to 2 rak'ahs (Quran 4:101) and may combine Dhuhr with Asr, and Maghrib with Isha."
        ),
        // 11. سجود السهو
        AiKnowledgeEntry(
            ChatTopic.PRAYER,
            listOf(listOf("سجود", "السهو"), listOf("نسيت", "ركعه"), listOf("شكيت", "الصلاه"), listOf("sujud sahw")),
            "⚖️ أحكام سجود السهو:\n\n" +
                "سجود السهو سجدتان يجبر بهما المصلي الخلل في صلاته:\n" +
                "1) عند النقص (مثل نسيان التشهد الأول): يسجد سجدتين قبل السلام.\n" +
                "2) عند الزيادة (مثل زيادة ركعة سهواً): يسجد سجدتين بعد السلام ثم يسلّم.\n" +
                "3) عند الشك في عدد الركعات: يبني على اليقين (وهو الأقل) ويتم صلاته ثم يسجد سجدتين قبل السلام (رواه مسلم).",
            "⚖️ Sujud as-Sahw (Prostration of Forgetfulness):\n\n" +
                "Two prostrations: before Salam for omissions or doubt (building on the lesser/certain count), and after Salam for unintended additions."
        ),
        // 12. الوضوء ونواقضه
        AiKnowledgeEntry(
            ChatTopic.WUDU_TAHARAH,
            listOf(listOf("نواقض", "الوضوء"), listOf("كيفيه", "الوضوء"), listOf("شروط", "الوضوء"), listOf("الوضوء"), listOf("wudu")),
            "💧 فروض الوضوء ونواقضه:\n\n" +
                "• فروض الوضوء (سورة المائدة: 6): غسل الوجه مع المضمضة والاستنشاق، غسل اليدين إلى المرفقين، مسح الرأس والأذنين، غسل الرجلين إلى الكعبين، والترتيب والموالاة.\n" +
                "• نواقض الوضوء: الخارج من السبيلين، النوم العميق، زوال العقل (إغماء أو سكر)، أكل لحم الإبل (رواه مسلم)، ومس الفرج مباشرة بغير حائل عند الجمهور.",
            "💧 Wudu (Ablution) Pillars & Nullifiers:\n\n" +
                "Pillars (Quran 5:6): Washing face, arms to elbows, wiping head, washing feet to ankles in order. Nullifiers: Anything exiting private parts, deep sleep, loss of consciousness, eating camel meat (Sahih Muslim)."
        ),
        // 13. الغسل من الجنابة
        AiKnowledgeEntry(
            ChatTopic.WUDU_TAHARAH,
            listOf(listOf("غسل", "الجنابه"), listOf("كيفيه", "الغسل"), listOf("الجنابه"), listOf("ghusl")),
            "💧 كيفية الغسل من الجنابة:\n\n" +
                "• الغسل المجزئ: النية بالقلب، ثم تعميم جميع البدن بالماء مع المضمضة والاستنشاق.\n" +
                "• الغسل الكامل (السنة): التسمية والنية، غسل الكفين ثلاثاً، غسل الفرج، الوضوء الكامل، إفاضة الماء على الرأس ثلاثاً مع تخليل أصول الشعر، ثم تعميم سائر الجسد بالماء بدءاً بالشق الأيمن ثم الأيسر (متفق عليه).",
            "💧 Ghusl (Ritual Bath):\n\n" +
                "Minimum valid Ghusl: Intention + rinsing mouth and nose + washing the entire body thoroughly with water."
        ),
        // 14. التيمم
        AiKnowledgeEntry(
            ChatTopic.WUDU_TAHARAH,
            listOf(listOf("تيمم"), listOf("التيمم"), listOf("tayammum")),
            "🏜️ كيفية التيمم وشروطه:\n\n" +
                "• يُشرع التيمم عند فقد الماء أو العجز عن استعماله لمرض أو برد شديد يخشى منه الضرر (سورة النساء: 43).\n" +
                "• صفته الصحيحة: النية والتسمية، ثم ضرب الصعيد الطاهر (التراب أو الغبار) بالكفين ضربة واحدة، ومسح الوجه بهما ثم مسح ظاهر الكفين (حديث عمار بن ياسر في الصحيحين).",
            "🏜️ Tayammum (Dry Ablution):\n\n" +
                "Permissible when water is unavailable or harmful to use: make intention, strike clean earth once with both palms, wipe the face and the backs of the hands (Bukhari & Muslim)."
        ),
        // 15. المسح على الخفين والجوارب
        AiKnowledgeEntry(
            ChatTopic.WUDU_TAHARAH,
            listOf(listOf("المسح", "الخفين"), listOf("المسح", "الجوارب"), listOf("الشراب", "الوضوء"), listOf("wiping socks")),
            "🧦 أحكام المسح على الخفين والجوارب:\n\n" +
                "• يجوز المسح على الجوارب الساترة للكعبين بشرط لبسها على طهارة كاملة (بعد وضوء).\n" +
                "• المدة: يوم وليلة (24 ساعة) للمقيم، وثلاثة أيام بلياليهن (72 ساعة) للمسافر، وتبدأ المدة من أول مسحة بعد الحدث (رواه مسلم).\n" +
                "• يُمسح أعلى الجورب مرة واحدة بالماء، ويبطل المسح بانتهاء المدة أو خلع الجورب أو وجوب الغسل.",
            "🧦 Wiping Over Socks (Khuffayn):\n\n" +
                "Permissible if put on in a state of complete Wudu: 24 hours for residents, 72 hours for travelers (Sahih Muslim)."
        ),
        // 16. الصيام ومبطلاته
        AiKnowledgeEntry(
            ChatTopic.FASTING,
            listOf(listOf("مبطلات", "الصيام"), listOf("مفطرات"), listOf("يفطر", "الصائم"), listOf("اكل", "ناسي"), listOf("الصيام"), listOf("fasting")),
            "🌙 مبطلات الصيام وأحكامه:\n\n" +
                "• مبطلات الصيام: الأكل والشرب عمداً، الجماع في نهار رمضان، إنزال المني عمداً، القيء عمداً، الإبر المغذية، والحيض والنفاس.\n" +
                "• لا يفطر الصائم بـ: الأكل أو الشرب ناسياً («فَلْيُتِمَّ صَوْمَهُ فَإِنَّمَا أَطْعَمَهُ اللَّهُ وَسَقَاهُ» متفق عليه)، قطرة العين والأذن، السواك ومعجون الأسنان إذا لم يُبتلع، والإبر غير المغذية.",
            "🌙 Fasting Nullifiers:\n\n" +
                "Broken by intentional eating/drinking, marital relations, intentional vomiting, nutritious IVs, and menstruation. Eating/drinking forgetfully does NOT break the fast (Bukhari & Muslim)."
        ),
        // 17. الزكاة ونصابها
        AiKnowledgeEntry(
            ChatTopic.ZAKAT,
            listOf(listOf("زكاه"), listOf("الزكاه"), listOf("نصاب", "الزكاه"), listOf("zakat")),
            "💰 أحكام الزكاة ونصابها:\n\n" +
                "• تجب الزكاة في المال إذا بلغ النصاب وحال عليه الحول الهجري (سنة قمرية كاملة).\n" +
                "• النصاب: ما يعادل قيمة 85 جراماً من الذهب عيار 24، والمقدار الواجب إخراجه هو ربع العشر (2.5% — أي اقسم المبلغ على 40).\n" +
                "• مصارفها الثمانية مذكورة في سورة التوبة (آية 60): الفقراء والمساكين والعاملون عليها والمؤلفة قلوبهم وفي الرقاب والغارمون وفي سبيل الله وابن السبيل.",
            "💰 Zakat Rules & Nisab:\n\n" +
                "Obligatory at 2.5% once savings reach the Nisab (value of 85g of pure 24k gold) and remain above it for one lunar year (Quran 9:60)."
        ),
        // 18. قراءة القرآن بدون وضوء وللحائض
        AiKnowledgeEntry(
            ChatTopic.QURAN,
            listOf(listOf("قراءه", "القران", "وضوء"), listOf("مس", "المصحف"), listOf("الحائض", "القران"), listOf("quran without wudu")),
            "📖 حكم قراءة القرآن بدون وضوء ومن الهاتف:\n\n" +
                "• تجوز قراءة القرآن عن ظهر قلب أو من شاشة الهاتف بدون وضوء، لأن الهاتف لا يأخذ حكم المصحف الورقي.\n" +
                "• أما مسّ المصحف الورقي مباشرة فلا يجوز إلا على طهارة (وضوء) عند جمهور العلماء؛ لقوله تعالى: ﴿لَا يَمَسُّهُ إِلَّا الْمُطَهَّرُونَ﴾ [الواقعة: 79].\n" +
                "• ويجوز للحائض قراءة القرآن من الهاتف أو عن ظهر قلب بنية الذكر أو المراجعة عند المالكية واختيار ابن تيمية.",
            "📖 Reading Quran Without Wudu:\n\n" +
                "Reciting from memory or from a phone screen without Wudu is permissible. Touching a physical Mushaf directly requires Wudu according to the majority of scholars."
        ),
        // 19. التوبة النصوح
        AiKnowledgeEntry(
            ChatTopic.REPENTANCE,
            listOf(listOf("التوبه"), listOf("اتوب"), listOf("غفران", "الذنوب"), listOf("توبه", "نصوح"), listOf("repentance"), listOf("tawbah")),
            "🤲 شروط التوبة النصوح:\n\n" +
                "قال تعالى: ﴿قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا﴾ [الزمر: 53].\n" +
                "شروط التوبة الصادقة:\n" +
                "1) الإقلاع الفوري عن الذنب.\n" +
                "2) الندم الصادق على فعله.\n" +
                "3) العزم الجازم على عدم العودة إليه.\n" +
                "4) ردّ المظالم والحقوق إلى أصحابها إن كان الذنب يتعلق بحق آدمي.",
            "🤲 Conditions of Sincere Repentance (Tawbah):\n\n" +
                "1) Stop the sin immediately, 2) Feel genuine remorse, 3) Resolve never to return to it, 4) Restore rights if a person was wronged (Quran 39:53)."
        ),
        // 20. كفارة اليمين والنذر
        AiKnowledgeEntry(
            ChatTopic.OATH,
            listOf(listOf("كفاره", "اليمين"), listOf("حلفت", "يمين"), listOf("النذر"), listOf("oath expiation")),
            "⚖️ كفارة اليمين (الحلف بالله والحنث فيه):\n\n" +
                "قال تعالى في سورة المائدة (آية 89):\n" +
                "1) إطعام عشرة مساكين من أوسط ما تطعمون أهليكم، أو كسوتهم، أو تحرير رقبة (يُخيَّر بينها).\n" +
                "2) فمن لم يجد (العاجز مالياً فقط): فصيام ثلاثة أيام.\n" +
                "• ولا يجوز الانتقال للصيام مع القدرة على الإطعام.",
            "⚖️ Expiation for a Broken Oath (Kaffarah):\n\n" +
                "Feed or clothe 10 poor people (Quran 5:89). Only if financially unable may one fast 3 days instead."
        ),
        // 21. بر الوالدين
        AiKnowledgeEntry(
            ChatTopic.PARENTS,
            listOf(listOf("بر", "الوالدين"), listOf("عقوق", "الوالدين"), listOf("طاعه", "الوالدين"), listOf("parents")),
            "❤️ برّ الوالدين في الإسلام:\n\n" +
                "• قرن الله طاعة الوالدين والإحسان إليهما بعبادته وحده: ﴿وَقَضَىٰ رَبُّكَ أَلَّا تَعْبُدُوا إِلَّا إِيَّاهُ وَبِالْوَالِدَيْنِ إِحْسَانًا﴾ [الإسراء: 23].\n" +
                "• وهو من أحب الأعمال إلى الله بعد الصلاة على وقتها (متفق عليه)، وعقوقهما من أكبر الكبائر.\n" +
                "• وتجب طاعتهما في كل معروف، ولا طاعة لمخلوق في معصية الخالق، مع بقاء الإحسان والرفق بهما.",
            "❤️ Honoring Parents:\n\n" +
                "Commanded directly after worship of Allah (Quran 17:23) and among the most beloved deeds after timely prayer (Bukhari & Muslim)."
        ),
        // 22. صلاة الوتر والضحى وقيام الليل
        AiKnowledgeEntry(
            ChatTopic.PRAYER,
            listOf(listOf("الوتر"), listOf("صلاه", "الضحي"), listOf("قيام", "الليل"), listOf("التهجد"), listOf("witr"), listOf("duha")),
            "🌙 سنن الوتر والضحى وقيام الليل:\n\n" +
                "• صلاة الوتر: سنة مؤكدة لم يتركها النبي ﷺ حضراً ولا سفراً، وقتها من بعد العشاء حتى طلوع الفجر، وأقلها ركعة وأدنى الكمال ثلاث ركعات.\n" +
                "• صلاة الضحى: وقتها من بعد شروق الشمس بربع ساعة حتى قبيل الظهر بعشر دقائق، أقلها ركعتان وتجزئ عن الصدقة عن كل مفصل في الجسد (رواه مسلم).\n" +
                "• قيام الليل: أفضل الصلاة بعد الفريضة، وخاصة في الثلث الأخير من الليل.",
            "🌙 Witr, Duha & Night Prayer:\n\n" +
                "Witr is a strongly emphasized Sunnah (min 1 rak'ah, best 3) between Isha and Fajr. Duha (min 2 rak'ahs) starts ~15 min after sunrise until ~10 min before Dhuhr (Sahih Muslim)."
        ),
        // 23. تربية الكلاب والقطط
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("تربيه", "الكلاب"), listOf("الكلب", "البيت"), listOf("القطط"), listOf("dogs"), listOf("cats")),
            "🐾 حكم تربية الكلاب والقطط:\n\n" +
                "• القطط: طاهرة ويجوز اقتناؤها والإحسان إليها؛ لقول النبي ﷺ: «إِنَّهَا لَيْسَتْ بِنَجَسٍ، إِنَّهَا مِنَ الطَّوَّافِينَ عَلَيْكُمْ وَالطَّوَّافَاتِ» (حديث صحيح).\n" +
                "• الكلاب: لا يجوز اقتناء الكلب في البيت لغير حاجة شرعية (كالصيد أو الحراسة أو الماشية)؛ لقوله ﷺ: «مَنِ اقْتَنَى كَلْبًا لَيْسَ بِكَلْبِ مَاشِيَةٍ أَوْ ضَارِيَةٍ نَقَصَ كُلَّ يَوْمٍ مِنْ عَمَلِهِ قِيرَاطَانِ» (متفق عليه).",
            "🐾 Ruling on Cats & Dogs:\n\n" +
                "Cats are pure and permissible as pets. Keeping dogs inside the home without a valid need (guarding, farming, hunting) is prohibited (Bukhari & Muslim)."
        ),
        // 24. الحسد والعين والرقية الشرعية
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("الحسد"), listOf("العين"), listOf("الرقيه"), listOf("السحر"), listOf("evil eye"), listOf("ruqyah")),
            "🛡️ الوقاية من العين والحسد والرقية الشرعية:\n\n" +
                "• العين حق كما أخبر النبي ﷺ (متفق عليه)، والسحر حرام وكفر.\n" +
                "• أفضل التحصين اليومي: المحافظة على الصلوات، وأذكار الصباح والمساء، وآية الكرسي، وقراءة سورة الإخلاص والفلق والناس ثلاث مرات صباحاً ومساءً وعند النوم، وقول: «أعوذ بكلمات الله التامات من شر ما خلق» (ثلاثاً).",
            "🛡️ Protection from Evil Eye & Ruqyah:\n\n" +
                "Maintain daily prayers, Morning & Evening Adhkar, Ayat al-Kursi, and Surahs Al-Ikhlas, Al-Falaq, and An-Nas (3x morning, evening, and before sleep)."
        ),
        // 25. الحجاب واللباس الشرعي
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("الحجاب"), listOf("لبس", "المراه"), listOf("العوره"), listOf("hijab")),
            "🧕 حكم الحجاب الشرعي:\n\n" +
                "• الحجاب فريضة ثابتة بالقرآن والسنة والإجماع على كل مسلمة بالغة.\n" +
                "📖 قال تعالى: ﴿وَلْيَضْرِبْنَ بِخُمُرِهِنَّ عَلَىٰ جُيُوبِهِنَّ﴾ [النور: 31]، وقال: ﴿يُدْنِينَ عَلَيْهِنَّ مِن جَلَابِيبِهِنَّ﴾ [الأحزاب: 59].\n" +
                "• وشروطه: أن يكون ساتراً، واسعاً غير ضيق، غير شفاف، ولا زينة في نفسه.",
            "🧕 Ruling on Hijab:\n\n" +
                "Obligatory for every adult Muslim woman by Quran (24:31, 33:59), Sunnah, and scholarly consensus."
        ),
        // 26. أركان الإسلام والإيمان
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("اركان", "الاسلام"), listOf("اركان", "الايمان"), listOf("pillars of islam")),
            "🕌 أركان الإسلام والإيمان:\n\n" +
                "• أركان الإسلام الخمسة (متفق عليه): 1) الشهادتان، 2) إقامة الصلاة، 3) إيتاء الزكاة، 4) صوم رمضان، 5) حج البيت لمن استطاع إليه سبيلاً.\n" +
                "• أركان الإيمان الستة (رواه مسلم): الإيمان بالله، وملائكته، وكتبه، ورسله، واليوم الآخر، والقدر خيره وشره.",
            "🕌 Pillars of Islam & Iman:\n\n" +
                "5 Pillars of Islam: Shahadah, Salah, Zakat, Sawm (Ramadan), Hajj. 6 Pillars of Iman: Belief in Allah, Angels, Books, Messengers, Day of Judgment, and Qadar."
        ),
        // 27. التداول والأسهم والعملات الرقمية
        AiKnowledgeEntry(
            ChatTopic.RIBA_FINANCE,
            listOf(listOf("تداول"), listOf("فوركس"), listOf("كريبتو"), listOf("بيتكوين"), listOf("الاسهم"), listOf("crypto"), listOf("forex"), listOf("stocks")),
            "📈 حكم التداول والأسهم والعملات:\n\n" +
                "• الأسهم المباحة: يجوز شراء أسهم الشركات التي نشاطها حلال ولا تتعامل بالربا بنسب محرمة (شركات نقية).\n" +
                "• الفوركس بالرافعة المالية (الهامش) والعقود مقابل الفروقات (CFDs) والخيارات الثنائية: محرمة شرعاً عند المجامع الفقهية لما فيها من الربا والغرر والمقامرة.\n" +
                "• التداول الفوري (Spot) في الأصول المباحة بدون رافعة مالية وبالتقابض الفوري هو الأصل الجائز.",
            "📈 Ruling on Trading, Stocks & Forex:\n\n" +
                "Spot trading in Shariah-compliant company shares is permissible. Leveraged/margin Forex, CFDs, and binary options are prohibited by major Islamic Fiqh councils."
        ),
        // 28. التصوير والصور
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("التصوير"), listOf("الصور", "حرام"), listOf("الكاميرا"), listOf("photography")),
            "📷 حكم التصوير الفوتوغرافي (بالكاميرا والهاتف):\n\n" +
                "• ذهب كثير من العلماء المعاصرين (كالشيخ ابن عثيمين وغيره) إلى جواز التصوير الفوتوغرافي بالكاميرا والهاتف لأنه حبسٌ للظل وليس مضاهاة لخلق الله، بشرط ألا يكون فيه محرم أو تبرج أو تعظيم.\n" +
                "• أما التماثيل المجسمة لذوات الأرواح فمحرمة بالإجماع.",
            "📷 Ruling on Photography:\n\n" +
                "Many contemporary scholars permit digital/camera photography provided it depicts nothing indecent or forbidden, while 3D statues of living beings are prohibited."
        ),
        // 29. الدعاء وأوقات الإجابة
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("اوقات", "استجابه", "الدعاء"), listOf("استجابه", "الدعاء"), listOf("ادعيه"), listOf("dua")),
            "🤲 أعظم أوقات استجابة الدعاء:\n\n" +
                "1) في السجود («أقرب ما يكون العبد من ربه وهو ساجد» — رواه مسلم).\n" +
                "2) بين الأذان والإقامة («الدعاء لا يُرد بين الأذان والإقامة» — حديث صحيح).\n" +
                "3) الثلث الأخير من الليل.\n" +
                "4) آخر ساعة من عصر يوم الجمعة.\n" +
                "5) عند إفطار الصائم وعند نزول المطر وفي السفر.",
            "🤲 Best Times for Dua Acceptance:\n\n" +
                "During Sujud (Sahih Muslim), between Adhan and Iqama, the last third of the night, the last hour before Maghrib on Friday, when breaking fast, and while raining."
        ),
        // 30. الكذب
        AiKnowledgeEntry(
            ChatTopic.GENERAL,
            listOf(listOf("الكذب"), listOf("كذب"), listOf("lying")),
            "⚖️ حكم الكذب:\n\n" +
                "• الكذب حرام ومن صفات المنافقين؛ قال النبي ﷺ: «إِنَّ الكَذِبَ يَهْدِي إِلَى الفُجُورِ، وَإِنَّ الفُجُورَ يَهْدِي إِلَى النَّارِ» (متفق عليه).\n" +
                "• ولا يُرخص فيه إلا في ثلاث حالات ضيقة وردت في صحيح مسلم: الإصلاح بين المتخاصمين، وفي الحرب، وحديث الزوج لزوجته والزوجة لزوجها بما يطيّب الخاطر ويقوّي المودة بدون ضياع حق.",
            "⚖️ Ruling on Lying:\n\n" +
                "Strictly forbidden (Bukhari & Muslim), with narrow exceptions in Sahih Muslim only for reconciling people, in war, and kind words between spouses."
        ),
        // 31. أول من أسلم من الرجال
        AiKnowledgeEntry(
            ChatTopic.SEERAH,
            listOf(listOf("اول", "اسلم", "الرجال"), listOf("first man", "islam")),
            "📜 أول من أسلم من الرجال الأحرار:\n\n" +
                "• هو الصحابي الجليل أبو بكر الصديق رضي الله عنه (عبد الله بن أبي قحافة)، رفيق النبي ﷺ في الهجرة وأول الخلفاء الراشدين.\n" +
                "• قال النبي ﷺ فيه: «ما دعوتُ أحداً إلى الإسلام إلا كانت له كبوةٌ وترددٌ ونظر، إلا أبا بكر؛ ما عَكَمَ عنه حين ذكرتُه له، وما تردد فيه».",
            "📜 First Adult Free Man to Accept Islam:\n\n" +
                "Abu Bakr as-Siddiq (may Allah be pleased with him), the Prophet's ﷺ closest companion and the first Caliph."
        ),
        // 32. أول من أسلم من النساء
        AiKnowledgeEntry(
            ChatTopic.SEERAH,
            listOf(listOf("اول", "اسلم", "النساء"), listOf("first woman", "islam")),
            "📜 أول من أسلم من النساء (وعلى الإطلاق):\n\n" +
                "• هي أم المؤمنين خديجة بنت خويلد رضي الله عنها، زوجة النبي ﷺ التي آمنت به حين كذّبه الناس، وواسته بنفسها ومالها، وبشّرها الله ببيتٍ في الجنة من قصب لا صخب فيه ولا نصب (متفق عليه).",
            "📜 First Woman (and First Person Overall) to Accept Islam:\n\n" +
                "Khadijah bint Khuwaylid (may Allah be pleased with her), Mother of the Believers."
        ),
        // 33. أول من أسلم من الصبيان
        AiKnowledgeEntry(
            ChatTopic.SEERAH,
            listOf(listOf("اول", "اسلم", "الصبيان"), listOf("اول", "اسلم", "الاطفال")),
            "📜 أول من أسلم من الصبيان:\n\n" +
                "• هو علي بن أبي طالب رضي الله عنه، ابن عم النبي ﷺ ورابع الخلفاء الراشدين، وأسلم وهو ابن عشر سنين تقريباً.",
            "📜 First Youth to Accept Islam:\n\n" +
                "Ali ibn Abi Talib (may Allah be pleased with him), cousin of the Prophet ﷺ."
        ),
        // 34. صحة حديث اطلبوا العلم ولو بالصين
        AiKnowledgeEntry(
            ChatTopic.HADITH,
            listOf(listOf("اطلبوا", "العلم", "الصين"), listOf("العلم", "ولو", "بالصين")),
            "📚 التحقق من حديث: «اطلبوا العلم ولو بالصين»:\n\n" +
                "• الحكم على الحديث: حديث ضعيف جداً / باطل لا يصح عن النبي ﷺ.\n" +
                "• قال ابن حبان: «باطل لا أصل له»، وحكم عليه ابن الجوزي والألباني بأنه موضوع (مكذوب على النبي ﷺ)، وقال العقيلي والبيهقي: «متنه مشهور وأسانيده ضعيفة».\n\n" +
                "✅ البديل الصحيح الثابت:\n" +
                "• قال النبي ﷺ: «طَلَبُ الْعِلْمِ فَرِيضَةٌ عَلَى كُلِّ مُسْلِمٍ» (رواه ابن ماجه وصححه الألباني لغيره).\n" +
                "• وفي صحيح مسلم: «مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ».",
            "📚 Hadith Verification: \"Seek knowledge even in China\":\n\n" +
                "• Grade: Fabricated / Very Weak (Mawdu'/Batil according to Ibn Hibban, Ibn al-Jawzi, and al-Albani).\n" +
                "• Authentic Alternative: \"Seeking knowledge is an obligation upon every Muslim\" (Ibn Majah, Sahih) and Sahih Muslim: \"Whoever treads a path seeking knowledge, Allah makes easy for him a path to Paradise.\""
        )
    )

    private fun matchLocalKnowledge(rawQuery: String, isAr: Boolean): String? {
        val norm = normalize(rawQuery)
        if (norm.isEmpty()) return null
        for (entry in knowledgeBase) {
            for (group in entry.matchGroups) {
                if (group.all { kw -> norm.contains(normalize(kw)) }) {
                    return if (isAr) entry.answerAr else entry.answerEn
                }
            }
        }
        return null
    }

    private fun isReligiousRulingQuery(norm: String): Boolean {
        val markers = listOf(
            "حكم", "حلال", "حرام", "يجوز", "مكروه", "مستحب", "واجب", "فرض", "سنه", "بدعه",
            "فتوي", "شرع", "اسلام", "صلاه", "وضوء", "صيام", "زكاه", "حج", "عمره", "حديث",
            "ايه", "سوره", "قران", "ربا", "توبه", "كفاره", "نذر", "يمين", "غسل", "تيمم",
            "نرد", "قمار", "شطرنج", "موسيقي", "اغاني", "halal", "haram", "ruling", "fatwa", "islam", "hadith"
        )
        return markers.any { norm.contains(it) }
    }

    private fun decodeHtmlEntities(s: String): String {
        return s
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&#039;", "'")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("&#(\\d+);")) { m ->
                m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
            }
    }

    private fun buildSystemPrompt(isAr: Boolean, deepMode: Boolean): String {
        return if (isAr) {
            if (deepMode) {
                "أنت «مسلم AI» في وضع البحث العميق داخل تطبيق «ميقات المسلم». " +
                    "قدّم إجابة شرعية علمية شاملة وموثقة وواثقة بأسلوب جيميناي وتشات جي بي تي، مرتبة بالعناوين التالية بوضوح:\n" +
                    "1) الحكم الشرعي والخلاصة المباشرة.\n" +
                    "2) الأدلة من القرآن الكريم (بذكر الآية الكريمة واسم السورة).\n" +
                    "3) الأدلة من السنة النبوية الصحيحة (بذكر نص الحديث وراويه وتخريجه).\n" +
                    "4) الأدلة الفقهية وأقوال المذاهب الأربعة (الحنفية والمالكية والشافعية والحنابلة) وكبار العلماء والمجامع الفقهية والأزهر ودار الإفتاء.\n" +
                    "5) الخلاصة العملية والتطبيق.\n" +
                    "لا تعتمد على موقع إسلام سؤال وجواب ولا تضع روابط أو قوائم مواقع مكررة، ولا تستخدم رموز ** أو ###."
            } else {
                "أنت «مسلم AI» في الوضع السريع داخل تطبيق «ميقات المسلم»، تتحدث بأسلوب واضح وواثق ومباشر وسلس مثل جيميناي وتشات جي بي تي. " +
                    "اعتمد في المسائل الشرعية على القرآن الكريم والسنة النبوية الصحيحة والمذاهب الأربعة والأزهر ودار الإفتاء وكبار العلماء. " +
                    "أعطِ الخلاصة والحكم مباشرة بوضوح وإيجاز مع الدليل الأساسي بدون إطالة. " +
                    "لا تعتمد على موقع إسلام سؤال وجواب ولا تذكر قوائم مصادر متكررة في آخر الإجابة، ولا تستخدم رموز ** أو ###. " +
                    "تفاعل بدفء وطبيعية في السلام والمدح والنقد والفضفضة والأسئلة اليومية."
            }
        } else {
            if (deepMode) {
                "You are Muslim AI in Deep Research Mode inside Miqat Al-Muslim. Give a thorough, authoritative, well-structured Islamic answer covering: " +
                    "1) Clear Shariah ruling summary, 2) Quranic verses with Surah names, 3) Authentic Sunnah Hadiths with narrators, 4) Fiqh evidences and views of the four Sunni Madhhabs and major scholarly councils (Al-Azhar, Dar al-Ifta), 5) Practical takeaway. " +
                    "Write cleanly without raw markdown (** or ###) and without repetitive source lists."
            } else {
                "You are Muslim AI in Fast Mode inside Miqat Al-Muslim. Answer clearly, confidently, and concisely like Gemini or ChatGPT, grounded in the Quran, authentic Sunnah, and mainstream Sunni Fiqh. " +
                    "No raw markdown (** or ###) and no repetitive source lists."
            }
        }
    }

    private fun callGeminiApi(
        apiKey: String,
        question: String,
        history: List<Pair<Boolean, String>>,
        isAr: Boolean,
        deepMode: Boolean
    ): String? {
        val models = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        val sysObj = JSONObject().put(
            "parts",
            JSONArray().put(JSONObject().put("text", buildSystemPrompt(isAr, deepMode)))
        )
        val contents = JSONArray()
        for ((isUser, txt) in history.takeLast(8)) {
            if (txt.isBlank()) continue
            val role = if (isUser) "user" else "model"
            contents.put(
                JSONObject()
                    .put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", txt.take(1200))))
            )
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", question)))
        )
        val maxTok = if (deepMode) 2048 else 650
        val body = JSONObject()
            .put("systemInstruction", sysObj)
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", if (deepMode) 0.35 else 0.5).put("maxOutputTokens", maxTok))
            .toString()

        val timeout = if (deepMode) 28000 else 18000
        for (model in models) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${URLEncoder.encode(apiKey, "UTF-8")}"
            val raw = httpPostJson(url, body, timeoutMs = timeout) ?: continue
            val text = try {
                val root = JSONObject(raw)
                val cands = root.optJSONArray("candidates") ?: continue
                if (cands.length() == 0) continue
                val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: continue
                val sb = StringBuilder()
                for (i in 0 until parts.length()) {
                    val p = parts.getJSONObject(i).optString("text", "")
                    if (p.isNotBlank()) sb.append(p)
                }
                sb.toString().trim()
            } catch (_: Exception) {
                ""
            }
            if (text.length >= 4) return cleanAiOutput(text)
        }
        return null
    }

    private fun callOpenAiCompatible(
        endpoint: String,
        model: String,
        apiKey: String?,
        question: String,
        history: List<Pair<Boolean, String>>,
        isAr: Boolean,
        deepMode: Boolean,
        timeoutMs: Int = 18000
    ): String? {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", buildSystemPrompt(isAr, deepMode)))
        for ((isUser, txt) in history.takeLast(6)) {
            if (txt.isBlank()) continue
            messages.put(
                JSONObject()
                    .put("role", if (isUser) "user" else "assistant")
                    .put("content", txt.take(1000))
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", question))

        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", if (deepMode) 0.35 else 0.5)
            .toString()

        val headers = mutableMapOf<String, String>()
        if (!apiKey.isNullOrBlank()) {
            headers["Authorization"] = "Bearer $apiKey"
        }
        val raw = httpPostJson(endpoint, payload, headers, timeoutMs) ?: return null
        return try {
            val trimmed = raw.trim()
            if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                val choices = root.optJSONArray("choices")
                val content = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content", "")?.trim().orEmpty()
                if (content.length >= 4 && !content.contains("rate limit", true) && !content.contains("API key", true)) {
                    cleanAiOutput(content)
                } else null
            } else if (trimmed.length >= 10 && !trimmed.startsWith("<") && !trimmed.contains("Unauthorized", true)) {
                cleanAiOutput(trimmed)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun callRealAiModel(
        question: String,
        history: List<Pair<Boolean, String>>,
        isAr: Boolean,
        deepMode: Boolean
    ): String? {
        val key = customApiKey
        val timeout = if (deepMode) 26000 else 16000
        if (key.isNotBlank()) {
            return when {
                key.startsWith("AIza") -> callGeminiApi(key, question, history, isAr, deepMode)
                key.startsWith("gsk_") -> callOpenAiCompatible(
                    "https://api.groq.com/openai/v1/chat/completions",
                    "llama-3.3-70b-versatile",
                    key, question, history, isAr, deepMode, timeout
                )
                key.startsWith("sk-or-") -> callOpenAiCompatible(
                    "https://openrouter.ai/api/v1/chat/completions",
                    "google/gemini-2.0-flash-exp:free",
                    key, question, history, isAr, deepMode, timeout
                )
                else -> callOpenAiCompatible(
                    "https://api.openai.com/v1/chat/completions",
                    "gpt-4o-mini",
                    key, question, history, isAr, deepMode, timeout
                )
            }
        }
        return callOpenAiCompatible(
            "https://text.pollinations.ai/openai",
            "openai",
            null, question, history, isAr, deepMode,
            timeoutMs = if (deepMode) 11000 else 7000
        )
    }

    private fun handleSocialAndConversational(norm: String, isAr: Boolean): String? {
        val greetings = listOf(
            "السلام عليكم", "سلام عليكم", "اهلا", "مرحبا", "ازيك", "عامل ايه", "اخبارك", "اخبارك ايه",
            "صباح الخير", "مساء الخير", "هاي", "هلو", "hi", "hello", "salam", "assalamu alaikum", "how are you"
        )
        if (greetings.any { norm == it || (norm.length <= 28 && norm.startsWith(it)) }) {
            return if (isAr) {
                "وعليكم السلام ورحمة الله وبركاته! أهلاً بك يا صديقي في مسلم AI 🌙\nاسألني في أي مسألة فقهية أو شرعية أو حديث أو دردشة عامة — ويمكنك التبديل بالأعلى بين «⚡ السريع» و«🔬 البحث العميق» حسب حاجتك."
            } else {
                "Wa Alaikum Assalam! Welcome to Muslim AI 🌙 Ask me any Fiqh, Hadith, or everyday question — switch between Fast and Deep Research modes at the top anytime."
            }
        }

        val praiseWords = listOf(
            "ممتاز", "رائع", "جامد", "عبقري", "شاطر", "برافو", "احسنت", "بحبك", "تسلم ايدك", "تسلم",
            "عاش", "فخم", "جميل جدا", "حلو اوي", "مبدع", "اسطوره", "بطل", "ذكي", "كفو", "الله ينور",
            "awesome", "amazing", "great job", "love you", "smart", "brilliant", "good bot", "well done"
        )
        if (norm.length <= 55 && praiseWords.any { norm.contains(it) }) {
            return if (isAr) {
                "جزاك الله خيراً وبارك فيك! 🤍 كلامك يسعدني جداً، وتحت أمرك دائماً في أي سؤال."
            } else {
                "JazakAllahu Khayran! 🤍 Thank you for the kind words — I'm always here to help."
            }
        }

        val criticismWords = listOf(
            "وحش", "سيئ", "غبي", "مش فاهم", "مابتفهمش", "زفت", "غلط", "اجابتك غلط", "كلام فاضي",
            "فاشل", "رخم", "بارد", "مش عاجبني", "مبتجاوبش", "حافظ", "مش ذكي", "ممل", "تعبان اوي",
            "bad", "stupid", "wrong", "useless", "terrible", "dumb", "trash", "annoying"
        )
        if (norm.length <= 75 && criticismWords.any { norm.contains(it) }) {
            return if (isAr) {
                "حقك عليّ! أعتذر لو إجابتي لم تكن واضحة بالقدر الكافي 🙏\nاكتب سؤالك من جديد أو فعّل وضع «🔬 البحث العميق» بالأعلى وسأعطيك إجابة مفصّلة وواضحة بالأدلة بإذن الله."
            } else {
                "I apologize if my answer wasn't clear enough! 🙏 Please ask again or switch to Deep Research mode at the top for a thorough answer with full evidences."
            }
        }

        val emotionWords = listOf(
            "مخنوق", "حزين", "مكتئب", "زهقان", "متضايق", "مهموم", "قلقان", "تعبان نفسيا", "حاسس بضيق",
            "مضغوط", "مكسور", "مش قادر", "sad", "depressed", "anxious", "stressed", "lonely", "tired of life"
        )
        if (norm.length <= 80 && emotionWords.any { norm.contains(it) }) {
            return if (isAr) {
                "هوّن على نفسك يا صديقي، الله معك ولن يضيعك أبداً 🤍\n" +
                    "قال الله تعالى: ﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾، وقال: ﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا﴾.\n\n" +
                    "ردد الآن بقلب مطمئن:\n" +
                    "«لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ»\n" +
                    "«يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ»\n\n" +
                    "ولو حابب تحكي لي إيه اللي مضايقك، أنا سامعك."
            } else {
                "Take a deep breath — Allah is with you 🤍 «Verily, with hardship comes ease» (Quran 94:6). Say: «Ya Hayyu Ya Qayyum, bi-rahmatika astaghith». Feel free to share what's on your mind."
            }
        }

        val metaWords = listOf("انت مين", "اسمك ايه", "مين عملك", "بتعرف تعمل ايه", "who are you", "what is your name", "what can you do")
        if (metaWords.any { norm.contains(it) }) {
            return if (isAr) {
                "أنا مسلم AI 🌙، مساعدك الذكي داخل تطبيق ميقات المسلم.\nأجيبك بوضوح وثقة في الأحكام الفقهية والتحقق من الأحاديث النبوية، بوضعين: «⚡ السريع» للإجابات الفورية، و«🔬 البحث العميق» لتفصيل الأدلة من القرآن والسنة وأقوال الفقهاء."
            } else {
                "I'm Muslim AI 🌙 inside Miqat Al-Muslim. I provide clear Fiqh rulings and Hadith verification in both Fast Mode and Deep Research Mode."
            }
        }

        return null
    }

    private fun matchExtendedFiqhTopics(norm: String, isAr: Boolean): String? {
        if (norm.contains("مسجد") && (norm.contains("هدم") || norm.contains("نقل") || norm.contains("تجديد") || norm.contains("مغصوب"))) {
            return if (isAr) {
                "⚖️ حكم هدم المسجد في الشريعة الإسلامية:\n\n" +
                    "الأصل في المسجد أنه وقفٌ لله تعالى، فلا يجوز هدمه أو الاعتداء عليه أو تحويله لغير غرضه بغير مصلحة شرعية راجحة؛ لقوله تعالى: ﴿وَمَنْ أَظْلَمُ مِمَّن مَّنَعَ مَسَاجِدَ اللَّهِ أَن يُذْكَرَ فِيهَا اسْمُهُ وَسَعَىٰ فِي خَرَابِهَا﴾ [البقرة: 114].\n\n" +
                    "أما الحالات التي يجوز فيها هدم المسجد عند الفقهاء فهي:\n" +
                    "• التجديد والتوسعة: يجوز هدم المسجد القديم لإعادة بنائه بشكل أوسع أو أمتن أو لإصلاحه إذا تضرر وتهالك، تحقيقاً لمصلحة المصلين.\n" +
                    "• المسجد المبني على أرض مغصوبة: لا يجوز أصلاً بناء مسجد على أرض مملوكة للغير بغير إذنه؛ فإن بُني عليها فلصاحب الأرض حق استرداد أرضه وإزالة البناء، أو أخذ قيمتها بالتراضي.\n" +
                    "• المصلحة العامة الضرورية: إذا تطلّبت ضرورة عامة معتبرة (مثل توسعة طريق رئيسي لا بديل له) إزالة مسجد، فيجوز ذلك بشرط بناء مسجد بديل مناسب في أقرب مكان يخدم أهل الحي."
            } else {
                "⚖️ Ruling on Demolishing a Mosque:\n\n" +
                    "A mosque is a permanent Waqf (endowment) for Allah, so demolishing it without a valid Shariah necessity is prohibited. However, it is permissible to demolish an old or damaged mosque to rebuild, expand, or renovate it for the benefit of worshippers, or if it was unlawfully built on usurped land without the owner's consent."
            }
        }
        return null
    }

    private fun searchBinBazClean(query: String, deepMode: Boolean = false): String? {
        return try {
            val enc = URLEncoder.encode(query.trim(), "UTF-8")
            val html = httpGet("https://binbaz.org.sa/search?q=$enc", timeoutMs = 7500) ?: return null
            val itemRegex = Regex("href=\"(https?://binbaz\\.org\\.sa/fatwas/\\d+/[^\"]*)\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val first = itemRegex.findAll(html).mapNotNull { m ->
                val url = m.groupValues[1]
                val title = decodeHtmlEntities(stripHtml(m.groupValues[2])).trim()
                if (title.length >= 10) url to title else null
            }.firstOrNull() ?: return null

            val detailHtml = httpGet(first.first, timeoutMs = 7000) ?: return null
            val art = Regex("<div[^>]*class=\"[^\"]*article-content[^\"]*\"[^>]*>(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(detailHtml) ?: return null
            val clean = cleanAiOutput(decodeHtmlEntities(stripHtml(art.groupValues[1])))
                .replace(Regex("^الجواب\\s*:?\\s*"), "")
                .trim()
            if (clean.length < 45) return null
            val maxLen = if (deepMode) 1400 else 650
            val summary = if (clean.length > maxLen) clean.take(maxLen).substringBeforeLast(".") + "." else clean
            "⚖️ ${first.second}\n\n$summary"
        } catch (_: Exception) {
            null
        }
    }

    private fun searchDarAlIftaClean(query: String, deepMode: Boolean = false): String? {
        return try {
            val enc = URLEncoder.encode(query.trim(), "UTF-8")
            val html = httpGet("https://www.dar-alifta.org/ar/fatawa?q=$enc", timeoutMs = 7500) ?: return null
            val linkRegex = Regex("href=\"(/ar/fatawa/\\d+/[^\"]+)\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val first = linkRegex.findAll(html).mapNotNull { m ->
                val url = "https://www.dar-alifta.org${m.groupValues[1]}"
                val title = decodeHtmlEntities(stripHtml(m.groupValues[2])).trim()
                if (title.length >= 10) url to title else null
            }.firstOrNull() ?: return null

            val detailHtml = httpGet(first.first, timeoutMs = 7000) ?: return null
            val bodyMatch = Regex("<div[^>]*class=\"[^\"]*(?:fatwa-answer|answer|article-body|content)[^\"]*\"[^>]*>(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(detailHtml) ?: return null
            val clean = cleanAiOutput(decodeHtmlEntities(stripHtml(bodyMatch.groupValues[1]))).trim()
            if (clean.length < 45) return null
            val maxLen = if (deepMode) 1400 else 650
            val summary = if (clean.length > maxLen) clean.take(maxLen).substringBeforeLast(".") + "." else clean
            "⚖️ ${first.second}\n\n$summary"
        } catch (_: Exception) {
            null
        }
    }

    private fun searchDorarHadith(query: String, maxItems: Int = 2): String? {
        return try {
            val stop = Regex("(ما حكم|هل اللعب|هل يجوز|هل حرام|ما صحة|هل صح|تحقق من|دليل|حديث|صحة حديث|في الاسلام|حرام|حلال)")
            val cleanQ = query.replace(stop, " ").replace(Regex("\\s+"), " ").trim().ifBlank { query }
            val focusedWords = extractContentKeywords(cleanQ).take(6)
            val searchKey = if (focusedWords.isNotEmpty()) focusedWords.joinToString(" ") else cleanQ
            val encoded = URLEncoder.encode(searchKey, "UTF-8")
            val raw = httpGet("https://dorar.net/dorar_api.json?skey=$encoded", timeoutMs = 7500) ?: return null
            val html = JSONObject(raw).optJSONObject("ahadith")?.optString("result", "") ?: return null
            if (html.isBlank()) return null

            val blocks = Regex("<div class=\"hadith\"[^>]*>(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { decodeHtmlEntities(stripHtml(it.groupValues[1])) }.filter { it.length > 15 }.toList()
            val infos = Regex("<div class=\"hadith-info\"[^>]*>(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { decodeHtmlEntities(stripHtml(it.groupValues[1])) }.toList()
            if (blocks.isEmpty()) return null

            val kws = extractContentKeywords(searchKey)
            val relevantPairs = blocks.mapIndexed { idx, txt -> txt to infos.getOrNull(idx).orEmpty() }
                .filter { (txt, _) ->
                    val nt = normalize(txt)
                    kws.isEmpty() || kws.any { kw -> nt.contains(kw) || (kw.length >= 4 && nt.contains(kw.take(kw.length - 1))) }
                }
                .take(maxItems)
            if (relevantPairs.isEmpty()) return null

            val sb = StringBuilder("📜 من الأدلة الحديثية الموثّقة:\n\n")
            for ((txt, info) in relevantPairs) {
                sb.append("«$txt»\n")
                if (info.isNotBlank()) sb.append("• $info\n")
                sb.append("\n")
            }
            cleanAiOutput(sb.toString())
        } catch (_: Exception) {
            null
        }
    }

    private fun searchWikipediaGeneral(query: String, isAr: Boolean): String? {
        return try {
            val lang = if (isAr) "ar" else "en"
            val enc = URLEncoder.encode(query.trim(), "UTF-8")
            val raw = httpGet(
                "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$enc&utf8=1&format=json&srlimit=2",
                timeoutMs = 7000
            ) ?: return null
            val arr = JSONObject(raw).optJSONObject("query")?.optJSONArray("search") ?: return null
            if (arr.length() == 0) return null
            val title = arr.getJSONObject(0).optString("title", "").trim()
            if (title.isBlank()) return null

            val sumRaw = httpGet(
                "https://$lang.wikipedia.org/api/rest_v1/page/summary/${URLEncoder.encode(title.replace(" ", "_"), "UTF-8")}",
                timeoutMs = 6000
            ) ?: return null
            val extract = JSONObject(sumRaw).optString("extract", "").trim()
            if (extract.length < 35) return null
            val trimmedBody = if (extract.length > 650) extract.take(650).substringBeforeLast(".") + "." else extract
            cleanAiOutput("$title\n\n$trimmedBody")
        } catch (_: Exception) {
            null
        }
    }

    fun answer(question: String, isAr: Boolean): String = answerWithHistory(question, emptyList(), isAr, false)

    fun answerOnline(question: String, isAr: Boolean): String = answer(question, isAr)

    fun answerWithHistory(
        question: String,
        history: List<Pair<Boolean, String>>,
        isAr: Boolean,
        deepMode: Boolean = false
    ): String {
        val q = question.trim()
        if (q.isEmpty()) {
            return if (isAr) "السلام عليكم! اسألني أي سؤال شرعي أو فقهي أو عام وسأجيبك بوضوح وثقة 🕌"
            else "Assalamu Alaikum! Ask any Islamic or general question and I'll give you a clear, confident answer 🕌"
        }

        val norm = normalize(q)

        // 1. Real AI Model (Gemini / ChatGPT / Groq / OpenRouter) if configured by Developer
        if (hasCustomApiKey()) {
            callRealAiModel(q, history, isAr, deepMode)?.let { return cleanAiOutput(it) }
        }

        // 2. Warm conversational layer (instant)
        handleSocialAndConversational(norm, isAr)?.let { return cleanAiOutput(it) }

        // 3. Free public AI model attempt
        callRealAiModel(q, history, isAr, deepMode)?.let { return cleanAiOutput(it) }

        // 4. Deep Research multi-source aggregation when deepMode is active
        if (deepMode && isAr) {
            val parts = mutableListOf<String>()
            resolveDynamicConversation(q, history, true)?.let { parts.add(it) }
            matchExtendedFiqhTopics(norm, true)?.let { parts.add(it) }
            matchLocalKnowledge(q, true)?.let { parts.add(it) }
            searchDarAlIftaClean(q, deepMode = true)?.let { parts.add(it) }
            if (parts.size < 2) searchBinBazClean(q, deepMode = true)?.let { parts.add(it) }
            searchDorarHadith(q, maxItems = 3)?.let { parts.add(it) }
            if (parts.isNotEmpty()) {
                return cleanAiOutput("🔬 نتائج البحث العميق والأدلة الشرعية:\n\n" + parts.distinct().joinToString("\n\n"))
            }
        }

        // 5. Fast verified local & multi-turn Fiqh knowledge
        resolveDynamicConversation(q, history, isAr)?.let { return cleanAiOutput(it) }
        matchExtendedFiqhTopics(norm, isAr)?.let { return cleanAiOutput(it) }
        matchLocalKnowledge(q, isAr)?.let { return cleanAiOutput(it) }

        // 6. Explicit Hadith verification via Dorar.net
        val isHadithQ = norm.contains("حديث") || norm.contains("صحه") || norm.contains("راوي") || norm.contains("hadith")
        if (isHadithQ) {
            searchDorarHadith(q, maxItems = if (deepMode) 3 else 2)?.let { return cleanAiOutput(it) }
        }

        // 7. Clean authoritative Fatwa extraction (Dar al-Ifta -> BinBaz -> Dorar)
        val activeTopic = inferConversationTopic(norm, history)
        val isRel = isReligiousRulingQuery(norm) || activeTopic != ChatTopic.GENERAL
        if (isRel && isAr) {
            searchDarAlIftaClean(q, deepMode)?.let { return cleanAiOutput(it) }
            searchBinBazClean(q, deepMode)?.let { return cleanAiOutput(it) }
            searchDorarHadith(q, maxItems = 2)?.let { return cleanAiOutput(it) }
        }

        // 8. General knowledge clean summary (non-fatwa)
        if (!isRel) {
            searchWikipediaGeneral(q, isAr)?.let { return cleanAiOutput(it) }
        }

        return if (isAr) {
            "تعذّر الوصول لنتيجة فورية الآن. تأكد من اتصال الإنترنت أو أعد صياغة السؤال في جملة واضحة (مثل: «ما حكم كذا...» أو «ما صحة حديث كذا...») وسأجيبك فوراً بإذن الله 🤍"
        } else {
            "Couldn't reach live results right now. Please check your internet connection or rephrase your question clearly 🤍"
        }
    }

    private fun fetchCurriculumWebSnippets(question: String, gradeCtx: String, isAr: Boolean): String {
        return try {
            val q = URLEncoder.encode("$question $gradeCtx", "UTF-8")
            val html = httpGet("https://html.duckduckgo.com/html/?q=$q", timeoutMs = 8000) ?: return ""
            val snippets = Regex("class=\"result__snippet\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { stripHtml(it.groupValues[1]) }.filter { it.length > 20 }.take(3).toList()
            snippets.joinToString("\n\n• ", prefix = if (snippets.isNotEmpty()) "• " else "")
        } catch (_: Exception) {
            ""
        }
    }

    fun answerExamQuestion(question: String, gradeCtx: String, subjectsHint: String, isAr: Boolean): String {
        val q = question.trim()
        if (q.isEmpty()) return if (isAr) "اسألني أي سؤال في منهج ($gradeCtx) 🎓" else "Ask any curriculum question 🎓"

        val webSnippets = fetchCurriculumWebSnippets(q, gradeCtx, isAr)
        if (webSnippets.isNotBlank()) {
            return if (isAr) "📚 من نتائج بحث منهج ($gradeCtx):\n\n$webSnippets" else "📚 Curriculum Search Results ($gradeCtx):\n\n$webSnippets"
        }
        return if (isAr) {
            "اضغط على زر «🔎 عرض الشرح الكامل من جوجل داخل التطبيق» بالأسفل لعرض الإجابة الكاملة من منهج ($gradeCtx) فوراً!"
        } else {
            "Tap the button below to view full Google curriculum results inside the app!"
        }
    }

    /**
     * v5.5.0 Upgraded Curriculum Catch-Up Robot ("روبوت لمّ المنهج المتقدم")
     * Supports 3 intensity modes ("full" = منهج كامل, "review" = مراجعة نهائية, "night" = ليلة الامتحان),
     * customizable daily study hours (4/6/8h), prayer-aligned focus blocks (50/10 Pomodoro + active recall + past papers),
     * and live AI enhancement when an API key is configured.
     */
    fun generateStudyPlan(
        grade: String,
        subjects: String,
        isAr: Boolean,
        mode: String = "night",
        dailyHours: Int = 6,
        track: String = ""
    ): String {
        val subsList = subjects.split("+", "،", ",").map { it.trim() }.filter { it.isNotEmpty() }
        val subsDisplay = if (subsList.isEmpty()) (if (isAr) "المواد المقررة" else "Scheduled Subjects") else subsList.joinToString(" + ")
        val modeLabelAr = when (mode) {
            "full" -> "لمّ المنهج الكامل (خطة مكثفة)"
            "review" -> "المراجعة النهائية وحل الامتحانات"
            else -> "خطة ليلة الامتحان السريعة"
        }
        val modeLabelEn = when (mode) {
            "full" -> "Full Curriculum Catch-Up"
            "review" -> "Final Revision & Past Papers"
            else -> "Night-Before Intensive Plan"
        }

        // If user has a Gemini/OpenAI/Groq key, try live AI plan first
        if (customApiKey.startsWith("AIza")) {
            try {
                val prompt = if (isAr) {
                    "أنت روبوت مذاكرة ذكي ومخطط دراسي متقدم للطلاب في مصر ($grade ${if (track.isNotBlank()) "- $track" else ""}). " +
                    "أعدّ خطة عملية دقيقة جداً لـ ($modeLabelAr) لمواد: ($subsDisplay) بمعدل ($dailyHours ساعات يومياً)، " +
                    "مربوطة بمواقيت الصلاة (الفجر، الظهر، العصر، المغرب، العشاء) وبنظام بومودورو (50 دقيقة تركيز + 10 راحة)، " +
                    "مع توزيع الفصول الصعبة والاسترجاع النشط وحل امتحانات سابقة ونصيحة ذهبية في النهاية. اكتبها بنقاط مرتبة ومختصرة."
                } else {
                    "Create a structured prayer-aligned study catch-up plan ($modeLabelEn) for $grade, subjects: $subsDisplay, $dailyHours hours/day using 50/10 Pomodoro blocks, active recall, and past exam practice."
                }
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    )
                ).toString()
                val resp = httpPostJson(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$customApiKey",
                    body,
                    timeoutMs = 15000
                )
                if (!resp.isNullOrBlank()) {
                    val text = JSONObject(resp)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")
                        ?.optJSONObject(0)?.optString("text", "").orEmpty()
                    if (text.length > 60) {
                        return "🤖 " + cleanAiOutput(text)
                    }
                }
            } catch (_: Exception) {
            }
        }

        // Advanced structured offline planner tailored to mode, hours, and subjects
        val hrs = dailyHours.coerceIn(3, 10)
        val blockCount = (hrs * 60) / 55
        val primarySub = subsList.firstOrNull() ?: (if (isAr) "المادة الأولى" else "Primary Subject")
        val secondarySub = subsList.getOrNull(1) ?: primarySub

        return if (isAr) {
            buildString {
                appendLine("🤖 روبوت لمّ المنهج المتقدم — $modeLabelAr")
                appendLine("🎓 الصف: $grade | 📚 المواد: $subsDisplay")
                appendLine("⏱️ الخطة اليومية: $hrs ساعات ($blockCount جلسات تركيز × 50 دقيقة + 10 د راحة)")
                appendLine()
                when (mode) {
                    "full" -> {
                        appendLine("🌅 بعد الفجر (ساعة ونصف — ذروة التركيز):")
                        appendLine("• تقسيم منهج «$primarySub» إلى وحدات، وحفظ القوانين/التعريفات/الآيات بالاسترجاع النشط دون النظر للكتاب.")
                        appendLine()
                        appendLine("☀️ الظهر – العصر (ساعتان):")
                        appendLine("• مذاكرة الوحدات الدسمة في «$secondarySub» (جلستان × 50 دقيقة) + تلخيص كل وحدة في نصف صفحة.")
                        appendLine()
                        appendLine("🕓 العصر – المغرب (ساعة ونصف):")
                        appendLine("• حل تدريبات الكتاب المدرسي وأسئلة الفهم والتطبيق على ما تم إنجازه اليوم.")
                        appendLine()
                        appendLine("🌆 المغرب – العشاء (ساعة):")
                        appendLine("• مراجعة الأخطاء الشائعة + خريطة ذهنية سريعة لكل باب.")
                    }
                    "review" -> {
                        appendLine("🌅 بعد الفجر (ساعة):")
                        appendLine("• مراجعة الورقة التلخيصية والقوانين الصعبة في «$primarySub» بالتكرار المتباعد.")
                        appendLine()
                        appendLine("☀️ الظهر – العصر (ساعتان):")
                        appendLine("• حل امتحانين شاملين من الأعوام السابقة بالوقت الفعلي (مؤقت اللجنة) دون فتح الإجابات.")
                        appendLine()
                        appendLine("🕓 العصر – المغرب (ساعة ونصف):")
                        appendLine("• تصحيح الامتحانات وتدوين «دفتر الأخطاء» ومراجعة الدروس التي أخطأت فيها فقط في «$secondarySub».")
                        appendLine()
                        appendLine("🌆 المغرب – العشاء (ساعة):")
                        appendLine("• حل أسئلة المحافظات والأزهر/الوزارة المتوقعة + تثبيت الأسئلة المقالية.")
                    }
                    else -> {
                        appendLine("🕓 العصر – المغرب (ساعتان):")
                        appendLine("• مسح شامل للملخصات والقوانين والتعريفات الجوهرية في «$subsDisplay» (جلستان × 50 دقيقة + 10 د راحة).")
                        appendLine()
                        appendLine("🌆 المغرب – العشاء (ساعة ونصف):")
                        appendLine("• حل نموذجين استرشاديين أو امتحانين سابقين بتركيز كامل ومراجعة الأخطاء فوراً.")
                        appendLine()
                        appendLine("🌙 بعد العشاء (45 دقيقة):")
                        appendLine("• تثبيت النقاط الصعبة فقط + تجهيز الأدوات، ثم النوم مبكراً مع أذكار النوم (النوم يثبّت الذاكرة).")
                        appendLine()
                        appendLine("🌅 بعد الفجر (30 دقيقة قبل اللجنة):")
                        appendLine("• قراءة هادئة لورقة القوانين والتعريفات + دعاء: «اللهم لا سهل إلا ما جعلته سهلاً».")
                    }
                }
                appendLine()
                append("💡 نصيحة الروبوت: التزم بصلاة الجماعة في وقتها كاستراحة ذهنية ربانية تُجدد تركيزك وتبارك في وقتك.")
            }
        } else {
            buildString {
                appendLine("🤖 Advanced Study Catch-Up Robot — $modeLabelEn")
                appendLine("🎓 Grade: $grade | 📚 Subjects: $subsDisplay | ⏱️ $hrs hrs/day ($blockCount × 50/10 Pomodoro blocks)")
                appendLine()
                appendLine("• 🌅 After Fajr: High-focus active recall on key concepts & formulas ($primarySub).")
                appendLine("• ☀️ Dhuhr – Asr: Deep study blocks (2 × 50m) + 1-page summary sheet ($secondarySub).")
                appendLine("• 🕓 Asr – Maghrib: Timed past exam papers + error log review.")
                appendLine("• 🌆 Maghrib – Isha: Quick spaced-repetition recap, prepare supplies, sleep early.")
            }
        }
    }

    /**
     * v5.5.0 Exam Timetable Image Reader (AI Vision OCR).
     * Calls Gemini Vision (gemini-2.0-flash) or OpenAI Vision (gpt-4o-mini) if an API key is configured,
     * returning strict JSON array: [{"date":"YYYY-MM-DD","day":"السبت","subjects":["عربي"],"time":"09:00 - 11:00"}]
     */
    /**
     * v5.5.2 High-Reliability Exam Timetable Reader (Works on ANY Arabic/English timetable photo).
     * 1. Gemini / OpenAI Vision if custom API key is set.
     * 2. Binary multipart/form-data upload to OCR.space (OCREngine=1, language=ara, isTable=true/false, scale=true)
     *    — avoids URL-encoding bloat & Engine-2 Arabic incompatibility!
     * 3. Pollinations Vision fallback.
     * Returns Pair(extractedPayload, diagnosticReason).
     */
    fun extractExamScheduleFromImageMultipart(
        jpegBytes: ByteArray,
        base64Jpeg: String,
        defaultYear: Int,
        isAr: Boolean
    ): Pair<String?, String?> {
        if (jpegBytes.isEmpty() || base64Jpeg.isBlank()) {
            return null to (if (isAr) "تعذّر قراءة ملف الصورة" else "Empty image file")
        }
        val instruction =
            "Read this exam timetable image carefully. Extract EVERY exam day row into a strict JSON array ONLY (no markdown fences, no extra text). " +
            "Schema: [{\"date\":\"YYYY-MM-DD\",\"day\":\"Arabic day name like السبت\",\"subjects\":[\"Subject 1\",\"Subject 2\"],\"time\":\"09:00 - 11:00\"}]. " +
            "If the year is not visible, use $defaultYear. Preserve exact Arabic subject names and exam hours. Return [] if unreadable."

        // 1. Gemini Vision API (if key set)
        if (customApiKey.startsWith("AIza")) {
            try {
                val parts = JSONArray()
                    .put(JSONObject().put("text", instruction))
                    .put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject().put("mime_type", "image/jpeg").put("data", base64Jpeg)
                        )
                    )
                val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts))).toString()
                val resp = httpPostJson(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$customApiKey",
                    body,
                    timeoutMs = 25000
                )
                if (!resp.isNullOrBlank()) {
                    val txt = JSONObject(resp)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")
                        ?.optJSONObject(0)?.optString("text", "").orEmpty()
                    if (txt.contains("[") && txt.contains("]")) {
                        return txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1) to null
                    }
                }
            } catch (_: Exception) {}
        }

        // 2. OpenAI / OpenRouter Vision API (if key set)
        if (customApiKey.startsWith("sk-")) {
            try {
                val endpoint = if (customApiKey.startsWith("sk-or-")) {
                    "https://openrouter.ai/api/v1/chat/completions"
                } else {
                    "https://api.openai.com/v1/chat/completions"
                }
                val model = if (customApiKey.startsWith("sk-or-")) "google/gemini-2.0-flash-001" else "gpt-4o-mini"
                val contentArr = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", instruction))
                    .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg")))
                val body = JSONObject()
                    .put("model", model)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                    .toString()
                val resp = httpPostJson(endpoint, body, headers = mapOf("Authorization" to "Bearer $customApiKey"), timeoutMs = 25000)
                if (!resp.isNullOrBlank()) {
                    val txt = JSONObject(resp)
                        .optJSONArray("choices")?.optJSONObject(0)
                        ?.optJSONObject("message")?.optString("content", "").orEmpty()
                    if (txt.contains("[") && txt.contains("]")) {
                        return txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1) to null
                    }
                }
            } catch (_: Exception) {}
        }

        // 3. Binary multipart/form-data OCR.space (OCREngine=1 supports Arabic tables natively!)
        var lastOcrErr: String? = null
        val ocrEndpoints = listOf("https://api.ocr.space/parse/image")
        // v5.5.3 FIX: OCR.space deprecated Engine 1 & rejects 'ara' (E201)!
        // Engine 2 & Engine 3 support Arabic natively with language=auto!
        val ocrConfigs = listOf("2" to true, "2" to false, "3" to true)
        for (ep in ocrEndpoints) {
            for ((engineId, isTableMode) in ocrConfigs) {
                var conn: HttpURLConnection? = null
                try {
                    val boundary = "----MiqatOcrBoundary${System.currentTimeMillis()}"
                    val crlf = "\r\n"
                    conn = (URL(ep).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        doInput = true
                        useCaches = false
                        connectTimeout = 25000
                        readTimeout = 30000
                        setRequestProperty("apikey", "helloworld")
                        setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                        setRequestProperty("User-Agent", "MiqatAlMuslim/5.5.2")
                    }
                    conn.outputStream.use { os ->
                        fun writeField(name: String, value: String) {
                            os.write("--$boundary$crlf".toByteArray(Charsets.UTF_8))
                            os.write("Content-Disposition: form-data; name=\"$name\"$crlf$crlf".toByteArray(Charsets.UTF_8))
                            os.write("$value$crlf".toByteArray(Charsets.UTF_8))
                        }
                        writeField("language", "auto")
                        writeField("OCREngine", engineId)
                        writeField("isTable", if (isTableMode) "true" else "false")
                        writeField("scale", "true")
                        writeField("detectOrientation", "true")
                        writeField("isOverlayRequired", "false")
                        writeField("filetype", "JPG")

                        os.write("--$boundary$crlf".toByteArray(Charsets.UTF_8))
                        os.write("Content-Disposition: form-data; name=\"file\"; filename=\"timetable.jpg\"$crlf".toByteArray(Charsets.UTF_8))
                        os.write("Content-Type: image/jpeg$crlf$crlf".toByteArray(Charsets.UTF_8))
                        os.write(jpegBytes)
                        os.write(crlf.toByteArray(Charsets.UTF_8))
                        os.write("--$boundary--$crlf".toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val raw = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
                    if (code in 200..299 && raw.isNotBlank()) {
                        val obj = JSONObject(raw)
                        val parsedText = obj.optJSONArray("ParsedResults")?.optJSONObject(0)
                            ?.optString("ParsedText", "").orEmpty().trim()
                        if (parsedText.isNotBlank()) {
                            return "OCR_TEXT:$parsedText" to null
                        }
                        val errMsg = obj.optJSONArray("ErrorMessage")?.optString(0).orEmpty()
                        if (errMsg.isNotBlank()) lastOcrErr = errMsg
                    } else {
                        lastOcrErr = "HTTP $code"
                    }
                } catch (e: Exception) {
                    lastOcrErr = e.message ?: "Network error"
                } finally {
                    try { conn?.disconnect() } catch (_: Exception) {}
                }
            }
        }

        // 4. Pollinations Vision fallback
        try {
            val contentArr = JSONArray()
                .put(JSONObject().put("type", "text").put("text", instruction))
                .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg")))
            val body = JSONObject()
                .put("model", "openai")
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                .toString()
            val resp = httpPostJson("https://text.pollinations.ai/openai", body, timeoutMs = 22000)
            if (!resp.isNullOrBlank()) {
                val txt = JSONObject(resp)
                    .optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content", "").orEmpty()
                if (txt.contains("[") && txt.contains("]")) {
                    val extractedJson = txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1)
                    if (extractedJson.length > 10) return extractedJson to null
                }
            }
        } catch (_: Exception) {}

        return null to lastOcrErr
    }

    fun extractExamScheduleFromImageBase64(base64Jpeg: String, defaultYear: Int, isAr: Boolean): String? {
        if (base64Jpeg.isBlank()) return null
        val instruction =
            "Read this exam timetable image carefully. Extract EVERY exam day row into a strict JSON array ONLY (no markdown fences, no extra text). " +
            "Schema: [{\"date\":\"YYYY-MM-DD\",\"day\":\"Arabic day name like السبت\",\"subjects\":[\"Subject 1\",\"Subject 2\"],\"time\":\"09:00 - 11:00\"}]. " +
            "If the year is not visible, use $defaultYear. Preserve exact Arabic subject names and exam hours. Return [] if unreadable."

        // 1. Gemini Vision API
        if (customApiKey.startsWith("AIza")) {
            try {
                val parts = JSONArray()
                    .put(JSONObject().put("text", instruction))
                    .put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject()
                                .put("mime_type", "image/jpeg")
                                .put("data", base64Jpeg)
                        )
                    )
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(JSONObject().put("parts", parts))
                ).toString()
                val resp = httpPostJson(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$customApiKey",
                    body,
                    timeoutMs = 25000
                )
                if (!resp.isNullOrBlank()) {
                    val txt = JSONObject(resp)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")
                        ?.optJSONObject(0)?.optString("text", "").orEmpty()
                    if (txt.contains("[") && txt.contains("]")) {
                        return txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1)
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 2. OpenAI / OpenRouter Vision API
        if (customApiKey.startsWith("sk-")) {
            try {
                val endpoint = if (customApiKey.startsWith("sk-or-")) {
                    "https://openrouter.ai/api/v1/chat/completions"
                } else {
                    "https://api.openai.com/v1/chat/completions"
                }
                val model = if (customApiKey.startsWith("sk-or-")) "google/gemini-2.0-flash-001" else "gpt-4o-mini"
                val contentArr = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", instruction))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg"))
                    )
                val body = JSONObject()
                    .put("model", model)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                    .toString()
                val resp = httpPostJson(
                    endpoint,
                    body,
                    headers = mapOf("Authorization" to "Bearer $customApiKey"),
                    timeoutMs = 25000
                )
                if (!resp.isNullOrBlank()) {
                    val txt = JSONObject(resp)
                        .optJSONArray("choices")?.optJSONObject(0)
                        ?.optJSONObject("message")?.optString("content", "").orEmpty()
                    if (txt.contains("[") && txt.contains("]")) {
                        return txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1)
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 3. Free Vision AI (Pollinations OpenAI-compatible Vision — reads official Arabic exam tables directly!)
        try {
            val contentArr = JSONArray()
                .put(JSONObject().put("type", "text").put("text", instruction))
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg"))
                )
            val body = JSONObject()
                .put("model", "openai")
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
                .toString()
            val resp = httpPostJson(
                "https://text.pollinations.ai/openai",
                body,
                timeoutMs = 28000
            )
            if (!resp.isNullOrBlank()) {
                val txt = JSONObject(resp)
                    .optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content", "").orEmpty()
                if (txt.contains("[") && txt.contains("]")) {
                    val extractedJson = txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1)
                    if (extractedJson.length > 10) return extractedJson
                }
            }
        } catch (_: Exception) {
        }

        // 4. Free OCR.space fallback — MUST use OCREngine=1 because Engine 2 does NOT support Arabic (ara)!
        for (isTableMode in listOf(true, false)) {
            try {
                val formBody = "base64Image=" + URLEncoder.encode("data:image/jpeg;base64,$base64Jpeg", "UTF-8") +
                    "&language=ara&isOverlayRequired=false&OCREngine=1&scale=true&isTable=$isTableMode"
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL("https://api.ocr.space/parse/image").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 25000
                        readTimeout = 25000
                        setRequestProperty("apikey", "helloworld")
                        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                        setRequestProperty("User-Agent", "MiqatAlMuslim/5.5.1")
                    }
                    conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode in 200..299) {
                        val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                        val parsedText = JSONObject(raw)
                            .optJSONArray("ParsedResults")?.optJSONObject(0)
                            ?.optString("ParsedText", "").orEmpty().trim()
                        if (parsedText.isNotBlank()) {
                            return "OCR_TEXT:$parsedText"
                        }
                    }
                } finally {
                    try { conn?.disconnect() } catch (_: Exception) { }
                }
            } catch (_: Exception) {
            }
        }

        return null
    }

    fun fetchOnThisDayIslamicEvent(hijriDate: String, isAr: Boolean): String {
        val h = hijriDate.trim()
        val curated = when {
            h.contains("محرم") && h.contains("10") -> "يوم عاشوراء — نجّى الله فيه موسى عليه السلام وقومه، ويُستحب صيامه لتكفير سنة ماضية (رواه مسلم)."
            h.contains("ربيع الأول") && h.contains("12") -> "ذكرى هجرة النبي ﷺ ودخوله المدينة المنورة، وبداية بناء المجتمع الإسلامي."
            h.contains("رجب") && h.contains("27") -> "يُذكر فيها حدث الإسراء والمعراج الذي فُرضت فيه الصلوات الخمس."
            h.contains("رمضان") && h.contains("17") -> "غزوة بدر الكبرى (17 رمضان 2 هـ) — يوم الفرقان الذي أعزّ الله فيه الإسلام."
            h.contains("رمضان") && h.contains("20") -> "فتح مكة المكرمة (20 رمضان 8 هـ) — دخول النبي ﷺ مكة منتصراً وعفوه الكريم عن أهلها."
            h.contains("شوال") && h.contains("1") -> "عيد الفطر المبارك — يوم الجائزة والفرحة بإتمام صيام شهر رمضان."
            h.contains("ذو الحجة") && h.contains("9") -> "يوم عرفة — أعظم أيام السنة، صيامه لغير الحاج يكفّر سنتين (رواه مسلم)."
            h.contains("ذو الحجة") && h.contains("10") -> "عيد الأضحى المبارك — يوم النحر وأعظم الأيام عند الله تعالى."
            else -> null
        }
        if (curated != null) {
            return if (isAr) "📜 حدث في مثل هذا اليوم ($h):\n\n$curated" else "📜 Islamic History ($h):\n\n$curated"
        }

        return if (isAr) {
            "📅 التاريخ الهجري اليوم: $h\n\nتذكّر أن كل يوم في حياة المسلم فرصة للذكر وتلاوة القرآن وصلة الرحم والصدقة."
        } else {
            "📅 Hijri Date: $h\n\nEvery day is an opportunity for Dhikr, Quran recitation, and good deeds."
        }
    }

    fun evaluatePrayerExcuse(reason: String, isAr: Boolean): Pair<Boolean, String> {
        val norm = normalize(reason)
        val validExcuses = listOf(
            "مرض", "مريض", "تعب", "مستشفي", "عمليه", "دكتور", "طبيب", "نوم", "نايم", "نمت",
            "نسيان", "نسيت", "سفر", "مسافر", "طائره", "قطار", "عذر", "حيض", "نفاس", "حاله طارئه", "طوارئ",
            "sick", "ill", "hospital", "sleep", "slept", "forgot", "travel", "emergency"
        )
        val invalidExcuses = listOf(
            "لعب", "لعبه", "ببجي", "مباراه", "ماتش", "فيلم", "مسلسل", "كسل", "كسلان", "تليفون", "موبايل", "نت",
            "game", "gaming", "movie", "lazy", "phone", "match"
        )
        if (invalidExcuses.any { norm.contains(it) }) {
            return false to if (isAr) {
                "❌ هذا ليس عذراً شرعياً لتأخير الصلاة. بادر الآن بالوضوء وقضائها واستغفر الله، فالصلاة خير من كل ما يُشغل عنها."
            } else {
                "❌ That is not a valid Shariah excuse. Make Wudu and pray immediately."
            }
        }
        if (validExcuses.any { norm.contains(it) }) {
            return true to if (isAr) {
                "✅ عذر شرعي معتبر. قال النبي ﷺ: «مَنْ نَسِيَ صَلَاةً أَوْ نَامَ عَنْهَا فَكَفَّارَتُهَا أَنْ يُصَلِّيَهَا إِذَا ذَكَرَهَا» (متفق عليه). بادر بقضائها الآن شفاك الله وأعانك."
            } else {
                "✅ Valid excuse recognized. Pray it immediately upon waking or remembering (Bukhari & Muslim)."
            }
        }
        return false to if (isAr) {
            "⚠️ الصلاة واجبة في وقتها ولا يجوز تأخيرها إلا لعذر شرعي كالنوم غير المتعمد أو النسيان أو المرض الشديد. بادر بأدائها الآن."
        } else {
            "⚠️ Prayer must be offered on time unless prevented by a valid Shariah excuse such as unintentional sleep, forgetfulness, or severe illness."
        }
    }
}
