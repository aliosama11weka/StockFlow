import 'dart:convert';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/clothing_product.dart';

class InventoryStorage {
  static const _productsKey = 'stockflow_flutter_products_v1';
  static const _movementsKey = 'stockflow_flutter_movements_v1';

  Future<List<ClothingProduct>> loadProducts() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_productsKey);
    if (raw == null) {
      final seeded = defaultProducts();
      await saveProducts(seeded);
      return seeded;
    }
    final decoded = jsonDecode(raw) as List<dynamic>;
    return decoded
        .map((e) => ClothingProduct.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<void> saveProducts(List<ClothingProduct> products) async {
    final prefs = await SharedPreferences.getInstance();
    final encoded = jsonEncode(products.map((p) => p.toJson()).toList());
    await prefs.setString(_productsKey, encoded);
  }

  Future<List<StockMovement>> loadMovements() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_movementsKey);
    if (raw == null) return [];
    final decoded = jsonDecode(raw) as List<dynamic>;
    return decoded
        .map((e) => StockMovement.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<void> saveMovements(List<StockMovement> movements) async {
    final prefs = await SharedPreferences.getInstance();
    final encoded = jsonEncode(movements.map((m) => m.toJson()).toList());
    await prefs.setString(_movementsKey, encoded);
  }

  static List<ClothingProduct> defaultProducts() => const [
        ClothingProduct(
          id: 1,
          name: 'Classic Cotton Tee',
          sku: 'TS-WHT-M',
          category: 'T-Shirts',
          color: 'White',
          size: 'M',
          quantity: 14,
          sellingPrice: 350.0,
          isFavorite: true,
        ),
        ClothingProduct(
          id: 2,
          name: 'Oversized Fleece Hoodie',
          sku: 'HD-BLK-L',
          category: 'Hoodies',
          color: 'Black',
          size: 'L',
          quantity: 4,
          sellingPrice: 890.0,
          isFavorite: true,
        ),
        ClothingProduct(
          id: 3,
          name: 'Oxford Button-Down Shirt',
          sku: 'SH-BLU-M',
          category: 'Shirts',
          color: 'Sky Blue',
          size: 'M',
          quantity: 9,
          sellingPrice: 680.0,
        ),
        ClothingProduct(
          id: 4,
          name: 'Slim Chino Pants',
          sku: 'PT-KHK-L',
          category: 'Pants',
          color: 'Khaki',
          size: 'L',
          quantity: 2,
          sellingPrice: 740.0,
        ),
        ClothingProduct(
          id: 5,
          name: 'Denim Trucker Jacket',
          sku: 'JK-IND-XL',
          category: 'Jackets',
          color: 'Indigo',
          size: 'XL',
          quantity: 0,
          sellingPrice: 1450.0,
        ),
        ClothingProduct(
          id: 6,
          name: 'Ribbed Knit Beanie',
          sku: 'AC-CHR-OS',
          category: 'Accessories',
          color: 'Charcoal',
          size: 'One Size',
          quantity: 18,
          sellingPrice: 220.0,
        ),
      ];
}
