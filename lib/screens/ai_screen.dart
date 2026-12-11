import 'package:flutter/material.dart';
import '../services/native_bridge.dart';
import '../widgets/premium_widgets.dart';

class _ChatMsg {
  final String text;
  final bool isUser;
  _ChatMsg(this.text, this.isUser);
}

class AiScreen extends StatefulWidget {
  final AppState state;
  const AiScreen({super.key, required this.state});

  @override
  State<AiScreen> createState() => _AiScreenState();
}

class _AiScreenState extends State<AiScreen> {
  final _ctrl = TextEditingController();
  final _scroll = ScrollController();
  final List<_ChatMsg> _messages = [];
  bool _sending = false;

  @override
  void initState() {
    super.initState();
    final ar = widget.state.isArabic;
    _messages.add(_ChatMsg(
      ar
          ? 'السلام عليكم يا ${widget.state.userName} 🌙\nأنا "مسلم AI" مساعدك الإسلامي الذكي. اسألني عن الأذكار، تفسير آية، خطة ختم القرآن، أو تنظيم وقتك بين العبادة والدراسة.'
          : 'Assalamu Alaikum ${widget.state.userName} 🌙\nI am Muslim AI. Ask me about adhkar, Quran reflection, Khatmah planning, or balancing worship and productivity.',
      false,
    ));
  }

  @override
  void dispose() {
    _ctrl.dispose();
    _scroll.dispose();
    super.dispose();
  }

  Future<void> _send(String raw) async {
    final q = raw.trim();
    if (q.isEmpty || _sending) return;
    _ctrl.clear();
    setState(() {
      _messages.add(_ChatMsg(q, true));
      _sending = true;
    });
    _scrollToBottom();

    try {
      final reply = await NativeBridge.askMuslimAi(q);
      if (mounted) {
        setState(() {
          _messages.add(_ChatMsg(
            reply.isEmpty
                ? (widget.state.isArabic
                    ? 'تعذر الاتصال حالياً، تأكد من اتصال الإنترنت وحاول مرة أخرى.'
                    : 'Could not reach Muslim AI. Please check your internet connection.')
                : reply,
            false,
          ));
          _sending = false;
        });
        _scrollToBottom();
      }
    } catch (_) {
      if (mounted) {
        setState(() {
          _messages.add(_ChatMsg(
            widget.state.isArabic
                ? 'حدث خطأ مؤقت، حاول مجدداً بعد لحظات.'
                : 'Temporary error, please try again.',
            false,
          ));
          _sending = false;
        });
      }
    }
  }

