import 'package:flutter/material.dart';

/// Ocean palette and text styles shared by every screen.
class Palette {
  Palette._();

  static const Color abyss = Color(0xFF05243D);
  static const Color deep = Color(0xFF0A3C63);
  static const Color ocean = Color(0xFF0E6BA8);
  static const Color surface = Color(0xFF17A0D6);
  static const Color shallow = Color(0xFF3FD0E0);
  static const Color foam = Color(0xFFE8FBFF);
  static const Color sand = Color(0xFFF3DFAE);
  static const Color gold = Color(0xFFFFC53D);
  static const Color goldDark = Color(0xFFD98A0B);
  static const Color coral = Color(0xFFFF7A59);
  static const Color danger = Color(0xFFE84C3D);
  static const Color leaf = Color(0xFF4CD07D);
  static const Color pearl = Color(0xFFEFE6FF);
  static const Color violet = Color(0xFF8B6BE0);

  static const LinearGradient skyGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFF0B4C7A), Color(0xFF06283F)],
  );

  static const LinearGradient panelGradient = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xE60E5A8C), Color(0xE6072D4C)],
  );

  static const LinearGradient goldGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFFFFE07A), Color(0xFFE79B12)],
  );

  static const LinearGradient aquaGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFF52E3F0), Color(0xFF139CC9)],
  );

  static const LinearGradient dangerGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [Color(0xFFFF8A6B), Color(0xFFCF3524)],
  );
}

class AppText {
  AppText._();

  static const String display = 'Display';
  static const String body = 'Body';

  static const TextStyle title = TextStyle(
    fontFamily: display,
    fontSize: 30,
    letterSpacing: 1.1,
    color: Palette.foam,
    height: 1.25,
  );

  static const TextStyle heading = TextStyle(
    fontFamily: display,
    fontSize: 21,
    letterSpacing: 0.9,
    color: Palette.foam,
    height: 1.3,
  );

  static const TextStyle label = TextStyle(
    fontFamily: body,
    fontWeight: FontWeight.w800,
    fontSize: 14,
    color: Palette.foam,
  );

  static const TextStyle bodyText = TextStyle(
    fontFamily: body,
    fontWeight: FontWeight.w600,
    fontSize: 13,
    color: Color(0xFFCDE9F7),
    height: 1.35,
  );

  static const TextStyle caption = TextStyle(
    fontFamily: body,
    fontWeight: FontWeight.w600,
    fontSize: 11,
    color: Color(0xFF9FC7DE),
  );

  static const List<Shadow> softShadow = [
    Shadow(color: Color(0x99001B2E), blurRadius: 6, offset: Offset(0, 2)),
  ];
}

ThemeData buildAppTheme() {
  return ThemeData(
    useMaterial3: true,
    scaffoldBackgroundColor: Palette.abyss,
    fontFamily: AppText.body,
    colorScheme: const ColorScheme.dark(
      primary: Palette.surface,
      secondary: Palette.gold,
      surface: Palette.deep,
    ),
    splashFactory: NoSplash.splashFactory,
    highlightColor: Colors.transparent,
  );
}
