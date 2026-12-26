package com.muslimtimekeeper.app.ui.compose.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.Strings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CreamBg = Color(0xFFF7F3EB)
private val EmeraldPrimary = Color(0xFF0C5944)
private val EmeraldDark = Color(0xFF06382B)
private val GoldPrimary = Color(0xFFD4AF37)
private val GoldLight = Color(0xFFF3E5AB)
private val CardWhite = Color(0xFFFFFFFF)
private val InkDark = Color(0xFF14241E)
private val InkMuted = Color(0xFF536860)

/**
 * Full 14-language native localization dictionary for Onboarding UI controls & headings.
 */
private fun obText(lang: String, key: String): String {
    val map: Map<String, Map<String, String>> = mapOf(
        "app_name" to mapOf(
            "ar" to "ميقات المسلم", "en" to "Miqat Al-Muslim", "fr" to "Miqat Al-Muslim",
            "tr" to "Mikat-ül Müslim", "id" to "Miqat Al-Muslim", "ur" to "میقات المسلم",
            "ms" to "Miqat Al-Muslim", "bn" to "মিকাত আল-মুসলিম", "fa" to "میقات المسلم",
            "es" to "Miqat Al-Muslim", "de" to "Miqat Al-Muslim", "ru" to "Микат Аль-Муслим",
            "hi" to "मीक़ात अल-मुस्लिम", "zh" to "穆斯林礼拜时光"
        ),
        "app_sub" to mapOf(
            "ar" to "تطبيق مواقيت الصلاة وإدارة الأبناء",
            "en" to "Prayer Times & Family Care App",
            "fr" to "Horaires de prière et suivi familial",
            "tr" to "Namaz Vakitleri ve Aile Takibi",
            "id" to "Jadwal Sholat & Manajemen Keluarga",
            "ur" to "نماز کے اوقات اور فیملی کیئر ایپ",
            "ms" to "Waktu Solat & Penjagaan Keluarga",
            "bn" to "নামাজের সময় ও পরিবার পরিচালনা",
            "fa" to "اوقات شرعی و مدیریت خانواده",
            "es" to "Horarios de oración y cuidado familiar",
            "de" to "Gebetszeiten & Familienbetreuung",
            "ru" to "Время намаза и забота о семье",
            "hi" to "नमाज़ का समय और परिवार देखभाल",
            "zh" to "礼拜时间与家庭关怀应用"
        ),
        "privacy_title" to mapOf(
            "ar" to "سياسة الخصوصية والشروط", "en" to "Privacy Policy & Terms",
            "fr" to "Confidentialité et conditions", "tr" to "Gizlilik Politikası ve Şartlar",
            "id" to "Kebijakan Privasi & Ketentuan", "ur" to "رازداری کی پالیسی اور شرائط",
            "ms" to "Dasar Privasi & Terma", "bn" to "গোপনীয়তা নীতি ও শর্তাবলী",
            "fa" to "حریم خصوصی و قوانین", "es" to "Política de privacidad y términos",
            "de" to "Datenschutz & Bedingungen", "ru" to "Политика конфиденциальности",
            "hi" to "गोपनीयता नीति और शर्तें", "zh" to "隐私政策与条款"
        ),
        "scroll_hint" to mapOf(
            "ar" to "مرر للأسفل لقراءة كافة مهام التطبيق والأذونات بالتفصيل ↓",
            "en" to "Scroll down to read all app features & permissions in detail ↓",
            "fr" to "Faites défiler pour lire toutes les fonctions et autorisations ↓",
            "tr" to "Tüm özellikleri ve izinleri okumak için aşağı kaydırın ↓",
            "id" to "Gulir ke bawah untuk membaca semua fitur & izin aplikasi ↓",
            "ur" to "ایپ کی تمام خصوصیات اور اجازتیں پڑھنے کے لیے نیچے سکرول کریں ↓",
            "ms" to "Tatal ke bawah untuk membaca semua ciri & kebenaran aplikasi ↓",
            "bn" to "সব বৈশিষ্ট্য ও অনুমতি পড়তে নিচে স্ক্রল করুন ↓",
            "fa" to "برای مطالعه کامل امکانات و دسترسی‌ها به پایین بروید ↓",
            "es" to "Desliza hacia abajo para leer funciones y permisos ↓",
            "de" to "Nach unten scrollen für alle Funktionen & Berechtigungen ↓",
            "ru" to "Прокрутите вниз, чтобы прочитать функции и разрешения ↓",
            "hi" to "सभी सुविधाएँ और अनुमतियाँ पढ़ने के लिए नीचे स्क्रॉल करें ↓",
            "zh" to "向下滚动查看所有应用功能和权限说明 ↓"
        ),
        "agree_cb" to mapOf(
            "ar" to "أوافق على سياسة الخصوصية وقراءة الشروط",
            "en" to "I agree to the Privacy Policy & Terms",
            "fr" to "J'accepte la politique de confidentialité et les conditions",
            "tr" to "Gizlilik Politikasını ve Şartları kabul ediyorum",
            "id" to "Saya menyetujui Kebijakan Privasi & Ketentuan",
            "ur" to "میں رازداری کی پالیسی اور شرائط سے متفق ہوں",
            "ms" to "Saya bersetuju dengan Dasar Privasi & Terma",
            "bn" to "আমি গোপনীয়তা নীতি ও শর্তাবলীতে সম্মত",
            "fa" to "با حریم خصوصی و قوانین موافقم",
            "es" to "Acepto la Política de privacidad y los Términos",
            "de" to "Ich stimme Datenschutz & Bedingungen zu",
            "ru" to "Я согласен с политикой и условиями",
            "hi" to "मैं गोपनीयता नीति और शर्तों से सहमत हूँ",
            "zh" to "我同意隐私政策与服务条款"
        ),
        "continue_btn" to mapOf(
            "ar" to "متابعة", "en" to "Continue", "fr" to "Continuer", "tr" to "Devam Et",
            "id" to "Lanjutkan", "ur" to "جاری رکھیں", "ms" to "Teruskan", "bn" to "চালিয়ে যান",
            "fa" to "ادامه", "es" to "Continuar", "de" to "Weiter", "ru" to "Продолжить",
            "hi" to "जारी रखें", "zh" to "继续"
        ),
        "choose_lang" to mapOf(
            "ar" to "اختر اللغة", "en" to "Choose Language", "fr" to "Choisir la langue",
            "tr" to "Dil Seçin", "id" to "Pilih Bahasa", "ur" to "زبان منتخب کریں",
            "ms" to "Pilih Bahasa", "bn" to "ভাষা নির্বাচন করুন", "fa" to "انتخاب زبان",
            "es" to "Elige el idioma", "de" to "Sprache wählen", "ru" to "Выберите язык",
            "hi" to "भाषा चुनें", "zh" to "选择语言"
        ),
        "location_title" to mapOf(
            "ar" to "تحديد الموقع", "en" to "Location", "fr" to "Localisation",
            "tr" to "Konum Belirle", "id" to "Tentukan Lokasi", "ur" to "مقام کا تعین",
            "ms" to "Tentukan Lokasi", "bn" to "অবস্থান নির্ধারণ", "fa" to "تعیین موقعیت",
            "es" to "Ubicación", "de" to "Standort", "ru" to "Местоположение",
            "hi" to "स्थान चुनें", "zh" to "设置位置"
        ),
        "city_not_set" to mapOf(
            "ar" to "لم يتم تحديد المدينة بعد", "en" to "City not detected yet",
            "fr" to "Ville non détectée", "tr" to "Şehir henüz belirlenmedi",
            "id" to "Kota belum terdeteksi", "ur" to "شہر ابھی متعین نہیں ہوا",
            "ms" to "Bandar belum dikesan", "bn" to "শহর এখনো নির্ধারিত হয়নি",
            "fa" to "شهر هنوز مشخص نشده", "es" to "Ciudad aún no detectada",
            "de" to "Stadt noch nicht erkannt", "ru" to "Город ещё не определён",
            "hi" to "शहर अभी निर्धारित नहीं है", "zh" to "尚未检测到城市"
        ),
        "auto_loc" to mapOf(
            "ar" to "تحديد الموقع تلقائياً", "en" to "Auto-Detect Location",
            "fr" to "Détecter automatiquement", "tr" to "Konumu Otomatik Bul",
            "id" to "Deteksi Lokasi Otomatis", "ur" to "مقام خودکار معلوم کریں",
            "ms" to "Kesan Lokasi Automatik", "bn" to "স্বয়ংক্রিয় অবস্থান নির্ণয়",
            "fa" to "تشخیص خودکار موقعیت", "es" to "Detectar ubicación automáticamente",
            "de" to "Standort automatisch erkennen", "ru" to "Определить автоматически",
            "hi" to "स्थान स्वतः पहचानें", "zh" to "自动检测位置"
        ),
        "choose_cat" to mapOf(
            "ar" to "اختر الفئة", "en" to "Choose Category", "fr" to "Choisir la catégorie",
            "tr" to "Kategori Seçin", "id" to "Pilih Kategori", "ur" to "زمرہ منتخب کریں",
            "ms" to "Pilih Kategori", "bn" to "বিভাগ নির্বাচন করুন", "fa" to "انتخاب دسته‌بندی",
            "es" to "Elige categoría", "de" to "Kategorie wählen", "ru" to "Выберите категорию",
            "hi" to "श्रेणी चुनें", "zh" to "选择类别"
        ),
        "muslim" to mapOf(
            "ar" to "مسلم", "en" to "Muslim", "fr" to "Musulman", "tr" to "Müslüman (Erkek)",
            "id" to "Muslim", "ur" to "مسلم", "ms" to "Muslim", "bn" to "মুসলিম",
            "fa" to "مسلمان (آقا)", "es" to "Musulmán", "de" to "Muslim", "ru" to "Мусульманин",
            "hi" to "मुस्लिम", "zh" to "穆斯林（男）"
        ),
        "muslimah" to mapOf(
            "ar" to "مسلمة", "en" to "Muslimah", "fr" to "Musulmane", "tr" to "Müslüman (Kadın)",
            "id" to "Muslimah", "ur" to "مسلمہ", "ms" to "Muslimah", "bn" to "মুসলিমা",
            "fa" to "مسلمان (بانو)", "es" to "Musulmana", "de" to "Muslima", "ru" to "Мусульманка",
            "hi" to "मुस्लिमा", "zh" to "穆斯林（女）"
        ),
        "next_btn" to mapOf(
            "ar" to "التالي", "en" to "Next", "fr" to "Suivant", "tr" to "İleri",
            "id" to "Berikutnya", "ur" to "اگلا", "ms" to "Seterusnya", "bn" to "পরবর্তী",
            "fa" to "بعدی", "es" to "Siguiente", "de" to "Weiter", "ru" to "Далее",
            "hi" to "आगे", "zh" to "下一步"
        ),
        "signin_opt" to mapOf(
            "ar" to "تسجيل الدخول (اختياري)", "en" to "Sign In (Optional)",
            "fr" to "Connexion (Facultatif)", "tr" to "Giriş Yap (İsteğe Bağlı)",
            "id" to "Masuk (Opsional)", "ur" to "سائن ان (اختیاری)",
            "ms" to "Log Masuk (Pilihan)", "bn" to "সাইন ইন (ঐচ্ছিক)",
            "fa" to "ورود به حساب (اختیاری)", "es" to "Iniciar sesión (Opcional)",
            "de" to "Anmelden (Optional)", "ru" to "Вход (необязательно)",
            "hi" to "साइन इन (वैकल्पिक)", "zh" to "登录（可选）"
        ),
        "gmail_btn" to mapOf(
            "ar" to "المتابعة عبر جيميل", "en" to "Continue with Gmail",
            "fr" to "Continuer avec Gmail", "tr" to "Gmail ile Devam Et",
            "id" to "Lanjutkan dengan Gmail", "ur" to "جی میل کے ساتھ جاری رکھیں",
            "ms" to "Teruskan dengan Gmail", "bn" to "জিমেইল দিয়ে চালিয়ে যান",
            "fa" to "ادامه با جیمیل", "es" to "Continuar con Gmail",
            "de" to "Mit Gmail fortfahren", "ru" to "Продолжить через Gmail",
            "hi" to "Gmail के साथ जारी रखें", "zh" to "使用 Gmail 继续"
        ),
        "skip_btn" to mapOf(
            "ar" to "تخطي", "en" to "Skip", "fr" to "Ignorer", "tr" to "Atla",
            "id" to "Lewati", "ur" to "چھوڑیں", "ms" to "Langkau", "bn" to "এড়িয়ে যান",
            "fa" to "رد کردن", "es" to "Omitir", "de" to "Überspringen", "ru" to "Пропустить",
            "hi" to "छोड़ें", "zh" to "跳过"
        ),
        "profile_title" to mapOf(
            "ar" to "ملفك الشخصي", "en" to "Your Profile", "fr" to "Votre profil",
            "tr" to "Profiliniz", "id" to "Profil Anda", "ur" to "آپ کا پروفائل",
            "ms" to "Profil Anda", "bn" to "আপনার প্রোফাইল", "fa" to "پروفایل شما",
            "es" to "Tu perfil", "de" to "Dein Profil", "ru" to "Ваш профиль",
            "hi" to "आपकी प्रोफ़ाइल", "zh" to "个人资料"
        ),
        "add_photo" to mapOf(
            "ar" to "إضافة صورة (اختياري)", "en" to "Add Photo (Optional)",
            "fr" to "Ajouter une photo (Facultatif)", "tr" to "Fotoğraf Ekle (İsteğe Bağlı)",
            "id" to "Tambah Foto (Opsional)", "ur" to "تصویر شامل کریں (اختیاری)",
            "ms" to "Tambah Foto (Pilihan)", "bn" to "ছবি যোগ করুন (ঐচ্ছিক)",
            "fa" to "افزودن تصویر (اختیاری)", "es" to "Añadir foto (Opcional)",
            "de" to "Foto hinzufügen (Optional)", "ru" to "Добавить фото (необязательно)",
            "hi" to "फ़ोटो जोड़ें (वैकल्पिक)", "zh" to "添加头像（可选）"
        ),
        "name_label" to mapOf(
            "ar" to "الاسم", "en" to "Name", "fr" to "Nom", "tr" to "İsim",
            "id" to "Nama", "ur" to "نام", "ms" to "Nama", "bn" to "নাম",
            "fa" to "نام", "es" to "Nombre", "de" to "Name", "ru" to "Имя",
            "hi" to "नाम", "zh" to "姓名"
        ),
        "demo_banner" to mapOf(
            "ar" to "الديمو التعريفي للتطبيق", "en" to "Interactive App Demo Tour",
            "fr" to "Visite guidée de l'application", "tr" to "Uygulama Tanıtım Turu",
            "id" to "Tur Demo Interaktif Aplikasi", "ur" to "ایپ کا تعارفی ڈیمو ٹور",
            "ms" to "Lawatan Demo Interaktif", "bn" to "ইন্টারেক্টিভ অ্যাপ ডেমো",
            "fa" to "تور آموزشی معرفی برنامه", "es" to "Tour interactivo de la app",
            "de" to "Interaktive App-Tour", "ru" to "Интерактивный обзор приложения",
            "hi" to "इंटरैक्टिव ऐप डेमो टूर", "zh" to "互动功能导览"
        ),
        "start_now" to mapOf(
            "ar" to "ابدأ الآن", "en" to "Start Now", "fr" to "Commencer",
            "tr" to "Şimdi Başla", "id" to "Mulai Sekarang", "ur" to "ابھی شروع کریں",
            "ms" to "Mula Sekarang", "bn" to "এখনই শুরু করুন", "fa" to "شروع کنید",
            "es" to "Empezar ahora", "de" to "Jetzt starten", "ru" to "Начать сейчас",
            "hi" to "अभी शुरू करें", "zh" to "立即开始"
        )
    )
    val entry = map[key] ?: return key
    return entry[lang] ?: entry["en"] ?: key
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun OnboardingComposeScreen(
    store: PrefsStore,
    avatarBitmap: Bitmap?,
    googleEmail: String,
    cityLabel: String,
    onLanguageSelected: (String) -> Unit,
    onDetectLocation: () -> Unit,
    onPickPhoto: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onFinishOnboarding: (startDemoNow: Boolean) -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    var privacyAgreed by remember { mutableStateOf(false) }
    var selectedLang by remember { mutableStateOf(store.appLanguage.ifBlank { "ar" }) }
    var selectedGender by remember { mutableStateOf(store.userGender.ifBlank { "male" }) }
    var nameText by remember { mutableStateOf(store.userName) }

    val isRtl = Strings.isRtl(selectedLang)

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
        ) {
            OnboardingIslamicBackdrop(modifier = Modifier.fillMaxSize())

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(tween(340)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(300))
                    val slideOut = slideOutHorizontally(tween(280)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(240))
                    slideIn togetherWith slideOut
                },
                label = "onboarding_pager"
            ) { targetPage ->
                when (targetPage) {
                    0 -> PrivacyTermsOnboardingPage(
                        lang = selectedLang,
                        customPrivacyTerms = store.devCustomPrivacyTerms,
                        agreed = privacyAgreed,
                        onAgreedChange = { privacyAgreed = it },
                        onContinue = {
                            store.termsAccepted = true
                            page = 1
                        }
                    )
                    1 -> LanguageLocationCategoryPage(
                        lang = selectedLang,
                        cityLabel = cityLabel,
                        selectedGender = selectedGender,
                        onSelectLang = { code ->
                            selectedLang = code
                            store.appLanguage = code
                            store.languageChosen = true
                            onLanguageSelected(code)
                        },
                        onDetectLocation = onDetectLocation,
                        onSelectGender = { g ->
                            selectedGender = g
                            store.userGender = g
                        },
                        onNext = {
                            store.languageChosen = true
                            store.userGender = selectedGender
                            page = 2
                        }
                    )
                    else -> ProfileAndSignInOnboardingPage(
                        lang = selectedLang,
                        avatarBitmap = avatarBitmap,
                        googleEmail = googleEmail,
                        nameText = nameText,
                        onNameChange = { nameText = it },
                        onPickPhoto = onPickPhoto,
                        onGoogleSignIn = onGoogleSignIn,
                        onSkipSignIn = {
                            val cleanName = nameText.trim()
                            if (cleanName.isNotEmpty()) store.userName = cleanName
                            store.termsAccepted = true
                            store.languageChosen = true
                            store.userGender = selectedGender
                            store.onboardingCompleted = true
                            onFinishOnboarding(true)
                        },
                        onOpenDemoDirectly = {
                            val cleanName = nameText.trim()
                            if (cleanName.isNotEmpty()) store.userName = cleanName
                            store.termsAccepted = true
                            store.languageChosen = true
                            store.userGender = selectedGender
                            store.onboardingCompleted = true
                            onFinishOnboarding(true)
                        },
                        onStartNow = {
                            val cleanName = nameText.trim()
                            if (cleanName.isNotEmpty()) store.userName = cleanName
                            store.termsAccepted = true
                            store.languageChosen = true
                            store.userGender = selectedGender
                            store.onboardingCompleted = true
                            onFinishOnboarding(true)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingIslamicBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun drawStar(cx: Float, cy: Float, radius: Float, alpha: Float) {
            val p = Path()
            for (i in 0 until 16) {
                val r = if (i % 2 == 0) radius else radius * 0.56f
                val ang = (i * 22.5) * PI / 180.0
                val x = cx + (r * cos(ang)).toFloat()
                val y = cy + (r * sin(ang)).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, color = GoldPrimary.copy(alpha = alpha), style = Stroke(width = 1.4.dp.toPx()))
            drawCircle(
                color = EmeraldPrimary.copy(alpha = alpha * 0.55f),
                radius = radius * 0.28f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        drawStar(w * 0.08f, h * 0.14f, 52.dp.toPx(), 0.10f)
        drawStar(w * 0.92f, h * 0.18f, 62.dp.toPx(), 0.09f)
        drawStar(w * 0.12f, h * 0.88f, 58.dp.toPx(), 0.08f)
        drawStar(w * 0.88f, h * 0.90f, 48.dp.toPx(), 0.08f)
    }
}

@Composable
private fun OnboardingStepDots(currentStep: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val active = (i == currentStep)
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (active) 22.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (active) GoldPrimary else GoldPrimary.copy(alpha = 0.28f))
            )
        }
    }
}

