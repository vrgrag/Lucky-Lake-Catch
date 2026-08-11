import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import 'app.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      statusBarColor: Colors.transparent,
      systemNavigationBarColor: Color(0xFF06283F),
      statusBarIconBrightness: Brightness.light,
    ),
  );
  // The loading screen ships in both orientations; the game itself locks to
  // portrait once the menu opens.
  SystemChrome.setPreferredOrientations(DeviceOrientation.values);
  runApp(const LuckyLakeCatchApp());
}
