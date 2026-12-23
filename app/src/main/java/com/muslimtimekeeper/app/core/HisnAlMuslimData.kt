package com.muslimtimekeeper.app.core

object HisnAlMuslimData {
    val chapters: List<AdhkarData.HisnChapterDef> = listOf(
        AdhkarData.HisnChapterDef(
            id = 101,
            emoji = "🌅",
            titleAr = "أذكار الاستيقاظ واللباس",
            titleEn = "Waking Up & Clothing",
            subtitleAr = "الاستيقاظ، لبس الثوب، الثوب الجديد، وضع الثوب",
            subtitleEn = "Waking, dressing, new clothes",
            items = listOf(
                TasbeehItem("الاستيقاظ من النوم", "Waking Up", "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ", "All praise is for Allah who gave us life after sleep.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("لبس الثوب", "Wearing Clothes", "الْحَمْدُ لِلَّهِ الَّذِي كَسَانِي هَذَا الثَّوْبَ وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ", "Praise be to Allah Who clothed me with this.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("لبس الثوب الجديد", "Wearing New Clothes", "اللَّهُمَّ لَكَ الْحَمْدُ أَنْتَ كَسَوْتَنِيهِ، أَسْأَلُكَ مِنْ خَيْرِهِ وَخَيْرِ مَا صُنِعَ لَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّهِ وَشَرِّ مَا صُنِعَ لَهُ", "O Allah, praise be to You for clothing me; I ask You for its good.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("الدعاء لمن لبس ثوباً جديداً", "For Someone in New Clothes", "تُبْلِي وَيُخْلِفُ اللَّهُ تَعَالَى", "May you wear it out and Allah replace it for you.", "رواه أبو داود.", "Abu Dawud.", 1),
                TasbeehItem("عند وضع الثوب", "Undressing", "بِسْمِ اللَّهِ", "In the name of Allah.", "ستر ما بين أعين الجن وعورات بني آدم إذا وضع ثوبه أن يقول بسم الله (الترمذي).", "Sunan al-Tirmidhi.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 102,
            emoji = "🚿",
            titleAr = "أذكار الخلاء والوضوء",
            titleEn = "Restroom & Wudu",
            subtitleAr = "دخول الخلاء، الخروج منه، قبل وبعد الوضوء",
            subtitleEn = "Entering/leaving restroom & Wudu",
            items = listOf(
                TasbeehItem("دخول الخلاء", "Entering Restroom", "بِسْمِ اللَّهِ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ", "In Allah's name; O Allah I seek refuge in You from all evil.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("الخروج من الخلاء", "Leaving Restroom", "غُفْرَانَكَ", "I seek Your forgiveness.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("قبل الوضوء", "Before Wudu", "بِسْمِ اللَّهِ", "In the name of Allah.", "رواه أبو داود وابن ماجه.", "Abu Dawud & Ibn Majah.", 1),
                TasbeehItem("بعد الفراغ من الوضوء", "After Wudu", "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ", "I testify none is worthy of worship except Allah; make me among the repentant and purified.", "رواه مسلم والترمذي.", "Sahih Muslim & Tirmidhi.", 1),
                TasbeehItem("تسبيح بعد الوضوء", "Glorification After Wudu", "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "Glory and praise be to You O Allah; I seek Your forgiveness.", "رواه النسائي في عمل اليوم والليلة.", "Al-Nasa'i.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 103,
            emoji = "🏠",
            titleAr = "أذكار المنزل",
            titleEn = "Home Adhkar",
            subtitleAr = "الخروج من المنزل ودخول المنزل",
            subtitleEn = "Leaving and entering home",
            items = listOf(
                TasbeehItem("الخروج من المنزل", "Leaving Home", "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "In Allah's name, I place my trust in Allah.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("دعاء ثانٍ للخروج من المنزل", "Protection When Leaving", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ أَنْ أَضِلَّ أَوْ أُضَلَّ، أَوْ أَزِلَّ أَوْ أُزَلَّ، أَوْ أَظْلِمَ أَوْ أُظْلَمَ، أَوْ أَجْهَلَ أَوْ يُجْهَلَ عَلَيَّ", "O Allah, I seek refuge in You from misguiding or being misguided, wronging or being wronged.", "رواه أهل السنن.", "Abu Dawud, Tirmidhi & Nasa'i.", 1),
                TasbeehItem("دخول المنزل", "Entering Home", "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا", "In Allah's name we enter and leave, and upon our Lord we rely.", "رواه أبو داود ومسلم في ذكر الله عند الدخول.", "Abu Dawud & Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 104,
            emoji = "🕌",
            titleAr = "أذكار المسجد والأذان",
            titleEn = "Mosque & Adhan",
            subtitleAr = "الذهاب للمسجد، الدخول والخروج، وأذكار الأذان",
            subtitleEn = "Walking to mosque, entering/leaving & Adhan",
            items = listOf(
                TasbeehItem("الذهاب إلى المسجد", "Going to Mosque", "اللَّهُمَّ اجْعَلْ فِي قَلْبِي نُورًا، وَفِي لِسَانِي نُورًا، وَفِي سَمْعِي نُورًا، وَفِي بَصَرِي نُورًا، وَاجْعَلْ مِنْ خَلْفِي نُورًا، وَمِنْ أَمَامِي نُورًا، وَاجْعَلْ مِنْ فَوْقِي نُورًا، وَمِنْ تَحْتِي نُورًا، اللَّهُمَّ أَعْطِنِي نُورًا", "O Allah, place light in my heart, tongue, hearing, sight, and all around me.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("دخول المسجد", "Entering Mosque", "بِسْمِ اللَّهِ وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "O Allah, open for me the gates of Your mercy.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("الخروج من المسجد", "Leaving Mosque", "بِسْمِ اللَّهِ وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ", "O Allah, I ask You from Your bounty.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("عند سماع الأذان", "During Adhan", "يقول مثل ما يقول المؤذن إلا في حي على الصلاة وحي على الفلاح فيقول: لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "Repeat after the Muadhin; at Hayya 'ala say: La hawla wa la quwwata illa billah.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("بعد سماع الأذان", "After Adhan", "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ", "O Allah, Lord of this perfect call, grant Muhammad al-Wasilah and the praised station.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("رضيت بالله رباً بعد الشهادتين", "After Tashahhud of Adhan", "وَأَنَا أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ وَأَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، رَضِيتُ بِاللَّهِ رَبًّا وَبِمُحَمَّدٍ رَسُولًا وَبِالْإِسْلَامِ دِينًا", "I am pleased with Allah as Lord, Muhammad as Messenger, and Islam as religion.", "رواه مسلم.", "Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 105,
            emoji = "🧎",
            titleAr = "أذكار الصلاة والاستخارة",
            titleEn = "Prayer & Istikhara",
            subtitleAr = "الاستفتاح، الركوع، السجود، التشهد، ودعاء الاستخارة",
            subtitleEn = "Opening dua, Ruku, Sujud, Tashahhud & Istikhara",
            items = listOf(
                TasbeehItem("دعاء الاستفتاح", "Opening Dua of Prayer", "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، وَتَبَارَكَ اسْمُكَ، وَتَعَالَى جَدُّكَ، وَلَا إِلَهَ غَيْرُكَ", "Glory and praise be to You O Allah; blessed is Your name and exalted is Your majesty.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("الذكر في الركوع", "In Ruku", "سُبْحَانَ رَبِّيَ الْعَظِيمِ (3 مرات) — سُبْحَانَكَ اللَّهُمَّ رَبَّنَا وَبِحَمْدِكَ، اللَّهُمَّ اغْفِرْ لِي", "Glory to my Lord the Supreme (3x).", "رواه مسلم والبخاري.", "Bukhari & Muslim.", 3),
                TasbeehItem("الرفع من الركوع", "Rising from Ruku", "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ — رَبَّنَا وَلَكَ الْحَمْدُ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ", "Allah hears whoever praises Him; our Lord, to You belongs abundant blessed praise.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("الذكر في السجود", "In Sujud", "سُبْحَانَ رَبِّيَ الْأَعْلَى (3 مرات) — اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ دِقَّهُ وَجِلَّهُ وَأَوَّلَهُ وَآخِرَهُ وَعَلَانِيَتَهُ وَسِرَّهُ", "Glory to my Lord the Most High (3x). O Allah forgive all my sins.", "رواه مسلم.", "Sahih Muslim.", 3),
                TasbeehItem("بين السجدتين", "Between the Two Sujuds", "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي — اللَّهُمَّ اغْفِرْ لِي وَارْحَمْنِي وَاهْدِنِي وَاجْبُرْنِي وَعَافِنِي وَارْزُقْنِي وَارْفَعْنِي", "My Lord forgive me, have mercy on me, guide me, grant me well-being and provision.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("سجود التلاوة", "Sujud of Recitation", "سَجَدَ وَجْهِيَ لِلَّذِي خَلَقَهُ وَشَقَّ سَمْعَهُ وَبَصَرَهُ بِحَوْلِهِ وَقُوَّتِهِ، فَتَبَارَكَ اللَّهُ أَحْسَنُ الْخَالِقِينَ", "My face prostrates to Him Who created it and brought forth its hearing and sight.", "رواه الترمذي وأحمد.", "Tirmidhi & Ahmad.", 1),
                TasbeehItem("الدعاء قبل السلام", "Before Salam in Prayer", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عَذَابِ جَهَنَّمَ، وَمِنْ عَذَابِ الْقَبْرِ، وَمِنْ فِتْنَةِ الْمَحْيَا وَالْمَمَاتِ، وَمِنْ شَرِّ فِتْنَةِ الْمَسِيحِ الدَّجَّالِ", "O Allah, I seek refuge in You from punishment of Hell, the grave, trials of life and death, and Dajjal.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("دعاء صلاة الاستخارة", "Istikhara Dua", "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ، وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ، فَإِنَّكَ تَقْدِرُ وَلَا أَقْدِرُ، وَتَعْلَمُ وَلَا أَعْلَمُ، وَأَنْتَ عَلَّامُ الْغُيُوبِ، اللَّهُمَّ إِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الْأَمْرَ خَيْرٌ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاقْدُرْهُ لِي وَيَسِّرْهُ لِي ثُمَّ بَارِكْ لِي فِيهِ، وَإِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الْأَمْرَ شَرٌّ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاصْرِفْهُ عَنِّي وَاصْرِفْنِي عَنْهُ وَاقْدُرْ لِيَ الْخَيْرَ حَيْثُ كَانَ ثُمَّ أَرْضِنِي بِهِ", "O Allah, I seek Your guidance through Your knowledge and decree good for me wherever it may be.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 106,
            emoji = "🍽️",
            titleAr = "أذكار الطعام والشراب والصيام",
            titleEn = "Food, Drink & Fasting",
            subtitleAr = "قبل وبعد الطعام، دعاء الضيف، وعند الإفطار",
            subtitleEn = "Before/after meals, host dua & breaking fast",
            items = listOf(
                TasbeehItem("قبل الطعام", "Before Eating", "بِسْمِ اللَّهِ — وإن نسي في أوله يقول: بِسْمِ اللَّهِ أَوَّلَهُ وَآخِرَهُ", "In the name of Allah (or in its beginning and end if forgotten).", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("بعد الطعام", "After Eating", "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ", "Praise be to Allah Who fed me this without any power from me.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("دعاء الضيف لصاحب الطعام", "Guest's Dua for Host", "اللَّهُمَّ بَارِكْ لَهُمْ فِيمَا رَزَقْتَهُمْ، وَاغْفِرْ لَهُمْ وَارْحَمْهُمْ", "O Allah, bless them in what You provided them, forgive them and have mercy on them.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("الدعاء لمن سقاه", "For One Who Gives Drink", "اللَّهُمَّ أَطْعِمْ مَنْ أَطْعَمَنِي وَاسْقِ مَنْ سَقَانِي", "O Allah, feed the one who fed me and give drink to the one who gave me drink.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("عند الإفطار من الصيام", "Breaking the Fast", "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ", "Thirst has gone, veins are moistened, and the reward is confirmed if Allah wills.", "رواه أبو داود.", "Abu Dawud.", 1),
                TasbeehItem("إذا أفطر عند أهل بيت", "Breaking Fast at Someone's Home", "أَفْطَرَ عِنْدَكُمُ الصَّائِمُونَ، وَأَكَلَ طَعَامَكُمُ الْأَبْرَارُ، وَصَلَّتْ عَلَيْكُمُ الْمَلَائِكَةُ", "May the fasting break their fast with you, the righteous eat your food, and the angels pray for you.", "رواه أبو داود.", "Abu Dawud.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 107,
            emoji = "🚗",
            titleAr = "أذكار الركوب والسفر والرجوع",
            titleEn = "Riding & Travel",
            subtitleAr = "دعاء الركوب، السفر، دخول البلد، والرجوع",
            subtitleEn = "Vehicle, travel, entering town & returning",
            items = listOf(
                TasbeehItem("ركوب السيارة أو الدابة", "Boarding a Vehicle", "بِسْمِ اللَّهِ، الْحَمْدُ لِلَّهِ، سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ", "Glory to Him Who subjected this to us.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("دعاء السفر الكامل", "Complete Travel Dua", "اللَّهُ أَكْبَرُ (ثلاثاً)، سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ، اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ، اللَّهُمَّ أَنْتَ الصَّاحِبُ فِي السَّفَرِ وَالْخَلِيفَةُ فِي الْأَهْلِ", "O Allah, ease this journey for us; You are our Companion in travel and Guardian over our family.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("دعاء دخول القرية أو البلد", "Entering a Town or City", "اللَّهُمَّ رَبَّ السَّمَاوَاتِ السَّبْعِ وَمَا أَظْلَلْنَ، وَرَبَّ الْأَرَضِينَ السَّبْعِ وَمَا أَقْلَلْنَ، أَسْأَلُكَ خَيْرَ هَذِهِ الْقَرْيَةِ وَخَيْرَ أَهْلِهَا، وَأَعُوذُ بِكَ مِنْ شَرِّهَا وَشَرِّ أَهْلِهَا", "O Allah, I ask You for the goodness of this city and its people, and seek refuge from its evil.", "رواه النسائي والحاكم.", "Nasa'i & Hakim.", 1),
                TasbeehItem("دعاء المسافر للمقيم", "Traveler to Resident", "أَسْتَوْدِعُكُمُ اللَّهَ الَّذِي لَا تَضِيعُ وَدَائِعُهُ", "I entrust you to Allah, Whose trusts are never lost.", "رواه أحمد وابن ماجه.", "Ahmad & Ibn Majah.", 1),
                TasbeehItem("دعاء المقيم للمسافر", "Resident to Traveler", "أَسْتَوْدِعُ اللَّهَ دِينَكَ وَأَمَانَتَكَ وَخَوَاتِيمَ عَمَلِكَ", "I entrust to Allah your religion, your trust, and the final outcomes of your deeds.", "رواه الترمذي وأحمد.", "Tirmidhi & Ahmad.", 1),
                TasbeehItem("دعاء الرجوع من السفر", "Returning from Travel", "آيِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ", "Returning, repenting, worshipping, and praising our Lord.", "متفق عليه.", "Bukhari & Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 108,
            emoji = "🌧️",
            titleAr = "أذكار المطر والرياح والرعد والهلال",
            titleEn = "Rain, Wind, Thunder & Crescent",
            subtitleAr = "نزول المطر، بعده، الريح، الرعد، ورؤية الهلال",
            subtitleEn = "Rain, wind, thunder & new moon",
            items = listOf(
                TasbeehItem("عند نزول المطر", "When It Rains", "اللَّهُمَّ صَيِّبًا نَافِعًا", "O Allah, make it a beneficial rain.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("بعد نزول المطر", "After Rain", "مُطِرْنَا بِفَضْلِ اللَّهِ وَرَحْمَتِهِ", "We have been given rain by the grace and mercy of Allah.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("عند اشتداد المطر (الاستصحاء)", "Heavy Rain", "اللَّهُمَّ حَوَالَيْنَا وَلَا عَلَيْنَا، اللَّهُمَّ عَلَى الْآكَامِ وَالظِّرَابِ وَبُطُونِ الْأَوْدِيَةِ وَمَنَابِتِ الشَّجَرِ", "O Allah, around us and not upon us; upon the hills, valleys, and trees.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("عند هبوب الريح", "When Wind Blows", "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا وَخَيْرَ مَا فِيهَا وَخَيْرَ مَا أُرْسِلَتْ بِهِ، وَأَعُوذُ بِكَ مِنْ شَرِّهَا وَشَرِّ مَا فِيهَا وَشَرِّ مَا أُرْسِلَتْ بِهِ", "O Allah, I ask You for its good and seek refuge from its evil.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("عند سماع الرعد", "Hearing Thunder", "سُبْحَانَ الَّذِي يُسَبِّحُ الرَّعْدُ بِحَمْدِهِ وَالْمَلَائِكَةُ مِنْ خِيفَتِهِ", "Glory to Him Whom the thunder glorifies with His praise.", "رواه مالك في الموطأ.", "Muwatta Malik.", 1),
                TasbeehItem("عند رؤية الهلال", "Sighting the Crescent Moon", "اللَّهُ أَكْبَرُ، اللَّهُمَّ أَهِلَّهُ عَلَيْنَا بِالْأَمْنِ وَالْإِيمَانِ، وَالسَّلَامَةِ وَالْإِسْلَامِ، وَالتَّوْفِيقِ لِمَا تُحِبُّ رَبَّنَا وَتَرْضَى، رَبُّنَا وَرَبُّكَ اللَّهُ", "O Allah, let this crescent appear over us with security, faith, peace, and Islam.", "رواه الترمذي والدارمي.", "Tirmidhi & Darimi.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 109,
            emoji = "💔",
            titleAr = "أدعية الهم والحزن والكرب والدَّين",
            titleEn = "Worry, Grief, Distress & Debt",
            subtitleAr = "تفريج الكرب، قضاء الدين، وتسهيل الصعب",
            subtitleEn = "Relief from sorrow, debt & difficulty",
            items = listOf(
                TasbeehItem("دعاء الهم والحزن", "For Anxiety & Sorrow", "اللَّهُمَّ إِنِّي عَبْدُكَ، ابْنُ عَبْدِكَ، ابْنُ أَمَتِكَ، نَاصِيَتِي بِيَدِكَ، مَاضٍ فِيَّ حُكْمُكَ، عَدْلٌ فِيَّ قَضَاؤُكَ، أَسْأَلُكَ بِكُلِّ اسْمٍ هُوَ لَكَ أَنْ تَجْعَلَ الْقُرْآنَ رَبِيعَ قَلْبِي وَنُورَ صَدْرِي وَجَلَاءَ حُزْنِي وَذَهَابَ هَمِّي", "O Allah, make the Quran the spring of my heart, light of my chest, and remover of my grief.", "رواه أحمد.", "Musnad Ahmad.", 1),
                TasbeehItem("دعاء تفريج الكرب", "Relief from Distress", "لَا إِلَهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ السَّمَاوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ", "None has the right to be worshipped except Allah the Great, the Forbearing.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("دعوة ذي النون", "Dua of Yunus (AS)", "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "There is no deity except You; exalted are You.", "رواه الترمذي.", "Sunan al-Tirmidhi.", 1),
                TasbeehItem("دعاء قضاء الدَّين", "Paying Off Debt", "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ", "O Allah, suffice me with Your lawful provision against the unlawful, and enrich me by Your grace.", "رواه الترمذي.", "Sunan al-Tirmidhi.", 1),
                TasbeehItem("دعاء تسهيل الصعب والمذاكرة", "Ease in Difficulty", "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا", "O Allah, nothing is easy except what You make easy.", "رواه ابن حبان.", "Sahih Ibn Hibban.", 1),
                TasbeehItem("من أصابه أمر غلبه", "When Overwhelmed by an Affair", "قَدَرُ اللَّهِ وَمَا شَاءَ فَعَلَ", "Allah has decreed, and whatever He wills He does.", "رواه مسلم.", "Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 110,
            emoji = "🛡️",
            titleAr = "أذكار الغضب والخوف والوسوسة والتحصين",
            titleEn = "Anger, Fear, Waswas & Protection",
            subtitleAr = "الغضب، الوسوسة، الفزع، وتعويذ الأولاد",
            subtitleEn = "Anger, whispers, fear & protecting children",
            items = listOf(
                TasbeehItem("عند الغضب", "When Angry", "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ", "I seek refuge in Allah from the accursed Shaytan.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("دعاء من أصابه وسوسة", "Against Whispers (Waswas)", "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ — آمَنْتُ بِاللَّهِ وَرُسُلِهِ", "I seek refuge in Allah from Shaytan; I believe in Allah and His Messengers.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("دعاء الخوف واللقاء الصعب", "Fear of Adversity", "اللَّهُمَّ إِنَّا نَجْعَلُكَ فِي نُحُورِهِمْ وَنَعُوذُ بِكَ مِنْ شُرُورِهِمْ — حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ", "O Allah, we place You before them and seek refuge in You from their evil; Allah is sufficient for us.", "رواه أبو داود والبخاري.", "Abu Dawud & Bukhari.", 1),
                TasbeehItem("تعويذ الأولاد", "Protecting Children", "أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ", "I seek protection for you in Allah's perfect words from every devil, venomous creature, and evil eye.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("عند نزول منزل أو مكان جديد", "Stopping at a New Place", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", "I seek refuge in Allah's perfect words from the evil of what He created.", "رواه مسلم.", "Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 111,
            emoji = "🏥",
            titleAr = "أذكار المرض والرقية وعيادة المريض",
            titleEn = "Sickness, Ruqyah & Visiting Sick",
            subtitleAr = "عيادة المريض، موضع الألم، والرقية النبوية",
            subtitleEn = "Visiting the sick, pain relief & Ruqyah",
            items = listOf(
                TasbeehItem("الدعاء للمريض عند عيادته", "Visiting the Sick", "لَا بَأْسَ طَهُورٌ إِنْ شَاءَ اللَّهُ", "No harm, it is a purification if Allah wills.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("الدعاء للمريض سبع مرات", "Sevenfold Healing Dua", "أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ", "I ask Allah the Supreme, Lord of the Mighty Throne, to heal you (7x).", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 7),
                TasbeehItem("وضع اليد على موضع الألم", "Placing Hand on Pain", "بِسْمِ اللَّهِ (ثلاثاً) — أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ (سبع مرات)", "Bismillah (3x), then: I seek refuge in Allah and His power from the evil of what I feel and fear (7x).", "رواه مسلم.", "Sahih Muslim.", 7),
                TasbeehItem("الرقية النبوية الشاملة", "Prophetic Ruqyah", "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا", "O Allah, Lord of mankind, remove the illness and cure; there is no cure except Yours.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("رقية جبريل للنبي ﷺ", "Ruqyah of Jibril", "بِسْمِ اللَّهِ أَرْقِيكَ، مِنْ كُلِّ شَيْءٍ يُؤْذِيكَ، مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ، اللَّهُ يَشْفِيكَ، بِسْمِ اللَّهِ أَرْقِيكَ", "In Allah's name I perform Ruqyah for you from everything that harms you; may Allah heal you.", "رواه مسلم.", "Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 112,
            emoji = "🕊️",
            titleAr = "أذكار المصيبة والجنائز والقبور",
            titleEn = "Calamity, Funerals & Graves",
            subtitleAr = "الاسترجاع عند المصيبة، التعزية، وزيارة القبور",
            subtitleEn = "At calamity, condolences & visiting graves",
            items = listOf(
                TasbeehItem("عند المصيبة", "At Time of Calamity", "إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ، اللَّهُمَّ أْجُرْنِي فِي مُصِيبَتِي وَأَخْلِفْ لِي خَيْرًا مِنْهَا", "Indeed we belong to Allah and to Him we return; O Allah reward me in my affliction and replace it with better.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("دعاء التعزية", "Offering Condolences", "إِنَّ لِلَّهِ مَا أَخَذَ، وَلَهُ مَا أَعْطَى، وَكُلُّ شَيْءٍ عِنْدَهُ بِأَجَلٍ مُسَمًّى، فَلْتَصْبِرْ وَلْتَحْتَسِبْ", "To Allah belongs what He took and what He gave; everything with Him has an appointed term, so be patient.", "متفق عليه.", "Bukhari & Muslim.", 1),
                TasbeehItem("الدعاء للميت في الصلاة عليه", "Dua for the Deceased", "اللَّهُمَّ اغْفِرْ لَهُ وَارْحَمْهُ، وَعَافِهِ وَاعْفُ عَنْهُ، وَأَكْرِمْ نُزُلَهُ، وَوَسِّعْ مُدْخَلَهُ، وَاغْسِلْهُ بِالْمَاءِ وَالثَّلْجِ وَالْبَرَدِ، وَنَقِّهِ مِنَ الْخَطَايَا كَمَا نَقَّيْتَ الثَّوْبَ الْأَبْيَضَ مِنَ الدَّنَسِ", "O Allah, forgive and have mercy upon him, pardon him, honor his abode, and purify him of sins.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("عند زيارة القبور", "Visiting Graves", "السَّلَامُ عَلَيْكُمْ أَهْلَ الدِّيَارِ مِنَ الْمُؤْمِنِينَ وَالْمُسْلِمِينَ، وَإِنَّا إِنْ شَاءَ اللَّهُ بِكُمْ لَاحِقُونَ، نَسْأَلُ اللَّهَ لَنَا وَلَكُمُ الْعَافِيَةَ", "Peace be upon you, inhabitants of these graves among the believers; we ask Allah for well-being for us and you.", "رواه مسلم.", "Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 113,
            emoji = "💍",
            titleAr = "أذكار الزواج والتهنئة والمولود",
            titleEn = "Marriage & Newborn",
            subtitleAr = "تهنئة المتزوج، دعاء البركة، وتهنئة المولود",
            subtitleEn = "Marriage blessing & newborn congratulations",
            items = listOf(
                TasbeehItem("تهنئة المتزوج", "Congratulating Newlyweds", "بَارَكَ اللَّهُ لَكَ، وَبَارَكَ عَلَيْكَ، وَجَمَعَ بَيْنَكُمَا فِي خَيْرٍ", "May Allah bless you, shower His blessings upon you, and unite you both in goodness.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("دعاء المتزوج لنفسه", "Groom's Dua", "اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَهَا وَخَيْرَ مَا جَبَلْتَهَا عَلَيْهِ، وَأَعُوذُ بِكَ مِنْ شَرِّهَا وَشَرِّ مَا جَبَلْتَهَا عَلَيْهِ", "O Allah, I ask You for her good and the good You created in her, and seek refuge from her evil.", "رواه أبو داود وابن ماجه.", "Abu Dawud & Ibn Majah.", 1),
                TasbeehItem("تهنئة المولود", "Congratulating on a Newborn", "بَارَكَ اللَّهُ لَكَ فِي الْمَوْهُوبِ لَكَ، وَشَكَرْتَ الْوَاهِبَ، وَبَلَغَ أَشُدَّهُ، وَرُزِقْتَ بِرَّهُ", "May Allah bless you in the gift given to you, may you thank the Giver, and be blessed with his righteousness.", "أثر حسن عن السلف.", "Classical authentic blessing.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 114,
            emoji = "🤝",
            titleAr = "آداب المجالس والعطاس والمعاملة",
            titleEn = "Gatherings, Sneezing & Etiquette",
            subtitleAr = "العطاس، كفارة المجلس، المعروف، ورؤية المبتلى",
            subtitleEn = "Sneezing, gathering expiation & social etiquette",
            items = listOf(
                TasbeehItem("عند العطاس", "When Sneezing", "الْحَمْدُ لِلَّهِ — فيرد أخوه: يَرْحَمُكَ اللَّهُ — فيقول: يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ", "Alhamdulillah -> YarhamukAllah -> Yahdikumullahu wa yuslihu balakum.", "رواه البخاري.", "Sahih al-Bukhari.", 1),
                TasbeehItem("كفارة المجلس", "Expiation of a Gathering", "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "Glory and praise be to You O Allah; I bear witness none is worthy of worship except You, I seek Your forgiveness.", "رواه أهل السنن.", "Abu Dawud, Tirmidhi & Nasa'i.", 1),
                TasbeehItem("الدعاء لمن صنع إليك معروفاً", "Thanking Someone", "جَزَاكَ اللَّهُ خَيْرًا", "May Allah reward you with goodness.", "رواه الترمذي.", "Sunan al-Tirmidhi.", 1),
                TasbeehItem("لمن قال إني أحبك في الله", "Reply to Love for Allah's Sake", "أَحَبَّكَ الَّذِي أَحْبَبْتَنِي لَهُ", "May the One for Whose sake you love me love you.", "رواه أبو داود.", "Abu Dawud.", 1),
                TasbeehItem("عند رؤية مبتلى", "Upon Seeing Someone Afflicted", "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي مِمَّا ابْتَلَاكَ بِهِ، وَفَضَّلَنِي عَلَى كَثِيرٍ مِمَّنْ خَلَقَ تَفْضِيلًا", "Praise be to Allah Who spared me from what He tested you with.", "رواه الترمذي.", "Sunan al-Tirmidhi.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 115,
            emoji = "🛒",
            titleAr = "أذكار السوق والرزق والبركة",
            titleEn = "Market, Provision & Blessing",
            subtitleAr = "دخول السوق، طلب الرزق، ورؤية باكورة الثمر",
            subtitleEn = "Entering market, halal provision & blessings",
            items = listOf(
                TasbeehItem("دخول السوق", "Entering the Market", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، يُحْيِي وَيُمِيتُ وَهُوَ حَيٌّ لَا يَمُوتُ، بِيَدِهِ الْخَيْرُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "None is worthy of worship except Allah alone; in His hand is all good and He is Able to do all things.", "رواه الترمذي وابن ماجه.", "Tirmidhi & Ibn Majah.", 1),
                TasbeehItem("دعاء الرزق الحلال والبركة", "Dua for Provision & Blessing", "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا", "O Allah, I ask You for beneficial knowledge, pure provision, and accepted deeds.", "رواه ابن ماجه.", "Ibn Majah.", 1),
                TasbeehItem("عند رؤية باكورة الثمر", "Seeing First Fruits", "اللَّهُمَّ بَارِكْ لَنَا فِي ثَمَرِنَا، وَبَارِكْ لَنَا فِي مَدِينَتِنَا، وَبَارِكْ لَنَا فِي صَاعِنَا، وَبَارِكْ لَنَا فِي مُدِّنَا", "O Allah, bless us in our fruits, our city, and our measures.", "رواه مسلم.", "Sahih Muslim.", 1),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 116,
            emoji = "🕋",
            titleAr = "أذكار الحج والعمرة وعرفة",
            titleEn = "Hajj, Umrah & Arafah",
            subtitleAr = "التلبية، بين الركنين، الصفا والمروة، ويوم عرفة",
            subtitleEn = "Talbiyah, Tawaf, Safa/Marwah & Arafah",
            items = listOf(
                TasbeehItem("التلبية في الحج والعمرة", "Talbiyah", "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لَا شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لَا شَرِيكَ لَكَ", "Here I am O Allah, here I am; no partner do You have; all praise, grace and sovereignty belong to You.", "متفق عليه.", "Bukhari & Muslim.", 3),
                TasbeehItem("بين الركن اليماني والحجر الأسود", "Between Yemeni Corner & Black Stone", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the Fire.", "رواه أبو داود.", "Abu Dawud.", 1),
                TasbeehItem("دعاء يوم عرفة", "Dua of the Day of Arafah", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "Best supplication is that of the Day of Arafah: None is worthy of worship except Allah alone.", "رواه الترمذي.", "Sunan al-Tirmidhi.", 1),
                TasbeehItem("الوقوف على الصفا والمروة", "At Safa and Marwah", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ، أَنْجَزَ وَعْدَهُ، وَنَصَرَ عَبْدَهُ، وَهَزَمَ الْأَحْزَابَ وَحْدَهُ", "Allah fulfilled His promise, supported His servant, and defeated the confederates alone.", "رواه مسلم.", "Sahih Muslim.", 3),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 117,
            emoji = "🌙",
            titleAr = "أذكار القلق والأرق والأحلام ليلاً",
            titleEn = "Night Anxiety, Insomnia & Dreams",
            subtitleAr = "التقلب ليلاً، الفزع في النوم، وما يفعل من رأى رؤيا",
            subtitleEn = "Turning at night, fear in sleep & dreams",
            items = listOf(
                TasbeehItem("إذا تقلّب ليلاً", "Turning Over at Night", "لَا إِلَهَ إِلَّا اللَّهُ الْوَاحِدُ الْقَهَّارُ، رَبُّ السَّمَاوَاتِ وَالْأَرْضِ وَمَا بَيْنَهُمَا الْعَزِيزُ الْغَفَّارُ", "None has the right to be worshipped except Allah the One, the Prevailing, Lord of heavens and earth.", "رواه الحاكم والنسائي.", "Hakim & Nasa'i.", 1),
                TasbeehItem("دعاء الفزع في النوم والوحشة", "Fear or Sleeplessness at Night", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ غَضَبِهِ وَعِقَابِهِ وَشَرِّ عِبَادِهِ، وَمِنْ هَمَزَاتِ الشَّيَاطِينِ وَأَنْ يَحْضُرُونِ", "I seek refuge in Allah's perfect words from His anger, punishment, evil of servants, and devils.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 1),
                TasbeehItem("ما يفعل من رأى حلماً يكرهه", "After a Bad Dream", "ينفث عن يساره ثلاثاً ويستعيذ بالله من الشيطان ومن شر ما رأى (ثلاثاً)، ولا يحدث بها أحداً، ويتحول عن جنبه الذي كان عليه", "Spit lightly to the left 3x, seek refuge in Allah from Shaytan 3x, tell no one, and change sides.", "رواه مسلم.", "Sahih Muslim.", 3),
            )
        ),
        AdhkarData.HisnChapterDef(
            id = 118,
            emoji = "✨",
            titleAr = "جوامع الدعاء والوالدين والاستغفار",
            titleEn = "Comprehensive Duas, Parents & Istighfar",
            subtitleAr = "دعاء الوالدين، الثبات على الدين، والاستغفار",
            subtitleEn = "Parents, steadfastness, repentance & guidance",
            items = listOf(
                TasbeehItem("دعاء الوالدين", "Dua for Parents", "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا", "My Lord, have mercy upon my parents as they raised me when I was small.", "سورة الإسراء: 24.", "Quran 17:24.", 1),
                TasbeehItem("دعاء الثبات على الدين", "Steadfastness in Faith", "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ", "O Turner of hearts, keep my heart firm upon Your religion.", "رواه الترمذي.", "Sunan al-Tirmidhi.", 1),
                TasbeehItem("دعاء الهدى والتقى والعفاف والغنى", "Guidance, Piety & Sufficiency", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى", "O Allah, I ask You for guidance, piety, chastity, and self-sufficiency.", "رواه مسلم.", "Sahih Muslim.", 1),
                TasbeehItem("الاستغفار والتوبة", "Istighfar & Repentance", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيَّ الْقَيُّومَ وَأَتُوبُ إِلَيْهِ", "I seek forgiveness from Allah the Supreme, the Ever-Living, the Sustainer, and repent to Him.", "رواه أبو داود والترمذي.", "Abu Dawud & Tirmidhi.", 3),
                TasbeehItem("دعاء حسن الخاتمة والجنة", "Asking for Paradise", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ وَأَعُوذُ بِكَ مِنَ النَّارِ", "O Allah, I ask You for Paradise and seek refuge in You from the Fire (3x).", "رواه الترمذي وأبو داود.", "Tirmidhi & Abu Dawud.", 3),
            )
        ),
    )
}