@Composable
private fun GoldenCrescentDomeEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.54f

        val outerR = w * 0.42f
        val innerR = w * 0.34f
        drawCircle(
            brush = Brush.linearGradient(listOf(GoldLight, GoldPrimary, Color(0xFFB58920))),
            radius = outerR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = CreamBg,
            radius = innerR,
            center = Offset(cx + w * 0.09f, cy - h * 0.10f)
        )

        val domeCx = cx + w * 0.06f
        val baseY = cy + h * 0.18f
        val topY = cy - h * 0.22f
        val domeW = w * 0.23f

        val dome = Path().apply {
            moveTo(domeCx - domeW, baseY)
            cubicTo(domeCx - domeW * 1.05f, baseY - h * 0.18f, domeCx - domeW * 0.35f, topY + h * 0.04f, domeCx, topY)
            cubicTo(domeCx + domeW * 0.35f, topY + h * 0.04f, domeCx + domeW * 1.05f, baseY - h * 0.18f, domeCx + domeW, baseY)
            close()
        }
        drawPath(
            dome,
            brush = Brush.verticalGradient(listOf(Color(0xFF158A68), EmeraldPrimary, EmeraldDark))
        )
        drawPath(dome, color = GoldPrimary, style = Stroke(width = 1.4.dp.toPx()))

        val facadeTop = baseY
        val facadeH = h * 0.14f
        drawRoundRect(
            color = EmeraldDark,
            topLeft = Offset(domeCx - domeW * 1.04f, facadeTop),
            size = Size(domeW * 2.08f, facadeH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = GoldPrimary,
            topLeft = Offset(domeCx - domeW * 1.04f, facadeTop),
            size = Size(domeW * 2.08f, facadeH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )
        for (offset in listOf(-0.56f, 0f, 0.56f)) {
            drawRoundRect(
                color = GoldLight,
                topLeft = Offset(domeCx + domeW * offset - w * 0.032f, facadeTop + facadeH * 0.28f),
                size = Size(w * 0.064f, facadeH * 0.62f),
                cornerRadius = CornerRadius(w * 0.032f, w * 0.032f)
            )
        }

        drawLine(
            color = GoldPrimary,
            start = Offset(domeCx, topY),
            end = Offset(domeCx, topY - h * 0.07f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(GoldPrimary, radius = w * 0.042f, center = Offset(domeCx, topY - h * 0.095f))
        drawCircle(CreamBg, radius = w * 0.032f, center = Offset(domeCx + w * 0.018f, topY - h * 0.105f))
    }
}

private data class PrivacySection(
    val title: String,
    val bullets: List<String>
)

// =========================================================================
// PAGE 1: Privacy & Terms (سياسة الخصوصية والشروط — مفصلة وواضحة)
// =========================================================================
@Composable
private fun PrivacyTermsOnboardingPage(
    lang: String,
    customPrivacyTerms: String = "",
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(256.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val outerArch = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.80f)
                    cubicTo(w * 0.90f, h * 0.86f, w * 0.80f, h * 0.87f, w * 0.72f, h * 0.89f)
                    cubicTo(w * 0.63f, h * 0.91f, w * 0.56f, h * 0.95f, w * 0.50f, h * 0.99f)
                    cubicTo(w * 0.44f, h * 0.95f, w * 0.37f, h * 0.91f, w * 0.28f, h * 0.89f)
                    cubicTo(w * 0.20f, h * 0.87f, w * 0.10f, h * 0.86f, 0f, h * 0.80f)
                    close()
                }
                drawPath(
                    outerArch,
                    brush = Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary, Color(0xFF073E2F)))
                )

                val innerTopArch = Path().apply {
                    moveTo(0f, h * 0.48f)
                    cubicTo(w * 0.08f, h * 0.44f, w * 0.10f, h * 0.33f, w * 0.18f, h * 0.30f)
                    cubicTo(w * 0.20f, h * 0.18f, w * 0.36f, h * 0.14f, w * 0.50f, h * 0.04f)
                    cubicTo(w * 0.64f, h * 0.14f, w * 0.80f, h * 0.18f, w * 0.82f, h * 0.30f)
                    cubicTo(w * 0.90f, h * 0.33f, w * 0.92f, h * 0.44f, w, h * 0.48f)
                }
                drawPath(innerTopArch, color = GoldPrimary.copy(alpha = 0.82f), style = Stroke(width = 2.4.dp.toPx()))

                val innerTopArchSecond = Path().apply {
                    moveTo(0f, h * 0.52f)
                    cubicTo(w * 0.10f, h * 0.48f, w * 0.13f, h * 0.37f, w * 0.21f, h * 0.34f)
                    cubicTo(w * 0.23f, h * 0.22f, w * 0.38f, h * 0.18f, w * 0.50f, h * 0.09f)
                    cubicTo(w * 0.62f, h * 0.18f, w * 0.77f, h * 0.22f, w * 0.79f, h * 0.34f)
                    cubicTo(w * 0.87f, h * 0.37f, w * 0.90f, h * 0.48f, w, h * 0.52f)
                }
                drawPath(innerTopArchSecond, color = GoldLight.copy(alpha = 0.42f), style = Stroke(width = 1.2.dp.toPx()))

                val bottomGoldTrim = Path().apply {
                    moveTo(0f, h * 0.80f)
                    cubicTo(w * 0.10f, h * 0.86f, w * 0.20f, h * 0.87f, w * 0.28f, h * 0.89f)
                    cubicTo(w * 0.37f, h * 0.91f, w * 0.44f, h * 0.95f, w * 0.50f, h * 0.99f)
                    cubicTo(w * 0.56f, h * 0.95f, w * 0.63f, h * 0.91f, w * 0.72f, h * 0.89f)
                    cubicTo(w * 0.80f, h * 0.87f, w * 0.90f, h * 0.86f, w, h * 0.80f)
                }
                drawPath(bottomGoldTrim, color = GoldPrimary, style = Stroke(width = 3.2.dp.toPx()))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 26.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = obText(lang, "app_name"),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(118.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = obText(lang, "app_name"),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 25.sp
                    ),
                    color = GoldLight
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = obText(lang, "app_sub"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.40f)),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = obText(lang, "privacy_title"),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.5.sp
                        ),
                        color = EmeraldDark
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, GoldPrimary, Color.Transparent)
                            )
                        )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = obText(lang, "scroll_hint"),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                val customSection = if (customPrivacyTerms.isNotBlank()) {
                    listOf(
                        PrivacySection(
                            title = Strings.tr(lang, "📜 شروط وتوضيحات إضافية", "📜 Additional Terms & Notes"),
                            bullets = customPrivacyTerms.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        )
                    )
                } else emptyList()
                val sections = customSection + listOf(
                    PrivacySection(
                        title = Strings.tr(lang, "1. خصوصية بياناتك وسريتها", "1. Data Privacy & Security"),
                        bullets = listOf(
                            Strings.tr(lang, "جميع بياناتك الشخصية وإعداداتك وجدول مهامك تُحفظ محلياً على جهازك فقط.", "All personal settings, schedules, and profile preferences are stored locally on your device."),
                            Strings.tr(lang, "لا نقوم ببيع أو مشاركة أو نقل بياناتك أو موقعك أو جهات اتصالك لأي أطراف خارجية أو شبكات إعلانية.", "We never sell, share, or transmit your personal data, location, or contacts to third parties or advertisers."),
                            Strings.tr(lang, "تسجيل الدخول عبر جيميل أو إضافة صورة الملف الشخصي اختياريان بالكامل ويمكنك استخدام التطبيق بدونهما.", "Gmail sign-in and profile photo are completely optional.")
                        )
                    ),
                    PrivacySection(
                        title = Strings.tr(lang, "2. مهام التطبيق الأساسية", "2. Core App Features"),
                        bullets = listOf(
                            Strings.tr(lang, "حساب مواقيت الصلاة بدقة فلكية عالية واتجاه القبلة بالبوصلة، مع تنبيهات الأذان والإقامة بأصوات قابلة للتخصيص.", "Accurate astronomical prayer times, Qibla compass, and customizable Adhan & Iqama audio alerts."),
                            Strings.tr(lang, "المصحف الشريف بالتلاوة والتفسير والبحث الصوتي، والأذكار اليومية، والمسبحة التفاعلية.", "Full Holy Quran with recitation, Tafsir, voice search, daily Adhkar, and interactive Tasbeeh."),
                            Strings.tr(lang, "منظم ذكي للمهام اليومية والجدول الدراسي (للمراحل الدراسية) والعبادات والعادات.", "Smart daily task & schedule organizer, habits tracker, and optional Fajr Wake-Up Call List."),
                            Strings.tr(lang, "ميزة «قائمة الفجر» الاختيارية لإيقاظ الأصدقاء وقت صلاة الفجر، ونظام الرقابة الأبوية الاختياري.", "Optional Family & Parental Control tools for screen-time balance and prayer-time focus.")
                        )
                    ),
                    PrivacySection(
                        title = Strings.tr(lang, "3. الأذونات التي يحتاجها التطبيق ولماذا", "3. Permissions & Why They Are Used"),
                        bullets = listOf(
                            Strings.tr(lang, "الموقع الجغرافي (GPS): يُستخدم حصرياً لتحديد مدينتك وحساب مواقيت الصلاة الدقيقة واتجاه القبلة.", "Location (GPS): Used strictly to determine your city for accurate prayer times and Qibla direction."),
                            Strings.tr(lang, "الإشعارات والمنبهات الدقيقة (Exact Alarms): لضمان تشغيل الأذان والإقامة وتنبيهات الجدول في وقتها دون تأخير.", "Notifications & Exact Alarms: Ensures Adhan, Iqama, and schedule reminders fire right on time."),
                            Strings.tr(lang, "جهات الاتصال والاتصال الهاتفي (اختياري): يُطلب فقط عند إضافتك لأصدقاء في «قائمة الفجر» لاختيار الرقم وإجراء مكالمة الإيقاظ وقت الفجر.", "Contacts & Phone Calls (Optional): Used only if you add friends to the Fajr Wake-Up List so you can pick numbers from contacts and place wake-up calls at Fajr."),
                            Strings.tr(lang, "إحصاءات الاستخدام والظهور فوق التطبيقات (اختياري): لتشغيل شاشة قفل وقت الصلاة ومراقبة وقت الشاشة والرقابة الأبوية.", "Usage Access & Display Over Apps (Optional): Powers prayer-time lock screen and parental screen-time controls when enabled."),
                            Strings.tr(lang, "إذن عدم الإزعاج (اختياري): لوضع الهاتف في الوضع الصامت تلقائياً داخل المسجد أو وقت الصلاة.", "Do Not Disturb (Optional): Automatically silences your phone during prayer or inside the mosque."),
                            Strings.tr(lang, "الكاميرا والميكروفون والملفات (اختياري): لمسح رمز QR للربط العائلي، والبحث الصوتي في القرآن، واختيار صورة شخصية أو صوت أذان.", "Camera, Microphone & Media (Optional): For Family QR pairing, Quran voice search, and choosing a profile photo or custom Adhan audio.")
                        )
                    ),
                    PrivacySection(
                        title = Strings.tr(lang, "4. شروط الاستخدام والتحكم الكامل", "4. Terms & User Control"),
                        bullets = listOf(
                            Strings.tr(lang, "لك كامل الحق في تفعيل أو تعطيل أي ميزة أو سحب أي إذن في أي وقت من الإعدادات.", "You remain in full control and can enable, disable, or revoke any permission or feature at any time."),
                            Strings.tr(lang, "بالموافقة والمتابعة، فإنك تقر بقراءة وفهم كيفية عمل التطبيق والأذونات اللازمة لتقديم خدماته.", "By continuing, you acknowledge understanding how the app works and how each permission supports its features.")
                        )
                    )
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sections.forEach { sec ->
                        Text(
                            text = sec.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        sec.bullets.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(GoldPrimary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        lineHeight = 21.sp,
                                        fontSize = 13.sp
                                    ),
                                    color = InkDark
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onAgreedChange(!agreed) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = agreed,
                    onCheckedChange = onAgreedChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = EmeraldPrimary,
                        uncheckedColor = EmeraldPrimary.copy(alpha = 0.6f),
                        checkmarkColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = obText(lang, "agree_cb"),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = InkDark
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onContinue,
                enabled = agreed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.38f),
                    disabledContentColor = Color.White.copy(alpha = 0.8f)
                ),
                border = BorderStroke(1.4.dp, if (agreed) GoldPrimary else GoldPrimary.copy(alpha = 0.35f))
            ) {
                Text(
                    text = obText(lang, "continue_btn"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }
        }
    }
}

