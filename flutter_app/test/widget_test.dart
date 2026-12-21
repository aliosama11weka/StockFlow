import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:stockflow_flutter/app.dart';
import 'package:stockflow_flutter/state/inventory_controller.dart';

void main() {
  testWidgets('renders StockFlow Companion tabs and seeded clothing SKUs', (tester) async {
    SharedPreferences.setMockInitialValues({});
    final controller = InventoryController();
    await controller.initialize();

    await tester.pumpWidget(StockFlowCompanionApp(controller: controller));
    await tester.pumpAndSettle();

    expect(find.text('StockFlow Companion'), findsOneWidget);
    expect(find.text('Classic Cotton Tee'), findsOneWidget);

    await tester.tap(find.text('Insights'));
    await tester.pumpAndSettle();

    expect(find.text('Warehouse Snapshot'), findsOneWidget);
    expect(find.byIcon(Icons.refresh), findsOneWidget);
  });
}
