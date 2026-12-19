import 'package:flutter_test/flutter_test.dart';
import 'package:stockflow_flutter/logic/inventory_validators.dart';
import 'package:stockflow_flutter/models/clothing_product.dart';

void main() {
  group('InventoryValidators', () {
    test('rejects blank and malformed SKUs', () {
      expect(InventoryValidators.validateSku(''), isNotNull);
      expect(InventoryValidators.validateSku('a'), isNotNull);
      expect(InventoryValidators.validateSku('TS-WHT-M'), isNull);
    });

    test('validates quantity and price bounds', () {
      expect(InventoryValidators.validateQuantity('-1'), isNotNull);
      expect(InventoryValidators.validateQuantity('12'), isNull);
      expect(InventoryValidators.validatePrice('0'), isNotNull);
      expect(InventoryValidators.validatePrice('350.5'), isNull);
    });
  });

  group('InventoryCalculations', () {
    test('computes status labels and totals accurately', () {
      expect(InventoryCalculations.statusFor(0), StockStatus.outOfStock);
      expect(InventoryCalculations.statusFor(3), StockStatus.lowStock);
      expect(InventoryCalculations.statusFor(10), StockStatus.inStock);

      const sample = [
        ClothingProduct(
          id: 1,
          name: 'Tee',
          sku: 'TS-1',
          category: 'T-Shirts',
          color: 'White',
          size: 'M',
          quantity: 4,
          sellingPrice: 200,
          isFavorite: true,
        ),
        ClothingProduct(
          id: 2,
          name: 'Jacket',
          sku: 'JK-1',
          category: 'Jackets',
          color: 'Black',
          size: 'L',
          quantity: 0,
          sellingPrice: 1000,
        ),
      ];
      final summary = InventoryCalculations.summarize(sample);
      expect(summary.totalProducts, 2);
      expect(summary.totalUnits, 4);
      expect(summary.lowStockCount, 1);
      expect(summary.outOfStockCount, 1);
      expect(summary.favoriteCount, 1);
      expect(summary.totalValueEgp, 800.0);
    });
  });
}
