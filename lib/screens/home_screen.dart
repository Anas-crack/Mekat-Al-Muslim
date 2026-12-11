import 'dart:async';
import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class HomeScreen extends StatefulWidget {
  final AppState state;
  final void Function(int tabIndex, {int? adhkarCat}) onNavigate;
  final VoidCallback onRefresh;

  const HomeScreen({
    super.key,
    required this.state,
    required this.onNavigate,
    required this.onRefresh,
  });

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  Timer? _tick;
  DateTime _now = DateTime.now();

  @override
  void initState() {
    super.initState();
    _tick = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() => _now = DateTime.now());
    });
  }

  @override
  void dispose() {
    _tick?.cancel();
    super.dispose();
  }

  String _formatHms(int diffMs) {
    final s = (diffMs ~/ 1000).clamp(0, 86400 * 7);
    final h = (s ~/ 3600).toString().padLeft(2, '0');
    final m = ((s % 3600) ~/ 60).toString().padLeft(2, '0');
    final sec = (s % 60).toString().padLeft(2, '0');
    return '$h:$m:$sec';
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final isRam = st.isRamadan;
    final isDark = st.isDarkMode;

    final totalSec = (st.dailyPhoneLimitMinutes * 60).clamp(1, 86400);
    final remSec = (totalSec - st.phoneSecondsUsedToday).clamp(0, totalSec);
    final remTimerStr = st.dailyTimerEnabled ? _formatHms(remSec * 1000) : (ar ? 'مغلق' : 'OFF');

    return RefreshIndicator(
      onRefresh: () async => widget.onRefresh(),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
        children: [
          // 1. RAMADAN PREMIUM SHOWCASE HERO (Left Phone) vs NORMAL CLEAN HERO
          if (isRam) _buildRamadanShowcaseHero(st, ar) else _buildNormalHero(st, ar, isDark, remTimerStr),

          // 2. ACTIVE SHIELD SPOTLIGHT CARD (Tappable -> Opens Achievements Screen)
          GlassCard(
            isRamadan: isRam,
            isDark: isDark,
            child: Column(
              children: [
                ShieldAuraSpotlight(
                  drawableName: st.activeBadgeDrawable,
                  size: 132,
                  onTap: () => widget.onNavigate(2, adhkarCat: 13),
                ),
                const SizedBox(height: 6),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
                  decoration: BoxDecoration(
                    gradient: isRam
                        ? const LinearGradient(colors: [Color(0xFFE8C068), Color(0xFFB87E25)])
                        : const LinearGradient(colors: [Color(0xFF0284C7), Color(0xFF0EA5E9)]),
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: Text(
                    st.showGmHero
                        ? '🌙 ${ar ? st.currentLevelNameAr : st.currentLevelNameEn}'
                        : (ar ? 'المستوى ${st.currentLevel} • ${st.currentLevelNameAr}' : 'Level ${st.currentLevel} • ${st.currentLevelNameEn}'),
                    style: TextStyle(
                      color: isRam ? const Color(0xFF0A1124) : Colors.white,
                      fontWeight: FontWeight.bold,
                      fontSize: 12,
                    ),
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  ar ? st.activeBadgeTitleAr : st.activeBadgeTitleEn,
                  style: TextStyle(
                    color: isDark || isRam ? Colors.white : const Color(0xFF0F172A),
                    fontSize: 18,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    _kpiChip('⭐', '${st.obediencePoints}', ar ? 'نقاط طاعتك' : 'Points', isRam),
                    const SizedBox(width: 6),
                    _kpiChip('📿', '${st.totalTasbeehCount}', ar ? 'التسبيحات' : 'Tasbeeh', isRam),
                    const SizedBox(width: 6),
                    _kpiChip(st.showGmHero ? '👑' : '🏆', st.showGmHero ? 'GM ${st.currentLevel}/5' : '${st.currentLevel}/10', ar ? 'المستوى' : 'Level', isRam),
                  ],
                ),
                const SizedBox(height: 10),
                SizedBox(
                  width: double.infinity,
                  child: ElevatedButton.icon(
                    onPressed: () => widget.onNavigate(2, adhkarCat: 13),
                    icon: const Icon(Icons.emoji_events, size: 18),
                    label: Text(ar ? 'عرض خانة الإنجازات والأوسمة' : 'Open Achievements & Badges'),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: isRam ? AppColors.ramadanGoldDark : const Color(0xFF0284C7),
                      foregroundColor: Colors.white,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                  ),
                ),
              ],
            ),
          ),

          // 3. 2x5 CIRCULAR QUICK-ACCESS ICON GRID
          GlassCard(
            isRamadan: isRam,
            isDark: isDark,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  ar ? '✨ الوصول السريع لأقسام التطبيق' : '✨ Quick Access Hub',
                  style: TextStyle(
                    color: isRam ? AppColors.ramadanGold : (isDark ? AppColors.normalSky : const Color(0xFF0284C7)),
                    fontWeight: FontWeight.bold,
                    fontSize: 14.5,
                  ),
                ),
                const SizedBox(height: 12),
                _buildQuickRow([
                  _QItem('📖', ar ? 'المصحف' : 'Quran', const Color(0xFF10B981), () => widget.onNavigate(1)),
                  _QItem('📿', ar ? 'الأذكار' : 'Adhkar', const Color(0xFF0284C7), () => widget.onNavigate(2, adhkarCat: -1)),
                  _QItem('🧿', ar ? 'السبحة' : 'Tasbeeh', const Color(0xFF312E81), () => widget.onNavigate(2, adhkarCat: 9)),
                  _QItem('🧭', ar ? 'القبلة' : 'Qibla', const Color(0xFF0EA5E9), () => widget.onNavigate(4)),
                  _QItem('📜', ar ? 'حدث اليوم' : 'History', const Color(0xFFD97706), () => widget.onNavigate(2, adhkarCat: 12)),
                ], isRam, isDark),
                const SizedBox(height: 12),
                _buildQuickRow([
                  _QItem('⭐', ar ? 'طاعتك' : 'Missions', const Color(0xFF7C3AED), () => widget.onNavigate(2, adhkarCat: 8)),
                  _QItem('🤲', ar ? 'الدعاء' : 'Duas', const Color(0xFF0891B2), () => widget.onNavigate(2, adhkarCat: 10)),
                  _QItem('📚', ar ? 'الختمة' : 'Khatmah', const Color(0xFF059669), () => widget.onNavigate(2, adhkarCat: 11)),
                  _QItem('⏰', ar ? 'الجدول' : 'Schedule', const Color(0xFFE11D48), () => widget.onNavigate(3)),
                  _QItem('🏆', ar ? 'الإنجازات' : 'Badges', const Color(0xFFCA8A04), () => widget.onNavigate(2, adhkarCat: 13)),
                ], isRam, isDark),
              ],
            ),
          ),

          // 4. ASK MUSLIM AI CTA
          SizedBox(
            width: double.infinity,
            height: 48,
            child: ElevatedButton.icon(
              onPressed: () => widget.onNavigate(6),
              icon: const Text('🤖', style: TextStyle(fontSize: 18)),
              label: Text(
                ar ? 'اسأل مسلم AI (أسئلة دينية والتحقق من الأحاديث)' : 'Ask Muslim AI (Islamic Q&A & Hadith Check)',
                style: const TextStyle(fontWeight: FontWeight.bold),
              ),
              style: ElevatedButton.styleFrom(
                backgroundColor: isRam ? const Color(0xFF162A47) : const Color(0xFF0F766E),
                foregroundColor: Colors.white,
                side: BorderSide(color: isRam ? AppColors.ramadanGold : Colors.transparent),
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildRamadanShowcaseHero(AppState st, bool ar) {
    final nowMs = _now.millisecondsSinceEpoch;
    final diffIftar = st.maghribMs - nowMs;
    final bannerTitle = diffIftar > 0 ? (ar ? 'متبقي للإفطار' : 'Time to Iftar') : (ar ? 'متبقي لصلاة ${st.nextPrayerName}' : 'Until ${st.nextPrayerName}');
    final bannerTime = diffIftar > 0 ? _formatHms(diffIftar) : _formatHms((st.nextPrayerMs - nowMs).clamp(0, 86400000));
    final pNames = {'Fajr': 'الفجر', 'Dhuhr': 'الظهر', 'Asr': 'العصر', 'Maghrib': 'المغرب', 'Isha': 'العشاء'};

    return GlassCard(
      isRamadan: true,
      isDark: true,
      child: Column(
        children: [
          const Text('🏮   🌙   🏮', style: TextStyle(fontSize: 22)),
          const SizedBox(height: 4),
          Text(
            ar ? 'رمضان كريم' : 'Ramadan Kareem',
            style: const TextStyle(color: AppColors.ramadanGold, fontSize: 24, fontWeight: FontWeight.bold),
          ),
          Text(
            '${st.hijriDate}  •  ${st.userName}',
            style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 12.5),
          ),
          const SizedBox(height: 12),

          // Horizontal Daily Progress Card (Left Phone!)
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: const Color(0xAA081222),
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: const Color(0x66D4AF37)),
            ),
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(ar ? 'إنجازك اليومي' : 'Daily Progress', style: const TextStyle(color: Colors.white, fontSize: 15, fontWeight: FontWeight.bold)),
                      const SizedBox(height: 4),
                      Text(
                        ar ? 'تابع التزامك اليومي بالصلوات والأذكار والقرآن • +${st.todayObediencePoints} نقطة اليوم' : 'Today: +${st.todayObediencePoints} pts',
                        style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 11.5),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 10),
                GoldenRingProgress(percent: st.todayTaskPct, size: 74, isGold: true),
              ],
            ),
          ),
          const SizedBox(height: 10),

          // 5 Prayer Times + Brushed Gold Iftar Countdown Banner
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: const Color(0xAA081222),
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: const Color(0x66D4AF37)),
            ),
            child: Column(
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(ar ? '🕒 مواقيت الصلاة' : '🕒 Prayer Times', style: const TextStyle(color: AppColors.ramadanGold, fontWeight: FontWeight.bold, fontSize: 13)),
                    GestureDetector(
                      onTap: () => widget.onNavigate(4),
                      child: Text(ar ? 'عرض الكل ›' : 'View All ›', style: const TextStyle(color: Color(0xFF94A3B8), fontSize: 11)),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: ['Fajr', 'Dhuhr', 'Asr', 'Maghrib', 'Isha'].map((pk) {
                    return Expanded(
                      child: Container(
                        margin: const EdgeInsets.symmetric(horizontal: 2),
                        padding: const EdgeInsets.symmetric(vertical: 6),
                        decoration: BoxDecoration(
                          color: const Color(0x8812223A),
                          borderRadius: BorderRadius.circular(10),
                          border: Border.all(color: const Color(0x33D4AF37)),
                        ),
                        child: Column(
                          children: [
                            Text(ar ? pNames[pk]! : pk, style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 10)),
                            const SizedBox(height: 2),
                            Text(st.todayPrayers[pk] ?? '--:--', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 11)),
                          ],
                        ),
                      ),
                    );
                  }).toList(),
                ),
                const SizedBox(height: 8),
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.symmetric(vertical: 9),
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(colors: [Color(0xFFE8C068), Color(0xFFB87E25)]),
                    borderRadius: BorderRadius.circular(13),
                  ),
                  child: Column(
                    children: [
                      Text(bannerTitle, style: const TextStyle(color: Color(0xFF1E1506), fontWeight: FontWeight.bold, fontSize: 11.5)),
                      Text(bannerTime, style: const TextStyle(color: Color(0xFF0A1124), fontWeight: FontWeight.w900, fontSize: 19)),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 10),

          // 2x2 Glass Shortcuts (الأذكار | المصحف الشريف / القبلة | الأوسمة)
          Row(
            children: [
              Expanded(child: _ramShortcut('🌙', ar ? 'الأذكار' : 'Adhkar', () => widget.onNavigate(2, adhkarCat: -1))),
              const SizedBox(width: 8),
              Expanded(child: _ramShortcut('📖', ar ? 'المصحف الشريف' : 'Quran', () => widget.onNavigate(1))),
            ],
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(child: _ramShortcut('🧭', ar ? 'القبلة' : 'Qibla', () => widget.onNavigate(4))),
              const SizedBox(width: 8),
              Expanded(child: _ramShortcut('🏆', ar ? 'الأوسمة' : 'Badges', () => widget.onNavigate(2, adhkarCat: 13))),
            ],
          ),
        ],
      ),
    );
  }

  Widget _ramShortcut(String icon, String label, VoidCallback onTap) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 11, horizontal: 10),
        decoration: BoxDecoration(
          color: const Color(0xAA0E1B31),
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: const Color(0x66D4AF37)),
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Text(icon, style: const TextStyle(fontSize: 16)),
            const SizedBox(width: 6),
            Text(label, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 13)),
          ],
        ),
      ),
    );
  }

  Widget _buildNormalHero(AppState st, bool ar, bool isDark, String remTimerStr) {
    final hr = _now.hour;
    final greet = ar ? (hr < 12 ? '☀️ صباح الخير' : '🌙 مساء الخير') : (hr < 12 ? '☀️ Good Morning' : '🌙 Good Evening');
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: isDark ? const [Color(0xFF0F2942), Color(0xFF0C4A6E)] : const [Color(0xFF0284C7), Color(0xFF0369A1)],
        ),
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: const Color(0x667DD3FC)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(greet, style: const TextStyle(color: Color(0xFFD1FAE5), fontWeight: FontWeight.bold, fontSize: 13.5)),
          const SizedBox(height: 4),
          Text('${st.userName} 👋', style: const TextStyle(color: Colors.white, fontSize: 23, fontWeight: FontWeight.bold)),
          Text(st.hijriDate, style: const TextStyle(color: Color(0xFFA7F3D0), fontSize: 12)),
          const SizedBox(height: 12),
          Row(
            children: [
              _miniPill(remTimerStr, ar ? 'المتبقي' : 'Left'),
              const SizedBox(width: 6),
              _miniPill(st.nextPrayerName, ar ? 'الصلاة' : 'Prayer'),
              const SizedBox(width: 6),
              _miniPill('${st.appRulesCount}', ar ? 'تطبيقات' : 'Apps'),
              const SizedBox(width: 6),
              _miniPill(st.webSafetyEnabled ? '✓' : '✕', ar ? 'الويب' : 'Web'),
            ],
          ),
        ],
      ),
    );
  }

  Widget _miniPill(String val, String lbl) {
    return Expanded(
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 8, horizontal: 4),
        decoration: BoxDecoration(color: Colors.white.withOpacity(0.16), borderRadius: BorderRadius.circular(14)),
        child: Column(
          children: [
            Text(val, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 13), maxLines: 1, overflow: TextOverflow.ellipsis),
            Text(lbl, style: const TextStyle(color: Color(0xFFD1FAE5), fontSize: 10)),
          ],
        ),
      ),
    );
  }

  Widget _kpiChip(String icon, String val, String lbl, bool isRam) {
    return Expanded(
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 8),
        decoration: BoxDecoration(
          color: const Color(0x440F172A),
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: isRam ? const Color(0x55D4AF37) : const Color(0x33FFFFFF)),
        ),
        child: Column(
          children: [
            Text(icon, style: const TextStyle(fontSize: 14)),
            Text(val, style: const TextStyle(color: Color(0xFFFDE68A), fontWeight: FontWeight.bold, fontSize: 14)),
            Text(lbl, style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 10)),
          ],
        ),
      ),
    );
  }

  Widget _buildQuickRow(List<_QItem> items, bool isRam, bool isDark) {
    return Row(
      children: items.map((it) {
        return Expanded(
          child: GestureDetector(
            onTap: it.onTap,
            child: Column(
              children: [
                Container(
                  width: 50,
                  height: 50,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: isRam ? const Color(0xFF13223A) : it.color,
                    border: Border.all(color: isRam ? AppColors.ramadanGold : Colors.white.withOpacity(0.4)),
                  ),
                  child: Text(it.icon, style: const TextStyle(fontSize: 22)),
                ),
                const SizedBox(height: 5),
                Text(
                  it.label,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    color: isDark || isRam ? Colors.white : const Color(0xFF0F172A),
                    fontSize: 11,
                    fontWeight: FontWeight.bold,
                  ),
                ),
              ],
            ),
          ),
        );
      }).toList(),
    );
  }
}

class _QItem {
  final String icon;
  final String label;
  final Color color;
  final VoidCallback onTap;
  _QItem(this.icon, this.label, this.color, this.onTap);
}
