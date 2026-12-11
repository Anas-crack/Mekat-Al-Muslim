import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class AchievementsScreen extends StatefulWidget {
  final AppState state;
  final VoidCallback onBack;

  const AchievementsScreen({super.key, required this.state, required this.onBack});

  @override
  State<AchievementsScreen> createState() => _AchievementsScreenState();
}

class _AchievementsScreenState extends State<AchievementsScreen> {
  Map<String, dynamic>? _ranksData;
  int _devLevelPreview = 0;
  int _devGmPreview = 0;

  @override
  void initState() {
    super.initState();
    NativeBridge.getRanksData().then((d) {
      if (mounted) setState(() => _ranksData = d);
    });
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final isRam = st.isRamadan || st.showGmHero;
    final levels = (_ranksData?['levels'] as List?) ?? [];
    final gmLevels = (_ranksData?['ramadanLevels'] as List?) ?? [];

    final allReg = <Map<String, dynamic>>[];
    for (final l in levels) {
      for (final b in (l['badges'] as List)) {
        allReg.add(Map<String, dynamic>.from(b));
      }
    }
    final allGm = <Map<String, dynamic>>[];
    for (final l in gmLevels) {
      for (final b in (l['badges'] as List)) {
        allGm.add(Map<String, dynamic>.from(b));
      }
    }

    final gmOn = st.ramadanGmEnabled || st.isRamadan;
    final unlockedReg = allReg.where((b) => st.obediencePoints >= (b['requiredTotal'] as int)).length;
    final unlockedGm = gmOn ? allGm.where((b) => st.ramadanGmPoints >= (b['requiredTotal'] as int)).length : 0;
    final totalUnlocked = unlockedReg + unlockedGm;
    final totalPossible = (allReg.length + (gmOn ? allGm.length : 0)).clamp(1, 60);

    // Determine visible regular badges (earned + current level)
    final curLvlIdx = (_devLevelPreview > 0 ? _devLevelPreview : st.currentLevel).clamp(1, 10) - 1;
    final visibleReg = <Map<String, dynamic>>[];
    if (levels.isNotEmpty) {
      if (st.isDeveloperMode && _devLevelPreview > 0) {
        for (final b in (levels[curLvlIdx]['badges'] as List)) {
          visibleReg.add(Map<String, dynamic>.from(b));
        }
      } else {
        final seen = <String>{};
        for (final b in allReg.where((x) => st.obediencePoints >= (x['requiredTotal'] as int))) {
          if (seen.add(b['drawableName'])) visibleReg.add(b);
        }
        final realIdx = st.currentLevel.clamp(1, levels.length) - 1;
        for (final b in (levels[realIdx]['badges'] as List)) {
          final m = Map<String, dynamic>.from(b);
          if (seen.add(m['drawableName'])) visibleReg.add(m);
        }
      }
    }

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        Align(
          alignment: Alignment.centerRight,
          child: TextButton.icon(
            onPressed: widget.onBack,
            icon: const Icon(Icons.arrow_back, color: AppColors.ramadanGold),
            label: Text(ar ? 'العودة لقائمة الأذكار' : 'Back to Adhkar', style: const TextStyle(color: AppColors.ramadanGold, fontWeight: FontWeight.bold)),
          ),
        ),
        GlassCard(
          isRamadan: isRam,
          isDark: st.isDarkMode,
          child: Column(
            children: [
              Text(
                ar ? 'الأوسمة والجوائز' : 'Achievements & Badges',
                style: TextStyle(color: st.isDarkMode || isRam ? Colors.white : const Color(0xFF0F172A), fontSize: 20, fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 4),
              Text(
                ar ? '$totalUnlocked / $totalPossible وسام' : '$totalUnlocked / $totalPossible Badges',
                style: const TextStyle(color: AppColors.ramadanGold, fontWeight: FontWeight.bold, fontSize: 13),
              ),
              const SizedBox(height: 8),
              ClipRRect(
                borderRadius: BorderRadius.circular(8),
                child: LinearProgressIndicator(
                  value: (totalUnlocked / totalPossible).clamp(0.04, 1.0),
                  minHeight: 7,
                  backgroundColor: const Color(0xFF1E293B),
                  valueColor: const AlwaysStoppedAnimation(AppColors.ramadanGold),
                ),
              ),
              const SizedBox(height: 16),

              // Framed Golden Hero Shield Spotlight (Middle Phone!)
              Container(
                width: double.infinity,
                padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 12),
                decoration: BoxDecoration(
                  gradient: const LinearGradient(colors: [Color(0x88192B45), Color(0x880C1628)]),
                  borderRadius: BorderRadius.circular(22),
                  border: Border.all(color: const Color(0x99D4AF37)),
                ),
                child: Column(
                  children: [
                    ShieldAuraSpotlight(drawableName: st.activeBadgeDrawable, size: 152),
                    const SizedBox(height: 6),
                    Text(
                      ar ? st.activeBadgeTitleAr : st.activeBadgeTitleEn,
                      style: const TextStyle(color: Colors.white, fontSize: 19, fontWeight: FontWeight.bold),
                      textAlign: TextAlign.center,
                    ),
                    const SizedBox(height: 8),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 6),
                      decoration: BoxDecoration(
                        gradient: const LinearGradient(colors: [Color(0xFFE8C068), Color(0xFFB87E25)]),
                        borderRadius: BorderRadius.circular(10),
                      ),
                      child: Text(
                        st.showGmHero
                            ? (ar ? st.currentLevelNameAr : st.currentLevelNameEn)
                            : (ar ? 'المستوى ${st.currentLevel} • ${st.currentLevelNameAr}' : 'Level ${st.currentLevel} • ${st.currentLevelNameEn}'),
                        style: const TextStyle(color: Color(0xFF0A1124), fontWeight: FontWeight.bold, fontSize: 12.5),
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),

              // Dev Mode quick level bar
              if (st.isDeveloperMode)
                SingleChildScrollView(
                  scrollDirection: Axis.horizontal,
                  child: Row(
                    children: List.generate(10, (i) {
                      final lvl = i + 1;
                      final sel = _devLevelPreview == lvl;
                      return Padding(
                        padding: const EdgeInsets.only(left: 4, bottom: 10),
                        child: ChoiceChip(
                          label: Text('م$lvl', style: TextStyle(color: sel ? Colors.black : Colors.white, fontWeight: FontWeight.bold, fontSize: 11)),
                          selected: sel,
                          selectedColor: AppColors.ramadanGold,
                          backgroundColor: const Color(0xFF1E293B),
                          onSelected: (_) => setState(() => _devLevelPreview = sel ? 0 : lvl),
                        ),
                      );
                    }),
                  ),
                ),

              // Compact 3-Column Badge Grid (Middle Phone!)
              GridView.builder(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                itemCount: visibleReg.length,
                gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: 3,
                  mainAxisSpacing: 8,
                  crossAxisSpacing: 8,
                  childAspectRatio: 0.78,
                ),
                itemBuilder: (_, idx) {
                  final b = visibleReg[idx];
                  final unlocked = st.obediencePoints >= (b['requiredTotal'] as int);
                  return Container(
                    padding: const EdgeInsets.all(6),
                    decoration: BoxDecoration(
                      color: unlocked ? const Color(0x881B2A42) : const Color(0x66111827),
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: unlocked ? const Color(0x88D4AF37) : const Color(0x3364748B)),
                    ),
                    child: Stack(
                      children: [
                        if (!unlocked)
                          const Positioned(top: 0, right: 0, child: Icon(Icons.lock, size: 13, color: Color(0xFF94A3B8))),
                        Center(
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Opacity(
                                opacity: unlocked || st.isDeveloperMode ? 1.0 : 0.30,
                                child: Image.asset('assets/badges/${b['drawableName']}.png', width: 58, height: 58, fit: BoxFit.contain),
                              ),
                              const SizedBox(height: 4),
                              Text(
                                ar ? b['titleAr'] : b['titleEn'],
                                maxLines: 2,
                                textAlign: TextAlign.center,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(color: unlocked ? Colors.white : const Color(0xFF94A3B8), fontSize: 10, fontWeight: FontWeight.bold),
                              ),
                              Text(
                                '${b['requiredTotal']}',
                                style: TextStyle(color: unlocked ? AppColors.ramadanGold : const Color(0xFF64748B), fontSize: 9.5),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                  );
                },
              ),
              const SizedBox(height: 12),

              // Bottom Brushed-Gold Points Pill (Middle Phone!)
              Container(
                width: double.infinity,
                padding: const EdgeInsets.symmetric(vertical: 11, horizontal: 14),
                decoration: BoxDecoration(
                  gradient: const LinearGradient(colors: [Color(0x66B47B19), Color(0x446B4910)]),
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: const Color(0xCCD4AF37)),
                ),
                child: Text(
                  ar ? '🏅 نقاط الإنجاز • ${st.obediencePoints} نقطة  (اليوم +${st.todayObediencePoints})' : '🏅 Achievement Points • ${st.obediencePoints} pts',
                  textAlign: TextAlign.center,
                  style: const TextStyle(color: Color(0xFFFDE68A), fontWeight: FontWeight.bold, fontSize: 13.5),
                ),
              ),
            ],
          ),
        ),

        // Ramadan Grand Master 1..5 Section (when enabled)
        if (gmOn && gmLevels.isNotEmpty) ...[
          Builder(builder: (_) {
            final activeGmLvl = _devGmPreview > 0
                ? _devGmPreview
                : (st.ramadanGmPoints < 2500 ? 1 : (((st.ramadanGmPoints - 500) ~/ 2000) + 1).clamp(1, 5));
            final gmDef = gmLevels[activeGmLvl - 1];
            final gmBadges = (gmDef['badges'] as List).map((e) => Map<String, dynamic>.from(e)).toList();
            return GlassCard(
              isRamadan: true,
              isDark: true,
              child: Column(
                children: [
                  Text('🌙 ${ar ? gmDef['nameAr'] : gmDef['nameEn']}', style: const TextStyle(color: AppColors.ramadanGold, fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 4),
                  Text(ar ? 'نقاط رمضان الأسطورية: ${st.ramadanGmPoints} / 10000' : 'Ramadan GM Points: ${st.ramadanGmPoints} / 10000', style: const TextStyle(color: Color(0xFFFDE68A), fontSize: 12)),
                  const SizedBox(height: 8),
                  if (st.isDeveloperMode)
                    Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: List.generate(5, (i) {
                        final gl = i + 1;
                        final sel = activeGmLvl == gl;
                        return Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 3),
                          child: ChoiceChip(
                            label: Text('ج$gl', style: TextStyle(color: sel ? Colors.black : Colors.white, fontWeight: FontWeight.bold, fontSize: 11)),
                            selected: sel,
                            selectedColor: AppColors.ramadanGold,
                            backgroundColor: const Color(0xFF2E1065),
                            onSelected: (_) => setState(() => _devGmPreview = gl),
                          ),
                        );
                      }),
                    ),
                  const SizedBox(height: 8),
                  GridView.builder(
                    shrinkWrap: true,
                    physics: const NeverScrollableScrollPhysics(),
                    itemCount: gmBadges.length,
                    gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(crossAxisCount: 2, mainAxisSpacing: 8, crossAxisSpacing: 8, childAspectRatio: 0.95),
                    itemBuilder: (_, idx) {
                      final b = gmBadges[idx];
                      final unl = st.ramadanGmPoints >= (b['requiredTotal'] as int);
                      return Container(
                        padding: const EdgeInsets.all(8),
                        decoration: BoxDecoration(
                          color: unl ? const Color(0xFF2E1065) : const Color(0xFF1E293B),
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(color: unl ? AppColors.ramadanGold : const Color(0xFF64748B)),
                        ),
                        child: Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Opacity(
                              opacity: unl || st.isDeveloperMode ? 1.0 : 0.35,
                              child: Image.asset('assets/badges/${b['drawableName']}.png', width: 72, height: 72, fit: BoxFit.contain),
                            ),
                            const SizedBox(height: 4),
                            Text(ar ? b['titleAr'] : b['titleEn'], textAlign: TextAlign.center, maxLines: 2, style: const TextStyle(color: Colors.white, fontSize: 11.5, fontWeight: FontWeight.bold)),
                            Text(unl ? '✅ ${b['requiredTotal']}' : '🔒 ${b['requiredTotal']}', style: TextStyle(color: unl ? AppColors.ramadanGold : const Color(0xFF94A3B8), fontSize: 10.5)),
                          ],
                        ),
                      );
                    },
                  ),
                ],
              ),
            );
          }),
        ],
      ],
    );
  }
}
