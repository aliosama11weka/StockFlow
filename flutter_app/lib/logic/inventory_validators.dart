import '../models/clothing_product.dart';

class InventoryValidators {
  static final RegExp _skuRegex = RegExp(r'^[A-Z0-9][A-Z0-9_-]{1,23}$');

  static String? validateName(String value) {
    if (value.trim().isEmpty) return 'Product name is required';
    return null;
  }

  static String? validateSku(String value) {
    final normalized = value.trim().toUpperCase();
    if (normalized.isEmpty) return 'SKU is required';
    if (!_skuRegex.hasMatch(normalized)) {
      return 'SKU must be 2-24 alphanumeric characters';
    }
    return null;
  }

  static String? validateQuantity(String value) {
    final trimmed = value.trim();
    if (trimmed.isEmpty) return 'Quantity is required';
    final qty = int.tryParse(trimmed);
    if (qty == null || qty < 0) return 'Quantity must be 0 or greater';
    return null;
  }

  static String? validatePrice(String value) {
    final trimmed = value.trim();
    if (trimmed.isEmpty) return 'Price is required';
    final price = double.tryParse(trimmed);
    if (price == null || price <= 0) return 'Price must be greater than 0';
    return null;
  }
}

class InventoryCalculations {
  static const int lowStockLimit = 5;
  static const List<String> categories = [
    'All',
    'T-Shirts',
    'Shirts',
    'Hoodies',
    'Pants',
    'Jackets',
    'Accessories',
  ];

  static StockStatus statusFor(int quantity, {int lowLimit = lowStockLimit}) {
    if (quantity <= 0) return StockStatus.outOfStock;
    if (quantity <= lowLimit) return StockStatus.lowStock;
    return StockStatus.inStock;
  }

  static String badgeLabel(int quantity, {int lowLimit = lowStockLimit}) {
    switch (statusFor(quantity, lowLimit: lowLimit)) {
      case StockStatus.outOfStock:
        return 'Out of stock';
      case StockStatus.lowStock:
        return 'Low · $quantity left';
      case StockStatus.inStock:
        return '$quantity in stock';
    }
  }

  static InventorySummary summarize(
    List<ClothingProduct> products, {
    int lowLimit = lowStockLimit,
  }) {
    var units = 0;
    var lowCount = 0;
    var outCount = 0;
    var favCount = 0;
    var value = 0.0;

    for (final p in products) {
      units += p.quantity;
      if (p.quantity <= 0) {
        outCount++;
      } else if (p.quantity <= lowLimit) {
        lowCount++;
      }
      if (p.isFavorite) favCount++;
      value += p.quantity * p.sellingPrice;
    }

    return InventorySummary(
      totalProducts: products.length,
      totalUnits: units,
      lowStockCount: lowCount,
      outOfStockCount: outCount,
      favoriteCount: favCount,
      totalValueEgp: value,
    );
  }
}