  void _scrollToBottom() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_scroll.hasClients) {
        _scroll.animateTo(
          _scroll.position.maxScrollExtent + 120,
          duration: const Duration(milliseconds: 280),
          curve: Curves.easeOut,
        );
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final st = widget.state;
    final ar = st.isArabic;
    final isRam = st.isRamadan;
    final isDark = st.isDarkMode;
    final accent = isRam ? AppColors.ramadanGold : AppColors.normalAccent;

    final quickPrompts = ar
        ? [
            'فضل قيام الليل',
            'خطة ختم القرآن في رمضان',
            'كيف أحافظ على صلاة الفجر؟',
            'أذكار تطمئن القلب',
          ]
        : [
            'Virtues of Qiyam',
            'Quran Khatmah plan',
            'How to wake up for Fajr?',
            'Adhkar for peace of heart',
          ];

    return Column(
      children: [
        // Quick prompt chips
        SizedBox(
          height: 46,
          child: ListView.separated(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
            scrollDirection: Axis.horizontal,
            itemCount: quickPrompts.length,
            separatorBuilder: (_, __) => const SizedBox(width: 8),
            itemBuilder: (_, i) => ActionChip(
              backgroundColor: isRam
                  ? const Color(0xFF15223B)
                  : (isDark ? const Color(0xFF1E293B) : Colors.white),
              side: BorderSide(color: accent.withOpacity(0.45)),
              label: Text(
                quickPrompts[i],
                style: TextStyle(
                  color: isRam ? AppColors.ramadanGoldLight : (isDark ? Colors.white : const Color(0xFF0F172A)),
                  fontSize: 12,
                ),
              ),
              onPressed: () => _send(quickPrompts[i]),
            ),
          ),
        ),

        // Messages list
        Expanded(
          child: ListView.builder(
            controller: _scroll,
            padding: const EdgeInsets.fromLTRB(14, 6, 14, 14),
            itemCount: _messages.length + (_sending ? 1 : 0),
            itemBuilder: (_, i) {
              if (i == _messages.length) {
                return Align(
                  alignment: AlignmentDirectional.centerStart,
                  child: Container(
                    margin: const EdgeInsets.symmetric(vertical: 6),
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                    decoration: BoxDecoration(
                      color: isRam ? const Color(0xFF14213A) : (isDark ? const Color(0xFF1E293B) : Colors.white),
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(strokeWidth: 2, color: accent),
                        ),
                        const SizedBox(width: 10),
                        Text(
                          ar ? 'مسلم AI يكتب...' : 'Muslim AI is thinking...',
                          style: TextStyle(color: isDark || isRam ? Colors.white70 : Colors.black54, fontSize: 13),
                        ),
                      ],
                    ),
                  ),
                );
              }

              final m = _messages[i];
              return Align(
                alignment: m.isUser
                    ? AlignmentDirectional.centerEnd
                    : AlignmentDirectional.centerStart,
                child: Container(
                  constraints: BoxConstraints(maxWidth: MediaQuery.of(context).size.width * 0.8),
                  margin: const EdgeInsets.symmetric(vertical: 5),
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
                  decoration: BoxDecoration(
                    gradient: m.isUser
                        ? (isRam
                            ? const LinearGradient(colors: [Color(0xFFE8C068), Color(0xFFB87E25)])
                            : const LinearGradient(colors: [Color(0xFF0284C7), Color(0xFF0EA5E9)]))
                        : null,
                    color: m.isUser
                        ? null
                        : (isRam ? const Color(0xFF13203A) : (isDark ? const Color(0xFF1E293B) : Colors.white)),
                    borderRadius: BorderRadius.circular(18),
                    border: m.isUser
                        ? null
                        : Border.all(
                            color: isRam
                                ? AppColors.ramadanGold.withOpacity(0.28)
                                : Colors.black12,
                          ),
                  ),
                  child: SelectableText(
                    m.text,
                    style: TextStyle(
                      color: m.isUser
                          ? (isRam ? const Color(0xFF0A1124) : Colors.white)
                          : (isDark || isRam ? Colors.white : const Color(0xFF0F172A)),
                      fontSize: 14,
                      height: 1.5,
                      fontWeight: m.isUser ? FontWeight.w600 : FontWeight.normal,
                    ),
                  ),
                ),
              );
            },
          ),
        ),

        // Input bar (spaced above floating nav bar)
        Padding(
          padding: const EdgeInsets.fromLTRB(12, 4, 12, 92),
          child: Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _ctrl,
                  textInputAction: TextInputAction.send,
                  onSubmitted: _send,
                  style: TextStyle(color: isDark || isRam ? Colors.white : const Color(0xFF0F172A)),
                  decoration: InputDecoration(
                    hintText: ar ? 'اكتب سؤالك لمسلم AI...' : 'Ask Muslim AI...',
                    hintStyle: TextStyle(color: isDark || isRam ? Colors.white54 : Colors.black45),
                    filled: true,
                    fillColor: isRam
                        ? const Color(0xFF13203A)
                        : (isDark ? const Color(0xFF1E293B) : Colors.white),
                    contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(24),
                      borderSide: BorderSide(color: accent.withOpacity(0.4)),
                    ),
                    enabledBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(24),
                      borderSide: BorderSide(color: accent.withOpacity(0.35)),
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 8),
              CircleAvatar(
                radius: 24,
                backgroundColor: accent,
                child: IconButton(
                  icon: Icon(
                    Icons.send_rounded,
                    color: isRam ? const Color(0xFF0A1124) : Colors.white,
                  ),
                  onPressed: () => _send(_ctrl.text),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
