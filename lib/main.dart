import 'dart:ui';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'services/native_bridge.dart';
import 'widgets/premium_widgets.dart';
import 'screens/home_screen.dart';
import 'screens/quran_screen.dart';
import 'screens/adhkar_screen.dart';
import 'screens/schedule_screen.dart';
import 'screens/prayer_screen.dart';
import 'screens/manage_screen.dart';
import 'screens/ai_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setPreferredOrientations([DeviceOrientation.portraitUp]);
  runApp(const MuslimMiqatApp());
}

class MuslimMiqatApp extends StatefulWidget {
  const MuslimMiqatApp({super.key});

  @override
  State<MuslimMiqatApp> createState() => _MuslimMiqatAppState();
}

class _MuslimMiqatAppState extends State<MuslimMiqatApp> with WidgetsBindingObserver {
  AppState _state = AppState.empty();
  bool _loaded = false;
  int _tabIndex = 0; // 0=Home, 1=Quran, 2=Adhkar, 3=Schedule, 4=Prayer, 5=Manage, 6=AI
  int _adhkarCategory = -1;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refreshState();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _refreshState();
    }
  }

  Future<void> _refreshState() async {
    try {
      final st = await NativeBridge.getDashboardState();
      if (mounted) {
        setState(() {
          _state = st;
          _loaded = true;
        });
      }
    } catch (_) {
      if (mounted) setState(() => _loaded = true);
    }
  }

  void _navigateTo(int tabIndex, {int? adhkarCat}) {
    setState(() {
      _tabIndex = tabIndex.clamp(0, 6);
      if (tabIndex == 2) {
        _adhkarCategory = adhkarCat ?? -1;
      } else {
        _adhkarCategory = -1;
      }
    });
    _refreshState();
  }

  @override
  Widget build(BuildContext context) {
    final isRam = _state.isRamadan;
    final isDark = _state.isDarkMode || isRam;
    final ar = _state.isArabic;

    final seedColor = isRam ? AppColors.ramadanGold : AppColors.normalAccent;

    return MaterialApp(
      debugShowCheckedModeBanner: false,
      title: ar ? 'ميقات المسلم' : 'Muslim Miqat',
      theme: ThemeData(
        useMaterial3: true,
        brightness: isDark ? Brightness.dark : Brightness.light,
        colorScheme: ColorScheme.fromSeed(
          seedColor: seedColor,
          brightness: isDark ? Brightness.dark : Brightness.light,
        ),
        scaffoldBackgroundColor: Colors.transparent,
      ),
      home: Directionality(
        textDirection: ar ? TextDirection.rtl : TextDirection.ltr,
        child: Container(
          decoration: BoxDecoration(
            gradient: isRam
                ? const LinearGradient(
                    begin: Alignment.topCenter,
                    end: Alignment.bottomCenter,
                    colors: [Color(0xFF060C1A), Color(0xFF0A1428), Color(0xFF070E1F)],
                  )
                : isDark
                    ? const LinearGradient(
                        begin: Alignment.topCenter,
                        end: Alignment.bottomCenter,
                        colors: [Color(0xFF0B1220), Color(0xFF0F172A)],
                      )
                    : const LinearGradient(
                        begin: Alignment.topCenter,
                        end: Alignment.bottomCenter,
                        colors: [Color(0xFFF0F9FF), Color(0xFFE0F2FE), Color(0xFFF8FAFC)],
                      ),
          ),
          child: Scaffold(
            backgroundColor: Colors.transparent,
            extendBody: true,
            appBar: _buildTopBar(ar, isRam, isDark),
            body: _loaded
                ? _buildActiveScreen()
                : Center(
                    child: CircularProgressIndicator(
                      color: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                    ),
                  ),
            bottomNavigationBar: _buildFloatingGlassNav(ar, isRam, isDark),
          ),
        ),
      ),
    );
  }

  PreferredSizeWidget _buildTopBar(bool ar, bool isRam, bool isDark) {
    final textColor = (isDark || isRam) ? Colors.white : const Color(0xFF0F172A);
    final subColor = isRam
        ? AppColors.ramadanGoldLight
        : (isDark ? Colors.white70 : const Color(0xFF0284C7));

    return AppBar(
      backgroundColor: Colors.transparent,
      elevation: 0,
      scrolledUnderElevation: 0,
      titleSpacing: 14,
      title: Row(
        children: [
          ClipRRect(
            borderRadius: BorderRadius.circular(10),
            child: Image.asset(
              'assets/images/app_logo.png',
              width: 34,
              height: 34,
              fit: BoxFit.cover,
            ),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  ar ? 'ميقات المسلم' : 'Muslim Miqat',
                  style: TextStyle(
                    color: textColor,
                    fontWeight: FontWeight.bold,
                    fontSize: 17,
                  ),
                ),
                if (_state.hijriDate.isNotEmpty)
                  Text(
                    _state.hijriDate,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(color: subColor, fontSize: 11, fontWeight: FontWeight.w500),
                  ),
              ],
            ),
          ),
        ],
      ),
      actions: [
        IconButton(
          tooltip: ar ? 'تبديل الوضع' : 'Toggle Theme',
          icon: Icon(
            _state.isDarkMode ? Icons.light_mode_rounded : Icons.dark_mode_rounded,
            color: isRam ? AppColors.ramadanGoldLight : textColor,
          ),
          onPressed: () async {
            await NativeBridge.setSetting('isDarkMode', !_state.isDarkMode);
            _refreshState();
          },
        ),
        IconButton(
          tooltip: ar ? 'الإنجازات والأوسمة' : 'Achievements',
          icon: Icon(
            Icons.emoji_events_rounded,
            color: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
          ),
          onPressed: () => _navigateTo(2, adhkarCat: 13),
        ),
      ],
    );
  }

  Widget _buildActiveScreen() {
    switch (_tabIndex) {
      case 0:
        return HomeScreen(
          state: _state,
          onNavigate: _navigateTo,
          onRefresh: _refreshState,
        );
      case 1:
        return QuranScreen(
          state: _state,
          onStateChanged: _refreshState,
        );
      case 2:
        return AdhkarScreen(
          state: _state,
          initialCategory: _adhkarCategory,
          onStateChanged: _refreshState,
          onSwitchTab: (idx) => _navigateTo(idx),
        );
      case 3:
        return ScheduleScreen(
          state: _state,
          onStateChanged: _refreshState,
        );
      case 4:
        return PrayerScreen(state: _state);
      case 5:
        return ManageScreen(
          state: _state,
          onStateChanged: _refreshState,
        );
      case 6:
        return AiScreen(state: _state);
      default:
        return HomeScreen(
          state: _state,
          onNavigate: _navigateTo,
          onRefresh: _refreshState,
        );
    }
  }

  Widget _buildFloatingGlassNav(bool ar, bool isRam, bool isDark) {
    final items = [
      (Icons.home_rounded, ar ? 'الرئيسية' : 'Home'),
      (Icons.menu_book_rounded, ar ? 'المصحف' : 'Quran'),
      (Icons.auto_awesome_rounded, ar ? 'الأذكار' : 'Adhkar'),
      (Icons.calendar_month_rounded, ar ? 'الجدول' : 'Schedule'),
      (Icons.mosque_rounded, ar ? 'الصلاة' : 'Prayer'),
      (Icons.tune_rounded, ar ? 'التحكم' : 'Manage'),
      (Icons.smart_toy_rounded, ar ? 'AI' : 'AI'),
    ];

    final activeColor = isRam ? AppColors.ramadanGold : AppColors.normalAccent;
    final inactiveColor = (isDark || isRam) ? Colors.white60 : const Color(0xFF64748B);

    return SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(10, 0, 10, 10),
        child: ClipRRect(
          borderRadius: BorderRadius.circular(24),
          child: BackdropFilter(
            filter: ImageFilter.blur(sigmaX: 16, sigmaY: 16),
            child: Container(
              height: 66,
              decoration: BoxDecoration(
                color: isRam
                    ? const Color(0xDD0D182F)
                    : (isDark ? const Color(0xDD111827) : const Color(0xE8FFFFFF)),
                borderRadius: BorderRadius.circular(24),
                border: Border.all(
                  color: isRam
                      ? AppColors.ramadanGold.withOpacity(0.4)
                      : (isDark ? Colors.white12 : Colors.black12),
                ),
                boxShadow: [
                  BoxShadow(
                    color: Colors.black.withOpacity(isDark || isRam ? 0.45 : 0.12),
                    blurRadius: 18,
                    offset: const Offset(0, 6),
                  ),
                ],
              ),
              // Strict Left-to-Right tab order: 0=Home .. 6=AI
              child: Directionality(
                textDirection: TextDirection.ltr,
                child: Row(
                  children: List.generate(items.length, (i) {
                    final selected = _tabIndex == i;
                    return Expanded(
                      child: InkWell(
                        onTap: () => _navigateTo(i),
                        borderRadius: BorderRadius.circular(18),
                        child: Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            AnimatedContainer(
                              duration: const Duration(milliseconds: 200),
                              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                              decoration: BoxDecoration(
                                color: selected ? activeColor.withOpacity(0.18) : Colors.transparent,
                                borderRadius: BorderRadius.circular(12),
                              ),
                              child: Icon(
                                items[i].$1,
                                size: selected ? 22 : 20,
                                color: selected ? activeColor : inactiveColor,
                              ),
                            ),
                            const SizedBox(height: 2),
                            Text(
                              items[i].$2,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                fontSize: 9.5,
                                fontWeight: selected ? FontWeight.bold : FontWeight.w500,
                                color: selected ? activeColor : inactiveColor,
                              ),
                            ),
                          ],
                        ),
                      ),
                    );
                  }),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
