import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'screens/insights_screen.dart';
import 'screens/inventory_screen.dart';
import 'state/inventory_controller.dart';

class StockFlowCompanionApp extends StatefulWidget {
  const StockFlowCompanionApp({super.key, this.controller});

  final InventoryController? controller;

  @override
  State<StockFlowCompanionApp> createState() => _StockFlowCompanionAppState();
}

class _StockFlowCompanionAppState extends State<StockFlowCompanionApp> {
  late final InventoryController _controller;
  late final bool _ownsController;
  int _selectedIndex = 0;

  @override
  void initState() {
    super.initState();
    _ownsController = widget.controller == null;
    _controller = widget.controller ?? (InventoryController()..initialize());
  }

  @override
  void dispose() {
    if (_ownsController) {
      _controller.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider<InventoryController>.value(
      value: _controller,
      child: MaterialApp(
        title: 'StockFlow Companion',
        debugShowCheckedModeBanner: false,
        theme: ThemeData(
          colorScheme: ColorScheme.fromSeed(
            seedColor: const Color(0xFF1565C0),
          ),
          useMaterial3: true,
        ),
        home: Scaffold(
          body: IndexedStack(
            index: _selectedIndex,
            children: const [
              InventoryScreen(),
              InsightsScreen(),
            ],
          ),
          bottomNavigationBar: NavigationBar(
            selectedIndex: _selectedIndex,
            onDestinationSelected: (idx) => setState(() => _selectedIndex = idx),
            destinations: const [
              NavigationDestination(
                icon: Icon(Icons.inventory_2_outlined),
                selectedIcon: Icon(Icons.inventory_2),
                label: 'Inventory',
              ),
              NavigationDestination(
                icon: Icon(Icons.analytics_outlined),
                selectedIcon: Icon(Icons.analytics),
                label: 'Insights',
              ),
            ],
          ),
        ),
      ),
    );
  }
}
