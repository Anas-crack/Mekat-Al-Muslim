package com.muslimtimekeeper.app.core

data class DhikrItem(
    val arText: String,
    val enText: String,
    val targetCount: Int
)

data class TasbeehItem(
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val textEn: String,
    val fadlAr: String,
    val fadlEn: String,
    val target: Int
)

object AdhkarData {
    // 1. Complete Post-Prayer Adhkar (14 items)
    val postPrayerAdhkar: List<DhikrItem> = listOf(
        DhikrItem("أستغفرُ اللهَ العظيم", "Astaghfirullah (I seek forgiveness from Allah)", 3),
        DhikrItem("اللهم أنت السلام ومنك السلام، تباركت يا ذا الجلال والإكرام", "O Allah, You are Peace and from You comes peace.", 1),
        DhikrItem("لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، اللهم لا مانع لما أعطيت، ولا معطي لما منعت، ولا ينفع ذا الجد منك الجد", "None is worthy of worship but Allah alone; none can prevent what You bestow.", 1),
        DhikrItem("لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، لا حول ولا قوة إلا بالله، لا إله إلا الله، ولا نعبد إلا إياه، له النعمة وله الفضل وله الثناء الحسن، لا إله إلا الله مخلصين له الدين ولو كره الكافرون", "There is no power nor might except with Allah.", 1),
        DhikrItem("سبحانَ الله", "SubhanAllah", 33),
        DhikrItem("الحمدُ لله", "Alhamdulillah", 33),
        DhikrItem("اللهُ أكبر", "Allahu Akbar", 33),
        DhikrItem("لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير (تمام المائة)", "Completing 100.", 1),
        DhikrItem("آية الكرسي: اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", "Ayat al-Kursi (2:255)", 1),
        DhikrItem("سورة الإخلاص: قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Surah Al-Ikhlas", 1),
        DhikrItem("سورة الفلق: قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "Surah Al-Falaq", 1),
        DhikrItem("سورة الناس: قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ", "Surah An-Nas", 1),
        DhikrItem("اللهم أعنّي على ذكرك وشكرك وحسن عبادتك", "O Allah, help me to remember You and worship You well.", 1),
        DhikrItem("اللهم إني أسألك علماً نافعاً، ورزقاً طيباً، وعملاً متقبلاً", "O Allah, I ask You for beneficial knowledge and acceptable deeds.", 1)
    )

    // 2. Daily Tasbeeh Library (16 items)
    val tasbeehLibrary: List<TasbeehItem> = listOf(
        TasbeehItem("سبحان الله", "SubhanAllah", "سُبْحَانَ اللَّهِ", "SubhanAllah", "من سبّح مائة تسبيحة كُتبت له ألف حسنة أو حُطّت عنه ألف خطيئة (رواه مسلم).", "100 times earns 1,000 good deeds (Sahih Muslim).", 33),
        TasbeehItem("الحمد لله", "Alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", "قال النبي ﷺ: «وَالْحَمْدُ لِلَّهِ تَمْلَأُ الْمِيزَانَ» (رواه مسلم).", "Alhamdulillah fills the scale of good deeds.", 33),
        TasbeehItem("الله أكبر", "Allahu Akbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "من أحب الكلام إلى الله وسبب للسكينة ورفع الدرجات.", "Among the most beloved words to Allah.", 33),
        TasbeehItem("لا إله إلا الله وحده لا شريك له", "La ilaha illallah", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "None is worthy of worship but Allah alone.", "من قالها مائة مرة كانت له عَدْلَ عشر رقاب (أي كأجر عتق عشر رقاب) وحرزاً من الشيطان (متفق عليه).", "100 times equals freeing 10 slaves.", 100),
        TasbeehItem("سبحان الله وبحمده", "SubhanAllahi wa bihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory and praise be to Allah", "من قالها مائة مرة حُطّت خطاياه وإن كانت مثل زبد البحر (متفق عليه).", "Forgives sins even if like sea foam.", 100),
        TasbeehItem("سبحان الله وبحمده سبحان الله العظيم", "SubhanAllah Al-Azim", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "Glory and praise be to Allah the Supreme", "كلمتان خفيفتان على اللسان ثقيلتان في الميزان حبيبتان إلى الرحمن (متفق عليه).", "Light on the tongue, heavy on the scale.", 33),
        TasbeehItem("أستغفر الله العظيم وأتوب إليه", "Istighfar", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", "I seek forgiveness from Allah", "الاستغفار سبب لتفريج الهموم وجلب الرزق ومغفرة الذنوب.", "Brings relief, provision, and forgiveness.", 100),
        TasbeehItem("الصلاة على النبي ﷺ", "Salawat", "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "Peace and blessings upon Prophet Muhammad", "من صلى عليّ صلاة واحدة صلى الله عليه بها عشراً (رواه مسلم).", "One blessing earns ten from Allah.", 100),
        TasbeehItem("لا حول ولا قوة إلا بالله", "Hawqalah", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "There is no power nor might except with Allah", "كنز من كنوز الجنة (متفق عليه).", "A treasure from Paradise.", 33),
        TasbeehItem("كلمات المغفرة (حديث علي)", "Words of Forgiveness", "لَا إِلَهَ إِلَّا اللَّهُ الْعَلِيُّ الْعَظِيمُ، لَا إِلَهَ إِلَّا اللَّهُ الْحَلِيمُ الْكَرِيمُ، سُبْحَانَ اللَّهِ رَبِّ السَّمَاوَاتِ السَّبْعِ وَرَبِّ الْعَرْشِ الْعَظِيمِ، وَالْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "Words of immense forgiveness.", "قال النبي ﷺ لعلي رضي الله عنه: «أَلَا أُعَلِّمُكَ كَلِمَاتٍ إِذَا قُلْتَهُنَّ غُفِرَ لَكَ» (مسند أحمد).", "Taught by the Prophet ﷺ to Ali.", 100),
        TasbeehItem("دعوة ذي النون", "Dua of Yunus", "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "There is no deity except You; exalted are You.", "لم يدعُ بها مسلم في شيء قط إلا استجاب الله له (رواه الترمذي).", "Allah responds to whoever supplicates with it.", 33),
        TasbeehItem("الباقيات الصالحات", "Al-Baqiyat", "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ", "SubhanAllah, Alhamdulillah, La ilaha illallah, Allahu Akbar", "أحب الكلام إلى الله أربع (رواه مسلم).", "The four most beloved words to Allah.", 33),
        TasbeehItem("حسبي الله لا إله إلا هو", "HasbiyAllahu", "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ", "Allah is sufficient for me.", "من قالها سبع مرات صباحاً ومساءً كفاه الله ما أهمه.", "Suffices for all worries.", 7),
        TasbeehItem("يا حي يا قيوم برحمتك أستغيث", "Ya Hayyu Ya Qayyum", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ", "O Ever-Living, O Sustainer, rectify all my affairs.", "من جوامع الدعاء النبوي لطلب التوفيق والعون الإلهي.", "Comprehensive prophetic supplication.", 3),
        TasbeehItem("رضيت بالله رباً", "Radeetu Billahi", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا وَرَسُولًا", "I am pleased with Allah as my Lord.", "من قالها وجبت له الجنة (أبو داود).", "Promised Paradise.", 3),
        TasbeehItem("اللهم إنك عفو تحب العفو فاعف عني", "Dua of Pardon", "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي", "O Allah, You love forgiveness, so forgive me.", "أعظم دعاء علّمه النبي ﷺ للسيدة عائشة رضي الله عنها.", "Taught by the Prophet ﷺ to Aisha.", 33)
    )

    // 3. COMPLETE 28 Authentic Morning Adhkar (أذكار الصباح كاملة — 28 ذكراً من حصن المسلم)
    val morningAdhkar: List<TasbeehItem> = listOf(
        TasbeehItem("1. آية الكرسي", "1. Ayat al-Kursi", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", "Ayat al-Kursi (2:255)", "الدليل: من قالها حين يصبح أُجير من الجن حتى يمسي (الحاكم).", "Protects from Jinn until evening.", 1),
        TasbeehItem("2. سورة الإخلاص", "2. Surah Al-Ikhlas", "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Surah Al-Ikhlas (3x)", "الدليل: من قرأها مع المعوذتين ثلاثاً حين يصبح كفته من كل شيء (أبو داود والترمذي).", "Suffices against every harm (3x).", 3),
        TasbeehItem("3. سورة الفلق", "3. Surah Al-Falaq", "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "Surah Al-Falaq (3x)", "الدليل: من المعوذات التي تحفظ المسلم صباحاً ومساءً (أبو داود والترمذي).", "Protection from evil and envy (3x).", 3),
        TasbeehItem("4. سورة الناس", "4. Surah An-Nas", "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ", "Surah An-Nas (3x)", "الدليل: تحصين من وساوس الشياطين (أبو داود والترمذي).", "Protection from whispers of Shaytan (3x).", 3),
        TasbeehItem("5. أصبحنا وأصبح الملك لله", "5. Asbahna wa Asbahal-Mulk", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ", "We have reached the morning and unto Allah belongs all sovereignty...", "الدليل: رواه مسلم.", "Narrated by Sahih Muslim.", 1),
        TasbeehItem("6. اللهم بك أصبحنا", "6. Allahumma Bika Asbahna", "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ وَإِلَيْكَ النُّشُورُ", "O Allah, by Your leave we have reached the morning...", "الدليل: رواه الترمذي وصححه الألباني.", "Narrated by At-Tirmidhi.", 1),
        TasbeehItem("7. سيد الاستغفار", "7. Sayyidul Istighfar", "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ", "O Allah, You are my Lord, none has the right to be worshipped except You...", "الدليل: من قالها موقناً بها حين يصبح فمات من يومه دخل الجنة (البخاري).", "Entering Paradise if said with conviction (Bukhari).", 1),
        TasbeehItem("8. اللهم إني أصبحت أشهدك", "8. Witnessing Oneness", "اللَّهُمَّ إِنِّي أَصْبَحْتُ أُشْهِدُكَ، وَأُشْهِدُ حَمَلَةَ عَرْشِكَ، وَمَلَائِكَتَكَ، وَجَمِيعَ خَلْقِكَ، أَنَّكَ أَنْتَ اللَّهُ لَا إِلَهَ إِلَّا أَنْتَ وَحْدَكَ لَا شَرِيكَ لَكَ، وَأَنَّ مُحَمَّدًا عَبْدُكَ وَرَسُولُكَ", "O Allah, I have reached the morning calling You to witness...", "الدليل: من قالها أربع مرات حين يصبح أعتقه الله من النار (أبو داود).", "Saying it 4 times frees one from the Fire (Abu Dawud).", 4),
        TasbeehItem("9. اللهم ما أصبح بي من نعمة", "9. Gratitude for Morning Blessings", "اللَّهُمَّ مَا أَصْبَحَ بِي مِنْ نِعْمَةٍ أَوْ بِأَحَدٍ مِنْ خَلْقِكَ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ", "O Allah, whatever blessing I or any of Your creation have received this morning is from You alone...", "الدليل: من قالها حين يصبح فقد أدّى شكر يومه (أبو داود).", "Fulfills the gratitude of the entire day (Abu Dawud).", 1),
        TasbeehItem("10. اللهم عافني في بدني", "10. Dua for Health & Refuge", "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْكُفْرِ وَالْفَقْرِ، وَأَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، لَا إِلَهَ إِلَّا أَنْتَ", "O Allah, grant my body health, my hearing health, and my sight health...", "الدليل: كان النبي ﷺ يقولها ثلاثاً حين يصبح (أبو داود).", "Recited 3 times in the morning (Abu Dawud).", 3),
        TasbeehItem("11. حسبي الله لا إله إلا هو", "11. HasbiyAllahu", "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ", "Allah is sufficient for me; on Him I rely (7x).", "الدليل: من قالها سبعاً حين يصبح كفاه الله ما أهمه من أمر الدنيا والآخرة (أبو داود).", "Suffices for all worldly and hereafter concerns (7x).", 7),
        TasbeehItem("12. اللهم إني أسألك العفو والعافية", "12. Dua for Pardon & Well-being", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي، وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي", "O Allah, I ask You for pardon and well-being in this world and the next...", "الدليل: لم يكن النبي ﷺ يدع هذه الدعوات حين يصبح وحين يمسي (أبو داود وابن ماجه).", "The Prophet ﷺ never left this dua morning or evening.", 1),
        TasbeehItem("13. اللهم عالم الغيب والشهادة", "13. Knower of the Unseen", "اللَّهُمَّ عَالِمَ الْغَيْبِ وَالشَّهَادَةِ فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ، رَبَّ كُلِّ شَيْءٍ وَمَلِيكَهُ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَعُوذُ بِكَ مِنْ شَرِّ نَفْسِي، وَمِنْ شَرِّ الشَّيْطَانِ وَشِرْكِهِ، وَأَنْ أَقْتَرِفَ عَلَى نَفْسِي سُوءًا، أَوْ أَجُرَّهُ إِلَى مُسْلِمٍ", "O Allah, Knower of the unseen and the seen, Creator of the heavens and the earth...", "الدليل: رواه الترمذي وأبو داود.", "Protection from evil of self and Shaytan.", 1),
        TasbeehItem("14. بسم الله الذي لا يضر مع اسمه شيء", "14. Bismillah Protection", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", "In the name of Allah, with whose name nothing can cause harm (3x).", "الدليل: لم يضره شيء حتى يمسي (أبو داود والترمذي).", "Nothing will harm you until evening (3x).", 3),
        TasbeehItem("15. رضيت بالله رباً", "15. Radeetu Billahi", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا", "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad ﷺ as Prophet (3x).", "الدليل: كان حقاً على الله أن يرضيه يوم القيامة (أبو داود).", "Allah promises to please them on Judgment Day (3x).", 3),
        TasbeehItem("16. يا حي يا قيوم برحمتك أستغيث", "16. Ya Hayyu Ya Qayyum", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ", "O Ever-Living, O Sustainer, rectify all my affairs...", "الدليل: أوصى به النبي ﷺ ابنته فاطمة رضي الله عنها (الحاكم).", "Advised by the Prophet ﷺ to Fatimah.", 1),
        TasbeehItem("17. أصبحنا وأصبح الملك لله رب العالمين", "17. Asking for Goodness of the Day", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ رَبِّ الْعَالَمِينَ، اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ هَذَا الْيَوْمِ: فَتْحَهُ، وَنَصْرَهُ، وَنُورَهُ، وَبَرَكَتَهُ، وَهُدَاهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِيهِ وَشَرِّ مَا بَعْدَهُ", "O Allah, I ask You for the goodness of this day: its victory, light, blessing, and guidance...", "الدليل: رواه أبو داود.", "Narrated by Abu Dawud.", 1),
        TasbeehItem("18. أصبحنا على فطرة الإسلام", "18. Upon the Fitrah of Islam", "أَصْبَحْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ ﷺ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ", "We have reached the morning upon the natural religion of Islam...", "الدليل: رواه أحمد وصححه الألباني.", "Narrated by Ahmad.", 1),
        TasbeehItem("19. سبحان الله وبحمده (100 مرة)", "19. SubhanAllahi wa Bihamdihi (100x)", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory and praise be to Allah (100 times).", "الدليل: لم يأتِ أحد يوم القيامة بأفضل مما جاء به إلا أحد قال مثل ما قال أو زاد عليه (رواه مسلم).", "Unmatched reward on the Day of Judgment (Sahih Muslim).", 100),
        TasbeehItem("20. لا إله إلا الله وحده لا شريك له (10 مرات)", "20. Tahlil (10x)", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "None has the right to be worshipped but Allah alone (10x).", "الدليل: كانت له كعَدْل أربع رقاب من ولد إسماعيل (أي كأجر عتق أربع رقاب) — متفق عليه.", "Reward equal to freeing 4 slaves (Bukhari & Muslim).", 10),
        TasbeehItem("21. لا إله إلا الله وحده لا شريك له (100 مرة)", "21. Tahlil (100x)", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "None has the right to be worshipped but Allah alone (100x).", "الدليل: عَدْلُ عشر رقاب (أي كأجر عتق عشر رقاب) ومئة حسنة وحرز من الشيطان يومه ذلك (متفق عليه).", "Protection from Shaytan all day + 100 good deeds.", 100),
        TasbeehItem("22. سبحان الله وبحمده عدد خلقه", "22. Praise by Number of Creation", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ: عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ", "Glory and praise be to Allah by the number of His creation... (3x).", "الدليل: رواه مسلم.", "Weighs heavier than hours of dhikr (Sahih Muslim).", 3),
        TasbeehItem("23. اللهم إني أسألك علماً نافعاً", "23. Beneficial Knowledge & Provision", "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا", "O Allah, I ask You for beneficial knowledge, goodly provision, and acceptable deeds.", "الدليل: كان النبي ﷺ يقولها إذا صلى الصبح (ابن ماجه).", "Recited after Fajr prayer (Ibn Majah).", 1),
        TasbeehItem("24. أستغفر الله وأتوب إليه (100 مرة)", "24. Istighfar (100x)", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", "I seek Allah's forgiveness and repent to Him (100x).", "الدليل: كان النبي ﷺ يستغفر الله ويتوب إليه في اليوم أكثر من سبعين مرة وفي رواية مائة مرة (البخاري ومسلم).", "Sunnah of the Prophet ﷺ daily (Bukhari & Muslim).", 100),
        TasbeehItem("25. أعوذ بكلمات الله التامات", "25. Refuge in Allah's Perfect Words", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", "I seek refuge in the perfect words of Allah from the evil of what He created (3x).", "الدليل: رواه مسلم.", "Protection from harm (Sahih Muslim).", 3),
        TasbeehItem("26. الصلاة على النبي ﷺ (10 مرات)", "26. Salawat on the Prophet (10x)", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "O Allah, send peace and blessings upon our Prophet Muhammad (10x).", "الدليل: من صلى عليّ حين يصبح عشراً أدركته شفاعتي يوم القيامة (الطبراني).", "Earns the Prophet's ﷺ intercession on Judgment Day.", 10),
        TasbeehItem("27. اللهم إنا نعوذ بك من أن نشرك بك", "27. Protection from Shirk", "اللَّهُمَّ إِنَّا نَعُوذُ بِكَ مِنْ أَنْ نُشْرِكَ بِكَ شَيْئًا نَعْلَمُهُ، وَنَسْتَغْفِرُكَ لِمَا لَا نَعْلَمُهُ", "O Allah, we seek refuge in You from associating anything with You knowingly...", "الدليل: رواه أحمد وصححه الألباني.", "Protection from hidden and apparent Shirk (3x).", 3),
        TasbeehItem("28. اللهم إني أعوذ بك من الهم والحزن", "28. Relief from Worry & Debt", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَأَعُوذُ بِكَ مِنَ الْعَجْزِ وَالْكَسَلِ، وَأَعُوذُ بِكَ مِنَ الْجُبْنِ وَالْبُخْلِ، وَأَعُوذُ بِكَ مِنْ غَلَبَةِ الدَّيْنِ وَقَهْرِ الرِّجَالِ", "O Allah, I seek refuge in You from worry, grief, laziness, and debt...", "الدليل: علّمه النبي ﷺ لأبي أمامة رضي الله عنه فأذهب الله همه وقضى دينه (أبو داود).", "Removes grief and helps pay off debt (Abu Dawud).", 1)
    )

    // 4. COMPLETE 28 Authentic Evening Adhkar (أذكار المساء كاملة — 28 ذكراً من حصن المسلم)
    val eveningAdhkar: List<TasbeehItem> = listOf(
        TasbeehItem("1. آية الكرسي", "1. Ayat al-Kursi", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", "Ayat al-Kursi (2:255)", "الدليل: من قالها حين يمسي أُجير من الجن حتى يصبح (الحاكم).", "Protects from Jinn until morning.", 1),
        TasbeehItem("2. سورة الإخلاص", "2. Surah Al-Ikhlas", "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Surah Al-Ikhlas (3x)", "الدليل: من قرأها مع المعوذتين ثلاثاً حين يمسي كفته من كل شيء (أبو داود والترمذي).", "Suffices against every harm (3x).", 3),
        TasbeehItem("3. سورة الفلق", "3. Surah Al-Falaq", "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "Surah Al-Falaq (3x)", "الدليل: تحصين للمسلم في المساء (أبو داود والترمذي).", "Protection from evil of the night (3x).", 3),
        TasbeehItem("4. سورة الناس", "4. Surah An-Nas", "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ", "Surah An-Nas (3x)", "الدليل: تحصين من وساوس الشياطين (أبو داود والترمذي).", "Protection from whispers of Shaytan (3x).", 3),
        TasbeehItem("5. أمسينا وأمسى الملك لله", "5. Amsayna wa Amsal-Mulk", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ", "We have reached the evening and unto Allah belongs all sovereignty...", "الدليل: رواه مسلم.", "Narrated by Sahih Muslim.", 1),
        TasbeehItem("6. اللهم بك أمسينا", "6. Allahumma Bika Amsayna", "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ وَإِلَيْكَ الْمَصِيرُ", "O Allah, by Your leave we have reached the evening...", "الدليل: رواه الترمذي وصححه الألباني.", "Narrated by At-Tirmidhi.", 1),
        TasbeehItem("7. سيد الاستغفار", "7. Sayyidul Istighfar", "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ", "O Allah, You are my Lord, none has the right to be worshipped except You...", "الدليل: من قالها موقناً بها حين يمسي فمات من ليلته دخل الجنة (البخاري).", "Entering Paradise if said with conviction (Bukhari).", 1),
        TasbeehItem("8. اللهم إني أمسيت أشهدك", "8. Witnessing Oneness", "اللَّهُمَّ إِنِّي أَمْسَيْتُ أُشْهِدُكَ، وَأُشْهِدُ حَمَلَةَ عَرْشِكَ، وَمَلَائِكَتَكَ، وَجَمِيعَ خَلْقِكَ، أَنَّكَ أَنْتَ اللَّهُ لَا إِلَهَ إِلَّا أَنْتَ وَحْدَكَ لَا شَرِيكَ لَكَ، وَأَنَّ مُحَمَّدًا عَبْدُكَ وَرَسُولُكَ", "O Allah, I have reached the evening calling You to witness...", "الدليل: من قالها أربع مرات حين يمسي أعتقه الله من النار (أبو داود).", "Saying it 4 times frees one from the Fire (Abu Dawud).", 4),
        TasbeehItem("9. اللهم ما أمسى بي من نعمة", "9. Gratitude for Evening Blessings", "اللَّهُمَّ مَا أَمْسَى بِي مِنْ نِعْمَةٍ أَوْ بِأَحَدٍ مِنْ خَلْقِكَ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ", "O Allah, whatever blessing I or any of Your creation have received this evening is from You alone...", "الدليل: من قالها حين يمسي فقد أدّى شكر ليلته (أبو داود).", "Fulfills the gratitude of the entire night (Abu Dawud).", 1),
        TasbeehItem("10. اللهم عافني في بدني", "10. Dua for Health & Refuge", "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْكُفْرِ وَالْفَقْرِ، وَأَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، لَا إِلَهَ إِلَّا أَنْتَ", "O Allah, grant my body, hearing, and sight health (3x).", "الدليل: كان النبي ﷺ يقولها ثلاثاً حين يمسي (أبو داود).", "Recited 3 times in the evening (Abu Dawud).", 3),
        TasbeehItem("11. حسبي الله لا إله إلا هو", "11. HasbiyAllahu", "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ", "Allah is sufficient for me; on Him I rely (7x).", "الدليل: من قالها سبعاً حين يمسي كفاه الله ما أهمه من أمر الدنيا والآخرة (أبو داود).", "Suffices for all worldly and hereafter concerns (7x).", 7),
        TasbeehItem("12. اللهم إني أسألك العفو والعافية", "12. Dua for Pardon & Well-being", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي، وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي", "O Allah, I ask You for pardon and well-being...", "الدليل: رواه أبو داود وابن ماجه.", "The Prophet ﷺ never left this dua evening or morning.", 1),
        TasbeehItem("13. اللهم عالم الغيب والشهادة", "13. Knower of the Unseen", "اللَّهُمَّ عَالِمَ الْغَيْبِ وَالشَّهَادَةِ فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ، رَبَّ كُلِّ شَيْءٍ وَمَلِيكَهُ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَعُوذُ بِكَ مِنْ شَرِّ نَفْسِي، وَمِنْ شَرِّ الشَّيْطَانِ وَشِرْكِهِ، وَأَنْ أَقْتَرِفَ عَلَى نَفْسِي سُوءًا، أَوْ أَجُرَّهُ إِلَى مُسْلِمٍ", "O Allah, Knower of the unseen and the seen...", "الدليل: رواه الترمذي وأبو داود.", "Protection from evil of self and Shaytan.", 1),
        TasbeehItem("14. بسم الله الذي لا يضر مع اسمه شيء", "14. Bismillah Protection", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", "In the name of Allah, with whose name nothing can cause harm (3x).", "الدليل: لم يضره شيء حتى يصبح (أبو داود والترمذي).", "Nothing will harm you until morning (3x).", 3),
        TasbeehItem("15. رضيت بالله رباً", "15. Radeetu Billahi", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا", "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad ﷺ as Prophet (3x).", "الدليل: كان حقاً على الله أن يرضيه يوم القيامة (أبو داود).", "Allah promises to please them on Judgment Day (3x).", 3),
        TasbeehItem("16. يا حي يا قيوم برحمتك أستغيث", "16. Ya Hayyu Ya Qayyum", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ", "O Ever-Living, O Sustainer, rectify all my affairs...", "الدليل: رواه الحاكم وصححه الألباني.", "Advised by the Prophet ﷺ to Fatimah.", 1),
        TasbeehItem("17. أمسينا وأمسى الملك لله رب العالمين", "17. Asking for Goodness of the Night", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ رَبِّ الْعَالَمِينَ، اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ هَذِهِ اللَّيْلَةِ: فَتْحَهَا، وَنَصْرَهَا، وَنُورَهَا، وَبَرَكَتَهَا، وَهُدَاهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِيهَا وَشَرِّ مَا بَعْدَهَا", "O Allah, I ask You for the goodness of this night: its light, blessing, and guidance...", "الدليل: رواه أبو داود.", "Narrated by Abu Dawud.", 1),
        TasbeehItem("18. أمسينا على فطرة الإسلام", "18. Upon the Fitrah of Islam", "أَمْسَيْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ ﷺ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ", "We have reached the evening upon the natural religion of Islam...", "الدليل: رواه أحمد وصححه الألباني.", "Narrated by Ahmad.", 1),
        TasbeehItem("19. أعوذ بكلمات الله التامات", "19. Refuge in Allah's Perfect Words", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", "I seek refuge in the perfect words of Allah from the evil of what He created (3x).", "الدليل: من قالها حين يمسي ثلاثاً لم تضره حمة تلك الليلة (رواه مسلم).", "Protects against all harm that night (Sahih Muslim).", 3),
        TasbeehItem("20. سبحان الله وبحمده (100 مرة)", "20. SubhanAllahi wa Bihamdihi (100x)", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory and praise be to Allah (100 times).", "الدليل: رواه مسلم.", "Unmatched reward on the Day of Judgment (Sahih Muslim).", 100),
        TasbeehItem("21. لا إله إلا الله وحده لا شريك له (10 مرات)", "21. Tahlil (10x)", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "None has the right to be worshipped but Allah alone (10x).", "الدليل: متفق عليه.", "Reward equal to freeing 4 slaves.", 10),
        TasbeehItem("22. لا إله إلا الله وحده لا شريك له (100 مرة)", "22. Tahlil (100x)", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "None has the right to be worshipped but Allah alone (100x).", "الدليل: حرز من الشيطان ومئة حسنة (متفق عليه).", "Protection from Shaytan + 100 good deeds.", 100),
        TasbeehItem("23. سبحان الله وبحمده عدد خلقه", "23. Praise by Number of Creation", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ: عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ", "Glory and praise be to Allah by the number of His creation... (3x).", "الدليل: رواه مسلم.", "Narrated by Sahih Muslim.", 3),
        TasbeehItem("24. أستغفر الله وأتوب إليه (100 مرة)", "24. Istighfar (100x)", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", "I seek Allah's forgiveness and repent to Him (100x).", "الدليل: البخاري ومسلم.", "Sunnah of the Prophet ﷺ daily.", 100),
        TasbeehItem("25. الصلاة على النبي ﷺ (10 مرات)", "25. Salawat on the Prophet (10x)", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "O Allah, send peace and blessings upon our Prophet Muhammad (10x).", "الدليل: من صلى عليّ حين يمسي عشراً أدركته شفاعتي يوم القيامة (الطبراني).", "Earns the Prophet's ﷺ intercession.", 10),
        TasbeehItem("26. اللهم إنا نعوذ بك من أن نشرك بك", "26. Protection from Shirk", "اللَّهُمَّ إِنَّا نَعُوذُ بِكَ مِنْ أَنْ نُشْرِكَ بِكَ شَيْئًا نَعْلَمُهُ، وَنَسْتَغْفِرُكَ لِمَا لَا نَعْلَمُهُ", "O Allah, we seek refuge in You from associating anything with You knowingly (3x).", "الدليل: رواه أحمد.", "Protection from hidden and apparent Shirk (3x).", 3),
        TasbeehItem("27. اللهم إني أعوذ بك من الهم والحزن", "27. Relief from Worry & Debt", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَأَعُوذُ بِكَ مِنَ الْعَجْزِ وَالْكَسَلِ، وَأَعُوذُ بِكَ مِنَ الْجُبْنِ وَالْبُخْلِ، وَأَعُوذُ بِكَ مِنْ غَلَبَةِ الدَّيْنِ وَقَهْرِ الرِّجَالِ", "O Allah, I seek refuge in You from worry, grief, laziness, and debt...", "الدليل: رواه أبو داود.", "Removes grief and helps pay off debt.", 1),
        TasbeehItem("28. يا رب لك الحمد كما ينبغي لجلال وجهك", "28. Praise Befitting Allah's Majesty", "يَا رَبِّ لَكَ الْحَمْدُ كَمَا يَنْبَغِي لِجَلَالِ وَجْهِكَ وَلِعَظِيمِ سُلْطَانِكَ", "O Lord, to You belongs all praise as befits the majesty of Your countenance and the greatness of Your sovereignty.", "الدليل: دعاء عظيم الثواب في حمد الله تعالى (ابن ماجه).", "Immense reward in praising Allah.", 3)
    )

    // 5. COMPLETE 12 Sleep Adhkar (أذكار النوم كاملة — 12 ذكراً مع الدلائل)
    val sleepAdhkar: List<TasbeehItem> = listOf(
        TasbeehItem("1. آية الكرسي", "1. Ayat al-Kursi", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", "Ayat al-Kursi (2:255)", "الدليل: قال ﷺ: «لن يزال عليك من الله حافظ ولا يقربك شيطان حتى تصبح» (البخاري).", "A guardian from Allah remains over you until morning (Bukhari).", 1),
        TasbeehItem("2. آخر آيتين من سورة البقرة", "2. Last 2 Verses of Al-Baqarah", "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ ... (الآيتان 285-286 من سورة البقرة)", "Last two verses of Surah Al-Baqarah (2:285-286)", "الدليل: قال ﷺ: «من قرأ بالآيتين من آخر سورة البقرة في ليلة كفتاه» (متفق عليه).", "Suffices against all harm at night (Bukhari & Muslim).", 1),
        TasbeehItem("3. النفث بالمعوذات ثلاثاً", "3. Al-Ikhlas, Falaq & Nas (3x)", "يجمع كفيه وينفث فيهما ويقرأ الإخلاص والفلق والناس ثم يمسح بهما ما استطاع من جسده (3 مرات)", "Cup hands, blow gently, recite Al-Ikhlas, Al-Falaq & An-Nas, wipe over body (3x)", "الدليل: كان النبي ﷺ يفعل ذلك كل ليلة عند النوم (رواه البخاري).", "Nightly Sunnah of the Prophet ﷺ for protection (Bukhari).", 3),
        TasbeehItem("4. باسمك ربي وضعت جنبي", "4. Bismika Rabbi Wada'tu Janbi", "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ", "In Your name my Lord I lie down, and in Your name I rise...", "الدليل: متفق عليه.", "Bukhari & Muslim.", 1),
        TasbeehItem("5. اللهم إنك خلقت نفسي", "5. O Allah You Created My Soul", "اللَّهُمَّ إِنَّكَ خَلَقْتَ نَفْسِي وَأَنْتَ تَوَفَّاهَا، لَكَ مَمَاتُهَا وَمَحْيَاهَا، إِنْ أَحْيَيْتَهَا فَاحْفَظْهَا، وَإِنْ أَمَتَّهَا فَاغْفِرْ لَهَا، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ", "O Allah, You created my soul and You take it back...", "الدليل: رواه مسلم.", "Sahih Muslim.", 1),
        TasbeehItem("6. اللهم قني عذابك يوم تبعث عبادك", "6. Protect Me on Resurrection Day", "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ", "O Allah, protect me from Your punishment on the day You resurrect Your servants (3x).", "الدليل: كان النبي ﷺ يضع يده اليمنى تحت خده ويقولها ثلاثاً (أبو داود).", "Recited 3 times with right hand under cheek (Abu Dawud).", 3),
        TasbeehItem("7. باسمك اللهم أموت وأحيا", "7. Bismika Allahumma Amutu wa Ahya", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا", "In Your name O Allah, I die and I live.", "الدليل: رواه البخاري.", "Sahih Bukhari.", 1),
        TasbeehItem("8. سبحان الله (33 مرة)", "8. SubhanAllah (33x)", "سُبْحَانَ اللَّهِ", "SubhanAllah (33 times).", "الدليل: علّمه النبي ﷺ لفاطمة وعلي وقال: «ذلك خير لكما من خادم» (متفق عليه).", "Better than a servant (Bukhari & Muslim).", 33),
        TasbeehItem("9. الحمد لله (33 مرة)", "9. Alhamdulillah (33x)", "الْحَمْدُ لِلَّهِ", "Alhamdulillah (33 times).", "الدليل: متفق عليه.", "Bukhari & Muslim.", 33),
        TasbeehItem("10. الله أكبر (34 مرة)", "10. Allahu Akbar (34x)", "اللَّهُ أَكْبَرُ", "Allahu Akbar (34 times).", "الدليل: متفق عليه.", "Bukhari & Muslim.", 34),
        TasbeehItem("11. الحمد لله الذي أطعمنا وسقانا", "11. Praise for Food & Shelter", "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا، وَكَفَانَا، وَآوَانَا، فَكَمْ مِمَّنْ لَا كَافِيَ لَهُ وَلَا مُؤْوِيَ", "All praise is for Allah who fed us, gave us drink, sufficed us, and sheltered us.", "الدليل: رواه مسلم.", "Sahih Muslim.", 1),
        TasbeehItem("12. اللهم أسلمت نفسي إليك", "12. Submitting Myself to You", "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ", "O Allah, I submit myself to You and entrust my affairs to You...", "الدليل: قال النبي ﷺ: «فإن متّ من ليلتك متّ على الفطرة» (متفق عليه).", "If you pass away that night, you pass upon the pure Fitrah (Bukhari & Muslim).", 1)
    )

    // 6. COMPLETE 5 Waking Up Adhkar (أذكار الاستيقاظ كاملة — 5 أذكار)
    val wakingAdhkar: List<TasbeehItem> = listOf(
        TasbeehItem("1. الحمد لله الذي أحيانا", "1. Praise Upon Waking", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ", "All praise is for Allah who gave us life after having taken it from us and unto Him is the resurrection.", "الدليل: كان النبي ﷺ يقولها فور استيقاظه من النوم (البخاري).", "Recited by the Prophet ﷺ upon waking (Bukhari).", 1),
        TasbeehItem("2. الحمد لله الذي عافاني في جسدي", "2. Gratitude for Health", "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ", "All praise is for Allah who restored my health, returned my soul, and permitted me to remember Him.", "الدليل: رواه الترمذي.", "Narrated by At-Tirmidhi.", 1),
        TasbeehItem("3. دعاء الاستيقاظ ليلاً (إجابة الدعاء)", "3. Waking at Night Dua", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، الْحَمْدُ لِلَّهِ، وَسُبْحَانَ اللَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، اللَّهُمَّ اغْفِرْ لِي", "None is worthy of worship except Allah alone... O Allah forgive me.", "الدليل: من تعارّ من الليل فقالها ثم دعا استُجيب له (البخاري).", "Whoever says this upon waking at night and supplicates will be answered (Bukhari).", 1),
        TasbeehItem("4. آيات آخر سورة آل عمران", "4. Last Verses of Aal-Imran", "إِنَّ فِي خَلْقِ السَّمَاوَاتِ وَالْأَرْضِ وَاخْتِلَافِ اللَّيْلِ وَالنَّهَارِ لَآيَاتٍ لِّأُولِي الْأَلْبَابِ ... (آخر عشر آيات من سورة آل عمران)", "Recite the last verses of Surah Aal-Imran (3:190-200).", "الدليل: كان النبي ﷺ يمسح النوم عن وجهه ويقرؤها عند استيقاظه (متفق عليه).", "Sunnah of the Prophet ﷺ upon waking (Bukhari & Muslim).", 1),
        TasbeehItem("5. اللهم بك أصبحنا وبك نحيا", "5. Starting the Day with Allah", "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ هَذَا الْيَوْمِ وَبَرَكَتَهُ وَهُدَاهُ، وَأَعُوذُ بِكَ مِنْ شَرِّهِ", "O Allah, I ask You for the goodness, blessing, and guidance of this day.", "الدليل: طلب البركة والهداية في بداية اليوم.", "Seeking blessing and guidance at the start of the day.", 1)
    )

    // 7. Simple Everyday Hisn Al-Muslim Adhkar with COMPLETE Prophetic Hadith, Narrator & Source
    val hisnSimpleAdhkar: List<TasbeehItem> = listOf(
        TasbeehItem("قبل الطعام", "Before Eating", "بِسْمِ اللَّهِ", "Bismillah (In the name of Allah)",
            "الدليل: عن عائشة رضي الله عنها أن رسول الله ﷺ قال: «إذا أكل أحدكم فليذكر اسم الله تعالى، فإن نسي أن يذكر اسم الله تعالى في أوله فليقل: بسم الله أوله وآخره» (رواه أبو داود والترمذي وصححه الألباني).",
            "Narrated by Aisha (RA): Say Bismillah before eating (Abu Dawud & Tirmidhi).", 1),
        TasbeehItem("بعد الطعام", "After Eating", "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ", "Praise be to Allah Who fed me this.",
            "الدليل: عن معاذ بن أنس رضي الله عنه قال: قال رسول الله ﷺ: «من أكل طعاماً فقال: الحمد لله الذي أطعمني هذا ورزقنيه من غير حول مني ولا قوة، غُفر له ما تقدم من ذنبه» (رواه أبو داود والترمذي وحسّنه الألباني).",
            "Narrated by Mu'adh ibn Anas (RA): Forgives past sins (Abu Dawud & Tirmidhi).", 1),
        TasbeehItem("دخول الخلاء", "Entering Restroom", "بِسْمِ اللَّهِ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ", "In the name of Allah, O Allah I seek refuge in You from evil.",
            "الدليل: عن أنس بن مالك رضي الله عنه قال: كان النبي ﷺ إذا دخل الخلاء قال: «اللهم إني أعوذ بك من الخبث والخبائث» (متفق عليه: رواه البخاري ومسلم)، وزاد الترمذي التسمية في أوله.",
            "Narrated by Anas ibn Malik (RA) (Sahih al-Bukhari & Sahih Muslim).", 1),
        TasbeehItem("الخروج من الخلاء", "Leaving Restroom", "غُفْرَانَكَ", "Ghufranak (I seek Your forgiveness)",
            "الدليل: عن عائشة رضي الله عنها قالت: «كان النبي ﷺ إذا خرج من الغائط قال: غفرانك» (رواه أبو داود والترمذي وابن ماجه وصححه الألباني).",
            "Narrated by Aisha (RA) (Abu Dawud, Tirmidhi & Ibn Majah).", 1),
        TasbeehItem("دخول المنزل", "Entering Home", "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا", "In Allah's name we enter and leave.",
            "الدليل: عن جابر بن عبد الله رضي الله عنهما أنه سمع النبي ﷺ يقول: «إذا دخل الرجل بيته فذكر الله عند دخوله وعند طعامه، قال الشيطان: لا مبيت لكم ولا عشاء» (رواه مسلم)، وذكر الصيغة أبو داود عن أبي مالك الأشعري.",
            "Narrated by Jabir (RA) in Sahih Muslim & Abu Dawud.", 1),
        TasbeehItem("الخروج من المنزل", "Leaving Home", "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "In Allah's name, I trust in Allah.",
            "الدليل: عن أنس بن مالك رضي الله عنه أن النبي ﷺ قال: «إذا خرج الرجل من بيته فقال: بسم الله توكلت على الله لا حول ولا قوة إلا بالله، يُقال حينئذ: هُديتَ وكُفيتَ ووُقيتَ، فتتنحى له الشياطين» (رواه أبو داود والترمذي وصححه الألباني).",
            "Narrated by Anas ibn Malik (RA) (Abu Dawud & Tirmidhi).", 1),
        TasbeehItem("دخول المسجد", "Entering Mosque", "بِسْمِ اللَّهِ وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "O Allah open for me the gates of Your mercy.",
            "الدليل: عن أبي حميد أو أبي أسيد رضي الله عنهما قال: قال رسول الله ﷺ: «إذا دخل أحدكم المسجد فليقل: اللهم افتح لي أبواب رحمتك» (رواه مسلم).",
            "Narrated by Abu Humayd (RA) (Sahih Muslim).", 1),
        TasbeehItem("الخروج من المسجد", "Leaving Mosque", "بِسْمِ اللَّهِ وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ", "O Allah I ask You from Your bounty.",
            "الدليل: عن أبي حميد أو أبي أسيد رضي الله عنهما عن النبي ﷺ: «وإذا خرج فليقل: اللهم إني أسألك من فضلك» (رواه مسلم).",
            "Narrated by Abu Humayd (RA) (Sahih Muslim).", 1),
        TasbeehItem("ركوب السيارة أو السفر", "Travel / Riding", "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ", "Glory to Him Who subjected this to us.",
            "الدليل: عن عبد الله بن عمر رضي الله عنهما أن رسول الله ﷺ كان إذا استوى على بعيره خارجاً إلى سفر كبّر ثلاثاً ثم قال: «سبحان الذي سخّر لنا هذا...» (رواه مسلم).",
            "Narrated by Ibn Umar (RA) (Sahih Muslim).", 1),
        TasbeehItem("عند العطاس", "When Sneezing", "الْحَمْدُ لِلَّهِ (ويرد أخوه: يَرْحَمُكَ اللَّهُ، فيقول: يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ)", "Alhamdulillah (Reply: YarhamukAllah).",
            "الدليل: عن أبي هريرة رضي الله عنه عن النبي ﷺ قال: «إذا عطس أحدكم فليقل: الحمد لله، وليقل له أخوه أو صاحبه: يرحمك الله، فإذا قال له يرحمك الله فليقل: يهديكم الله ويصلح بالكم» (رواه البخاري).",
            "Narrated by Abu Hurairah (RA) (Sahih al-Bukhari).", 1),
        TasbeehItem("عند نزول المطر", "When It Rains", "اللَّهُمَّ صَيِّبًا نَافِعًا", "O Allah, make it a beneficial rain.",
            "الدليل: عن عائشة رضي الله عنها أن رسول الله ﷺ كان إذا رأى المطر قال: «اللهم صيّباً نافعاً» (رواه البخاري).",
            "Narrated by Aisha (RA) (Sahih al-Bukhari).", 1),
        TasbeehItem("عند الغضب", "When Angry", "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ", "I seek refuge in Allah from Shaytan.",
            "الدليل: عن سليمان بن صرد رضي الله عنه قال: استبّ رجلان عند النبي ﷺ فاحمرّ وجه أحدهما، فقال النبي ﷺ: «إني لأعلم كلمة لو قالها لذهب عنه ما يجد، لو قال: أعوذ بالله من الشيطان الرجيم» (متفق عليه: البخاري ومسلم).",
            "Narrated by Sulayman ibn Surad (RA) (Bukhari & Muslim).", 1),
        TasbeehItem("تسهيل المذاكرة والصعب", "When Facing Difficulty", "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا", "O Allah, nothing is easy except what You make easy.",
            "الدليل: عن أنس بن مالك رضي الله عنه أن رسول الله ﷺ قال: «اللهم لا سهل إلا ما جعلته سهلاً، وأنت تجعل الحزن إذا شئت سهلاً» (رواه ابن حبان وصححه الألباني في السلسلة الصحيحة).",
            "Narrated by Anas ibn Malik (RA) (Sahih Ibn Hibban).", 1),
        TasbeehItem("عند لبس الثوب", "Wearing Clothes", "الْحَمْدُ لِلَّهِ الَّذِي كَسَانِي هَذَا الثَّوْبَ وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ", "Praise be to Allah Who clothed me with this.",
            "الدليل: عن معاذ بن أنس رضي الله عنه أن رسول الله ﷺ قال: «ومن لبس ثوباً فقال: الحمد لله الذي كساني هذا ورزقنيه من غير حول مني ولا قوة، غُفر له ما تقدم من ذنبه» (رواه أبو داود والترمذي وحسّنه الألباني).",
            "Narrated by Mu'adh ibn Anas (RA) (Abu Dawud & Tirmidhi).", 1),
        TasbeehItem("بعد سماع الأذان", "After Hearing Adhan", "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ", "O Allah, Lord of this perfect call...",
            "الدليل: عن جابر بن عبد الله رضي الله عنهما أن رسول الله ﷺ قال: «من قال حين يسمع النداء: اللهم رب هذه الدعوة التامة والصلاة القائمة آت محمداً الوسيلة والفضيلة وابعثه مقاماً محموداً الذي وعدته، حلّت له شفاعتي يوم القيامة» (رواه البخاري).",
            "Narrated by Jabir ibn Abdullah (RA) (Sahih al-Bukhari).", 1),
        TasbeehItem("دعاء الوالدين", "Dua for Parents", "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا", "My Lord, have mercy upon my parents.",
            "الدليل: قول الله تعالى في سورة الإسراء (آية 24): ﴿وَقُل رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا﴾، وعن أبي هريرة رضي الله عنه قال النبي ﷺ: «إذا مات الإنسان انقطع عمله إلا من ثلاث... أو ولد صالح يدعو له» (رواه مسلم).",
            "Quran (17:24) & Sahih Muslim (narrated by Abu Hurairah RA).", 1)
    )

    // 8. Post-Prayer Adhkar for Standalone Adhkar Tab with COMPLETE Hadith Evidence, Narrator & Source
    private val postPrayerEvidencesAr = listOf(
        "الدليل: عن ثوبان رضي الله عنه قال: «كان رسول الله ﷺ إذا انصرف من صلاته استغفر ثلاثاً، وقال: اللهم أنت السلام ومنك السلام تباركت يا ذا الجلال والإكرام» (رواه مسلم).",
        "الدليل: عن ثوبان رضي الله عنه في صحيح مسلم: كان النبي ﷺ يقولها فور انصرافه من الصلاة بعد الاستغفار ثلاثاً.",
        "الدليل: عن المغيرة بن شعبة رضي الله عنه أن رسول الله ﷺ كان يقول في دبر كل صلاة مكتوبة: «لا إله إلا الله وحده لا شريك له...» (متفق عليه: رواه البخاري ومسلم).",
        "الدليل: عن عبد الله بن الزبير رضي الله عنهما أنه كان يهلّل بهن دبر كل صلاة ويقول: «كان رسول الله ﷺ يهلّل بهن دبر كل صلاة» (رواه مسلم).",
        "الدليل: عن أبي هريرة رضي الله عنه عن رسول الله ﷺ قال: «من سبّح الله في دبر كل صلاة ثلاثاً وثلاثين، وحمد الله ثلاثاً وثلاثين، وكبّر الله ثلاثاً وثلاثين، فتلك تسعة وتسعون، وقال تمام المائة: لا إله إلا الله وحده لا شريك له... غُفرت خطاياه وإن كانت مثل زبد البحر» (رواه مسلم).",
        "الدليل: عن أبي هريرة رضي الله عنه في صحيح مسلم (حديث التسبيح والتحميد والتكبير 33 مرة دبر كل صلاة لمغفرة الخطايا).",
        "الدليل: عن أبي هريرة رضي الله عنه في صحيح مسلم (تمام التسبيح 33 والتحميد 33 والتكبير 33 دبر كل صلاة).",
        "الدليل: عن أبي هريرة رضي الله عنه في صحيح مسلم: «وقال تمام المائة: لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، غُفرت خطاياه وإن كانت مثل زبد البحر».",
        "الدليل: عن أبي أمامة الباهلي رضي الله عنه قال: قال رسول الله ﷺ: «من قرأ آية الكرسي في دبر كل صلاة مكتوبة لم يمنعه من دخول الجنة إلا أن يموت» (رواه النسائي في السنن الكبرى وصححه الألباني).",
        "الدليل: عن عقبة بن عامر رضي الله عنه قال: «أمرني رسول الله ﷺ أن أقرأ بالمعوذات دبر كل صلاة» (رواه أبو داود والترمذي والنسائي وصححه الألباني).",
        "الدليل: عن عقبة بن عامر رضي الله عنه: أمر النبي ﷺ بقراءة المعوذات (الإخلاص والفلق والناس) دبر كل صلاة (رواه أبو داود والنسائي).",
        "الدليل: عن عقبة بن عامر رضي الله عنه: قراءة سورة الناس مع الإخلاص والفلق دبر كل صلاة مكتوبة (رواه أبو داود والنسائي).",
        "الدليل: عن معاذ بن جبل رضي الله عنه أن رسول الله ﷺ أخذ بيده وقال: «يا معاذ والله إني لأحبك، أوصيك يا معاذ لا تدعنّ في دبر كل صلاة تقول: اللهم أعني على ذكرك وشكرك وحسن عبادتك» (رواه أبو داود والنسائي وصححه الألباني).",
        "الدليل: عن أم سلمة رضي الله عنها أن النبي ﷺ كان يقول إذا صلى الصبح حين يسلّم: «اللهم إني أسألك علماً نافعاً ورزقاً طيباً وعملاً متقبلاً» (رواه ابن ماجه وأحمد وصححه الألباني)."
    )

    val postPrayerAdhkarTasbeeh: List<TasbeehItem> = postPrayerAdhkar.mapIndexed { idx, d ->
        TasbeehItem(
            titleAr = "${idx + 1}. " + d.arText.take(32) + if (d.arText.length > 32) "..." else "",
            titleEn = "${idx + 1}. " + d.enText.take(32),
            textAr = d.arText,
            textEn = d.enText,
            fadlAr = postPrayerEvidencesAr.getOrElse(idx) { "ثابت عن النبي ﷺ في الصحيحين وسنن الحديث دبر كل صلاة مكتوبة." },
            fadlEn = "Authentic Sunnah Dhikr narrated in Sahih Muslim / Bukhari after obligatory prayers.",
            target = d.targetCount
        )
    }

    // 9. Daily Wird of Salawat on Prophet Muhammad ﷺ (100x Daily Wird!)
    val salawatWird: List<TasbeehItem> = listOf(
        TasbeehItem(
            "ورد الصلاة على النبي ﷺ (100 مرة)",
            "Daily Salawat Wird (100x)",
            "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            "O Allah, send peace, salutations, and blessings upon our Prophet Muhammad ﷺ",
            "الدليل: عن أبي هريرة رضي الله عنه أن رسول الله ﷺ قال: «من صلّى عليّ واحدة صلّى الله عليه عشراً» (رواه مسلم)، وعن أُبي بن كعب رضي الله عنه قال للنبي ﷺ: أجعل لك صلاتي كلها؟ قال: «إذاً تُكفى همّك ويُغفر لك ذنبك» (رواه الترمذي وحسّنه الألباني).",
            "Narrated by Abu Hurairah (RA): Whoever sends blessings upon me once, Allah sends ten upon him (Sahih Muslim).",
            100
        ),
        TasbeehItem(
            "الصلاة الإبراهيمية الكاملة",
            "Complete Ibrahimiyyah Salawat",
            "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
            "Complete Ibrahimiyyah Salawat upon Prophet Muhammad ﷺ and his family.",
            "الدليل: عن كعب بن عجرة رضي الله عنه قال: سألنا رسول الله ﷺ كيف الصلاة عليك؟ فقال: «قولوا: اللهم صلّ على محمد وعلى آل محمد كما صليت على إبراهيم...» (متفق عليه: رواه البخاري ومسلم).",
            "Narrated by Ka'b ibn Ujrah (RA) (Sahih al-Bukhari & Sahih Muslim).",
            10
        ),
        TasbeehItem(
            "الصلاة على النبي ﷺ (أقرب الناس مجلساً)",
            "Closest to the Prophet ﷺ on Judgment Day",
            "صَلَّى اللَّهُ عَلَى مُحَمَّدٍ وَسَلَّمَ",
            "May Allah send peace and blessings upon Muhammad ﷺ",
            "الدليل: عن عبد الله بن مسعود رضي الله عنه أن رسول الله ﷺ قال: «أولى الناس بي يوم القيامة أكثرهم عليّ صلاة» (رواه الترمذي وحسّنه الألباني).",
            "Narrated by Abdullah ibn Mas'ud (RA): The closest to me on Judgment Day are those who send the most Salawat upon me (Tirmidhi).",
            100
        ),
        TasbeehItem(
            "ورد الصلاة على النبي يوم الجمعة",
            "Friday Salawat Wird",
            "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ",
            "O Allah, send peace and blessings upon our Prophet Muhammad, his family, and companions.",
            "الدليل: عن أوس بن أوس رضي الله عنه قال: قال رسول الله ﷺ: «إن من أفضل أيامكم يوم الجمعة، فأكثروا عليّ من الصلاة فيه، فإن صلاتكم معروضة عليّ» (رواه أبو داود والنسائي وابن ماجه وصححه الألباني).",
            "Narrated by Aws ibn Aws (RA): Increase Salawat upon me on Friday, for your Salawat are presented to me (Abu Dawud & Nasa'i).",
            100
        )
    )

    // Organized Chapters of Hisn Al-Muslim (أقسام حصن المسلم المنظمة)
    data class HisnChapterDef(
        val id: Int,
        val emoji: String,
        val titleAr: String,
        val titleEn: String,
        val subtitleAr: String,
        val subtitleEn: String,
        val items: List<TasbeehItem>
    )

    val hisnChapters: List<HisnChapterDef> = listOf(
        HisnChapterDef(
            id = 101,
            emoji = "🚗",
            titleAr = "أذكار ركوب الدابة والسفر",
            titleEn = "Riding & Travel",
            subtitleAr = "دعاء ركوب السيارة والدابة ودعاء السفر والرجوع",
            subtitleEn = "Mounting a vehicle & traveling",
            items = listOf(
                hisnSimpleAdhkar[8], // ركوب السيارة أو السفر
                TasbeehItem(
                    "دعاء السفر الكامل",
                    "Complete Travel Dua",
                    "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ، اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ",
                    "Allah is the Greatest (3x)... O Allah, we ask You for righteousness and piety in this journey.",
                    "الدليل: عن عبد الله بن عمر رضي الله عنهما أن رسول الله ﷺ كان يقوله إذا استوى على بعيره خارجاً إلى سفر (رواه مسلم).",
                    "Narrated by Ibn Umar (RA) (Sahih Muslim).",
                    1
                ),
                TasbeehItem(
                    "دعاء الرجوع من السفر",
                    "Returning from Travel",
                    "آيِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ",
                    "Returning, repenting, worshipping, and praising our Lord.",
                    "الدليل: عن ابن عمر رضي الله عنهما أن النبي ﷺ كان إذا قفل من غزو أو حج أو عمرة قال: «آيبون تائبون عابدون لربنا حامدون» (متفق عليه: البخاري ومسلم).",
                    "Narrated by Ibn Umar (RA) (Sahih al-Bukhari & Muslim).",
                    1
                )
            )
        ),
        HisnChapterDef(
            id = 102,
            emoji = "🌧️",
            titleAr = "أذكار المطر والرياح والرعد",
            titleEn = "Rain, Wind & Thunder",
            subtitleAr = "دعاء نزول المطر وبعده وهبوب الريح وسماع الرعد",
            subtitleEn = "Duas for rain, wind, and thunder",
            items = listOf(
                hisnSimpleAdhkar[10], // عند نزول المطر
                TasbeehItem(
                    "الذكر بعد نزول المطر",
                    "After Rain",
                    "مُطِرْنَا بِفَضْلِ اللَّهِ وَرَحْمَتِهِ",
                    "We have been given rain by the grace and mercy of Allah.",
                    "الدليل: عن زيد بن خالد الجهني رضي الله عنه قال النبي ﷺ: «فأما من قال: مطرنا بفضل الله ورحمته فذلك مؤمن بي كافر بالكوكب» (متفق عليه: البخاري ومسلم).",
                    "Narrated by Zayd ibn Khalid (RA) (Bukhari & Muslim).",
                    1
                ),
                TasbeehItem(
                    "دعاء هبوب الريح",
                    "When Wind Blows",
                    "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا، وَخَيْرَ مَا فِيهَا، وَخَيْرَ مَا أُرْسِلَتْ بِهِ، وَأَعُوذُ بِكَ مِنْ شَرِّهَا، وَشَرِّ مَا فِيهَا، وَشَرِّ مَا أُرْسِلَتْ بِهِ",
                    "O Allah, I ask You for its good and seek refuge in You from its evil.",
                    "الدليل: عن عائشة رضي الله عنها قالت: كان النبي ﷺ إذا عصفت الريح قال هذا الدعاء (رواه مسلم).",
                    "Narrated by Aisha (RA) (Sahih Muslim).",
                    1
                ),
                TasbeehItem(
                    "دعاء سماع الرعد",
                    "When Hearing Thunder",
                    "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ",
                    "Glory be to Him Whom the thunder glorifies with His praise.",
                    "الدليل: عن عبد الله بن الزبير رضي الله عنهما أنه كان إذا سمع الرعد ترك الحديث وقالها (رواه مالك في الموطأ وصححه الألباني).",
                    "Narrated by Abdullah ibn al-Zubayr (RA) (Muwatta Malik).",
                    1
                )
            )
        ),
        HisnChapterDef(
            id = 103,
            emoji = "🕌",
            titleAr = "أذكار المسجد والأذان والوضوء",
            titleEn = "Mosque, Adhan & Wudu",
            subtitleAr = "دخول وخروج المسجد، بعد الأذان، والذكر بعد الوضوء",
            subtitleEn = "Entering/leaving mosque, Adhan & Wudu",
            items = listOf(
                hisnSimpleAdhkar[6],  // دخول المسجد
                hisnSimpleAdhkar[7],  // الخروج من المسجد
                hisnSimpleAdhkar[14], // بعد سماع الأذان
                TasbeehItem(
                    "الذكر بعد الفراغ من الوضوء",
                    "After Completing Wudu",
                    "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
                    "I bear witness there is no deity worthy of worship except Allah... O Allah make me among the repentant and purified.",
                    "الدليل: عن عمر بن الخطاب رضي الله عنه قال النبي ﷺ: «ما منكم من أحد يتوضأ فيسبغ الوضوء ثم يقول: أشهد أن لا إله إلا الله... إلا فُتحت له أبواب الجنة الثمانية يدخل من أيها شاء» (رواه مسلم والترمذي).",
                    "Narrated by Umar ibn al-Khattab (RA) (Sahih Muslim & Tirmidhi).",
                    1
                )
            )
        ),
        HisnChapterDef(
            id = 104,
            emoji = "🍽️",
            titleAr = "أذكار الطعام واللباس والمنزل",
            titleEn = "Food, Clothes & Home",
            subtitleAr = "قبل وبعد الطعام، دخول وخروج المنزل، ولبس الثوب",
            subtitleEn = "Eating, dressing, and entering/leaving home",
            items = listOf(
                hisnSimpleAdhkar[0],  // قبل الطعام
                hisnSimpleAdhkar[1],  // بعد الطعام
                hisnSimpleAdhkar[4],  // دخول المنزل
                hisnSimpleAdhkar[5],  // الخروج من المنزل
                hisnSimpleAdhkar[13]  // عند لبس الثوب
            )
        ),
        HisnChapterDef(
            id = 105,
            emoji = "🚪",
            titleAr = "أذكار دخول الخلاء والخروج منه",
            titleEn = "Entering & Leaving Restroom",
            subtitleAr = "التحصّن قبل الدخول والاستغفار عند الخروج",
            subtitleEn = "Duas before entering and after leaving",
            items = listOf(
                hisnSimpleAdhkar[2], // دخول الخلاء
                hisnSimpleAdhkar[3]  // الخروج من الخلاء
            )
        ),
        HisnChapterDef(
            id = 106,
            emoji = "🤲",
            titleAr = "أدعية الهم والكرب والغضب والصعاب",
            titleEn = "Distress, Anger & Difficulty",
            subtitleAr = "تسهيل الصعب والمذاكرة، تفريج الكرب، وعند الغضب",
            subtitleEn = "Ease in difficulty, relief from distress & anger",
            items = listOf(
                hisnSimpleAdhkar[12], // تسهيل المذاكرة والصعب
                hisnSimpleAdhkar[11], // عند الغضب
                TasbeehItem(
                    "دعاء تفريج الكرب",
                    "Dua for Relief from Distress",
                    "لَا إِلَهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ السَّمَاوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ",
                    "None has the right to be worshipped but Allah the Incomparably Great, the Most Forbearing.",
                    "الدليل: عن ابن عباس رضي الله عنهما أن رسول الله ﷺ كان يقول عند الكرب هذا الدعاء (متفق عليه: البخاري ومسلم).",
                    "Narrated by Ibn Abbas (RA) (Sahih al-Bukhari & Muslim).",
                    1
                ),
                TasbeehItem(
                    "دعاء يونس عليه السلام للهم والغم",
                    "Dua of Prophet Yunus (AS)",
                    "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
                    "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
                    "الدليل: عن سعد بن أبي وقاص رضي الله عنه قال النبي ﷺ: «دعوة ذي النون إذ دعا وهو في بطن الحوت: لا إله إلا أنت سبحانك إني كنت من الظالمين، فإنه لم يدعُ بها رجل مسلم في شيء قط إلا استجاب الله له» (رواه الترمذي وصححه الألباني).",
                    "Narrated by Sa'd ibn Abi Waqqas (RA) (Tirmidhi).",
                    1
                )
            )
        ),
        HisnChapterDef(
            id = 107,
            emoji = "🤍",
            titleAr = "أذكار العطاس والوالدين وعيادة المريض",
            titleEn = "Sneezing, Parents & Visiting the Sick",
            subtitleAr = "تشميت العاطس، الدعاء للوالدين، والدعاء للمريض",
            subtitleEn = "Sneezing etiquette, parents & healing dua",
            items = listOf(
                hisnSimpleAdhkar[9],  // عند العطاس
                hisnSimpleAdhkar[15], // دعاء الوالدين
                TasbeehItem(
                    "الدعاء للمريض عند عيادته",
                    "Visiting the Sick",
                    "لَا بَأْسَ طَهُورٌ إِنْ شَاءَ اللَّهُ",
                    "No harm, it is a purification (from sins), if Allah wills.",
                    "الدليل: عن ابن عباس رضي الله عنهما أن النبي ﷺ دخل على أعرابي يعوده فقال: «لا بأس طهور إن شاء الله» (رواه البخاري).",
                    "Narrated by Ibn Abbas (RA) (Sahih al-Bukhari).",
                    1
                )
            )
        )
    )
}
