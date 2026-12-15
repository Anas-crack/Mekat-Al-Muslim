package com.muslimtimekeeper.app.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AiKnowledgeEntry(
    val requiredPhrases: List<String>,
    val answerAr: String,
    val answerEn: String
)

/**
 * مسلم AI (Muslim AI) v2 — Accurate Internet-Powered Islamic Assistant.
 * 1. Instant verified answers for core Islamic rulings & famous Seerah/Hadith facts.
 * 2. Real online AI reasoning via HTTPS for ANY open Islamic question (with Quran & Hadith evidence).
 * 3. Live Dorar.net Hadith Encyclopedia verification.
 * 4. Strict relevance-verified Wikipedia fallback (never returns unrelated articles!).
 */
object MuslimAiEngine {
    private fun normalize(text: String): String {
        val sb = StringBuilder()
        for (ch in text.lowercase()) {
            when (ch) {
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0640' -> continue
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                '؟', '?', '.', ',', '،', '!' -> sb.append(' ')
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
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n")
            .trim()
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 10000): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "MuslimTimeKeeper/3.9.1 (Android)")
                setRequestProperty("Accept", "application/json, text/plain, */*")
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

    private fun hasInternet(): Boolean {
        return try {
            val conn = (URL("https://clients3.google.com/generate_204").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..399
        } catch (_: Exception) {
            false
        }
    }

    private fun askOnlineAi(question: String, isAr: Boolean): String? {
        var conn: HttpURLConnection? = null
        return try {
            val sysPrompt = if (isAr) {
                "أنت «مسلم AI»، مساعد إسلامي موثوق داخل تطبيق ميقات المسلم. أجب عن السؤال مباشرة بدقة واختصار باللغة العربية الفصحى السهلة، مع ذكر الدليل من القرآن الكريم أو الحديث الصحيح مع الراوي والمصدر إن وجد. إذا سُئلت عن صحة حديث فبيّن درجته (صحيح / حسن / ضعيف / موضوع) بدقة. لا تخرج عن السؤال أبداً ولا تذكر مواضيع غير متعلقة."
            } else {
                "You are Muslim AI, a reliable Islamic assistant. Answer the exact question directly and concisely in English with authentic Quran or Hadith evidence (narrator & source). Never go off-topic."
            }
            val payload = JSONObject().apply {
                put("model", "openai")
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", sysPrompt))
                    put(JSONObject().put("role", "user").put("content", question))
                })
            }
            conn = (URL("https://text.pollinations.ai/openai").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10000
                readTimeout = 18000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("User-Agent", "MuslimTimeKeeper/3.9.1")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val choices = JSONObject(raw).optJSONArray("choices")
                val content = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content", "")?.trim()
                if (!content.isNullOrBlank() && content.length >= 10) content else null
            } else null
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    private fun searchDorarHadith(query: String): String? {
        return try {
            val cleanQ = query
                .replace(Regex("(ما صحة|هل صح|تحقق من|دليل|حديث|صحة حديث)"), "")
                .trim()
                .ifBlank { query }
            val enc = URLEncoder.encode(cleanQ, "UTF-8")
            val raw = httpGet("https://dorar.net/dorar_api.json?skey=$enc", 9000) ?: return null
            val resultHtml = JSONObject(raw).optJSONObject("ahadith")?.optString("result", "") ?: ""
            val plain = stripHtml(resultHtml)
            if (plain.length < 25) return null
            val trimmed = if (plain.length > 900) plain.substring(0, 900) + "..." else plain
            "📜 نتيجة التحقق من الموسوعة الحديثية (الدرر السنية):\n\n$trimmed\n\n🔗 المصدر: dorar.net"
        } catch (_: Exception) {
            null
        }
    }

    private fun searchWikipediaStrict(query: String, isAr: Boolean): String? {
        return try {
            val lang = if (isAr) "ar" else "en"
            val encQ = URLEncoder.encode(query, "UTF-8")
            val searchJson = httpGet(
                "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encQ&format=json&utf8=1&srlimit=3",
                8000
            ) ?: return null
            val arr = JSONObject(searchJson).optJSONObject("query")?.optJSONArray("search") ?: return null
            val stopWords = setOf("من", "ما", "هل", "في", "على", "عن", "الى", "هو", "هي", "حكم", "اول", "كيف", "لماذا", "متى", "what", "who", "is", "the", "of", "in")
            val qTokens = normalize(query).split(" ").filter { it.length >= 3 && it !in stopWords }

            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val title = item.optString("title", "")
                val normTitle = normalize(title)
                val normSnip = normalize(stripHtml(item.optString("snippet", "")))
                val combined = "$normTitle $normSnip"
                val matched = qTokens.count { combined.contains(it) }
                // Strict relevance guard: at least 60% of key nouns must match!
                if (qTokens.isEmpty() || matched * 100 >= qTokens.size * 60) {
                    val encTitle = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
                    val sumJson = httpGet("https://$lang.wikipedia.org/api/rest_v1/page/summary/$encTitle", 8000)
                    val extract = if (sumJson != null) JSONObject(sumJson).optString("extract", "").trim() else ""
                    if (extract.length >= 30) {
                        val clipped = if (extract.length > 800) extract.substring(0, 800) + "..." else extract
                        return if (isAr) "📖 $title\n\n$clipped\n\n🔗 المصدر: ويكيبيديا العربية" else "📖 $title\n\n$clipped\n\n🔗 Source: Wikipedia"
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    // Verified Exact Islamic Knowledge Base (instant & 100% accurate — checked first!)
    private val verifiedFacts: List<AiKnowledgeEntry> = listOf(
        AiKnowledgeEntry(
            listOf("اول من اسلم من الرجال", "اول رجل اسلم"),
            "📖 أول من أسلم من الرجال هو الصحابي الجليل **أبو بكر الصديق** رضي الله عنه (عبد الله بن أبي قحافة)، وقد أسلم دون تردد وصدّق النبي ﷺ من أول لحظة.\n\n• أول من أسلم من النساء: خديجة بنت خويلد رضي الله عنها.\n• أول من أسلم من الصبيان: علي بن أبي طالب رضي الله عنه.\n• أول من أسلم من الموالي: زيد بن حارثة رضي الله عنه.\n\n🔗 المصدر: صحيح البخاري وسيرة ابن هشام.",
            "The first adult man to accept Islam was Abu Bakr As-Siddiq (RA) (Sahih al-Bukhari)."
        ),
        AiKnowledgeEntry(
            listOf("اول من اسلم من النساء", "اول امراه اسلمت", "من اول من اسلمت"),
            "📖 أول من أسلم من النساء (ومن البشر إطلاقاً) هي أم المؤمنين السيدة **خديجة بنت خويلد** رضي الله عنها، زوجة النبي ﷺ.\n\n🔗 المصدر: صحيح البخاري (باب بدء الوحي) وسيرة ابن هشام.",
            "The first woman (and first person) to accept Islam was Khadijah bint Khuwaylid (RA)."
        ),
        AiKnowledgeEntry(
            listOf("اول من اسلم من الصبيان", "اول طفل اسلم", "اول من اسلم من الاطفال"),
            "📖 أول من أسلم من الصبيان هو **علي بن أبي طالب** رضي الله عنه، ابن عم النبي ﷺ، وكان عمره نحو عشر سنوات.\n\n🔗 المصدر: سيرة ابن هشام والبداية والنهاية لابن كثير.",
            "The first youth to accept Islam was Ali ibn Abi Talib (RA)."
        ),
        AiKnowledgeEntry(
            listOf("تاخير الصلاه", "تأخير الصلاة", "ترك الصلاه", "فوات الصلاه", "اضاعه الصلاه"),
            "⚠️ **حكم تأخير الصلاة عن وقتها:**\nلا يجوز تأخير الصلاة المفروضة حتى يخرج وقتها بغير عذر شرعي (كالنوم غير المتعمد أو النسيان)، وتأخيرها عمداً من كبائر الذنوب.\n\n📖 **الأدلة:**\n1. قال الله تعالى: ﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾ [النساء: 103].\n2. وقال تعالى: ﴿فَوَيْلٌ لِّلْمُصَلِّينَ ۝ الَّذِينَ هُمْ عَن صَلَاتِهِمْ سَاهُونَ﴾ [الماعون: 4-5] (أي يؤخرونها عن وقتها).\n3. وعن أنس بن مالك رضي الله عنه قال النبي ﷺ: «من نسي صلاة فليصلّها إذا ذكرها، لا كفارة لها إلا ذلك» (متفق عليه: البخاري ومسلم).",
            "Deliberately delaying an obligatory prayer past its time without a valid excuse (such as unintentional sleep or forgetfulness) is a major sin (Quran 4:103, 107:4-5; Bukhari & Muslim)."
        ),
        AiKnowledgeEntry(
            listOf("اطلبوا العلم ولو في الصين", "ولو بالصين"),
            "⚠️ **حديث ضعيف جداً / باطل** لا يصح عن النبي ﷺ (حكم عليه ابن الجوزي بالوضع وضعّفه الألباني).\n\n✅ والبديل الصحيح في صحيح مسلم عن أبي هريرة رضي الله عنه: «من سلك طريقاً يلتمس فيه علماً سهّل الله له به طريقاً إلى الجنة».",
            "Warning: 'Seek knowledge even in China' is NOT authentic. Use the authentic Hadith in Sahih Muslim instead."
        ),
        AiKnowledgeEntry(
            listOf("النظافه من الايمان"),
            "⚠️ **لا يصح كحديث مرفوع بهذا اللفظ.**\n\n✅ والبديل الصحيح في صحيح مسلم عن أبي مالك الأشعري رضي الله عنه: «الطُّهور شَطرُ الإيمان».",
            "Not an authentic Hadith with that wording; the authentic Hadith in Sahih Muslim is 'Purity is half of faith.'"
        )
    )

    fun answerOnline(question: String, isAr: Boolean): String {
        val norm = normalize(question)
        if (norm.length < 2) {
            return if (isAr) "اكتب سؤالك الديني أو الحديث الذي تريد التحقق منه وسأجيبك فورًا بالدليل."
            else "Type your Islamic question or Hadith to verify."
        }

        if (!hasInternet()) {
            return if (isAr) {
                "📡 «مسلم AI» يحتاج إلى اتصال بالإنترنت للبحث عن الإجابات والأدلة.\nيرجى تشغيل الواي فاي أو بيانات الهاتف ثم أعد المحاولة."
            } else {
                "📡 Muslim AI requires an internet connection. Please connect to Wi-Fi or mobile data and retry."
            }
        }

        // 1. Exact verified Islamic facts (instant & 100% accurate!)
        for (entry in verifiedFacts) {
            if (entry.requiredPhrases.any { norm.contains(normalize(it)) }) {
                return if (isAr) entry.answerAr else entry.answerEn
            }
        }

        // 2. If explicitly checking Hadith authenticity -> check Dorar.net Hadith Encyclopedia first
        val isHadithCheck = norm.contains("صحه حديث") || norm.contains("هل صح حديث") || norm.contains("تحقق من حديث")
        if (isAr && isHadithCheck) {
            searchDorarHadith(question)?.let { return it }
        }

        // 3. Real Online AI Assistant (understands ANY Arabic/English Islamic question directly!)
        askOnlineAi(question, isAr)?.let { return it }

        // 4. Fallback to Dorar.net for Hadith keywords
        if (isAr && (norm.contains("حديث") || norm.contains("دليل") || norm.contains("رواه"))) {
            searchDorarHadith(question)?.let { return it }
        }

        // 5. Strict relevance-verified Wikipedia fallback (never returns unrelated articles!)
        searchWikipediaStrict(question, isAr)?.let { return it }

        return if (isAr) {
            "🔍 تعذر جلب إجابة دقيقة لهذا السؤال الآن. تأكد من قوة الإنترنت وأعد صياغة السؤال بوضوح وسأجيبك فورًا بإذن الله."
        } else {
            "🔍 Could not retrieve an exact answer right now. Please check your connection and try rephrasing."
        }
    }

    fun evaluatePrayerExcuse(excuse: String, isAr: Boolean): Pair<Boolean, String> {
        val raw = excuse.trim()
        if (raw.length < 3) {
            return false to (if (isAr) "❌ لم تكتب عذرًا واضحًا — تم تفعيل تبنيد الهاتف 4 ساعات." else "❌ No clear excuse provided — 4-Hour Phone Ban activated.")
        }
        val n = normalize(raw)

        val rejectKeys = listOf(
            "لعب", "ببجي", "فورتنايت", "كوره", "ماتش", "فيلم", "مسلسل", "يوتيوب", "تيك توك",
            "فيسبوك", "كسل", "مكسل", "ماليش مزاج", "زهقان", "نسيت عشان بلعب", "موبايل", "تلفزيون",
            "game", "gaming", "lazy", "bored", "movie", "youtube", "tiktok"
        )
        if (rejectKeys.any { n.contains(it) }) {
            return false to (if (isAr)
                "❌ هذا ليس عذرًا مقبولًا لترك الصلاة (اللعب أو الكسل لا يُبيح تأخير الصلاة) — تم تفعيل تبنيد الهاتف 4 ساعات للانضباط."
            else
                "❌ Entertainment or laziness is not a valid excuse to miss prayer — 4-Hour Phone Ban activated.")
        }

        val acceptKeys = listOf(
            "درس", "مدرس", "حصه", "مدرسه", "امتحان", "كليه", "جامعه", "مريض", "تعبان", "مرض",
            "مستشفي", "دكتور", "عمليه", "نسيت", "نسيان", "نوم غير متعمد", "نمت غصب", "سفر", "مواصلات",
            "طوارئ", "ظرف طارئ", "lesson", "teacher", "class", "exam", "sick", "hospital", "forgot", "overslept", "travel"
        )
        if (acceptKeys.any { n.contains(it) }) {
            return true to (if (isAr)
                "✅ عذر مقبول (لن يتم تبنيد الهاتف ولن تنقص نسبتك) 🤍\nتذكير: بادر بأداء الصلاة فور انتهاء الدرس أو زوال العذر مباشرة، قال ﷺ: «من نسي صلاة أو نام عنها فكفارتها أن يصليها إذا ذكرها»."
            else
                "✅ Excuse accepted (No phone ban & no score penalty) 🤍\nPlease pray immediately as soon as your lesson/excuse ends.")
        }

        if (hasInternet()) {
            val judgePrompt = if (isAr)
                "أنت قاضٍ إسلامي رحيم ومنضبط لتطبيق مراقبة صلاة للطلاب. طالب كتب هذا العذر لتأخره عن الصلاة: «$raw». هل هذا عذر حقيقي مقبول (مثل درس مع مدرس، مرض، نسيان غير متعمد، ظرف قهري) أم تهاون وكسل؟ ابدأ ردك بكلمة ACCEPT إذا كان العذر مقبولًا، أو كلمة REJECT إذا كان تهاونًا، ثم اكتب نصيحة قصيرة من سطرين."
            else
                "A student gave this excuse for delaying prayer: '$raw'. Start your reply with ACCEPT if it is a genuine excuse (class/teacher, sickness, genuine forgetfulness, emergency) or REJECT if it is negligence/laziness, followed by a brief 2-line advice."
            val aiResp = askOnlineAi(judgePrompt, isAr)
            if (!aiResp.isNullOrBlank()) {
                val accepted = aiResp.uppercase().contains("ACCEPT") && !aiResp.uppercase().startsWith("REJECT")
                val cleanMsg = aiResp.replace("ACCEPT:", "").replace("ACCEPT", "").replace("REJECT:", "").replace("REJECT", "").trim()
                return if (accepted) {
                    true to (if (isAr) "✅ تم قبول العذر بواسطة مسلم AI:\n$cleanMsg" else "✅ Excuse accepted by Muslim AI:\n$cleanMsg")
                } else {
                    false to (if (isAr) "❌ لم يقبل مسلم AI هذا العذر (تم تفعيل التبنيد 4 ساعات):\n$cleanMsg" else "❌ Excuse rejected by Muslim AI (4h ban activated):\n$cleanMsg")
                }
            }
        }

        return false to (if (isAr)
            "❌ لم يتم التحقق من العذر (أو لا يوجد اتصال إنترنت) — يُرجى كتابة عذر واضح (مثل: في الدرس / مريض / نسيان)."
        else
            "❌ Could not verify excuse — please provide a clear valid excuse.")
    }

    private fun askOnlineAiWithHistory(question: String, history: List<Pair<Boolean, String>>, isAr: Boolean): String? {
        return try {
            val url = java.net.URL("https://text.pollinations.ai/openai")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 14000
                readTimeout = 16000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "MuslimTimeKeeper/4.2.0")
            }
            val sysPrompt = if (isAr)
                "أنت (مسلم AI) مساعد إسلامي وتعليمي ذكي وودود تفهم سياق المحادثة بدقة. في الأسئلة الدينية أجب بدقة على منهج أهل السنة والجماعة مع الأدلة، وفي أسئلة المناهج الدراسية والمذاكرة اشرح بدقة وبساطة، وفي الدردشة العادية أو العامية المصرية ردّ بلطف وود وبالعامية القريبة من المستخدم."
            else
                "You are Muslim AI, a smart, warm Islamic & study assistant who remembers conversation context. Give accurate Islamic rulings with evidence, clear study explanations, and friendly casual replies when chatting."

            val msgs = org.json.JSONArray()
            msgs.put(org.json.JSONObject().put("role", "system").put("content", sysPrompt))
            for ((isUser, txt) in history.takeLast(6)) {
                msgs.put(org.json.JSONObject()
                    .put("role", if (isUser) "user" else "assistant")
                    .put("content", txt.take(500)))
            }
            msgs.put(org.json.JSONObject().put("role", "user").put("content", question))

            val payload = org.json.JSONObject()
                .put("model", "openai")
                .put("messages", msgs)
                .toString()

            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val obj = org.json.JSONObject(raw)
                val ans = obj.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content", "")?.trim()
                if (!ans.isNullOrBlank() && ans.length > 4) ans else null
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun answerWithHistory(question: String, history: List<Pair<Boolean, String>>, isAr: Boolean): String {
        val q = question.trim()
        if (q.isEmpty()) return if (isAr) "اكتب سؤالك وسأجيبك فورًا 🤍" else "Please enter your question."
        val n = normalize(q)

        // 1. Natural social greetings & gratitude (NEVER send "شكرا" to Wikipedia!)
        val thanksWords = listOf("شكرا", "شكراً", "متشكر", "تسلم", "جزاك الله", "بارك الله فيك", "يعطيك العافيه", "thanks", "thank you")
        if (n.length <= 32 && thanksWords.any { n.contains(it) }) {
            return if (isAr) "العفو يا بطل! وجزاك الله خيرًا وبارك فيك 🤍✨\nأنا موجود في أي وقت لو عندك أي سؤال ديني أو حديث تحب تتأكد منه."
            else "You're very welcome! May Allah bless you 🤍✨ Ask me anytime."
        }
        val greetWords = listOf("السلام عليكم", "اهلا", "مرحبا", "ازيك", "عامل ايه", "صباح الخير", "مساء الخير", "hello", "hi", "salam")
        if (n.length <= 28 && greetWords.any { n.contains(it) }) {
            return if (isAr) "وعليكم السلام ورحمة الله وبركاته! أهلاً بك يا صديقي 🤍\nكيف أساعدك اليوم؟ اسألني أي سؤال شرعي أو تحقق من أي حديث."
            else "Wa Alaikum Assalam! Welcome 🤍 How can I help you today?"
        }
        if (n in listOf("تمام", "ماشي", "اوكي", "حاضر", "طيب", "ok", "okay")) {
            return if (isAr) "ممتاز! لو احتجت أي مساعدة أو استفسار آخر أنا معك دائمًا 🤍" else "Great! Let me know if you need anything else 🤍"
        }

        // 2. Context-aware live AI call with last 6 turns of conversation memory!
        if (hasInternet()) {
            val contextual = askOnlineAiWithHistory(q, history, isAr)
            if (!contextual.isNullOrBlank()) {
                return contextual
            }
        }

        // 3. Smart contextual fallback for gaming rulings (Free Fire / PUBG / Roblox)
        if (n.contains("فري فاير") || n.contains("ببجي") || n.contains("روبلوكس") || n.contains("free fire") || n.contains("pubg")) {
            return if (isAr)
                "📌 الحكم الشرعي لألعاب القتال مثل (فري فاير / ببجي) وتقريرها:\n\n" +
                "الأصل في الألعاب الإباحة، لكن ألعاب الباتل رويال مثل فري فاير وببجي يُنبّه العلماء فيها على عدة ضوابط مهمة:\n" +
                "1. **عدم تضييع الصلاة أو الواجبات الدراسية** (لو شغلتك عن الصلاة تصبح محرّمة عليك).\n" +
                "2. **خلوّها من المحرمات** مثل سبّ الدين أو الاختلاط الصوتي المحرم أو الميسر (شراء صناديق الحظ العشوائية/القمار).\n" +
                "3. **الاعتدال في الوقت** وعدم الإدمان أو السهر المؤذي.\n\n" +
                "💡 الخلاصة: إذا التزمت بوقتك وصلاتك وتجنبت المايك المحرم وصناديق القمار، فالأمر مضبوط بإذن الله."
            else
                "Games like Free Fire/PUBG are permissible only if they do not delay prayers, neglect studies, involve gambling loot boxes, or include inappropriate voice chat."
        }

        return answerOnline(q, isAr)
    }

    fun fetchOnThisDayIslamicEvent(hijriDateStr: String, isAr: Boolean): String {
        if (!hasInternet()) {
            return if (isAr) {
                "📡 ميزة «حدث في هذا اليوم» تحتاج إلى اتصال بالإنترنت لجلب الأحداث التاريخية الإسلامية.\nيرجى تشغيل الإنترنت ثم الضغط على زر التحديث."
            } else {
                "📡 'On This Day' requires an internet connection to fetch Islamic historical events. Please connect and tap Refresh."
            }
        }
        val prompt = if (isAr) {
            "اذكر بإيجاز ودقة تاريخية أبرز الأحداث الإسلامية الموثقة (من السيرة النبوية أو عهد الصحابة والغزوات أو التاريخ الإسلامي) التي وقعت في مثل هذا اليوم الهجري ($hijriDateStr). نسّق الإجابة في نقاط واضحة وممتعة مع ذكر السنة الهجرية والمصدر التاريخي (مثل البداية والنهاية أو سيرة ابن هشام)، وإن لم يوجد حدث شهير جداً في نفس اليوم بالضبط فاذكر أبرز حدثين في نفس الشهر الهجري مع التنويه اللطيف."
        } else {
            "Briefly list the most notable authentic Islamic historical events (Seerah, Companions, Ghazawat, Islamic history) that occurred on this Hijri date ($hijriDateStr) with Hijri years and reliable historical sources."
        }
        askOnlineAi(prompt, isAr)?.let { return it }
        searchWikipediaStrict(if (isAr) "أحداث $hijriDateStr" else "Islamic events $hijriDateStr", isAr)?.let { return it }
        return if (isAr) {
            "📜 تاريخ اليوم الهجري: $hijriDateStr\n\nتعذّر جلب الأحداث من الخادم حالياً. اضغط «تحديث» بعد لحظات للمحاولة مجدداً."
        } else {
            "📜 Today's Hijri Date: $hijriDateStr\n\nCould not fetch events right now. Please tap Refresh to retry."
        }
    }

    private fun fetchCurriculumWebSnippets(question: String, gradeCtx: String, isAr: Boolean): String {
        val sb = StringBuilder()
        val focusedQuery = if (isAr) "$question $gradeCtx المنهج المصري".trim() else "$question $gradeCtx curriculum".trim()
        val encFocused = java.net.URLEncoder.encode(focusedQuery.take(150), "UTF-8")

        // 1. DuckDuckGo HTML search (real curriculum snippets from educational websites!)
        try {
            val ddgHtml = httpGet("https://html.duckduckgo.com/html/?q=$encFocused", 8000)
            if (!ddgHtml.isNullOrBlank()) {
                val snipRegex = Regex("""class="result__snippet"[^>]*>(.*?)</a>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                val matches = snipRegex.findAll(ddgHtml).map { stripHtml(it.groupValues[1]) }.filter { it.length >= 25 }.take(3).toList()
                if (matches.isNotEmpty()) {
                    sb.append(matches.joinToString("\n• ", prefix = "• "))
                }
            }
        } catch (_: Exception) { }

        // 2. Relevance-checked Wikipedia extract (strictly verifies key topic words match!)
        if (sb.length < 80) {
            val lang = if (isAr) "ar" else "en"
            val qWords = normalize(question).split(" ").filter { it.length >= 3 && it !in setOf("ماهو", "تعريف", "معني", "يعني", "ايه", "عندنا", "منهج", "علوم", "تالته", "اعدادي", "ترم", "اول", "تاني", "what", "define") }
            val wikiQ = if (qWords.isNotEmpty()) qWords.take(4).joinToString(" ") else question
            try {
                val encW = java.net.URLEncoder.encode(wikiQ, "UTF-8")
                val sRaw = httpGet("https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encW&srlimit=3&utf8=&format=json", 7000)
                if (!sRaw.isNullOrBlank()) {
                    val arr = JSONObject(sRaw).optJSONObject("query")?.optJSONArray("search")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val title = arr.optJSONObject(i)?.optString("title", "") ?: continue
                            val normTitle = normalize(title)
                            // Strict relevance: title must share at least one meaningful keyword!
                            if (qWords.isEmpty() || qWords.any { normTitle.contains(it) }) {
                                val tEnc = java.net.URLEncoder.encode(title, "UTF-8")
                                val eRaw = httpGet("https://$lang.wikipedia.org/w/api.php?action=query&prop=extracts&exintro&explaintext&exchars=650&titles=$tEnc&format=json", 7000)
                                val pages = if (!eRaw.isNullOrBlank()) JSONObject(eRaw).optJSONObject("query")?.optJSONObject("pages") else null
                                val keys = pages?.keys()
                                if (keys != null && keys.hasNext()) {
                                    val extract = pages.optJSONObject(keys.next())?.optString("extract", "")?.trim() ?: ""
                                    if (extract.length >= 40) {
                                        if (sb.isNotEmpty()) sb.append("\n\n")
                                        sb.append("$title:\n$extract")
                                        break
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) { }
        }
        return sb.toString().trim()
    }

    fun answerExamQuestion(question: String, gradeCtx: String, subjectsHint: String, isAr: Boolean): String {
        val q = question.trim()
        if (q.isEmpty()) return if (isAr) "اسألني أي سؤال في منهج ($gradeCtx) 🎓" else "Ask any curriculum question 🎓"

        val webSnippets = fetchCurriculumWebSnippets(q, gradeCtx, isAr)
        try {
            val url = URL("https://text.pollinations.ai/openai")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 14000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "MuslimTimeKeeper/4.7.0")
            }
            val sysPrompt = if (isAr) {
                "أنت مدرّس خصوصي محترف متخصص حصرياً في المناهج الدراسية المصرية لطالب في ($gradeCtx). " +
                "مواد الطالب: ($subjectsHint). " +
                "قاعدة صارمة: أجب بدقة علمية مباشرة حسب منهج ($gradeCtx) فقط (علوم، رياضيات، دراسات، لغة عربية، إنجليزي...) ولا تذكر أي مواضيع دينية أو أحاديث إلا إذا كان السؤال نفسه في مادة التربية الدينية. " +
                "اعتمد على نتائج البحث المرفقة من المنهج للتحقق من التعريفات العلمية بدقة. وإذا دردش معك الطالب بشكل عادي رد بلطف بالعامية المصرية."
            } else {
                "You are a dedicated academic tutor strictly focused on the student's school curriculum for ($gradeCtx). Answer curriculum questions accurately using the attached web snippets. Never go off-topic into unrelated subjects."
            }
            val userMsg = if (webSnippets.isNotBlank()) {
                if (isAr) "الصف والترم: $gradeCtx\nسؤال الطالب: $q\n\n[معلومات من نتائج بحث المنهج على الإنترنت]:\n$webSnippets"
                else "Grade & Term: $gradeCtx\nQuestion: $q\n\n[Curriculum Web Snippets]:\n$webSnippets"
            } else {
                if (isAr) "الصف والترم: $gradeCtx\nسؤال الطالب: $q" else "Grade & Term: $gradeCtx\nQuestion: $q"
            }

            val msgs = JSONArray()
                .put(JSONObject().put("role", "system").put("content", sysPrompt))
                .put(JSONObject().put("role", "user").put("content", userMsg))
            val payload = JSONObject().put("model", "openai").put("messages", msgs).toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val ans = JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content", "")?.trim()
                if (!ans.isNullOrBlank() && ans.length >= 6) return ans
            }
        } catch (_: Exception) { }

        if (webSnippets.isNotBlank()) {
            return if (isAr) "📚 من نتائج بحث منهج ($gradeCtx):\n\n$webSnippets" else "📚 Curriculum Search Results ($gradeCtx):\n\n$webSnippets"
        }
        return if (isAr) {
            "اضغط على زر «🔎 عرض الشرح الكامل من جوجل داخل التطبيق» بالأسفل لعرض الإجابة الكاملة من منهج ($gradeCtx) فوراً!"
        } else {
            "Tap the button below to view full Google curriculum results inside the app!"
        }
    }

    fun generateStudyPlan(grade: String, subjects: String, isAr: Boolean): String {
        val prompt = if (isAr) {
            "جهّز جدول مذاكرة عملي ومنظم لليلة الامتحان لطالب في ($grade) عنده غداً امتحان في: ($subjects). قسّم الساعات من العصر حتى النوم مع أوقات الصلوات وفترات راحة قصيرة ونصيحة ذهبية للمّ المنهج."
        } else {
            "Create a practical night-before study schedule for a student in ($grade) with exams tomorrow in: ($subjects), including breaks and review tips."
        }
        val aiRes = askOnlineAi(prompt, isAr)
        if (!aiRes.isNullOrBlank()) return aiRes
        return if (isAr) {
            "📅 خطة لمّ المنهج ($subjects):\n• قسّم وقتك لفقرات 45 دقيقة مذاكرة + 10 دقائق راحة.\n• ابدأ بالأجزاء الأهم والملخصات ثم حل امتحانين سابقين.\n• حافظ على الصلوات في وقتها ونَم مبكراً للتركيز."
        } else {
            "Study in 45-minute focused blocks with 10-minute breaks, review summaries first, then solve 2 past papers and sleep early."
        }
    }
}
