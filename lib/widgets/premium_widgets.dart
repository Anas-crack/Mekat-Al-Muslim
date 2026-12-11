import 'dart:math';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

class AppColors {
  static const ramadanBg = Color(0xFF07101E);
  static const ramadanCard = Color(0xFF0F1D33);
  static const ramadanGold = Color(0xFFF5D061);
  static const ramadanGoldLight = Color(0xFFF3D58D);
  static const ramadanGoldDark = Color(0xFFB87E25);
  static const ramadanBorder = Color(0x99D4AF37);

  static const normalDarkBg = Color(0xFF07111F);
  static const normalDarkCard = Color(0xFF0F2036);
  static const normalSky = Color(0xFF38BDF8);
  static const normalAccent = Color(0xFF0284C7);
  static const normalEmerald = Color(0xFF10B981);
}

class GlassCard extends StatelessWidget {
  final Widget child;
  final bool isRamadan;
  final bool isDark;
  final EdgeInsetsGeometry padding;
  final EdgeInsetsGeometry margin;
  final Color? borderColor;

  const GlassCard({
    super.key,
    required this.child,
    required this.isRamadan,
    required this.isDark,
    this.padding = const EdgeInsets.all(15),
    this.margin = const EdgeInsets.only(bottom: 12),
    this.borderColor,
  });

  @override
  Widget build(BuildContext context) {
    final bgColors = isRamadan
        ? const [Color(0xEE112038), Color(0xEE0A1426)]
        : isDark
            ? const [Color(0xE60F243D), Color(0xE60A182B)]
            : const [Color(0xF5FFFFFF), Color(0xF0F1F5F9)];

    final stroke = borderColor ??
        (isRamadan
            ? AppColors.ramadanBorder
            : (isDark ? const Color(0x5538BDF8) : const Color(0xFFCBD5E1)));

    return Container(
      margin: margin,
      padding: padding,
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: bgColors,
        ),
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: stroke, width: 1.1),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(isDark || isRamadan ? 0.30 : 0.08),
            blurRadius: 14,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: child,
    );
  }
}

class GoldenRingProgress extends StatelessWidget {
  final int percent;
  final String label;
  final double size;
  final bool isGold;

  const GoldenRingProgress({
    super.key,
    required this.percent,
    this.label = '',
    this.size = 86,
    this.isGold = true,
  });

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: size,
      height: size,
      child: CustomPaint(
        painter: _RingPainter(percent.clamp(0, 100), isGold),
        child: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                '$percent%',
                style: TextStyle(
                  color: Colors.white,
                  fontSize: size * 0.24,
                  fontWeight: FontWeight.bold,
                ),
              ),
              if (label.isNotEmpty)
                Text(
                  label,
                  style: TextStyle(
                    color: isGold ? AppColors.ramadanGold : AppColors.normalSky,
                    fontSize: size * 0.11,
                    fontWeight: FontWeight.w600,
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

class _RingPainter extends CustomPainter {
  final int pct;
  final bool isGold;
  _RingPainter(this.pct, this.isGold);

  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);
    final radius = (min(size.width, size.height) / 2) - 7;
    final sw = (radius * 0.20).clamp(6.0, 12.0);
    final rect = Rect.fromCircle(center: center, radius: radius);

    final bgPaint = Paint()
      ..color = const Color(0xFF1F3047)
      ..style = PaintingStyle.stroke
      ..strokeWidth = sw;
    canvas.drawCircle(center, radius, bgPaint);

    if (pct > 0) {
      final sweep = (pct / 100.0) * 2 * pi;
      final fgPaint = Paint()
        ..shader = SweepGradient(
          colors: isGold
              ? const [Color(0xFFB87E25), Color(0xFFF5D061), Color(0xFFFEF08A), Color(0xFFD4AF37)]
              : const [Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF10B981)],
        ).createShader(rect)
        ..style = PaintingStyle.stroke
        ..strokeCap = StrokeCap.round
        ..strokeWidth = sw;
      canvas.drawArc(rect, -pi / 2, sweep, false, fgPaint);
    }
  }

