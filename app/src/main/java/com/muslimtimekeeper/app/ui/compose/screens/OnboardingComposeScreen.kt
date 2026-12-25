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
private val WarmOvalGold = Color(0xFFEDD9A3)
private val CardWhite = Color(0xFFFFFFFF)
private val InkDark = Color(0xFF14241E)
private val InkMuted = Color(0xFF536860)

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
    val ar = (selectedLang == "ar")

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
        ) {
            // Subtle translucent Islamic geometric pattern in corners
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
                        ar = ar,
                        agreed = privacyAgreed,
                        onAgreedChange = { privacyAgreed = it },
                        onContinue = {
                            store.termsAccepted = true
                            page = 1
                        }
                    )
                    1 -> LanguageLocationCategoryPage(
                        ar = ar,
                        selectedLang = selectedLang,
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
                        ar = ar,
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

/**
 * Golden Crescent embracing Emerald Mosque Dome emblem for Onboarding Page 3 (matching reference 32770.jpg).
 */
@Composable
private fun GoldenCrescentDomeEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.54f

        // Golden crescent wrapping around the left & bottom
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

        // Emerald Mosque Dome tucked cleanly inside the crescent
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

        // Mosque facade strip with 3 tiny golden arches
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

        // Tiny golden finial crescent on top of the dome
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
    ar: Boolean,
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Ornate Scalloped Emerald Islamic Arch Header (matching 32768.jpg) + Real App Logo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(256.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Outer Emerald Scalloped Arch Fill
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

                // Upper Scalloped Decorative Islamic Arch Frame (like 32768.jpg)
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

                // Bottom Golden Scalloped Trim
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
                // REAL APP LOGO (R.drawable.app_logo — exact 8-point golden star emblem)
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = if (ar) "شعار ميقات المسلم" else "Miqat Al-Muslim Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(118.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (ar) "ميقات المسلم" else "Miqat Al-Muslim",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 25.sp
                    ),
                    color = GoldLight
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (ar) "تطبيق مواقيت الصلاة وإدارة الأبناء" else "Prayer Times & Family Care App",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Comprehensive, Readable, Scrollable Privacy & Terms Card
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
                        text = if (ar) "سياسة الخصوصية والشروط" else "Privacy Policy & Terms",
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
                    text = if (ar) "مرر للأسفل لقراءة كافة مهام التطبيق والأذونات بالتفصيل ↓"
                           else "Scroll down to read all app features & permissions in detail ↓",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                val sections = if (ar) {
                    listOf(
                        PrivacySection(
                            title = "1. خصوصية بياناتك وسريتها",
                            bullets = listOf(
                                "جميع بياناتك الشخصية وإعداداتك وجدول مهامك تُحفظ محلياً على جهازك فقط.",
                                "لا نقوم ببيع أو مشاركة أو نقل بياناتك أو موقعك أو جهات اتصالك لأي أطراف خارجية أو شبكات إعلانية.",
                                "تسجيل الدخول عبر جيميل أو إضافة صورة الملف الشخصي اختياريان بالكامل ويمكنك استخدام التطبيق بدونهما."
                            )
                        ),
                        PrivacySection(
                            title = "2. مهام التطبيق الأساسية",
                            bullets = listOf(
                                "حساب مواقيت الصلاة بدقة فلكية عالية واتجاه القبلة بالبوصلة، مع تنبيهات الأذان والإقامة بأصوات قابلة للتخصيص.",
                                "المصحف الشريف بالتلاوة والتفسير والبحث الصوتي، والأذكار اليومية، والمسبحة التفاعلية.",
                                "منظم ذكي للمهام اليومية والجدول الدراسي (للمراحل الدراسية) والعبادات والعادات.",
                                "ميزة «قائمة الفجر» الاختيارية لإيقاظ الأصدقاء وقت صلاة الفجر.",
                                "نظام الرقابة الأبوية الاختياري لتنظيم وقت الشاشة وقفل التطبيقات وقت الصلاة وحماية الأبناء."
                            )
                        ),
                        PrivacySection(
                            title = "3. الأذونات التي يحتاجها التطبيق ولماذا",
                            bullets = listOf(
                                "الموقع الجغرافي (GPS): يُستخدم حصرياً لتحديد مدينتك وحساب مواقيت الصلاة الدقيقة واتجاه القبلة.",
                                "الإشعارات والمنبهات الدقيقة (Exact Alarms): لضمان تشغيل الأذان والإقامة وتنبيهات الجدول في وقتها بالثانية دون تأخير من النظام.",
                                "جهات الاتصال والاتصال الهاتفي (اختياري): يُطلب فقط عند إضافتك لأصدقاء في «قائمة الفجر» لاختيار الرقم بسهولة وإجراء مكالمة الإيقاظ تلقائياً عند تفعيلك للميزة.",
                                "إحصاءات الاستخدام والظهور فوق التطبيقات (اختياري): لتشغيل شاشة قفل وقت الصلاة ومراقبة وقت الشاشة والرقابة الأبوية عند تفعيلها.",
                                "إذن عدم الإزعاج (اختياري): لوضع الهاتف في الوضع الصامت تلقائياً أثناء تواجدك في المسجد أو وقت الصلاة.",
                                "الكاميرا والميكروفون والملفات (اختياري): لمسح رمز QR للربط العائلي، والبحث الصوتي في القرآن، واختيار صورة شخصية أو صوت أذان من هاتفك."
                            )
                        ),
                        PrivacySection(
                            title = "4. شروط الاستخدام والتحكم الكامل",
                            bullets = listOf(
                                "لك كامل الحق في تفعيل أو تعطيل أي ميزة أو سحب أي إذن في أي وقت من إعدادات الهاتف أو إعدادات التطبيق.",
                                "بالموافقة والمتابعة، فإنك تقر بقراءة وفهم كيفية عمل التطبيق والأذونات اللازمة لتقديم خدماته بأعلى دقة."
                            )
                        )
                    )
                } else {
                    listOf(
                        PrivacySection(
                            title = "1. Data Privacy & Security",
                            bullets = listOf(
                                "All personal settings, schedules, and profile preferences are stored locally on your device.",
                                "We never sell, share, or transmit your personal data, location, or contacts to third parties or advertisers.",
                                "Gmail sign-in and profile photo are completely optional."
                            )
                        ),
                        PrivacySection(
                            title = "2. Core App Features",
                            bullets = listOf(
                                "Accurate astronomical prayer times, Qibla compass, and customizable Adhan & Iqama audio alerts.",
                                "Full Holy Quran with recitation, Tafsir, voice search, daily Adhkar, and interactive Tasbeeh.",
                                "Smart daily task & schedule organizer, habits tracker, and optional Fajr Wake-Up Call List.",
                                "Optional Family & Parental Control tools for screen-time balance and prayer-time focus."
                            )
                        ),
                        PrivacySection(
                            title = "3. Permissions & Why They Are Used",
                            bullets = listOf(
                                "Location (GPS): Used strictly to determine your city for accurate prayer times and Qibla direction.",
                                "Notifications & Exact Alarms: Ensures Adhan, Iqama, and schedule reminders fire right on time.",
                                "Contacts & Phone Calls (Optional): Used only if you add friends to the Fajr Wake-Up List so you can pick numbers from contacts and place wake-up calls at Fajr.",
                                "Usage Access & Display Over Apps (Optional): Powers prayer-time lock screen and parental screen-time controls when enabled.",
                                "Do Not Disturb (Optional): Automatically silences your phone during prayer or inside the mosque.",
                                "Camera, Microphone & Media (Optional): For Family QR pairing, Quran voice search, and choosing a profile photo or custom Adhan audio."
                            )
                        ),
                        PrivacySection(
                            title = "4. Terms & User Control",
                            bullets = listOf(
                                "You remain in full control and can enable, disable, or revoke any permission or feature at any time.",
                                "By continuing, you acknowledge understanding how the app works and how each permission supports its features."
                            )
                        )
                    )
                }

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

        // Checkbox + Primary Continue Button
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
                    text = if (ar) "أوافق على سياسة الخصوصية وقراءة الشروط" else "I agree to the Privacy Policy & Terms",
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
                    text = if (ar) "متابعة" else "Continue",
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
// PAGE 2: Language (All Supported Languages), Location & Category (32769.jpg)
// =========================================================================
@Composable
private fun LanguageLocationCategoryPage(
    ar: Boolean,
    selectedLang: String,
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
        // Real App Logo stacked above App Name + Step Dots (exact match to 32769.jpg)
        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = if (ar) "شعار ميقات المسلم" else "Miqat Al-Muslim Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (ar) "ميقات المسلم" else "Miqat Al-Muslim",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp
            ),
            color = EmeraldDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        OnboardingStepDots(currentStep = 1)
        Spacer(modifier = Modifier.height(14.dp))

        // 1. Language Selection Section (ALL supported languages from Strings.kt)
        Text(
            text = if (ar) "اختر اللغة" else "Choose Language",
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
                        val active = (selectedLang == code)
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
            text = if (ar) "تحديد الموقع" else "Location",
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
                        text = cityLabel.ifBlank { if (ar) "لم يتم تحديد المدينة بعد" else "City not detected yet" },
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
                        text = if (ar) "تحديد الموقع تلقائياً" else "Auto-Detect Location",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Category Selection ("مسلم" vs "مسلمة" — minimalist faceless bust Canvas with warm golden oval)
        Text(
            text = if (ar) "اختر الفئة" else "Choose Category",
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
                label = if (ar) "مسلم" else "Muslim",
                isFemale = false,
                selected = selectedGender == "male",
                onClick = { onSelectGender("male") },
                modifier = Modifier.weight(1f)
            )
            CategoryBustCard(
                label = if (ar) "مسلمة" else "Muslimah",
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
                text = if (ar) "التالي" else "Next",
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
        modifier = modifier.height(152.dp),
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
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Minimalist Faceless Upper-Body Silhouette (NO facial features, warm golden oval backdrop like 32769.jpg)
                Canvas(modifier = Modifier.size(88.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val skinTone = Color(0xFFF2CBA8)

                    // Warm golden oval backdrop (matching 32769.jpg)
                    drawOval(
                        color = WarmOvalGold.copy(alpha = 0.72f),
                        topLeft = Offset(w * 0.08f, h * 0.24f),
                        size = Size(w * 0.84f, h * 0.62f)
                    )

                    if (!isFemale) {
                        // MALE ("مسلم"): White Thobe shoulders & chest + emerald collar trim + blank head + white Taqiyah
                        val shoulders = Path().apply {
                            moveTo(w * 0.16f, h * 0.92f)
                            cubicTo(w * 0.17f, h * 0.67f, w * 0.30f, h * 0.60f, cx, h * 0.60f)
                            cubicTo(w * 0.70f, h * 0.60f, w * 0.83f, h * 0.67f, w * 0.84f, h * 0.92f)
                            close()
                        }
                        drawPath(shoulders, color = Color(0xFFFAF9F5))
                        drawPath(shoulders, color = EmeraldDark, style = Stroke(width = 1.8.dp.toPx()))
                        // Emerald collar & center placket trim
                        drawLine(
                            color = EmeraldPrimary,
                            start = Offset(cx, h * 0.61f),
                            end = Offset(cx, h * 0.86f),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Neck
                        drawRoundRect(
                            color = skinTone,
                            topLeft = Offset(cx - w * 0.08f, h * 0.50f),
                            size = Size(w * 0.16f, h * 0.12f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        // Blank faceless head oval (NO eyes, nose, or mouth)
                        drawOval(
                            color = skinTone,
                            topLeft = Offset(cx - w * 0.17f, h * 0.22f),
                            size = Size(w * 0.34f, h * 0.34f)
                        )
                        drawOval(
                            color = EmeraldDark.copy(alpha = 0.75f),
                            topLeft = Offset(cx - w * 0.17f, h * 0.22f),
                            size = Size(w * 0.34f, h * 0.34f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        // White Taqiyah cap
                        val cap = Path().apply {
                            moveTo(cx - w * 0.175f, h * 0.30f)
                            cubicTo(cx - w * 0.16f, h * 0.13f, cx + w * 0.16f, h * 0.13f, cx + w * 0.175f, h * 0.30f)
                            close()
                        }
                        drawPath(cap, color = Color(0xFFFAF9F5))
                        drawPath(cap, color = EmeraldDark, style = Stroke(width = 1.5.dp.toPx()))
                    } else {
                        // FEMALE ("مسلمة"): Emerald Hijab draping smoothly over blank head & upper shoulders/chest
                        val hijabOuter = Path().apply {
                            moveTo(w * 0.16f, h * 0.92f)
                            cubicTo(w * 0.18f, h * 0.66f, w * 0.25f, h * 0.55f, w * 0.26f, h * 0.38f)
                            cubicTo(w * 0.26f, h * 0.16f, w * 0.74f, h * 0.16f, w * 0.74f, h * 0.38f)
                            cubicTo(w * 0.75f, h * 0.55f, w * 0.82f, h * 0.66f, w * 0.84f, h * 0.92f)
                            close()
                        }
                        drawPath(
                            hijabOuter,
                            brush = Brush.verticalGradient(listOf(Color(0xFF147A5E), EmeraldPrimary, EmeraldDark))
                        )
                        drawPath(hijabOuter, color = EmeraldDark, style = Stroke(width = 1.6.dp.toPx()))
                        // Blank faceless face opening (NO eyes, nose, or mouth)
                        drawOval(
                            color = skinTone,
                            topLeft = Offset(cx - w * 0.145f, h * 0.27f),
                            size = Size(w * 0.29f, h * 0.30f)
                        )
                        drawOval(
                            color = EmeraldDark.copy(alpha = 0.7f),
                            topLeft = Offset(cx - w * 0.145f, h * 0.27f),
                            size = Size(w * 0.29f, h * 0.30f),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        // Delicate draped fold line under chin
                        val drape = Path().apply {
                            moveTo(w * 0.28f, h * 0.56f)
                            quadraticBezierTo(cx, h * 0.68f, w * 0.72f, h * 0.56f)
                        }
                        drawPath(drape, color = EmeraldDark.copy(alpha = 0.65f), style = Stroke(width = 1.6.dp.toPx()))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    ),
                    color = if (selected) EmeraldDark else InkDark
                )
            }
        }
    }
}

// =========================================================================
// PAGE 3: Optional Google Sign-In, Profile Photo & Name, Demo & Start (32770.jpg)
// =========================================================================
@Composable
private fun ProfileAndSignInOnboardingPage(
    ar: Boolean,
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
        // Golden Crescent + Emerald Dome Emblem stacked above App Name (exact match to 32770.jpg)
        GoldenCrescentDomeEmblem(modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (ar) "ميقات المسلم" else "Miqat Al-Muslim",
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
                    text = if (ar) "تسجيل الدخول (اختياري)" else "Sign In (Optional)",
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
                            text = if (googleEmail.isNotBlank()) googleEmail
                                   else (if (ar) "المتابعة عبر جيميل" else "Continue with Gmail"),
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
                        text = if (ar) "تخطي" else "Skip",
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

        // 2. Profile Card (Dashed Circle Avatar Picker + Outlined Name Field)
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
                    text = if (ar) "ملفك الشخصي" else "Your Profile",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDark
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Dashed Circle Avatar Picker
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
                    // Small '+' badge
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
                    text = if (ar) "إضافة صورة (اختياري)" else "Add Photo (Optional)",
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
                        Text(
                            text = if (ar) "الاسم" else "Name",
                            color = InkMuted
                        )
                    },
                    label = {
                        Text(text = if (ar) "الاسم" else "Name")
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
                    text = if (ar) "الديمو التعريفي للتطبيق" else "Interactive App Demo Tour",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDark
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Primary Start Now Button ("ابدأ الآن")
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
                text = if (ar) "ابدأ الآن" else "Start Now",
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
        // Red top
        drawArc(Color(0xFFEA4335), startAngle = 215f, sweepAngle = 105f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        // Yellow left
        drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 78f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        // Green bottom
        drawArc(Color(0xFF34A853), startAngle = 35f, sweepAngle = 108f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Butt))
        // Blue right + bar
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
