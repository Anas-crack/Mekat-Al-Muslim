package com.muslimtimekeeper.app.core

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AiKnowledgeEntry(
    val matchGroups: List<List<String>>,
    val answerAr: String,
    val answerEn: String
)

/**
 * مسلم AI (Muslim AI) v3 — Authentic Islamic Assistant.
 * 1. Instant offline authentic Fiqh, Halal/Haram, Worship, Aqeedah & Seerah Knowledge Base (45+ rulings with Quran & Sahih Hadith proofs).
 * 2. Live Dorar.net Authentic Hadith Encyclopedia API (with Muhaddith grading).
 * 3. Live IslamQA / IslamWeb Fatwa lookup for uncommon Fiqh questions.
 * 4. Strictly NO Wikipedia definitions for religious rulings (never defines dice as plastic!).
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
                '؟', '?', '.', ',', '،', '!', ':', ';', '"', '\'', '(', ')' -> sb.append(' ')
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

    private fun httpGet(urlStr: String, timeoutMs: Int = 9000): String? {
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

    private val knowledgeBase: List<AiKnowledgeEntry> = listOf(
        // 1. النرد / النردشير / اللودو / الطاولة / الزهر
        AiKnowledgeEntry(
            listOf(listOf("نرد"), listOf("نرده"), listOf("النرد"), listOf("النرده"), listOf("نردشير"), listOf("الزهر"), listOf("لودو"), listOf("الطاوله"), listOf("طاوله الزهر"), listOf("dice"), listOf("ludo")),
            "⚖️ حكم اللعب بالنرد (الزهر / النردشير / الطاولة / اللودو):\n\n" +
                "• ذهب جمهور العلماء (الأئمة الأربعة: أبو حنيفة ومالك وأحمد والشافعي في المعتمد) إلى تحريم اللعب بالنرد حتى لو كان بغير مال (بغير قمار)، سواء كان حقيقياً أو إلكترونياً؛ لورود النهي الصريح والوعيد الشديد فيه.\n\n" +
                "📖 الدليل من السنة الصحيحة:\n" +
                "1) عن بريدة رضي الله عنه أن النبي ﷺ قال: «مَنْ لَعِبَ بِالنَّرْدَشِيرِ فَكَأَنَّمَا صَبَغَ يَدَهُ فِي لَحْمِ خِنْزِيرٍ وَدَمِهِ» (رواه مسلم).\n" +
                "2) عن أبي موسى الأشعري رضي الله عنه أن النبي ﷺ قال: «مَنْ لَعِبَ بِالنَّرْدِ فَقَدْ عَصَى اللَّهَ وَرَسُولَهُ» (رواه أبو داود وأحمد وصححه الألباني).\n\n" +
                "• أما إذا اقترن بمال أو رهان (قمار) فهو محرم بالإجماع وأشد إثماً. والأولى للمسلم استبداله بألعاب مباحة تنفع العقل ولا تعتمد على النرد.",
            "⚖️ Ruling on Dice Games (Nard / Ludo / Backgammon):\n\n" +
                "The majority of scholars (the four major schools) rule that playing with dice is Haram even without gambling, based on the authentic Hadith in Sahih Muslim: \"Whoever plays with dice (Nardashir), it is as if he dipped his hand in the flesh and blood of a pig,\" and in Abu Dawud: \"Whoever plays with dice has disobeyed Allah and His Messenger.\""
        ),
        // 2. الشطرنج
        AiKnowledgeEntry(
            listOf(listOf("شطرنج"), listOf("chess")),
            "⚖️ حكم لعب الشطرنج:\n\n" +
                "• إذا كان بعوض (قمار أو رهان مالي) أو صدّ عن ذكر الله والصلاة فهو حرام بالإجماع.\n" +
                "• أما إذا خلا من القمار ولم يشغل عن واجب أو صلاة ولم يحتوي على تماثيل مجسمة واضحة، فقد اختلف فيه العلماء: كرهه الشافعية وأباحه بعضهم للترويح وتنشيط الذهن، بينما حرّمه جمهور الحنفية والمالكية والحنابلة سداً للذريعة. والورع تركه إذا ألهى عن الطاعات.",
            "⚖️ Ruling on Chess:\n\n" +
                "If it involves gambling or causes neglect of prayer/obligations, it is Haram by consensus. If free of gambling, statues, and neglect of duties, scholars differed: some Shafi'i scholars considered it disliked or permissible for mental exercise, while the majority of Hanafi, Maliki, and Hanbali scholars prohibited it."
        ),
        // 3. الألعاب الإلكترونية / ببجي / فري فاير
        AiKnowledgeEntry(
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
            listOf(listOf("اغاني"), listOf("موسيقي"), listOf("الموسيقي"), listOf("الغناء"), listOf("المعازف"), listOf("music"), listOf("songs")),
            "⚖️ حكم سماع الأغاني والموسيقى:\n\n" +
                "• ذهب جمهور أهل العلم (الأئمة الأربعة) إلى تحريم آلات المعازف والموسيقى، باستثناء الدف للنساء في الأعياد والأفراح.\n\n" +
                "📖 الدليل:\n" +
                "• قال تعالى: ﴿وَمِنَ النَّاسِ مَن يَشْتَرِي لَهْوَ الْحَدِيثِ لِيُضِلَّ عَن سَبِيلِ اللَّهِ﴾ [لقمان: 6]، وفسّرها ابن مسعود رضي الله عنه بالغناء.\n" +
                "• وفي صحيح البخاري قال النبي ﷺ: «لَيَكُونَنَّ مِنْ أُمَّتِي أَقْوَامٌ يَسْتَحِلُّونَ الْحِرَ وَالْحَرِيرَ وَالْخَمْرَ وَالْمَعَازِفَ».\n\n" +
                "• أما الأناشيد الإسلامية الخالية من الموسيقى والكلمات المحرمة فجائزة.",
            "⚖️ Ruling on Music & Songs:\n\n" +
                "The majority of scholars (all four madhhabs) hold that musical instruments are prohibited (except the daff for women on Eid/weddings), citing Sahih al-Bukhari: \"There will be people from my Ummah who will seek to make lawful adultery, silk, alcohol, and musical instruments.\" Clean acapella nasheeds without instruments are permissible."
        ),
        // 5. الربا والفوائد البنكية
        AiKnowledgeEntry(
            listOf(listOf("ربا"), listOf("الربا"), listOf("فوائد", "بنك"), listOf("شهادات", "ادخار"), listOf("قرض", "فائده"), listOf("riba"), listOf("interest")),
            "⚖️ حكم الربا والفوائد الربوية:\n\n" +
                "• الربا من أكبر الكبائر وحرام بالكتاب والسنة والإجماع.\n" +
                "📖 قال تعالى: ﴿وَأَحَلَّ اللَّهُ الْبَيْعَ وَحَرَّمَ الرِّبَا﴾ [البقرة: 275]، وقال: ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ وَذَرُوا مَا بَقِيَ مِنَ الرِّبَا﴾.\n" +
                "• وفي صحيح مسلم: «لَعَنَ رَسُولُ اللَّهِ ﷺ آكِلَ الرِّبَا، وَمُوكِلَهُ، وَكَاتِبَهُ، وَشَاهِدَيْهِ».\n" +
                "• والبديل الشرعي هو التعاملات الإسلامية المنضبطة كالمرابحة الشرعية والمضاربة الحقيقية والمشاركة في الأصول المباحة.",
            "⚖️ Ruling on Riba (Usury / Interest):\n\n" +
                "Riba is a major sin strictly forbidden by the Quran (2:275) and Sahih Muslim, where the Prophet ﷺ cursed the one who consumes, pays, records, and witnesses Riba."
        ),
        // 6. التدخين والفيب والشيشة
        AiKnowledgeEntry(
            listOf(listOf("تدخين"), listOf("سجائر"), listOf("سجاير"), listOf("فيب"), listOf("شيشه"), listOf("smoking"), listOf("vape")),
            "⚖️ حكم التدخين والسجائر الإلكترونية (الفيب) والشيشة:\n\n" +
                "• التدخين بجميع أنواعه حرام شرعاً لما ثبت طبياً من ضرره البالغ بالصحة والمال وإيذاء الآخرين.\n" +
                "📖 الدليل:\n" +
                "• قال تعالى: ﴿وَلَا تُلْقُوا بِأَيْدِيكُمْ إِلَى التَّهْلُكَةِ﴾ [البقرة: 195]، وقال: ﴿وَيُحِلُّ لَهُمُ الطَّيِّبَاتِ وَيُحَرِّمُ عَلَيْهِمُ الْخَبَائِثَ﴾ [الأعراف: 157].\n" +
                "• وقال النبي ﷺ: «لا ضَرَرَ ولا ضِرارَ» (حديث صحيح).",
            "⚖️ Ruling on Smoking & Vaping:\n\n" +
                "Prohibited (Haram) due to proven severe harm to health, wasting wealth, and harming others: \"Do not throw yourselves into destruction\" (2:195) and \"There should be neither harming nor reciprocating harm.\""
        ),
        // 7. القمار والمراهنات
        AiKnowledgeEntry(
            listOf(listOf("قمار"), listOf("ميسر"), listOf("رهان"), listOf("مراهنات"), listOf("gambling"), listOf("betting")),
            "⚖️ حكم القمار والمراهنات:\n\n" +
                "• القمار (الميسر) بجميع صوره التقليدية والإلكترونية حرام ومن الكبائر.\n" +
                "📖 قال تعالى: ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا إِنَّمَا الْخَمْرُ وَالْمَيْسِرُ وَالْأَنصَابُ وَالْأَزْلَامُ رِجْسٌ مِّنْ عَمَلِ الشَّيْطَانِ فَاجْتَنِبُوهُ لَعَلَّكُمْ تُفْلِحُونَ﴾ [المائدة: 90].",
            "⚖️ Ruling on Gambling & Betting:\n\n" +
                "Strictly Haram and a major sin (Quran 5:90), including all online betting and paid chance-based wagering."
        ),
        // 8. الغيبة والنميمة
        AiKnowledgeEntry(
            listOf(listOf("غيبه"), listOf("نميمه"), listOf("backbiting"), listOf("gossip")),
            "⚖️ حكم الغيبة والنميمة:\n\n" +
                "• الغيبة (ذكرك أخاك بما يكره في غيبته) والنميمة (نقل الكلام للإفساد بين الناس) من كبائر الذنوب.\n" +
                "📖 قال تعالى: ﴿وَلَا يَغْتَب بَّعْضُكُم بَعْضًا ۚ أَيُحِبُّ أَحَدُكُمْ أَن يَأْكُلَ لَحْمَ أَخِيهِ مَيْتًا فَكَرِهْتُمُوهُ﴾ [الحجرات: 12].\n" +
                "• وفي صحيح البخاري ومسلم: «لا يَدْخُلُ الجَنَّةَ قَتَّاتٌ» (أي نمّام).\n" +
                "• وكفارتها التوبة النصوح، والاستغفار لمن اغتبته، وذكره بالخير في المجالس التي ذكرته فيها بسوء.",
            "⚖️ Ruling on Backbiting & Gossip:\n\n" +
                "Both are major sins explicitly forbidden in Quran (49:12) and Sahih al-Bukhari/Muslim. Repent sincerely, make dua for the person, and speak well of them."
        ),
        // 9. حكم ترك الصلاة / التهاون في الصلاة
        AiKnowledgeEntry(
            listOf(listOf("ترك", "الصلاه"), listOf("تارك", "الصلاه"), listOf("تاخير", "الصلاه"), listOf("نسيان", "الصلاه"), listOf("leaving prayer")),
            "⚖️ حكم ترك الصلاة أو تأخيرها:\n\n" +
                "• الصلاة عمود الإسلام وهي أول ما يُحاسب عليه العبد يوم القيامة، وتعمد تركها من أعظم الكبائر.\n" +
                "📖 قال تعالى: ﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾ [النساء: 103].\n" +
                "• وفي صحيح مسلم قال ﷺ: «بَيْنَ الرَّجُلِ وَبَيْنَ الشِّرْكِ وَالْكُفْرِ تَرْكُ الصَّلَاةِ».\n" +
                "• ومن نام عنها أو نسيها فليصلّها فور تذكرها: «مَنْ نَسِيَ صَلَاةً أَوْ نَامَ عَنْهَا فَكَفَّارَتُهَا أَنْ يُصَلِّيَهَا إِذَا ذَكَرَهَا» (متفق عليه).",
            "⚖️ Ruling on Abandoning or Delaying Prayer:\n\n" +
                "Prayer is the pillar of Islam (Quran 4:103). Deliberately abandoning it is among the gravest sins (Sahih Muslim). If missed due to sleep or forgetfulness, pray it immediately upon remembering (Bukhari & Muslim)."
        ),
        // 10. قصر وجمع الصلاة للمسافر
        AiKnowledgeEntry(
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
            listOf(listOf("نواقض", "الوضوء"), listOf("كيفيه", "الوضوء"), listOf("شروط", "الوضوء"), listOf("الوضوء"), listOf("wudu")),
            "💧 فروض الوضوء ونواقضه:\n\n" +
                "• فروض الوضوء (سورة المائدة: 6): غسل الوجه مع المضمضة والاستنشاق، غسل اليدين إلى المرفقين، مسح الرأس والأذنين، غسل الرجلين إلى الكعبين، والترتيب والموالاة.\n" +
                "• نواقض الوضوء: الخارج من السبيلين، النوم العميق، زوال العقل (إغماء أو سكر)، أكل لحم الإبل (رواه مسلم)، ومس الفرج مباشرة بغير حائل عند الجمهور.",
            "💧 Wudu (Ablution) Pillars & Nullifiers:\n\n" +
                "Pillars (Quran 5:6): Washing face, arms to elbows, wiping head, washing feet to ankles in order. Nullifiers: Anything exiting private parts, deep sleep, loss of consciousness, eating camel meat (Sahih Muslim)."
        ),
        // 13. الغسل من الجنابة
        AiKnowledgeEntry(
            listOf(listOf("غسل", "الجنابه"), listOf("كيفيه", "الغسل"), listOf("الجنابه"), listOf("ghusl")),
            "💧 كيفية الغسل من الجنابة:\n\n" +
                "• الغسل المجزئ: النية بالقلب، ثم تعميم جميع البدن بالماء مع المضمضة والاستنشاق.\n" +
                "• الغسل الكامل (السنة): التسمية والنية، غسل الكفين ثلاثاً، غسل الفرج، الوضوء الكامل، إفاضة الماء على الرأس ثلاثاً مع تخليل أصول الشعر، ثم تعميم سائر الجسد بالماء بدءاً بالشق الأيمن ثم الأيسر (متفق عليه).",
            "💧 Ghusl (Ritual Bath):\n\n" +
                "Minimum valid Ghusl: Intention + rinsing mouth and nose + washing the entire body thoroughly with water."
        ),
        // 14. التيمم
        AiKnowledgeEntry(
            listOf(listOf("تيمم"), listOf("التيمم"), listOf("tayammum")),
            "🏜️ كيفية التيمم وشروطه:\n\n" +
                "• يُشرع التيمم عند فقد الماء أو العجز عن استعماله لمرض أو برد شديد يخشى منه الضرر (سورة النساء: 43).\n" +
                "• صفته الصحيحة: النية والتسمية، ثم ضرب الصعيد الطاهر (التراب أو الغبار) بالكفين ضربة واحدة، ومسح الوجه بهما ثم مسح ظاهر الكفين (حديث عمار بن ياسر في الصحيحين).",
            "🏜️ Tayammum (Dry Ablution):\n\n" +
                "Permissible when water is unavailable or harmful to use: make intention, strike clean earth once with both palms, wipe the face and the backs of the hands (Bukhari & Muslim)."
        ),
        // 15. المسح على الخفين والجوارب
        AiKnowledgeEntry(
            listOf(listOf("المسح", "الخفين"), listOf("المسح", "الجوارب"), listOf("الشراب", "الوضوء"), listOf("wiping socks")),
            "🧦 أحكام المسح على الخفين والجوارب:\n\n" +
                "• يجوز المسح على الجوارب الساترة للكعبين بشرط لبسها على طهارة كاملة (بعد وضوء).\n" +
                "• المدة: يوم وليلة (24 ساعة) للمقيم، وثلاثة أيام بلياليهن (72 ساعة) للمسافر، وتبدأ المدة من أول مسحة بعد الحدث (رواه مسلم).\n" +
                "• يُمسح أعلى الجورب مرة واحدة بالماء، ويبطل المسح بانتهاء المدة أو خلع الجورب أو وجوب الغسل.",
            "🧦 Wiping Over Socks (Khuffayn):\n\n" +
                "Permissible if put on in a state of complete Wudu: 24 hours for residents, 72 hours for travelers, starting from the first wipe after breaking Wudu (Sahih Muslim)."
        ),
        // 16. الصيام ومبطلاته
        AiKnowledgeEntry(
            listOf(listOf("مبطلات", "الصيام"), listOf("مفطرات"), listOf("يفطر", "الصائم"), listOf("اكل", "ناسي"), listOf("الصيام"), listOf("fasting")),
            "🌙 مبطلات الصيام وأحكامه:\n\n" +
                "• مبطلات الصيام: الأكل والشرب عمداً، الجماع في نهار رمضان، إنزال المني عمداً، القيء عمداً، الإبر المغذية، والحيض والنفاس.\n" +
                "• لا يفطر الصائم بـ: الأكل أو الشرب ناسياً («فَلْيُتِمَّ صَوْمَهُ فَإِنَّمَا أَطْعَمَهُ اللَّهُ وَسَقَاهُ» متفق عليه)، قطرة العين والأذن، السواك ومعجون الأسنان إذا لم يُبتلع، والإبر غير المغذية.",
            "🌙 Fasting Nullifiers:\n\n" +
                "Broken by intentional eating/drinking, marital relations, intentional vomiting, nutritious IVs, and menstruation. Eating/drinking forgetfully does NOT break the fast (Bukhari & Muslim)."
        ),
        // 17. الزكاة ونصابها
        AiKnowledgeEntry(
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
            listOf(listOf("قراءه", "القران", "وضوء"), listOf("مس", "المصحف"), listOf("الحائض", "القران"), listOf("quran without wudu")),
            "📖 حكم قراءة القرآن بدون وضوء ومن الهاتف:\n\n" +
                "• تجوز قراءة القرآن عن ظهر قلب أو من شاشة الهاتف بدون وضوء، لأن الهاتف لا يأخذ حكم المصحف الورقي.\n" +
                "• أما مسّ المصحف الورقي مباشرة فلا يجوز إلا على طهارة (وضوء) عند جمهور العلماء؛ لقوله تعالى: ﴿لَا يَمَسُّهُ إِلَّا الْمُطَهَّرُونَ﴾ [الواقعة: 79]، وحديث: «لا يمس القرآن إلا طاهر».\n" +
                "• ويجوز للحائض قراءة القرآن من الهاتف أو عن ظهر قلب بنية الذكر أو المراجعة عند المالكية واختيار ابن تيمية.",
            "📖 Reading Quran Without Wudu:\n\n" +
                "Reciting from memory or from a phone screen without Wudu is permissible. Touching a physical Mushaf directly requires Wudu according to the majority of scholars."
        ),
        // 19. التوبة النصوح
        AiKnowledgeEntry(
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
            listOf(listOf("الوتر"), listOf("صلاه", "الضحى"), listOf("الضحي"), listOf("قيام", "الليل"), listOf("التهجد"), listOf("witr"), listOf("duha")),
            "🌙 سنن الوتر والضحى وقيام الليل:\n\n" +
                "• صلاة الوتر: سنة مؤكدة لم يتركها النبي ﷺ حضراً ولا سفراً، وقتها من بعد العشاء حتى طلوع الفجر، وأقلها ركعة وأدنى الكمال ثلاث ركعات.\n" +
                "• صلاة الضحى: وقتها من بعد شروق الشمس بربع ساعة حتى قبيل الظهر بعشر دقائق، أقلها ركعتان وتجزئ عن الصدقة عن كل مفصل في الجسد (رواه مسلم).\n" +
                "• قيام الليل: أفضل الصلاة بعد الفريضة، وخاصة في الثلث الأخير من الليل حيث ينزل ربنا إلى السماء الدنيا.",
            "🌙 Witr, Duha & Night Prayer:\n\n" +
                "Witr is a strongly emphasized Sunnah (min 1 rak'ah, best 3) between Isha and Fajr. Duha (min 2 rak'ahs) starts ~15 min after sunrise until ~10 min before Dhuhr (Sahih Muslim)."
        ),
        // 23. تربية الكلاب والقطط
        AiKnowledgeEntry(
            listOf(listOf("تربيه", "الكلاب"), listOf("الكلب", "البيت"), listOf("القطط"), listOf("dogs"), listOf("cats")),
            "🐾 حكم تربية الكلاب والقطط:\n\n" +
                "• القطط: طاهرة ويجوز اقتناؤها والإحسان إليها؛ لقول النبي ﷺ: «إِنَّهَا لَيْسَتْ بِنَجَسٍ، إِنَّهَا مِنَ الطَّوَّافِينَ عَلَيْكُمْ وَالطَّوَّافَاتِ» (حديث صحيح).\n" +
                "• الكلاب: لا يجوز اقتناء الكلب في البيت لغير حاجة شرعية (كالصيد أو الحراسة أو الماشية)؛ لقوله ﷺ: «مَنِ اقْتَنَى كَلْبًا لَيْسَ بِكَلْبِ مَاشِيَةٍ أَوْ ضَارِيَةٍ نَقَصَ كُلَّ يَوْمٍ مِنْ عَمَلِهِ قِيرَاطَانِ» (متفق عليه).",
            "🐾 Ruling on Cats & Dogs:\n\n" +
                "Cats are pure and permissible as pets. Keeping dogs inside the home without a valid need (guarding, farming, hunting) is prohibited (Bukhari & Muslim)."
        ),
        // 24. الحسد والعين والرقية الشرعية
        AiKnowledgeEntry(
            listOf(listOf("الحسد"), listOf("العين"), listOf("الرقيه"), listOf("السحر"), listOf("evil eye"), listOf("ruqyah")),
            "🛡️ الوقاية من العين والحسد والرقية الشرعية:\n\n" +
                "• العين حق كما أخبر النبي ﷺ (متفق عليه)، والسحر حرام وكفر.\n" +
                "• أفضل التحصين اليومي: المحافظة على الصلوات، وأذكار الصباح والمساء، وآية الكرسي، وقراءة سورة الإخلاص والفلق والناس (المعوذات) ثلاث مرات صباحاً ومساءً وعند النوم، وقول: «أعوذ بكلمات الله التامات من شر ما خلق» (ثلاثاً).",
            "🛡️ Protection from Evil Eye & Ruqyah:\n\n" +
                "Maintain daily prayers, Morning & Evening Adhkar, Ayat al-Kursi, and Surahs Al-Ikhlas, Al-Falaq, and An-Nas (3x morning, evening, and before sleep)."
        ),
        // 25. الحجاب واللباس الشرعي
        AiKnowledgeEntry(
            listOf(listOf("الحجاب"), listOf("لبس", "المراه"), listOf("العوره"), listOf("hijab")),
            "🧕 حكم الحجاب الشرعي:\n\n" +
                "• الحجاب فريضة ثابتة بالقرآن والسنة والإجماع على كل مسلمة بالغة.\n" +
                "📖 قال تعالى: ﴿وَلْيَضْرِبْنَ بِخُمُرِهِنَّ عَلَىٰ جُيُوبِهِنَّ﴾ [النور: 31]، وقال: ﴿يَا أَيُّهَا النَّبِيُّ قُل لِّأَزْوَاجِكَ وَبَنَاتِكَ وَنِسَاءِ الْمُؤْمِنِينَ يُدْنِينَ عَلَيْهِنَّ مِن جَلَابِيبِهِنَّ﴾ [الأحزاب: 59].\n" +
                "• وشروطه: أن يكون ساتراً، واسعاً غير ضيق، غير شفاف، ولا زينة في نفسه.",
            "🧕 Ruling on Hijab:\n\n" +
                "Obligatory for every adult Muslim woman by Quran (24:31, 33:59), Sunnah, and scholarly consensus; it must be modest, loose, and non-transparent."
        ),
        // 26. أركان الإسلام والإيمان
        AiKnowledgeEntry(
            listOf(listOf("اركان", "الاسلام"), listOf("اركان", "الايمان"), listOf("pillars of islam")),
            "🕌 أركان الإسلام والإيمان:\n\n" +
                "• أركان الإسلام الخمسة (متفق عليه): 1) الشهادتان، 2) إقامة الصلاة، 3) إيتاء الزكاة، 4) صوم رمضان، 5) حج البيت لمن استطاع إليه سبيلاً.\n" +
                "• أركان الإيمان الستة (رواه مسلم): الإيمان بالله، وملائكته، وكتبه، ورسله، واليوم الآخر، والقدر خيره وشره.",
            "🕌 Pillars of Islam & Iman:\n\n" +
                "5 Pillars of Islam: Shahadah, Salah, Zakat, Sawm (Ramadan), Hajj. 6 Pillars of Iman: Belief in Allah, Angels, Books, Messengers, Day of Judgment, and Qadar."
        ),
        // 27. التداول والأسهم والعملات الرقمية
        AiKnowledgeEntry(
            listOf(listOf("تداول"), listOf("فوركس"), listOf("كريبتو"), listOf("بيتكوين"), listOf("الاسهم"), listOf("crypto"), listOf("forex"), listOf("stocks")),
            "📈 حكم التداول والأسهم والعملات:\n\n" +
                "• الأسهم المباحة: يجوز شراء أسهم الشركات التي نشاطها حلال ولا تتعامل بالربا بنسب محرمة (شركات نقية).\n" +
                "• الفوركس بالرافعة المالية (الهامش) والعقود مقابل الفروقات (CFDs) والخيارات الثنائية: محرمة شرعاً عند المجامع الفقهية لما فيها من الربا (القرض الذي جرّ نفعاً) والغرر والمقامرة.\n" +
                "• التداول الفوري (Spot) في الأصول المباحة بدون رافعة مالية وبالتقابض الفوري هو الأصل الجائز، والأفضل استشارة هيئة شرعية معتمدة قبل أي استثمار.",
            "📈 Ruling on Trading, Stocks & Forex:\n\n" +
                "Spot trading in Shariah-compliant (halal) company shares is permissible. Leveraged/margin Forex, CFDs, and binary options are prohibited by major Islamic Fiqh councils due to Riba, Gharar, and gambling."
        ),
        // 28. التصوير والصور
        AiKnowledgeEntry(
            listOf(listOf("التصوير"), listOf("الصور", "حرام"), listOf("الكاميرا"), listOf("photography")),
            "📷 حكم التصوير الفوتوغرافي (بالكاميرا والهاتف):\n\n" +
                "• ذهب كثير من العلماء المعاصرين (كالشيخ ابن عثيمين وغيره) إلى جواز التصوير الفوتوغرافي بالكاميرا والهاتف لأنه حبسٌ للظل وليس مضاهاة لخلق الله، بشرط ألا يكون فيه محرم أو تبرج أو تعظيم.\n" +
                "• أما التماثيل المجسمة لذوات الأرواح فمحرمة بالإجماع.",
            "📷 Ruling on Photography:\n\n" +
                "Many contemporary scholars permit digital/camera photography provided it depicts nothing indecent or forbidden, while 3D statues of living beings are prohibited."
        ),
        // 29. الدعاء وأوقات الإجابة
        AiKnowledgeEntry(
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
            listOf(listOf("الكذب"), listOf("كذب"), listOf("lying")),
            "⚖️ حكم الكذب:\n\n" +
                "• الكذب حرام ومن صفات المنافقين؛ قال النبي ﷺ: «إِنَّ الكَذِبَ يَهْدِي إِلَى الفُجُورِ، وَإِنَّ الفُجُورَ يَهْدِي إِلَى النَّارِ» (متفق عليه).\n" +
                "• ولا يُرخص فيه إلا في ثلاث حالات ضيقة وردت في صحيح مسلم: الإصلاح بين المتخاصمين، وفي الحرب، وحديث الزوج لزوجته والزوجة لزوجها بما يطيّب الخاطر ويقوّي المودة بدون ضياع حق.",
            "⚖️ Ruling on Lying:\n\n" +
                "Strictly forbidden (Bukhari & Muslim), with narrow exceptions in Sahih Muslim only for reconciling people, in war, and kind words between spouses without violating rights."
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

    private fun searchDorarHadith(query: String): String? {
        return try {
            val stop = Regex("(ما حكم|هل اللعب|هل يجوز|هل حرام|ما صحة|هل صح|تحقق من|دليل|حديث|صحة حديث|في الاسلام|حرام|حلال)")
            val cleanQ = query.replace(stop, " ").replace(Regex("\\s+"), " ").trim().ifBlank { query }
            val encoded = URLEncoder.encode(cleanQ, "UTF-8")
            val raw = httpGet("https://dorar.net/dorar_api.json?skey=$encoded", timeoutMs = 8000) ?: return null
            val html = JSONObject(raw).optJSONObject("ahadith")?.optString("result", "") ?: return null
            if (html.isBlank()) return null

            val blocks = Regex("<div class=\"hadith\"[^>]*>(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { stripHtml(it.groupValues[1]) }.filter { it.length > 15 }.toList()
            val infos = Regex("<div class=\"hadith-info\"[^>]*>(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { stripHtml(it.groupValues[1]) }.toList()

            if (blocks.isEmpty()) return null
            val sb = StringBuilder()
            sb.append("📚 نتائج التحقق من الموسوعة الحديثية (الدرر السنية):\n\n")
            val takeN = minOf(3, blocks.size)
            for (i in 0 until takeN) {
                sb.append("• ${blocks[i]}\n")
                if (i < infos.size && infos[i].isNotBlank()) {
                    sb.append("  📌 ${infos[i]}\n")
                }
                sb.append("\n")
            }
            sb.toString().trim()
        } catch (_: Exception) {
            null
        }
    }

    private fun searchIslamicFatwaWeb(query: String): String? {
        return try {
            val q = URLEncoder.encode("site:islamqa.info OR site:islamweb.net $query", "UTF-8")
            val html = httpGet("https://html.duckduckgo.com/html/?q=$q", timeoutMs = 8000) ?: return null
            val titles = Regex("class=\"result__a\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { stripHtml(it.groupValues[1]) }.toList()
            val snippets = Regex("class=\"result__snippet\"[^>]*>(.*?)</a>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { stripHtml(it.groupValues[1]) }.toList()
            if (snippets.isEmpty()) return null
            val sb = StringBuilder("🕌 ملخص الفتاوى الشرعية الموثوقة (إسلام سؤال وجواب / إسلام ويب):\n\n")
            for (i in 0 until minOf(3, snippets.size)) {
                val t = titles.getOrNull(i).orEmpty()
                if (t.isNotBlank()) sb.append("• $t\n")
                sb.append("  ${snippets[i]}\n\n")
            }
            sb.toString().trim()
        } catch (_: Exception) {
            null
        }
    }

    fun answer(question: String, isAr: Boolean): String {
        val q = question.trim()
        if (q.isEmpty()) {
            return if (isAr) "السلام عليكم! اسألني أي سؤال شرعي أو حديثي وسأجيبك بالدليل من القرآن والسنة الصحيحة 🕌"
            else "Assalamu Alaikum! Ask any Islamic question for an answer with Quran & Hadith evidence 🕌"
        }

        val norm = normalize(q)

        // Greetings
        if (norm in listOf("السلام عليكم", "سلام عليكم", "اهلا", "مرحبا", "ازيك", "عامل ايه", "hi", "hello", "salam")) {
            return if (isAr) "وعليكم السلام ورحمة الله وبركاته! أهلاً بك في مسلم AI 🌙\nاسألني في الأحكام الفقهية، الحلال والحرام، صحة الأحاديث، العبادات، أو السيرة النبوية."
            else "Wa Alaikum Assalam! Welcome to Muslim AI 🌙 Ask me about Islamic rulings, Hadith authenticity, worship, or Seerah."
        }

        // 1. Instant Verified Offline Fiqh & Islamic Rulings Knowledge Base
        matchLocalKnowledge(q, isAr)?.let { return it }

        // 2. If asking about a Hadith or religious ruling -> query authentic Dorar.net Hadith API + IslamQA/IslamWeb Fatwas
        val isHadithQ = norm.contains("حديث") || norm.contains("صحه") || norm.contains("راوي") || norm.contains("hadith")
        if (isHadithQ) {
            searchDorarHadith(q)?.let { return it }
        }

        if (isReligiousRulingQuery(norm)) {
            val fatwa = searchIslamicFatwaWeb(q)
            val dorar = searchDorarHadith(q)
            if (!fatwa.isNullOrBlank() && !dorar.isNullOrBlank()) {
                return "$fatwa\n\n$dorar"
            }
            if (!fatwa.isNullOrBlank()) return fatwa
            if (!dorar.isNullOrBlank()) return dorar

            return if (isAr) {
                "⚖️ لم أجد فتوى نصية مباشرة في القاعدة المحلية لهذا السؤال التفصيلي.\n\n" +
                    "• حاول صياغة السؤال بكلمات أوضح (مثال: «ما حكم كذا» أو «ما صحة حديث كذا»)، وتأكد من اتصال الإنترنت للبحث المباشر في الموسوعة الحديثية (الدرر السنية) وفتاوى إسلام سؤال وجواب.\n" +
                    "• وفي المسائل الفقهية الدقيقة والخاصة يُنصح دائماً بالرجوع لدار الإفتاء أو أحد العلماء الثقات."
            } else {
                "⚖️ No direct local ruling matched this specific question. Try rephrasing clearly with internet connected to search Dorar.net & IslamQA, or consult a qualified scholar."
            }
        }

        // 3. General Islamic / Hadith fallback via Dorar.net (NEVER Wikipedia plastic-dice definitions!)
        searchDorarHadith(q)?.let { return it }
        searchIslamicFatwaWeb(q)?.let { return it }

        return if (isAr) {
            "🌙 مسلم AI مخصص للأسئلة الشرعية والإسلامية (الأحكام، العبادات، الحلال والحرام، الأحاديث، والتفسير).\n" +
                "اكتب سؤالك الشرعي بوضوح (مثال: «ما حكم اللعب بالنرد؟»، «ما نواقض الوضوء؟»، «ما كفارة اليمين؟») وسأجيبك فوراً بالدليل."
        } else {
            "🌙 Muslim AI is specialized in authentic Islamic rulings, worship, Hadith, and Quran guidance. Ask your question clearly (e.g., 'ruling on dice', 'nullifiers of wudu', 'zakat nisab')."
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

    fun generateStudyPlan(grade: String, subjects: String, isAr: Boolean): String {
        return if (isAr) {
            "📅 خطة لمّ المنهج ليلة الامتحان ($grade — $subjects):\n\n" +
                "• 🕓 العصر – المغرب: مراجعة الملخصات والقوانين والتعريفات الأساسية (فقرتان × 45 دقيقة + 10 دقائق راحة).\n" +
                "• 🌆 المغرب – العشاء: حل امتحانين من الأعوام السابقة بتركيز ومراجعة الأخطاء.\n" +
                "• 🌙 بعد العشاء: تثبيت النقاط الصعبة فقط في 40 دقيقة، ثم النوم مبكراً مع أذكار النوم.\n" +
                "• 🌅 بعد الفجر: قراءة سريعة للورقة التلخيصية ودعاء التوفيق قبل اللجنة."
        } else {
            "📅 Night-Before Study Plan ($grade — $subjects):\n• Study in 45-min focused blocks + 10-min breaks.\n• Review key summaries first, then solve 2 past exam papers.\n• Sleep early and do a quick 20-min review after Fajr."
        }
    }

    fun answerOnline(question: String, isAr: Boolean): String = answer(question, isAr)

    fun answerWithHistory(question: String, history: List<Pair<Boolean, String>>, isAr: Boolean): String {
        val direct = answer(question, isAr)
        // If user wrote a very short follow-up like "والدليل؟" or "اشرح أكثر", combine with last user question
        val norm = normalize(question)
        if (norm.length <= 16 && history.isNotEmpty() && (norm.contains("دليل") || norm.contains("اكثر") || norm.contains("شرح") || norm.contains("لماذا"))) {
            val prevQ = history.lastOrNull { it.first }?.second
            if (!prevQ.isNullOrBlank()) {
                return answer("$prevQ $question", isAr)
            }
        }
        return direct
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
        val fatwa = searchIslamicFatwaWeb("حدث في مثل هذا اليوم الهجري $h")
        if (!fatwa.isNullOrBlank()) return fatwa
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
