import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';
import 'achievements_screen.dart';

class AdhkarScreen extends StatefulWidget {
  final AppState state;
  final int initialCategory; // -1 = Menu
  final VoidCallback onStateChanged;
  final void Function(int tabIndex) onSwitchTab;

  const AdhkarScreen({
    super.key,
    required this.state,
    required this.initialCategory,
    required this.onStateChanged,
    required this.onSwitchTab,
  });

  @override
  State<AdhkarScreen> createState() => _AdhkarScreenState();
}

class _AdhkarScreenState extends State<AdhkarScreen> {
  late int _cat;
  List<dynamic> _items = [];
  int _idx = 0;
  int _count = 0;
  bool _loading = false;
  String _onThisDayText = '';
  String _onThisDayDate = '';

  @override
  void initState() {
    super.initState();
    _cat = widget.initialCategory;
    if (_cat >= 0) _loadCategory(_cat);
  }

  @override
  void didUpdateWidget(covariant AdhkarScreen oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.initialCategory != oldWidget.initialCategory) {
      _cat = widget.initialCategory;
      if (_cat >= 0) _loadCategory(_cat);
    }
  }

  Future<void> _loadCategory(int c) async {
    setState(() {
      _cat = c;
      _idx = 0;
      _count = 0;
    });
    if (c == 12) {
      setState(() => _loading = true);
      final data = await NativeBridge.fetchOnThisDay();
      if (mounted) {
        setState(() {
          _onThisDayDate = (data['hijriDate'] ?? widget.state.hijriDate).toString();
          _onThisDayText = (data['content'] ?? '').toString();
          _loading = false;
        });
      }
      return;
    }
    if (c == 8 || c == 11 || c == 13) return;
    setState(() => _loading = true);
    final list = await NativeBridge.getAdhkarCategory(c);
    if (mounted) {
      setState(() {
        _items = list;
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_cat == 13) {
      return AchievementsScreen(
        state: widget.state,
        onBack: () => setState(() => _cat = -1),
      );
    }
    if (_cat == 8) return _buildMissionsScreen();
    if (_cat == 11) return _buildKhatmahScreen();
    if (_cat == 12) return _buildOnThisDayScreen();
    if (_cat == 10) return _buildDuaScreen();
    if (_cat >= 0) return _buildReaderScreen();
    return _buildMenuScreen();
  }

  Widget _buildMenuScreen() {
    final st = widget.state;
    final ar = st.isArabic;
    final isRam = st.isRamadan;
    final isDark = st.isDarkMode;

    final cats = <_CatDef>[
      _CatDef(8, '⭐', ar ? 'طاعتك' : 'Missions', const Color(0xFF3D2B10)),
      if (st.khatmahSystemEnabled) _CatDef(11, '📖', ar ? 'نظام الختمات' : 'Khatmah', const Color(0xFF3B270C)),
      _CatDef(9, '📿', ar ? 'السبحة الحرة' : 'Free Tasbeeh', const Color(0xFF0F313D)),
      _CatDef(10, '🤲', ar ? 'الدعاء' : 'Duas', const Color(0xFF3B1330)),
      _CatDef(1, '☀️', ar ? 'أذكار الصباح' : 'Morning', const Color(0xFF3B3112)),
      _CatDef(2, '🌙', ar ? 'أذكار المساء' : 'Evening', const Color(0xFF1E224A)),
      _CatDef(3, '🛏️', ar ? 'أذكار النوم' : 'Sleep', const Color(0xFF2D1B4E)),
      _CatDef(6, '🕌', ar ? 'بعد الصلاة' : 'Post-Prayer', const Color(0xFF10382C)),
      _CatDef(4, '🌅', ar ? 'الاستيقاظ' : 'Waking Up', const Color(0xFF3E2414)),
      _CatDef(0, '📿', ar ? 'تسبيح يومي' : 'Daily Tasbeeh', const Color(0xFF102E44)),
      _CatDef(5, '🛡️', ar ? 'حصن المسلم' : 'Hisn Muslim', const Color(0xFF123824)),
      _CatDef(7, '💚', ar ? 'الصلاة على النبي' : 'Salawat', const Color(0xFF3B122B)),
      _CatDef(12, '📜', ar ? 'حدث اليوم' : 'On This Day', const Color(0xFF3D2B10)),
      _CatDef(13, '🏆', ar ? 'الإنجازات' : 'Achievements', const Color(0xFF3D2B10)),
    ];

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        // Ramadan Right-Phone Showcase Section (ONLY in RAMADAN theme!)
        if (isRam)
          GlassCard(
            isRamadan: true,
            isDark: true,
            child: Column(
              children: [
                // 1. الورد اليومي with Golden Play Button -> Mushaf
                GestureDetector(
                  onTap: () => widget.onSwitchTab(1),
                  child: Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: const Color(0x88112038),
                      borderRadius: BorderRadius.circular(16),
                      border: Border.all(color: const Color(0x66D4AF37)),
                    ),
                    child: Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(ar ? '📖 الورد اليومي:' : '📖 Daily Quran Wird:', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 14)),
                              Text(ar ? 'متابعة القراءة من صفحة ${st.lastMushafPage}' : 'Continue from Page ${st.lastMushafPage}', style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 11.5)),
                            ],
                          ),
                        ),
                        Container(
                          width: 38,
                          height: 38,
                          decoration: const BoxDecoration(shape: BoxShape.circle, color: AppColors.ramadanGold),
                          child: const Icon(Icons.play_arrow, color: Color(0xFF0A1124)),
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 10),

                // 2. Ornate Verse Plaque
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 12),
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(colors: [Color(0xFF15243D), Color(0xFF0B1628)]),
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(color: const Color(0xFFD4AF37)),
                  ),
                  child: Column(
                    children: [
                      const Text('۞  ﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾  ۞', textAlign: TextAlign.center, style: TextStyle(color: AppColors.ramadanGold, fontSize: 16.5, fontWeight: FontWeight.bold)),
                      const SizedBox(height: 4),
                      Text(ar ? 'سورة الرعد - آية 28' : 'Surah Ar-Ra\'d • Verse 28', style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 11)),
                    ],
                  ),
                ),
                const SizedBox(height: 10),

                // 3. Side-by-Side Morning & Evening Adhkar
                Row(
                  children: [
                    Expanded(child: _ramQuickAdhkar('☀️', ar ? 'أذكار الصباح' : 'Morning', () => _loadCategory(1))),
                    const SizedBox(width: 8),
                    Expanded(child: _ramQuickAdhkar('🌙', ar ? 'أذكار المساء' : 'Evening', () => _loadCategory(2))),
                  ],
                ),
                const SizedBox(height: 10),

                // 4. Embedded Live Electronic Tasbeeh Ring
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: const Color(0x88112038),
                    borderRadius: BorderRadius.circular(18),
                    border: Border.all(color: const Color(0x66D4AF37)),
                  ),
                  child: Column(
                    children: [
                      Text(ar ? '📿 المسبحة الإلكترونية' : '📿 Electronic Tasbeeh', style: const TextStyle(color: AppColors.ramadanGold, fontWeight: FontWeight.bold)),
                      const SizedBox(height: 8),
                      CircularTasbeehRing(
                        count: st.freeTasbeehCount % 100,
                        target: 100,
                        isGold: true,
                        size: 136,
                        onTap: () async {
                          final res = await NativeBridge.incrementTasbeeh(isFree: true);
                          widget.onStateChanged();
                          if (res['awarded100'] == true && mounted) {
                            ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(ar ? '🎉 أتممت 100 تسبيحة (+5 نقاط)' : '🎉 100 Tasbeeh (+5 pts)')));
                          }
                        },
                      ),
                      const SizedBox(height: 10),
                      ElevatedButton(
                        onPressed: () => _loadCategory(9),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppColors.ramadanGold,
                          foregroundColor: const Color(0xFF0A1124),
                          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
                        ),
                        child: Text(ar ? 'سبحان الله وبحمده  (السبحة الحرة)' : 'SubhanAllah (Free Tasbeeh)', style: const TextStyle(fontWeight: FontWeight.bold)),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          )
        else
          Container(
            margin: const EdgeInsets.only(bottom: 12),
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              gradient: const LinearGradient(colors: [Color(0xFF0284C7), Color(0xFF0369A1)]),
              borderRadius: BorderRadius.circular(20),
            ),
            child: Column(
              children: [
                Text(ar ? '📿 قائمة الأذكار ووردك اليومي' : '📿 Adhkar Library & Daily Wird', style: const TextStyle(color: Colors.white, fontSize: 18, fontWeight: FontWeight.bold)),
                const SizedBox(height: 4),
                Text('🗓️ ${st.hijriDate}  •  ${ar ? "إجمالي التسبيحات" : "Tasbeeh"}: ${st.totalTasbeehCount}', style: const TextStyle(color: Color(0xFFE0F2FE), fontSize: 12)),
              ],
            ),
          ),

        // Clean 3-Column Adhkar Category Grid (Zero clutter!)
        GridView.builder(
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          itemCount: cats.length,
          gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(crossAxisCount: 3, mainAxisSpacing: 8, crossAxisSpacing: 8, childAspectRatio: 0.95),
          itemBuilder: (_, i) {
            final c = cats[i];
            return GestureDetector(
              onTap: () => _loadCategory(c.idx),
              child: Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: isRam ? const Color(0xCC112038) : (isDark ? c.darkBg : Colors.white),
                  borderRadius: BorderRadius.circular(18),
                  border: Border.all(color: isRam ? const Color(0x66D4AF37) : (isDark ? const Color(0xFF334155) : const Color(0xFFCBD5E1))),
                ),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(c.icon, style: const TextStyle(fontSize: 28)),
                    const SizedBox(height: 6),
                    Text(
                      c.title,
                      textAlign: TextAlign.center,
                      maxLines: 2,
                      style: TextStyle(color: isDark || isRam ? Colors.white : const Color(0xFF0F172A), fontSize: 12, fontWeight: FontWeight.bold),
                    ),
                  ],
                ),
              ),
            );
          },
        ),
      ],
    );
  }

  Widget _ramQuickAdhkar(String icon, String title, VoidCallback onTap) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 14),
        decoration: BoxDecoration(
          color: const Color(0x88112038),
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: const Color(0x66D4AF37)),
        ),
        child: Column(
          children: [
            Text(icon, style: const TextStyle(fontSize: 24)),
            const SizedBox(height: 4),
            Text(title, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 13)),
          ],
        ),
      ),
    );
  }

  Widget _buildReaderScreen() {
    final st = widget.state;
    final ar = st.isArabic;
    if (_loading) return const Center(child: CircularProgressIndicator());
    if (_items.isEmpty) {
      return Center(child: TextButton(onPressed: () => setState(() => _cat = -1), child: const Text('← عودة')));
    }
    final item = _items[_idx.clamp(0, _items.length - 1)] as Map<String, dynamic>;
    final target = (item['target'] ?? 33) as int;
    final isFree = _cat == 9;

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            TextButton.icon(onPressed: () => setState(() => _cat = -1), icon: const Icon(Icons.arrow_back), label: Text(ar ? 'القائمة' : 'Menu')),
            Text('${_idx + 1} / ${_items.length}', style: const TextStyle(color: AppColors.ramadanGold, fontWeight: FontWeight.bold)),
          ],
        ),
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Column(
            children: [
              Text(
                (item['textAr'] ?? item['titleAr'] ?? '').toString(),
                textAlign: TextAlign.center,
                style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontSize: 21, height: 1.7, fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 10),
              if ((item['fadlAr'] ?? '').toString().isNotEmpty)
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(color: const Color(0x440F172A), borderRadius: BorderRadius.circular(12)),
                  child: Text(
                    (item['fadlAr'] ?? '').toString(),
                    textAlign: TextAlign.center,
                    style: const TextStyle(color: Color(0xFFFDE68A), fontSize: 12.5),
                  ),
                ),
            ],
          ),
        ),
        const SizedBox(height: 8),
        Center(
          child: CircularTasbeehRing(
            count: isFree ? st.freeTasbeehCount : _count,
            target: target,
            isGold: st.isRamadan,
            size: 168,
            onTap: () async {
              final res = await NativeBridge.incrementTasbeeh(isFree: isFree);
              widget.onStateChanged();
              if (isFree) {
                if (res['awarded100'] == true && mounted) {
                  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(ar ? '🎉 أتممت 100 تسبيحة (+5 نقاط طاعة)' : '🎉 100 Tasbeeh (+5 pts)')));
                }
              } else {
                setState(() => _count++);
                if (_count >= target) {
                  if (_idx < _items.length - 1) {
                    setState(() {
                      _idx++;
                      _count = 0;
                    });
                  } else {
                    final mKey = _cat == 1 ? 'morning_adhkar' : (_cat == 2 ? 'evening_adhkar' : (_cat == 3 ? 'sleep_adhkar' : 'adhkar_$_cat'));
                    await NativeBridge.completeMission(mKey, points: 5);
                    widget.onStateChanged();
                    if (mounted) {
                      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(ar ? '🎉 أتممت الورد كاملاً! (+5 نقاط طاعة)' : '🎉 Wird complete! (+5 pts)')));
                    }
                  }
                }
              }
            },
          ),
        ),
        const SizedBox(height: 14),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceEvenly,
          children: [
            ElevatedButton(
              onPressed: _idx > 0 ? () => setState(() { _idx--; _count = 0; }) : null,
              child: Text(ar ? 'السابق' : 'Prev'),
            ),
            ElevatedButton(
              onPressed: _idx < _items.length - 1 ? () => setState(() { _idx++; _count = 0; }) : null,
              child: Text(ar ? 'التالي' : 'Next'),
            ),
          ],
        ),
      ],
    );
  }

  Widget _buildDuaScreen() {
    final st = widget.state;
    final ar = st.isArabic;
    if (_loading) return const Center(child: CircularProgressIndicator());
    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        Align(
          alignment: Alignment.centerRight,
          child: TextButton.icon(onPressed: () => setState(() => _cat = -1), icon: const Icon(Icons.arrow_back), label: Text(ar ? 'العودة' : 'Back')),
        ),
        ..._items.map((w) {
          final map = Map<String, dynamic>.from(w);
          final duas = (map['duas'] as List).map((e) => e.toString()).toList();
          return GlassCard(
            isRamadan: st.isRamadan,
            isDark: st.isDarkMode,
            child: ExpansionTile(
              title: Text('${map['icon']} ${ar ? map['titleAr'] : map['titleEn']}', style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold)),
              children: [
                ...duas.map((d) => Padding(
                  padding: const EdgeInsets.symmetric(vertical: 6, horizontal: 8),
                  child: Text('• $d', style: TextStyle(color: st.isDarkMode || st.isRamadan ? const Color(0xFFE2E8F0) : const Color(0xFF1E293B), fontSize: 14.5, height: 1.6)),
                )),
                Padding(
                  padding: const EdgeInsets.all(8),
                  child: ElevatedButton(
                    onPressed: () async {
                      await NativeBridge.completeMission('dua_${map['id']}', points: 5);
                      await NativeBridge.completeMission('dua_wird', points: 0);
                      widget.onStateChanged();
                      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(ar ? '🤲 تقبل الله! (+5 نقاط طاعة)' : '🤲 +5 pts')));
                    },
                    child: Text(ar ? '✅ أتممت هذا الورد (+5 نقاط)' : '✅ Complete Wird (+5 pts)'),
                  ),
                ),
              ],
            ),
          );
        }),
      ],
    );
  }

  Widget _buildMissionsScreen() {
    final st = widget.state;
    final ar = st.isArabic;
    final missions = [
      if (st.khatmahSystemEnabled) ('khatmah_daily', '📖', 'ورد الختمة اليومي', () => _loadCategory(11)),
      ('morning_adhkar', '☀️', 'أذكار الصباح', () => _loadCategory(1)),
      ('evening_adhkar', '🌙', 'أذكار المساء', () => _loadCategory(2)),
      ('sleep_adhkar', '🛏️', 'أذكار النوم', () => _loadCategory(3)),
      ('tasbeeh_100', '📿', '100 تسبيحة يومياً', () => _loadCategory(9)),
      ('dua_wird', '🤲', 'قراءة ورد من الدعاء', () => _loadCategory(10)),
      ('five_prayers', '🕌', 'المحافظة على الصلوات الخمس', () => widget.onSwitchTab(3)),
      ('quran_wird', '📖', 'ورد القرآن اليومي', () => widget.onSwitchTab(1)),
    ];

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        Align(alignment: Alignment.centerRight, child: TextButton.icon(onPressed: () => setState(() => _cat = -1), icon: const Icon(Icons.arrow_back), label: Text(ar ? 'العودة' : 'Back'))),
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Text(
            ar ? '⭐ قسم طاعتك • كل مهمة مكتملة تمنحك +5 نقاط فوراً!\nنقاطك الإجمالية: ${st.obediencePoints}' : '⭐ Daily Missions (+5 pts each)\nTotal: ${st.obediencePoints}',
            style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold, fontSize: 14),
          ),
        ),
        ...missions.map((m) {
          final done = st.doneMissions.contains(m.$1);
          return GlassCard(
            isRamadan: st.isRamadan,
            isDark: st.isDarkMode,
            borderColor: done ? AppColors.normalEmerald : null,
            child: Row(
              children: [
                Text(m.$2, style: const TextStyle(fontSize: 24)),
                const SizedBox(width: 10),
                Expanded(child: Text(m.$3, style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold, fontSize: 14.5))),
                ElevatedButton(
                  onPressed: m.$4,
                  style: ElevatedButton.styleFrom(backgroundColor: done ? AppColors.normalEmerald : const Color(0xFF0284C7), foregroundColor: Colors.white),
                  child: Text(done ? '✅ مكتمل' : 'ابدأ ←'),
                ),
              ],
            ),
          );
        }),
      ],
    );
  }

  Widget _buildKhatmahScreen() {
    final st = widget.state;
    final ar = st.isArabic;
    final totalPages = st.khatmahTargetCount * 604;
    final dailyTarget = ((totalPages + st.khatmahTargetDays - 1) ~/ st.khatmahTargetDays).clamp(1, 604);
    final pct = (st.khatmahTodayPagesRead / dailyTarget).clamp(0.0, 1.0);

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        Align(alignment: Alignment.centerRight, child: TextButton.icon(onPressed: () => setState(() => _cat = -1), icon: const Icon(Icons.arrow_back), label: Text(ar ? 'العودة' : 'Back'))),
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(ar ? '📖 نظام الختمات (أوفلاين 100%)' : '📖 Khatmah Planner (Offline)', style: const TextStyle(color: AppColors.ramadanGold, fontSize: 16.5, fontWeight: FontWeight.bold)),
              const SizedBox(height: 8),
              Text(ar ? 'الخطة: ${st.khatmahTargetCount} ختمة في ${st.khatmahTargetDays} يوم • الورد اليومي: $dailyTarget صفحة' : 'Plan: ${st.khatmahTargetCount} in ${st.khatmahTargetDays} days ($dailyTarget pages/day)', style: const TextStyle(color: Colors.white, fontSize: 13.5)),
              const SizedBox(height: 8),
              LinearProgressIndicator(value: pct, minHeight: 10, backgroundColor: const Color(0xFF1E293B), valueColor: const AlwaysStoppedAnimation(AppColors.normalEmerald)),
              const SizedBox(height: 6),
              Text(ar ? 'قرأت اليوم: ${st.khatmahTodayPagesRead} / $dailyTarget صفحة  (${(pct * 100).round()}%)' : 'Today: ${st.khatmahTodayPagesRead} / $dailyTarget', style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 12.5)),
              const SizedBox(height: 12),
              Row(
                children: [
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () async {
                        await NativeBridge.setSetting('khatmahTargetCount', (st.khatmahTargetCount % 5) + 1);
                        widget.onStateChanged();
                      },
                      child: Text('الختمات: ${st.khatmahTargetCount}'),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: ElevatedButton(
                      onPressed: () async {
                        final nextDays = st.khatmahTargetDays == 30 ? 15 : (st.khatmahTargetDays == 15 ? 7 : 30);
                        await NativeBridge.setSetting('khatmahTargetDays', nextDays);
                        widget.onStateChanged();
                      },
                      child: Text('الأيام: ${st.khatmahTargetDays}'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton.icon(
                  onPressed: () => widget.onSwitchTab(1),
                  icon: const Icon(Icons.menu_book),
                  label: Text(ar ? 'فتح المصحف لقراءة الورد الآن' : 'Open Mushaf to Read Now'),
                  style: ElevatedButton.styleFrom(backgroundColor: AppColors.normalEmerald, foregroundColor: Colors.white),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildOnThisDayScreen() {
    final st = widget.state;
    final ar = st.isArabic;
    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        Align(alignment: Alignment.centerRight, child: TextButton.icon(onPressed: () => setState(() => _cat = -1), icon: const Icon(Icons.arrow_back), label: Text(ar ? 'العودة' : 'Back'))),
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(ar ? '📜 حدث في هذا اليوم في التاريخ الإسلامي' : '📜 On This Day in Islamic History', style: const TextStyle(color: AppColors.ramadanGold, fontSize: 16.5, fontWeight: FontWeight.bold)),
              const SizedBox(height: 6),
              Text('🗓️ ${_onThisDayDate.isEmpty ? st.hijriDate : _onThisDayDate}', style: const TextStyle(color: Color(0xFFFDE68A), fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              if (_loading)
                const Center(child: Padding(padding: EdgeInsets.all(24), child: CircularProgressIndicator()))
              else
                Text(_onThisDayText, style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontSize: 14.5, height: 1.7)),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton.icon(
                  onPressed: () => _loadCategory(12),
                  icon: const Icon(Icons.refresh),
                  label: Text(ar ? 'تحديث أحداث اليوم' : 'Refresh'),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _CatDef {
  final int idx;
  final String icon;
  final String title;
  final Color darkBg;
  _CatDef(this.idx, this.icon, this.title, this.darkBg);
}
