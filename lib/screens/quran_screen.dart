import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class QuranScreen extends StatefulWidget {
  final AppState state;
  final VoidCallback onStateChanged;

  const QuranScreen({super.key, required this.state, required this.onStateChanged});

  @override
  State<QuranScreen> createState() => _QuranScreenState();
}

class _QuranScreenState extends State<QuranScreen> {
  late PageController _pageCtrl;
  late int _curPage;

  @override
  void initState() {
    super.initState();
    _curPage = widget.state.lastMushafPage.clamp(1, 604);
    _pageCtrl = PageController(initialPage: _curPage - 1);
    _recordPage(_curPage);
  }

  @override
  void dispose() {
    _pageCtrl.dispose();
    super.dispose();
  }

  Future<void> _recordPage(int page) async {
    final res = await NativeBridge.recordMushafPage(page);
    widget.onStateChanged();
    if (!mounted) return;
    if (res['quranAwarded'] == true) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(widget.state.isArabic ? '📖 ما شاء الله! أتممت ورد القرآن اليومي (+5 نقاط طاعة)' : '📖 Daily Quran Wird complete! (+5 pts)')),
      );
    } else if (res['khatmahAwarded'] == true) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(widget.state.isArabic ? '🎉 ما شاء الله! أتممت ورد الختمة اليومي (+5 نقاط)' : '🎉 Daily Khatmah complete! (+5 pts)')),
      );
    }
  }

  String _pageUrl(int page) {
    final p = page.toString().padLeft(3, '0');
    return 'https://android.quran.com/data/width_1024/page$p.png';
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final bm = st.mushafBookmarkPage;
    final isHere = bm == _curPage;

    return Column(
      children: [
        // Top Mushaf Control Bar
        Padding(
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 4),
          child: GlassCard(
            isRamadan: st.isRamadan,
            isDark: st.isDarkMode,
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
            margin: EdgeInsets.zero,
            child: Column(
              children: [
                Row(
                  children: [
                    Text(
                      ar ? '📖 صفحة $_curPage / 604' : '📖 Page $_curPage / 604',
                      style: TextStyle(color: st.isDarkMode || st.isRamadan ? Colors.white : const Color(0xFF0F172A), fontWeight: FontWeight.bold, fontSize: 14),
                    ),
                    const Spacer(),
                    IconButton(
                      icon: Icon(st.mushafNightMode ? Icons.light_mode : Icons.dark_mode, color: AppColors.ramadanGold),
                      onPressed: () async {
                        await NativeBridge.setSetting('mushafNightMode', !st.mushafNightMode);
                        widget.onStateChanged();
                      },
                    ),
                    ElevatedButton(
                      onPressed: () async {
                        if (bm == 0) {
                          await NativeBridge.setSetting('mushafBookmarkPage', _curPage);
                          widget.onStateChanged();
                        } else if (isHere) {
                          await NativeBridge.setSetting('mushafBookmarkPage', 0);
                          widget.onStateChanged();
                        } else {
                          _pageCtrl.jumpToPage((bm - 1).clamp(0, 603));
                        }
                      },
                      style: ElevatedButton.styleFrom(
                        backgroundColor: bm == 0 ? AppColors.normalEmerald : (isHere ? Colors.amber.shade700 : Colors.deepPurple),
                        foregroundColor: Colors.white,
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                      ),
                      child: Text(
                        bm == 0 ? (ar ? '🔖 علامة' : '🔖 Mark') : (isHere ? (ar ? '🔖 إزالة ✓' : '🔖 Unpin') : (ar ? '📌 ص $bm' : '📌 p.$bm')),
                        style: const TextStyle(fontSize: 12, fontWeight: FontWeight.bold),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),

        // Interactive 604-Page Swipeable Mushaf (RTL direction -> right-to-left page turn!)
        Expanded(
          child: Directionality(
            textDirection: TextDirection.rtl,
            child: PageView.builder(
              controller: _pageCtrl,
              itemCount: 604,
              onPageChanged: (i) {
                setState(() => _curPage = i + 1);
                _recordPage(i + 1);
              },
              itemBuilder: (_, i) {
                final pageNum = i + 1;
                final img = Image.network(
                  _pageUrl(pageNum),
                  fit: BoxFit.contain,
                  loadingBuilder: (_, child, prog) => prog == null ? child : const Center(child: CircularProgressIndicator()),
                  errorBuilder: (_, __, ___) => Center(
                    child: Text(ar ? 'تأكد من اتصال الإنترنت لتحميل صفحة $pageNum' : 'Connect to load page $pageNum', style: const TextStyle(color: Colors.white70)),
                  ),
                );
                return Container(
                  margin: const EdgeInsets.fromLTRB(10, 6, 10, 86),
                  decoration: BoxDecoration(
                    color: st.mushafNightMode ? const Color(0xFF0E141F) : const Color(0xFFFCF8EC),
                    borderRadius: BorderRadius.circular(16),
                    boxShadow: const [BoxShadow(color: Colors.black38, blurRadius: 12)],
                  ),
                  child: InteractiveViewer(
                    minScale: 1.0,
                    maxScale: 3.0,
                    child: st.mushafNightMode
                        ? ColorFiltered(
                            colorFilter: const ColorFilter.matrix([
                              -1, 0, 0, 0, 255,
                              0, -1, 0, 0, 255,
                              0, 0, -1, 0, 255,
                              0, 0, 0, 1, 0,
                            ]),
                            child: img,
                          )
                        : img,
                  ),
                );
              },
            ),
          ),
        ),
      ],
    );
  }
}
