import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'core/theme.dart';
import 'screens/loading_screen.dart';
import 'state/player_state.dart';

class LuckyLakeCatchApp extends StatelessWidget {
  const LuckyLakeCatchApp({super.key});

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider<PlayerState>(
      create: (_) => PlayerState(),
      child: MaterialApp(
        title: 'Lucky Lake Catch',
        debugShowCheckedModeBanner: false,
        theme: buildAppTheme(),
        builder: (context, child) {
          // Keep the layout predictable regardless of the system font scale.
          final media = MediaQuery.of(context);
          return MediaQuery(
            data: media.copyWith(
              textScaler: TextScaler.linear(
                media.textScaler.scale(1).clamp(0.85, 1.15),
              ),
            ),
            child: child ?? const SizedBox.shrink(),
          );
        },
        home: const LoadingScreen(),
      ),
    );
  }
}
