import 'dart:convert';
import 'package:flutter/services.dart';

class AppState {
  final Map<String, dynamic> raw;
  AppState(this.raw);

  String get userName => (raw['userName'] ?? 'أنس').toString();
  bool get isDarkMode => raw['isDarkMode'] == true;
  bool get isArabic => raw['isArabic'] != false;
  String get activeSeason => (raw['activeSeason'] ?? 'NORMAL').toString();
  String get seasonThemeOverride => (raw['seasonThemeOverride'] ?? 'AUTO').toString();
  bool get isRamadan => activeSeason == 'RAMADAN';
  bool get isEid => activeSeason == 'EID';
  String get hijriDate => (raw['hijriDate'] ?? '').toString();
  int get obediencePoints => (raw['obediencePoints'] ?? 0) as int;
  int get todayObediencePoints => (raw['todayObediencePoints'] ?? 0) as int;
  int get ramadanGmPoints => (raw['ramadanGmPoints'] ?? 0) as int;
  bool get ramadanGmEnabled => raw['ramadanGmEnabled'] == true;
  bool get khatmahSystemEnabled => raw['khatmahSystemEnabled'] == true;
  bool get showGmHero => raw['showGmHero'] == true;
  int get currentLevel => (raw['currentLevel'] ?? 1) as int;
  String get currentLevelNameAr => (raw['currentLevelNameAr'] ?? '').toString();
  String get currentLevelNameEn => (raw['currentLevelNameEn'] ?? '').toString();
  String get activeBadgeTitleAr => (raw['activeBadgeTitleAr'] ?? '').toString();
  String get activeBadgeTitleEn => (raw['activeBadgeTitleEn'] ?? '').toString();
  String get activeBadgeDrawable => (raw['activeBadgeDrawable'] ?? 'badge_l1_1').toString();
  int get totalTasbeehCount => (raw['totalTasbeehCount'] ?? 0) as int;
  int get freeTasbeehCount => (raw['freeTasbeehCount'] ?? 0) as int;
  bool get dailyTimerEnabled => raw['dailyTimerEnabled'] == true;
  int get dailyPhoneLimitMinutes => (raw['dailyPhoneLimitMinutes'] ?? 180) as int;
  int get phoneSecondsUsedToday => (raw['phoneSecondsUsedToday'] ?? 0) as int;
  bool get bedtimeEnabled => raw['bedtimeEnabled'] == true;
  int get bedtimeStartHour => (raw['bedtimeStartHour'] ?? 23) as int;
  int get bedtimeEndHour => (raw['bedtimeEndHour'] ?? 6) as int;
  int get todayTaskPct => (raw['todayTaskPct'] ?? 0) as int;
  List<int> get weekHistory => ((raw['weekHistory'] as List?) ?? [0, 0, 0, 0, 0, 0, 0]).map((e) => (e as num).toInt()).toList();
  String get nextPrayerName => (raw['nextPrayerName'] ?? 'الفجر').toString();
  int get nextPrayerMs => (raw['nextPrayerMs'] ?? 0) as int;
  int get maghribMs => (raw['maghribMs'] ?? 0) as int;
  Map<String, String> get todayPrayers => ((raw['todayPrayers'] as Map?) ?? {}).map((k, v) => MapEntry(k.toString(), v.toString()));
  Map<String, String> get prayerStatuses => ((raw['prayerStatuses'] as Map?) ?? {}).map((k, v) => MapEntry(k.toString(), v.toString()));
  Set<String> get doneMissions => ((raw['doneMissions'] as List?) ?? []).map((e) => e.toString()).toSet();
  int get lastMushafPage => (raw['lastMushafPage'] ?? 1) as int;
  int get mushafBookmarkPage => (raw['mushafBookmarkPage'] ?? 0) as int;
  bool get mushafNightMode => raw['mushafNightMode'] == true;
  int get khatmahTargetCount => (raw['khatmahTargetCount'] ?? 1) as int;
  int get khatmahTargetDays => (raw['khatmahTargetDays'] ?? 30) as int;
  int get khatmahPagesRead => (raw['khatmahPagesRead'] ?? 0) as int;
  int get khatmahTodayPagesRead => (raw['khatmahTodayPagesRead'] ?? 0) as int;
  bool get isDeveloperMode => raw['isDeveloperMode'] == true;
  bool get webSafetyEnabled => raw['webSafetyEnabled'] == true;
  String get familyCode => (raw['familyCode'] ?? '').toString();
  int get appRulesCount => (raw['appRulesCount'] ?? 0) as int;
  double get qiblaBearing => ((raw['qiblaBearing'] ?? 136.0) as num).toDouble();

