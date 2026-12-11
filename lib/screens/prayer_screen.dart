import 'dart:async';
import 'dart:math';
import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class PrayerScreen extends StatefulWidget {
  final AppState state;
  const PrayerScreen({super.key, required this.state});

  @override
  State<PrayerScreen> createState() => _PrayerScreenState();
}

class _PrayerScreenState extends State<PrayerScreen> {
  Timer? _t;
  DateTime _now = DateTime.now();

  @override
  void initState() {
    super.initState();
    _t = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() => _now = DateTime.now());
    });
  }

  @override
  void dispose() {
    _t?.cancel();
    super.dispose();
  }

  String _fmtMs(int ms) {
    final s = (ms ~/ 1000).clamp(0, 86400);
    return '${(s ~/ 3600).toString().padLeft(2, '0')}:${((s % 3600) ~/ 60).toString().padLeft(2, '0')}:${(s % 60).toString().padLeft(2, '0')}';
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final diff = (st.nextPrayerMs - _now.millisecondsSinceEpoch).clamp(0, 86400000);
    final rows = [
      ('Fajr', ar ? 'الفجر' : 'Fajr', '🌅'),
      ('Dhuhr', ar ? 'الظهر' : 'Dhuhr', '☀️'),
      ('Asr', ar ? 'العصر' : 'Asr', '🌤️'),
      ('Maghrib', ar ? 'المغرب' : 'Maghrib', '🌇'),
      ('Isha', ar ? 'العشاء' : 'Isha', '🌙'),
    ];

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Column(
            children: [
              Text(ar ? '🕌 الصلاة القادمة: ${st.nextPrayerName}' : '🕌 Next Prayer: ${st.nextPrayerName}', style: TextStyle(color: st.isRamadan ? AppColors.ramadanGold : AppColors.normalSky, fontSize: 17, fontWeight: FontWeight.bold)),
              const SizedBox(height: 6),
              Text(_fmtMs(diff), style: const TextStyle(color: Colors.white, fontSize: 34, fontWeight: FontWeight.w900)),
              Text(st.hijriDate, style: const TextStyle(color: Color(0xFFCBD5E1), fontSize: 12.5)),
            ],
          ),
        ),
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Column(
            children: rows.map((r) {
              return ListTile(
                leading: Text(r.$3, style: const TextStyle(fontSize: 22)),
                title: Text(r.$2, style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold)),
                trailing: Text(st.todayPrayers[r.$1] ?? '--:--', style: const TextStyle(color: AppColors.ramadanGold, fontWeight: FontWeight.bold, fontSize: 16)),
              );
            }).toList(),
          ),
        ),
        GlassCard(
          isRamadan: st.isRamadan,
          isDark: st.isDarkMode,
          child: Column(
            children: [
              Text(ar ? '🧭 اتجاه القبلة الشريفة' : '🧭 Qibla Direction', style: const TextStyle(color: AppColors.ramadanGold, fontSize: 16, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              Transform.rotate(
                angle: st.qiblaBearing * pi / 180.0,
                child: const Icon(Icons.navigation, size: 72, color: AppColors.ramadanGold),
              ),
              const SizedBox(height: 8),
              Text('${st.qiblaBearing.toStringAsFixed(1)}°', style: const TextStyle(color: Colors.white, fontSize: 18, fontWeight: FontWeight.bold)),
            ],
          ),
        ),
      ],
    );
  }
}
