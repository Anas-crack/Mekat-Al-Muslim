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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                    .width(if (active) 24.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (active) GoldPrimary else EmeraldPrimary.copy(alpha = 0.24f))
            )
        }
    }
}

@Composable
private fun GoldenShieldMosqueLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Outer ornate shield path
        val shield = Path().apply {
            moveTo(cx, h * 0.04f)
            cubicTo(w * 0.78f, h * 0.08f, w * 0.92f, h * 0.14f, w * 0.92f, h * 0.20f)
            lineTo(w * 0.88f, h * 0.54f)
            cubicTo(w * 0.84f, h * 0.78f, w * 0.64f, h * 0.91f, cx, h * 0.97f)
            cubicTo(w * 0.36f, h * 0.91f, w * 0.16f, h * 0.78f, w * 0.12f, h * 0.54f)
            lineTo(w * 0.08f, h * 0.20f)
            cubicTo(w * 0.08f, h * 0.14f, w * 0.22f, h * 0.08f, cx, h * 0.04f)
            close()
        }
        drawPath(
            shield,
            brush = Brush.verticalGradient(listOf(GoldLight, GoldPrimary, Color(0xFFA67C18)))
        )

        // Inner emerald shield body
        val inner = Path().apply {
            moveTo(cx, h * 0.11f)
            cubicTo(w * 0.73f, h * 0.14f, w * 0.84f, h * 0.19f, w * 0.84f, h * 0.24f)
            lineTo(w * 0.81f, h * 0.53f)
            cubicTo(w * 0.77f, h * 0.73f, w * 0.61f, h * 0.84f, cx, h * 0.90f)
            cubicTo(w * 0.39f, h * 0.84f, w * 0.23f, h * 0.73f, w * 0.19f, h * 0.53f)
            lineTo(w * 0.16f, h * 0.24f)
            cubicTo(w * 0.16f, h * 0.19f, w * 0.27f, h * 0.14f, cx, h * 0.11f)
            close()
        }
        drawPath(
            inner,
            brush = Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary))
        )
        drawPath(inner, color = GoldLight.copy(alpha = 0.65f), style = Stroke(width = 1.4.dp.toPx()))

        // Golden Crescent & Star above Dome
        val moonCx = cx - w * 0.04f
        val moonCy = h * 0.31f
        val moonR = w * 0.11f
        drawCircle(GoldLight, radius = moonR, center = Offset(moonCx, moonCy))
        drawCircle(EmeraldDark, radius = moonR * 0.82f, center = Offset(moonCx + moonR * 0.38f, moonCy - moonR * 0.16f))
        drawCircle(GoldLight, radius = w * 0.026f, center = Offset(cx + w * 0.12f, h * 0.28f))

        // Mosque Dome & Minarets Silhouette in Gold
        val baseY = h * 0.71f
        val dome = Path().apply {
            moveTo(cx - w * 0.21f, baseY)
            cubicTo(cx - w * 0.22f, h * 0.49f, cx - w * 0.08f, h * 0.44f, cx, h * 0.42f)
            cubicTo(cx + w * 0.08f, h * 0.44f, cx + w * 0.22f, h * 0.49f, cx + w * 0.21f, baseY)
            close()
        }
        drawPath(dome, color = GoldPrimary)
        // Left & Right minarets
        drawRoundRect(
            color = GoldLight,
            topLeft = Offset(cx - w * 0.28f, h * 0.46f),
            size = Size(w * 0.06f, h * 0.25f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = GoldLight,
            topLeft = Offset(cx + w * 0.22f, h * 0.46f),
            size = Size(w * 0.06f, h * 0.25f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Mosque base
        drawRoundRect(
            color = GoldPrimary,
            topLeft = Offset(cx - w * 0.28f, baseY - 2f),
            size = Size(w * 0.56f, h * 0.07f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

// =========================================================================
// PAGE 1: Privacy & Terms (سياسة الخصوصية والشروط)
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
        // Emerald Gradient Header ending in symmetrical Islamic Arch with Gold border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val archPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.78f)
                    cubicTo(w * 0.76f, h * 0.90f, w * 0.62f, h * 0.99f, w * 0.50f, h * 0.99f)
                    cubicTo(w * 0.38f, h * 0.99f, w * 0.24f, h * 0.90f, 0f, h * 0.78f)
                    close()
                }
                drawPath(
                    archPath,
                    brush = Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary))
                )
                val goldTrim = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(w * 0.24f, h * 0.90f, w * 0.38f, h * 0.99f, w * 0.50f, h * 0.99f)
                    cubicTo(w * 0.62f, h * 0.99f, w * 0.76f, h * 0.90f, w, h * 0.78f)
                }
                drawPath(goldTrim, color = GoldPrimary, style = Stroke(width = 2.6.dp.toPx()))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 24.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GoldenShieldMosqueLogo(modifier = Modifier.size(92.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (ar) "ميقات المسلم" else "Miqat Al-Muslim",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    ),
                    color = GoldLight
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (ar) "تطبيق مواقيت الصلاة وإدارة الأبناء" else "Prayer Times & Family Care App",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Privacy & Terms White Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(22.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (ar) "سياسة الخصوصية والشروط" else "Privacy Policy & Terms",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        ),
                        color = EmeraldDark
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                // Thin Golden Ornamental Divider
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
                Spacer(modifier = Modifier.height(12.dp))

                val points = if (ar) {
                    listOf(
                        "حماية بيانات الموقع لتحديد مواقيت الصلاة والقبلة بدقة.",
                        "إرسال تنبيهات الأذان والإشعارات في أوقاتها الصحيحة.",
                        "الحفاظ التام على خصوصية العائلة وإدارة الأبناء.",
                        "عدم مشاركة أو بيع بياناتك لأي أطراف خارجية.",
                        "تشفير وحماية معلومات الحساب بسرية تامة."
                    )
                } else {
                    listOf(
                        "Location data is protected and used strictly for accurate prayer times & Qibla.",
                        "Delivers Adhan alerts and prayer notifications right on time.",
                        "Full protection for family privacy and child care controls.",
                        "Your data is never shared or sold to any third parties.",
                        "Account details are encrypted and kept strictly confidential."
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    points.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 22.sp,
                                    fontSize = 14.sp
                                ),
                                color = InkDark
                            )
                        }
                    }
                }
            }
        }

        // Checkbox + Primary Continue Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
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

            Spacer(modifier = Modifier.height(10.dp))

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
// PAGE 2: Language (All Supported Languages), Location & Category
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
        // Mini Logo + App Name + Step Dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            GoldenShieldMosqueLogo(modifier = Modifier.size(42.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (ar) "ميقات المسلم" else "Miqat Al-Muslim",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp
                ),
                color = EmeraldDark
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OnboardingStepDots(currentStep = 1)
        Spacer(modifier = Modifier.height(16.dp))

        // 1. Language Selection Section (ALL supported languages from Strings.kt!)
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
                                .height(48.dp),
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

        Spacer(modifier = Modifier.height(16.dp))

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

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Category Selection ("مسلم" vs "مسلمة" — minimalist faceless bust Canvas)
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

        Spacer(modifier = Modifier.height(20.dp))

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
                // Minimalist Faceless Upper-Body Silhouette (NO facial features, shoulders & chest only!)
                Canvas(modifier = Modifier.size(86.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val skinTone = Color(0xFFF2DFC4)

                    // Soft circular backdrop
                    drawCircle(
                        color = EmeraldPrimary.copy(alpha = 0.09f),
                        radius = w * 0.46f,
                        center = Offset(cx, h * 0.50f)
                    )

                    if (!isFemale) {
                        // MALE ("مسلم"): White Thobe shoulders & chest + emerald collar trim + blank head + white Taqiyah
                        val shoulders = Path().apply {
                            moveTo(w * 0.16f, h * 0.92f)
                            cubicTo(w * 0.17f, h * 0.67f, w * 0.30f, h * 0.60f, cx, h * 0.60f)
                            cubicTo(w * 0.70f, h * 0.60f, w * 0.83f, h * 0.67f, w * 0.84f, h * 0.92f)
                            close()
                        }
                        drawPath(shoulders, color = Color.White)
                        drawPath(shoulders, color = EmeraldPrimary, style = Stroke(width = 2.dp.toPx()))
                        // Emerald collar & center placket trim
                        drawLine(
                            color = EmeraldPrimary,
                            start = Offset(cx, h * 0.61f),
                            end = Offset(cx, h * 0.82f),
                            strokeWidth = 2.6.dp.toPx(),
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
                        // White Taqiyah cap with subtle emerald rim
                        val cap = Path().apply {
                            moveTo(cx - w * 0.17f, h * 0.30f)
                            cubicTo(cx - w * 0.16f, h * 0.14f, cx + w * 0.16f, h * 0.14f, cx + w * 0.17f, h * 0.30f)
                            close()
                        }
                        drawPath(cap, color = Color.White)
                        drawPath(cap, color = EmeraldPrimary, style = Stroke(width = 1.6.dp.toPx()))
                        drawLine(
                            color = GoldPrimary,
                            start = Offset(cx - w * 0.16f, h * 0.295f),
                            end = Offset(cx + w * 0.16f, h * 0.295f),
                            strokeWidth = 1.8.dp.toPx()
                        )
                    } else {
                        // FEMALE ("مسلمة"): Emerald Hijab draping smoothly over blank head & upper shoulders/chest
                        val hijabOuter = Path().apply {
                            moveTo(w * 0.16f, h * 0.92f)
                            cubicTo(w * 0.18f, h * 0.66f, w * 0.25f, h * 0.55f, w * 0.26f, h * 0.39f)
                            cubicTo(w * 0.26f, h * 0.17f, w * 0.74f, h * 0.17f, w * 0.74f, h * 0.39f)
                            cubicTo(w * 0.75f, h * 0.55f, w * 0.82f, h * 0.66f, w * 0.84f, h * 0.92f)
                            close()
                        }
                        drawPath(
                            hijabOuter,
                            brush = Brush.verticalGradient(listOf(EmeraldPrimary, EmeraldDark))
                        )
                        drawPath(hijabOuter, color = GoldPrimary.copy(alpha = 0.75f), style = Stroke(width = 1.6.dp.toPx()))
                        // Blank faceless face opening (NO eyes, nose, or mouth)
                        drawOval(
                            color = skinTone,
                            topLeft = Offset(cx - w * 0.145f, h * 0.27f),
                            size = Size(w * 0.29f, h * 0.30f)
                        )
                        // Delicate draped fold line under chin
                        val drape = Path().apply {
                            moveTo(w * 0.28f, h * 0.56f)
                            quadraticBezierTo(cx, h * 0.68f, w * 0.72f, h * 0.56f)
                        }
                        drawPath(drape, color = GoldLight.copy(alpha = 0.6f), style = Stroke(width = 1.6.dp.toPx()))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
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
// PAGE 3: Optional Google Sign-In, Profile Photo & Name, Demo & Start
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
        // Top Crescent & Mosque Dome Mini Emblem + App Name + Step Dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            GoldenShieldMosqueLogo(modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (ar) "ميقات المسلم" else "Miqat Al-Muslim",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp
                ),
                color = EmeraldDark
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OnboardingStepDots(currentStep = 2)
        Spacer(modifier = Modifier.height(16.dp))

        // 1. Optional Google Sign-In Card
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
