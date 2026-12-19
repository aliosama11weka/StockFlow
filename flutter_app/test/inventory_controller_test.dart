import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:stockflow_flutter/state/inventory_controller.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  test('initialize seeds catalog and supports stock in/out with movement ledger', () async {
    final controller = InventoryController();
    await controller.initialize();
    expect(controller.isLoaded, isTrue);
    expect(controller.allProducts, isNotEmpty);

    final target = controller.allProducts.first;
    final initialQty = target.quantity;

    expect(await controller.stockIn(target.id, delta: 3), isTrue);
    expect(
      controller.allProducts.firstWhere((p) => p.id == target.id).quantity,
      initialQty + 3,
    );

    expect(await controller.stockOut(target.id, delta: 2), isTrue);
    expect(
      controller.allProducts.firstWhere((p) => p.id == target.id).quantity,
      initialQty + 1,
    );
    expect(controller.movements.length, 2);
  });

  test('rejects duplicate SKU creation', () async {
    final controller = InventoryController();
    await controller.initialize();
    final existingSku = controller.allProducts.first.sku;

    final err = await controller.addProduct(
      name: 'Duplicate',
      sku: existingSku,
      category: 'Shirts',
      color: 'Blue',
      size: 'M',
      quantity: 5,
      sellingPrice: 500,
    );
    expect(err, isNotNull);
  });
}