// =========================================================================
// PAGE 2: Language (All 14 Languages), Location & Category (Exact 32769.jpg Icons)
// =========================================================================
@Composable
private fun LanguageLocationCategoryPage(
    lang: String,
    cityLabel: String,
    selectedGender: String,
    onSelectLang: (String) -> Unit,
    onDetectLocation: () -> Unit,
    onSelectGender: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = obText(lang, "app_name"),
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = obText(lang, "app_name"),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp
            ),
            color = EmeraldDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        OnboardingStepDots(currentStep = 1)
        Spacer(modifier = Modifier.height(14.dp))

        // 1. Language Selection Section (ALL supported languages)
        Text(
            text = obText(lang, "choose_lang"),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = EmeraldDark,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        val langs = Strings.supportedLanguages
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            langs.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (code, label, flag) ->
                        val active = (lang == code)
                        Surface(
                            onClick = { onSelectLang(code) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(50),
                            color = if (active) EmeraldPrimary else CardWhite,
                            border = BorderStroke(
                                width = if (active) 1.8.dp else 1.dp,
                                color = if (active) GoldPrimary else GoldPrimary.copy(alpha = 0.35f)
                            ),
                            shadowElevation = if (active) 3.dp else 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(text = flag, fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    ),
                                    color = if (active) Color.White else InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (active) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = GoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Location Section
        Text(
            text = obText(lang, "location_title"),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = EmeraldDark,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = cityLabel.ifBlank { obText(lang, "city_not_set") },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onDetectLocation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = obText(lang, "auto_loc"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Category Selection ("مسلم" vs "مسلمة" — crisp studio illustrations from reference 32769.jpg)
        Text(
            text = obText(lang, "choose_cat"),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = EmeraldDark,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryBustCard(
                label = obText(lang, "muslim"),
                isFemale = false,
                selected = selectedGender == "male",
                onClick = { onSelectGender("male") },
                modifier = Modifier.weight(1f)
            )
            CategoryBustCard(
                label = obText(lang, "muslimah"),
                isFemale = true,
                selected = selectedGender == "female",
                onClick = { onSelectGender("female") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            border = BorderStroke(1.4.dp, GoldPrimary)
        ) {
            Text(
                text = obText(lang, "next_btn"),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )
        }
    }
}

@Composable
private fun CategoryBustCard(
    label: String,
    isFemale: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(160.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Color(0xFFEAF6F1) else CardWhite,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) GoldPrimary else GoldPrimary.copy(alpha = 0.30f)
        ),
        shadowElevation = if (selected) 4.dp else 1.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(
                        id = if (isFemale) R.drawable.ic_category_muslimah else R.drawable.ic_category_muslim
                    ),
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(100.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    ),
                    color = if (selected) EmeraldDark else InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =========================================================================
// PAGE 3: Optional Google Sign-In, Profile Photo & Name, Demo & Start
// =========================================================================
@Composable
private fun ProfileAndSignInOnboardingPage(
    lang: String,
    avatarBitmap: Bitmap?,
    googleEmail: String,
    nameText: String,
    onNameChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSkipSignIn: () -> Unit,
    onOpenDemoDirectly: () -> Unit,
    onStartNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GoldenCrescentDomeEmblem(modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = obText(lang, "app_name"),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp
            ),
            color = EmeraldDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        OnboardingStepDots(currentStep = 2)
        Spacer(modifier = Modifier.height(14.dp))

        // 1. Optional Google Sign-In Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite,
            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f)),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = obText(lang, "signin_opt"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDark
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    onClick = onGoogleSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFD5DCD9)),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GoogleColorfulIcon(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (googleEmail.isNotBlank()) googleEmail else obText(lang, "gmail_btn"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onSkipSignIn) {
                    Text(
                        text = obText(lang, "skip_btn"),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = EmeraldPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Profile Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = obText(lang, "profile_title"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDark
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clickable { onPickPhoto() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = GoldPrimary,
                            radius = size.minDimension / 2f - 2.dp.toPx(),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(CreamBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = EmeraldPrimary.copy(alpha = 0.75f),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = obText(lang, "add_photo"),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = nameText,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                    },
                    placeholder = {
                        Text(text = obText(lang, "name_label"), color = InkMuted)
                    },
                    label = {
                        Text(text = obText(lang, "name_label"))
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = GoldPrimary.copy(alpha = 0.45f),
                        focusedLabelColor = EmeraldPrimary,
                        focusedTextColor = InkDark,
                        unfocusedTextColor = InkDark
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Demo Tour Banner Card
        Surface(
            onClick = onOpenDemoDirectly,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFBF7ED),
            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = obText(lang, "demo_banner"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDark
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Primary Start Now Button
        Button(
            onClick = onStartNow,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            border = BorderStroke(1.5.dp, GoldPrimary)
        ) {
            Text(
                text = obText(lang, "start_now"),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.5.sp
                )
            )
        }
    }
}

@Composable
private fun GoogleColorfulIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.20f
        val inset = strokeW / 2f
        val arcSize = Size(size.width - strokeW, size.height - strokeW)
        val topLeft = Offset(inset, inset)
        drawArc(Color(0xFFEA4335), startAngle = 215f, sweepAngle = 105f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 78f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        drawArc(Color(0xFF34A853), startAngle = 35f, sweepAngle = 108f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        drawArc(Color(0xFF4285F4), startAngle = -10f, sweepAngle = 48f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width * 0.94f, size.height * 0.50f),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}
