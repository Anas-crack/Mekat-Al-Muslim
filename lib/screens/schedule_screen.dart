import 'dart:async';
import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class ScheduleScreen extends StatefulWidget {
  final AppState state;
  final VoidCallback onStateChanged;

  const ScheduleScreen({super.key, required this.state, required this.onStateChanged});

  @override
  State<ScheduleScreen> createState() => _ScheduleScreenState();
}

class _ScheduleScreenState extends State<ScheduleScreen> {
  Timer? _livePoll;

  @override
  void initState() {
    super.initState();
    // Live 1-second sync so Phone Usage Timer & Percentage always tick smoothly!
    _livePoll = Timer.periodic(const Duration(seconds: 2), (_) {
      if (mounted && widget.state.dailyTimerEnabled) widget.onStateChanged();
    });
  }

  @override
  void dispose() {
    _livePoll?.cancel();
    super.dispose();
  }

  String _fmtSec(int sec) {
    final s = sec.clamp(0, 86400);
    return '${(s ~/ 3600).toString().padLeft(2, '0')}:${((s % 3600) ~/ 60).toString().padLeft(2, '0')}:${(s % 60).toString().padLeft(2, '0')}';
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final isRam = st.isRamadan;
    final isDark = st.isDarkMode;

    final prayers = [
      ('Fajr', ar ? 'صلاة الفجر' : 'Fajr'),
      ('Dhuhr', ar ? 'صلاة الظهر' : 'Dhuhr'),
      ('Asr', ar ? 'صلاة العصر' : 'Asr'),
      ('Maghrib', ar ? 'صلاة المغرب' : 'Maghrib'),
      ('Isha', ar ? 'صلاة العشاء' : 'Isha'),
      ('Salawat100', ar ? 'ورد الصلاة على النبي ﷺ (100 مرة)' : 'Salawat (100x)'),
    ];

    final totalSec = (st.dailyPhoneLimitMinutes * 60).clamp(1, 86400);
    final usedSec = st.phoneSecondsUsedToday.clamp(0, totalSec);
    final remSec = (totalSec - usedSec).clamp(0, totalSec);
    final usagePct = ((usedSec * 100) ~/ totalSec).clamp(0, 100);

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        // 1. 7-Day Animated Completion Chart
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                ar ? '📊 نسبة إنجاز مهام اليوم (${st.todayTaskPct}%)' : '📊 Today\'s Progress (${st.todayTaskPct}%)',
                style: TextStyle(color: isRam ? AppColors.ramadanGold : AppColors.normalSky, fontWeight: FontWeight.bold, fontSize: 15),
              ),
              const SizedBox(height: 10),
              WeeklyColumnsChart(values: st.weekHistory, isGold: isRam),
            ],
          ),
        ),

        // 2. Daily Prayers Checklist (with auto five_prayers mission & 4h ban option)
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(ar ? '🕌 الصلوات الخمس والورد اليومي' : '🕌 Five Daily Prayers & Salawat', style: TextStyle(color: isRam ? AppColors.ramadanGold : AppColors.normalEmerald, fontWeight: FontWeight.bold, fontSize: 15)),
              const SizedBox(height: 10),
              ...prayers.map((p) {
                final status = st.prayerStatuses[p.$1] ?? '';
                final done = status == 'done';
                final missed = status == 'missed';
                return Container(
                  margin: const EdgeInsets.only(bottom: 8),
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                  decoration: BoxDecoration(
                    color: done ? const Color(0x3310B981) : (missed ? const Color(0x33EF4444) : const Color(0x331E293B)),
                    borderRadius: BorderRadius.circular(14),
                    border: Border.all(color: done ? AppColors.normalEmerald : (missed ? Colors.redAccent : const Color(0x33FFFFFF))),
                  ),
                  child: Row(
                    children: [
                      Expanded(
                        child: Text(p.$2, style: TextStyle(color: isDark || isRam ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold)),
                      ),
                      IconButton(
                        icon: Icon(Icons.check_circle, color: done ? AppColors.normalEmerald : Colors.grey),
                        onPressed: done
                            ? null
                            : () async {
                                final res = await NativeBridge.setPrayerStatus(p.$1, 'done');
                                widget.onStateChanged();
                                if (res['fiveAwarded'] == true && mounted) {
                                  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(ar ? '🕌 ما شاء الله! أتممت الصلوات الخمس (+5 نقاط)' : '🕌 All 5 prayers done! (+5 pts)')));
                                }
                              },
                      ),
                      if (p.$1 != 'Salawat100')
                        IconButton(
                          icon: Icon(Icons.cancel, color: missed ? Colors.redAccent : Colors.grey),
                          onPressed: done
                              ? null
                              : () async {
                                  await NativeBridge.setPrayerStatus(p.$1, 'missed');
                                  widget.onStateChanged();
                                },
                        ),
                    ],
                  ),
                );
              }),
            ],
          ),
        ),

        // 3. LIVE Daily Phone Screen Time Timer Card (always updating!)
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(ar ? '⏱️ مؤقت استخدام الهاتف اليومي' : '⏱️ Daily Phone Timer', style: TextStyle(color: isDark || isRam ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold)),
                value: st.dailyTimerEnabled,
                onChanged: (v) async {
                  await NativeBridge.setSetting('dailyTimerEnabled', v);
                  widget.onStateChanged();
                },
              ),
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(ar ? 'الحد اليومي: ${st.dailyPhoneLimitMinutes} دقيقة' : 'Limit: ${st.dailyPhoneLimitMinutes} min', style: const TextStyle(color: Color(0xFFCBD5E1))),
                  Text(st.dailyTimerEnabled ? '$usagePct%' : (ar ? 'مغلق' : 'OFF'), style: const TextStyle(color: AppColors.normalEmerald, fontWeight: FontWeight.bold, fontSize: 18)),
                ],
              ),
              const SizedBox(height: 6),
              if (st.dailyTimerEnabled)
                Text(
                  ar ? '⏱️ المستخدم: ${_fmtSec(usedSec)}  •  المتبقي: ${_fmtSec(remSec)}' : 'Used: ${_fmtSec(usedSec)} • Left: ${_fmtSec(remSec)}',
                  style: TextStyle(color: isRam ? AppColors.ramadanGold : AppColors.normalSky, fontWeight: FontWeight.bold, fontSize: 13),
                ),
              const SizedBox(height: 8),
              ClipRRect(
                borderRadius: BorderRadius.circular(8),
                child: LinearProgressIndicator(
                  value: st.dailyTimerEnabled ? (usagePct / 100.0) : 0.0,
                  minHeight: 10,
                  backgroundColor: const Color(0xFF1E293B),
                  valueColor: AlwaysStoppedAnimation(isRam ? AppColors.ramadanGold : AppColors.normalEmerald),
                ),
              ),
              const SizedBox(height: 10),
              Row(
                children: [-30, -15, 15, 30].map((d) {
                  return Expanded(
                    child: Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 3),
                      child: OutlinedButton(
                        onPressed: () async {
                          await NativeBridge.setSetting('dailyPhoneLimitMinutes', (st.dailyPhoneLimitMinutes + d).clamp(15, 720));
                          widget.onStateChanged();
                        },
                        child: Text(d > 0 ? '+${d}m' : '${d}m', style: const TextStyle(fontSize: 12)),
                      ),
                    ),
                  );
                }).toList(),
              ),
            ],
          ),
        ),

        // 4. Bedtime Auto-Lock Card
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(ar ? '🌙 وضع النوم التلقائي (Bedtime Lock)' : '🌙 Bedtime Auto-Lock', style: TextStyle(color: isDark || isRam ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold)),
                value: st.bedtimeEnabled,
                onChanged: (v) async {
                  await NativeBridge.setSetting('bedtimeEnabled', v);
                  widget.onStateChanged();
                },
              ),
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceAround,
                children: [
                  Text('${ar ? "النوم" : "Sleep"}: ${st.bedtimeStartHour.toString().padLeft(2, '0')}:00', style: const TextStyle(color: Color(0xFFCBD5E1), fontWeight: FontWeight.bold)),
                  Text('${ar ? "الاستيقاظ" : "Wake"}: ${st.bedtimeEndHour.toString().padLeft(2, '0')}:00', style: const TextStyle(color: Color(0xFFCBD5E1), fontWeight: FontWeight.bold)),
                ],
              ),
            ],
          ),
        ),
      ],
    );
  }
}