  @override
  bool shouldRepaint(covariant _RingPainter old) => old.pct != pct || old.isGold != isGold;
}

class ShieldAuraSpotlight extends StatelessWidget {
  final String drawableName;
  final double size;
  final VoidCallback? onTap;

  const ShieldAuraSpotlight({
    super.key,
    required this.drawableName,
    this.size = 148,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: SizedBox(
        width: size + 36,
        height: size + 28,
        child: Stack(
          alignment: Alignment.center,
          children: [
            Container(
              width: size + 26,
              height: size + 26,
              decoration: const BoxDecoration(
                shape: BoxShape.circle,
                gradient: RadialGradient(
                  colors: [
                    Color(0x7738BDF8),
                    Color(0x44F5D061),
                    Color(0x0007101E),
                  ],
                  stops: [0.0, 0.55, 1.0],
                ),
              ),
            ),
            Image.asset(
              'assets/badges/$drawableName.png',
              width: size,
              height: size,
              fit: BoxFit.contain,
              errorBuilder: (_, __, ___) => const Icon(Icons.shield, size: 80, color: AppColors.ramadanGold),
            ),
          ],
        ),
      ),
    );
  }
}

class CircularTasbeehRing extends StatelessWidget {
  final int count;
  final int target;
  final bool isGold;
  final double size;
  final VoidCallback onTap;

  const CircularTasbeehRing({
    super.key,
    required this.count,
    required this.target,
    required this.isGold,
    this.size = 152,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final pct = target > 0 ? ((count % target == 0 && count > 0 ? target : count % target) * 100 ~/ target) : 0;
    return GestureDetector(
      onTap: () {
        HapticFeedback.lightImpact();
        onTap();
      },
      child: SizedBox(
        width: size,
        height: size,
        child: CustomPaint(
          painter: _RingPainter(pct, isGold),
          child: Center(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  '$count',
                  style: TextStyle(
                    color: Colors.white,
                    fontSize: size * 0.27,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                Text(
                  '/ $target',
                  style: TextStyle(
                    color: isGold ? AppColors.ramadanGold : const Color(0xFF94A3B8),
                    fontSize: size * 0.12,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class WeeklyColumnsChart extends StatelessWidget {
  final List<int> values;
  final bool isGold;
  const WeeklyColumnsChart({super.key, required this.values, required this.isGold});

  @override
  Widget build(BuildContext context) {
    final safe = values.length == 7 ? values : List.filled(7, 0);
    return SizedBox(
      height: 110,
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.end,
        children: List.generate(7, (i) {
          final v = safe[i].clamp(0, 100);
          final isToday = i == 6;
          return Expanded(
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 4),
              child: Column(
                mainAxisAlignment: MainAxisAlignment.end,
                children: [
                  Text('$v%', style: TextStyle(fontSize: 10, color: isToday ? (isGold ? AppColors.ramadanGold : AppColors.normalEmerald) : const Color(0xFF94A3B8))),
                  const SizedBox(height: 4),
                  AnimatedContainer(
                    duration: const Duration(milliseconds: 350),
                    height: 12.0 + (v * 0.62),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(8),
                      gradient: LinearGradient(
                        begin: Alignment.topCenter,
                        end: Alignment.bottomCenter,
                        colors: isToday
                            ? (isGold ? const [Color(0xFFF5D061), Color(0xFFB87E25)] : const [Color(0xFF10B981), Color(0xFF059669)])
                            : const [Color(0xFF38BDF8), Color(0xFF0369A1)],
                      ),
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(isToday ? 'اليوم' : '-${6 - i}', style: const TextStyle(fontSize: 10, color: Color(0xFF94A3B8))),
                ],
              ),
            ),
          );
        }),
      ),
    );
  }
}
