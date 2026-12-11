import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class ManageScreen extends StatefulWidget {
  final AppState state;
  final VoidCallback onStateChanged;

  const ManageScreen({
    super.key,
    required this.state,
    required this.onStateChanged,
  });

  @override
  State<ManageScreen> createState() => _ManageScreenState();
}

class _ManageScreenState extends State<ManageScreen> {
  int _versionTapCount = 0;
  DateTime _lastTap = DateTime.fromMillisecondsSinceEpoch(0);
  bool _publishing = false;

  void _onVersionTap() {
    final now = DateTime.now();
    if (now.difference(_lastTap).inSeconds > 3) {
      _versionTapCount = 0;
    }
    _lastTap = now;
    _versionTapCount++;

    if (_versionTapCount >= 7) {
      _versionTapCount = 0;
      if (widget.state.isDeveloperMode) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(widget.state.isArabic
                ? 'وضع المطور مفعل بالفعل 🛠️'
                : 'Developer mode is already active 🛠️'),
          ),
        );
      } else {
        _showDevPasscodeDialog();
      }
    } else if (_versionTapCount >= 4) {
      final left = 7 - _versionTapCount;
      ScaffoldMessenger.of(context).hideCurrentSnackBar();
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          duration: const Duration(milliseconds: 900),
          content: Text(widget.state.isArabic
              ? 'باقي $left ضغطات لفتح وضع المطور'
              : '$left taps remaining for Developer Mode'),
        ),
      );
    }
  }

  Future<void> _showDevPasscodeDialog() async {
    final ctrl = TextEditingController();
    final ar = widget.state.isArabic;
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(ar ? '🔐 رمز وضع المطور' : '🔐 Developer Passcode'),
        content: TextField(
          controller: ctrl,
          obscureText: true,
          autofocus: true,
          decoration: InputDecoration(
            hintText: ar ? 'أدخل الرمز السري...' : 'Enter passcode...',
            border: const OutlineInputBorder(),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: Text(ar ? 'إلغاء' : 'Cancel'),
          ),
          ElevatedButton(
            onPressed: () async {
              final valid = await NativeBridge.verifyDevPasscode(ctrl.text.trim());
              if (ctx.mounted) Navigator.pop(ctx, valid);
            },
            child: Text(ar ? 'تفعيل' : 'Unlock'),
          ),
        ],
      ),
    );

    if (ok == true) {
      widget.onStateChanged();
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(ar
                ? '✅ تم تفعيل وضع المطور السري بنجاح!'
                : '✅ Developer Mode unlocked!'),
          ),
        );
      }
    } else if (ok == false && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(ar ? '❌ الرمز غير صحيح' : '❌ Incorrect passcode'),
        ),
      );
    }
  }

  Future<void> _editUserName() async {
    final ctrl = TextEditingController(text: widget.state.userName);
    final ar = widget.state.isArabic;
    final saved = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(ar ? 'تعديل الاسم' : 'Edit Name'),
        content: TextField(
          controller: ctrl,
          autofocus: true,
          decoration: InputDecoration(
            hintText: ar ? 'اكتب اسمك...' : 'Enter your name...',
            border: const OutlineInputBorder(),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: Text(ar ? 'إلغاء' : 'Cancel'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(ctx, ctrl.text.trim()),
            child: Text(ar ? 'حفظ' : 'Save'),
          ),
        ],
      ),
    );
    if (saved != null && saved.isNotEmpty) {
      await NativeBridge.setSetting('userName', saved);
      widget.onStateChanged();
    }
  }

  Future<void> _showAllBadgesInspector() async {
    final ar = widget.state.isArabic;
    final data = await NativeBridge.getRanksData();
    if (!mounted) return;
    final levels = (data['levels'] as List?) ?? [];
    final gmLevels = (data['ramadanLevels'] as List?) ?? [];

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: const Color(0xFF0A1428),
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (ctx) => DraggableScrollableSheet(
        expand: false,
        initialChildSize: 0.82,
        maxChildSize: 0.94,
        builder: (_, sc) => ListView(
          controller: sc,
          padding: const EdgeInsets.all(16),
          children: [
            Center(
              child: Container(
                width: 44,
                height: 4,
                margin: const EdgeInsets.only(bottom: 12),
                decoration: BoxDecoration(
                  color: Colors.white24,
                  borderRadius: BorderRadius.circular(2),
                ),
              ),
            ),
            Text(
              ar ? '🛡️ مستعرض الـ 60 درع (وضع المطور)' : '🛡️ 60-Shield Inspector (Dev)',
              textAlign: TextAlign.center,
              style: const TextStyle(
                color: AppColors.ramadanGoldLight,
                fontSize: 18,
                fontWeight: FontWeight.bold,
              ),
            ),
            const SizedBox(height: 14),
            ...levels.map((lvl) => _buildLevelInspectorBlock(lvl, ar, false)),
            const Divider(color: AppColors.ramadanGold, height: 28),
            Text(
              ar ? '👑 دروع الجراند ماستر الرمضانية (5 مستويات)' : '👑 Ramadan Grand Master (5 Levels)',
              textAlign: TextAlign.center,
              style: const TextStyle(
                color: AppColors.ramadanGold,
                fontSize: 16,
                fontWeight: FontWeight.bold,
              ),
            ),
            const SizedBox(height: 10),
            ...gmLevels.map((lvl) => _buildLevelInspectorBlock(lvl, ar, true)),
          ],
        ),
      ),
    );
  }

  Widget _buildLevelInspectorBlock(dynamic lvl, bool ar, bool isGm) {
    final badges = (lvl['badges'] as List?) ?? [];
    final title = ar ? (lvl['nameAr'] ?? '') : (lvl['nameEn'] ?? '');
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: isGm ? const Color(0xFF17223B) : const Color(0xFF111C33),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: isGm
              ? AppColors.ramadanGold.withOpacity(0.5)
              : Colors.white12,
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            '${isGm ? "👑 GM" : "🏅 L"}${lvl['level']} — $title',
            style: TextStyle(
              color: isGm ? AppColors.ramadanGoldLight : Colors.white,
              fontWeight: FontWeight.bold,
              fontSize: 13,
            ),
          ),
          const SizedBox(height: 8),
          Row(
            children: badges.map((b) {
              final dName = (b['drawableName'] ?? 'badge_l1_1').toString();
              final bTitle = ar ? (b['titleAr'] ?? '') : (b['titleEn'] ?? '');
              return Expanded(
                child: Column(
                  children: [
                    Image.asset(
                      'assets/badges/$dName.png',
                      width: 52,
                      height: 52,
                      errorBuilder: (_, __, ___) => const Icon(
                        Icons.shield,
                        color: AppColors.ramadanGold,
                        size: 44,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      bTitle.toString(),
                      maxLines: 2,
                      textAlign: TextAlign.center,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(color: Colors.white70, fontSize: 10),
                    ),
                  ],
                ),
              );
            }).toList(),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final isRam = st.isRamadan;
    final isDark = st.isDarkMode;
    final textPrimary = (isDark || isRam) ? Colors.white : const Color(0xFF0F172A);
    final textSub = (isDark || isRam) ? Colors.white70 : const Color(0xFF475569);

    return ListView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 100),
      children: [
        // 1. PROFILE & GENERAL SETTINGS
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                ar ? '⚙️ الإعدادات العامة' : '⚙️ General Settings',
                style: TextStyle(
                  color: isRam ? AppColors.ramadanGoldLight : textPrimary,
                  fontSize: 17,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 10),
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: CircleAvatar(
                  backgroundColor: isRam
                      ? AppColors.ramadanGold.withOpacity(0.2)
                      : AppColors.normalAccent.withOpacity(0.15),
                  child: Icon(
                    Icons.person,
                    color: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                  ),
                ),
                title: Text(ar ? 'الاسم المعروض' : 'Display Name', style: TextStyle(color: textPrimary, fontWeight: FontWeight.w600)),
                subtitle: Text(st.userName, style: TextStyle(color: textSub)),
                trailing: IconButton(
                  icon: Icon(Icons.edit, color: isRam ? AppColors.ramadanGold : AppColors.normalAccent),
                  onPressed: _editUserName,
                ),
              ),
              const Divider(height: 8),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(ar ? '🌙 الوضع الليلي' : '🌙 Dark Mode', style: TextStyle(color: textPrimary)),
                subtitle: Text(ar ? 'مريح للعين في القراءة المسائية' : 'Comfortable dark palette', style: TextStyle(color: textSub, fontSize: 12)),
                value: st.isDarkMode,
                activeColor: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                onChanged: (v) async {
                  await NativeBridge.setSetting('isDarkMode', v);
                  widget.onStateChanged();
                },
              ),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(ar ? '🌐 اللغة العربية' : '🌐 Arabic Language', style: TextStyle(color: textPrimary)),
                subtitle: Text(ar ? 'التبديل بين العربية والإنجليزية' : 'Switch Arabic / English', style: TextStyle(color: textSub, fontSize: 12)),
                value: st.isArabic,
                activeColor: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                onChanged: (v) async {
                  await NativeBridge.setSetting('isArabic', v);
                  widget.onStateChanged();
                },
              ),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: Text(ar ? '🛡️ الحماية الذكية (Safe DNS)' : '🛡️ Safe DNS Protection', style: TextStyle(color: textPrimary)),
                subtitle: Text(ar ? 'حجب المواقع الضارة والإعلانات تلقائياً' : 'Block harmful sites automatically', style: TextStyle(color: textSub, fontSize: 12)),
                value: st.webSafetyEnabled,
                activeColor: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                onChanged: (v) async {
                  await NativeBridge.setSetting('webSafetyEnabled', v);
                  widget.onStateChanged();
                },
              ),
            ],
          ),
        ),

        // 2. FAMILY GUARDIAN CODE
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: Row(
            children: [
              Icon(
                Icons.family_restroom,
                color: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                size: 30,
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      ar ? '👨‍👩‍👧‍👦 كود الربط العائلي' : '👨‍👩‍👧‍👦 Family Pairing Code',
                      style: TextStyle(color: textPrimary, fontWeight: FontWeight.bold, fontSize: 14),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      st.familyCode.isEmpty ? 'MTK-LOCAL' : st.familyCode,
                      style: TextStyle(
                        color: isRam ? AppColors.ramadanGoldLight : AppColors.normalAccent,
                        fontWeight: FontWeight.bold,
                        fontSize: 16,
                        letterSpacing: 1.5,
                      ),
                    ),
                  ],
                ),
              ),
              IconButton(
                icon: Icon(Icons.copy, color: textSub),
                onPressed: () {
                  Clipboard.setData(ClipboardData(text: st.familyCode));
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(content: Text(ar ? 'تم نسخ الكود ✅' : 'Code copied ✅')),
                  );
                },
              ),
            ],
          ),
        ),

        // 3. DEVELOPER MODE PANEL (When Unlocked)
        if (st.isDeveloperMode)
          GlassCard(
            isRamadan: true,
            isDark: true,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(Icons.developer_mode, color: AppColors.ramadanGold),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        ar ? '🛠️ لوحة تحكم المطور السرية' : '🛠️ Secret Developer Panel',
                        style: const TextStyle(
                          color: AppColors.ramadanGoldLight,
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                    ),
                    TextButton(
                      onPressed: () async {
                        await NativeBridge.setSetting('isDeveloperMode', false);
                        widget.onStateChanged();
                      },
                      child: Text(ar ? 'إغلاق' : 'Close', style: const TextStyle(color: Colors.redAccent)),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                Text(
                  ar ? '🎨 ثيم الموسم (معاينة فورية):' : '🎨 Season Theme Override:',
                  style: const TextStyle(color: Colors.white70, fontSize: 13),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: ['AUTO', 'NORMAL', 'RAMADAN', 'EID'].map((s) {
                    final selected = st.seasonThemeOverride == s;
                    final label = s == 'AUTO'
                        ? (ar ? 'تلقائي' : 'Auto')
                        : s == 'NORMAL'
                            ? (ar ? 'الأصلي' : 'Normal')
                            : s == 'RAMADAN'
                                ? (ar ? '🌙 رمضان' : '🌙 Ramadan')
                                : (ar ? '🎉 العيد' : '🎉 Eid');
                    return ChoiceChip(
                      label: Text(label),
                      selected: selected,
                      selectedColor: AppColors.ramadanGold,
                      labelStyle: TextStyle(
                        color: selected ? const Color(0xFF0A1124) : Colors.white,
                        fontWeight: FontWeight.bold,
                      ),
                      backgroundColor: const Color(0xFF17223B),
                      onSelected: (_) async {
                        await NativeBridge.setSetting('seasonThemeOverride', s);
                        widget.onStateChanged();
                      },
                    );
                  }).toList(),
                ),
                const SizedBox(height: 10),
                SizedBox(
                  width: double.infinity,
                  child: OutlinedButton.icon(
                    style: OutlinedButton.styleFrom(
                      foregroundColor: AppColors.ramadanGoldLight,
                      side: const BorderSide(color: AppColors.ramadanGold),
                    ),
                    icon: _publishing
                        ? const SizedBox(
                            width: 16,
                            height: 16,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Icon(Icons.cloud_upload),
                    label: Text(ar
                        ? 'نشر الموسم الحالي لجميع المستخدمين (${st.seasonThemeOverride})'
                        : 'Publish Season Globally (${st.seasonThemeOverride})'),
                    onPressed: _publishing
                        ? null
                        : () async {
                            setState(() => _publishing = true);
                            final ok = await NativeBridge.publishSeason(st.seasonThemeOverride);
                            if (mounted) {
                              setState(() => _publishing = false);
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(
                                  content: Text(ok
                                      ? (ar ? '✅ تم النشر السحابي بنجاح' : '✅ Published to cloud')
                                      : (ar ? '⚠️ تعذر النشر السحابي' : '⚠️ Cloud publish failed')),
                                ),
                              );
                            }
                          },
                  ),
                ),
                const Divider(color: Colors.white12, height: 22),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: Text(ar ? '👑 تفعيل الجراند ماستر الرمضاني' : '👑 Enable Ramadan Grand Master',
                      style: const TextStyle(color: Colors.white, fontSize: 14)),
                  value: st.ramadanGmEnabled,
                  activeColor: AppColors.ramadanGold,
                  onChanged: (v) async {
                    await NativeBridge.setSetting('ramadanGmEnabled', v);
                    widget.onStateChanged();
                  },
                ),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: Text(ar ? '📖 تفعيل نظام ختمة القرآن' : '📖 Enable Khatmah System',
                      style: const TextStyle(color: Colors.white, fontSize: 14)),
                  value: st.khatmahSystemEnabled,
                  activeColor: AppColors.ramadanGold,
                  onChanged: (v) async {
                    await NativeBridge.setSetting('khatmahSystemEnabled', v);
                    widget.onStateChanged();
                  },
                ),
                const SizedBox(height: 8),
                Text(
                  ar
                      ? '⭐ اختبار النقاط (الحالي: ${st.obediencePoints} | GM: ${st.ramadanGmPoints})'
                      : '⭐ Points Tester (Total: ${st.obediencePoints} | GM: ${st.ramadanGmPoints})',
                  style: const TextStyle(color: Colors.white70, fontSize: 12),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    ElevatedButton(
                      style: ElevatedButton.styleFrom(backgroundColor: const Color(0xFF1E3A5F)),
                      onPressed: () async {
                        await NativeBridge.addPoints(250);
                        widget.onStateChanged();
                      },
                      child: const Text('+250', style: TextStyle(color: Colors.white)),
                    ),
                    ElevatedButton(
                      style: ElevatedButton.styleFrom(backgroundColor: const Color(0xFF1E3A5F)),
                      onPressed: () async {
                        await NativeBridge.addPoints(1000);
                        widget.onStateChanged();
                      },
                      child: const Text('+1,000', style: TextStyle(color: Colors.white)),
                    ),
                    ElevatedButton(
                      style: ElevatedButton.styleFrom(backgroundColor: AppColors.ramadanGold),
                      onPressed: () async {
                        await NativeBridge.addPoints(11000);
                        widget.onStateChanged();
                      },
                      child: const Text('+11,000 (GM)', style: TextStyle(color: Color(0xFF0A1124), fontWeight: FontWeight.bold)),
                    ),
                    ElevatedButton(
                      style: ElevatedButton.styleFrom(backgroundColor: Colors.redAccent),
                      onPressed: () async {
                        await NativeBridge.resetPoints();
                        widget.onStateChanged();
                      },
                      child: Text(ar ? 'تصفير' : 'Reset', style: const TextStyle(color: Colors.white)),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                SizedBox(
                  width: double.infinity,
                  child: ElevatedButton.icon(
                    style: ElevatedButton.styleFrom(
                      backgroundColor: AppColors.ramadanGold,
                      foregroundColor: const Color(0xFF0A1124),
                    ),
                    icon: const Icon(Icons.shield),
                    label: Text(
                      ar ? '🛡️ استعراض جميع الدروع (60 درع)' : '🛡️ Inspect All 60 Shields',
                      style: const TextStyle(fontWeight: FontWeight.bold),
                    ),
                    onPressed: _showAllBadgesInspector,
                  ),
                ),
              ],
            ),
          ),

        // 4. ABOUT & SECRET DEVELOPER TRIGGER
        GlassCard(
          isRamadan: isRam,
          isDark: isDark,
          child: InkWell(
            onTap: _onVersionTap,
            borderRadius: BorderRadius.circular(14),
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 4),
              child: Row(
                children: [
                  ClipRRect(
                    borderRadius: BorderRadius.circular(12),
                    child: Image.asset(
                      'assets/images/app_logo.png',
                      width: 48,
                      height: 48,
                      fit: BoxFit.cover,
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          ar ? 'ميقات المسلم (Flutter Hybrid)' : 'Muslim Miqat (Flutter Hybrid)',
                          style: TextStyle(color: textPrimary, fontWeight: FontWeight.bold, fontSize: 15),
                        ),
                        Text(
                          ar ? 'الإصدار v5.0.0 • محرك حماية أصلي + واجهة فلاتر' : 'Version v5.0.0 • Native Engine + Flutter UI',
                          style: TextStyle(color: textSub, fontSize: 12),
                        ),
                      ],
                    ),
                  ),
                  Icon(
                    st.isDeveloperMode ? Icons.verified : Icons.info_outline,
                    color: isRam ? AppColors.ramadanGold : AppColors.normalAccent,
                  ),
                ],
              ),
            ),
          ),
        ),
      ],
    );
  }
}