  static AppState empty() => AppState({});
}

class NativeBridge {
  static const _ch = MethodChannel('com.muslimtimekeeper.app/native');

  static Future<AppState> getDashboardState() async {
    final res = await _ch.invokeMethod<String>('getDashboardState');
    return AppState(jsonDecode(res ?? '{}') as Map<String, dynamic>);
  }

  static Future<AppState> setSetting(String key, dynamic value) async {
    final res = await _ch.invokeMethod<String>('setSetting', {'key': key, 'value': value});
    return AppState(jsonDecode(res ?? '{}') as Map<String, dynamic>);
  }

  static Future<AppState> addPoints(int points) async {
    final res = await _ch.invokeMethod<String>('addPoints', {'points': points});
    return AppState(jsonDecode(res ?? '{}') as Map<String, dynamic>);
  }

  static Future<AppState> resetPoints() async {
    final res = await _ch.invokeMethod<String>('resetPoints');
    return AppState(jsonDecode(res ?? '{}') as Map<String, dynamic>);
  }

  static Future<Map<String, dynamic>> incrementTasbeeh({bool isFree = true}) async {
    final res = await _ch.invokeMethod<String>('incrementTasbeeh', {'isFree': isFree});
    return jsonDecode(res ?? '{}') as Map<String, dynamic>;
  }

  static Future<Map<String, dynamic>> completeMission(String key, {int points = 5}) async {
    final res = await _ch.invokeMethod<String>('completeMission', {'key': key, 'points': points});
    return jsonDecode(res ?? '{}') as Map<String, dynamic>;
  }

  static Future<Map<String, dynamic>> setPrayerStatus(String prayerKey, String status) async {
    final res = await _ch.invokeMethod<String>('setPrayerStatus', {'prayerKey': prayerKey, 'status': status});
    return jsonDecode(res ?? '{}') as Map<String, dynamic>;
  }

  static Future<Map<String, dynamic>> recordMushafPage(int page) async {
    final res = await _ch.invokeMethod<String>('recordMushafPage', {'page': page});
    return jsonDecode(res ?? '{}') as Map<String, dynamic>;
  }

  static Future<List<dynamic>> getAdhkarCategory(int category) async {
    final res = await _ch.invokeMethod<String>('getAdhkarCategory', {'category': category});
    return jsonDecode(res ?? '[]') as List<dynamic>;
  }

  static Future<Map<String, dynamic>> getRanksData() async {
    final res = await _ch.invokeMethod<String>('getRanksData');
    return jsonDecode(res ?? '{}') as Map<String, dynamic>;
  }

  static Future<String> askMuslimAi(String question) async {
    return (await _ch.invokeMethod<String>('askMuslimAi', {'question': question})) ?? '';
  }

  static Future<Map<String, dynamic>> fetchOnThisDay() async {
    final res = await _ch.invokeMethod<String>('fetchOnThisDay');
    return jsonDecode(res ?? '{}') as Map<String, dynamic>;
  }

  static Future<bool> verifyDevPasscode(String code) async {
    return (await _ch.invokeMethod<bool>('verifyDevPasscode', {'code': code})) ?? false;
  }

  static Future<bool> publishSeason(String season) async {
    return (await _ch.invokeMethod<bool>('publishSeason', {'season': season})) ?? false;
  }
}
