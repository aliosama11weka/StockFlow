enum StockStatus {
  outOfStock,
  lowStock,
  inStock,
}

class ClothingProduct {
  const ClothingProduct({
    required this.id,
    required this.name,
    required this.sku,
    required this.category,
    required this.color,
    required this.size,
    required this.quantity,
    required this.sellingPrice,
    this.isFavorite = false,
  });

  final int id;
  final String name;
  final String sku;
  final String category;
  final String color;
  final String size;
  final int quantity;
  final double sellingPrice;
  final bool isFavorite;

  ClothingProduct copyWith({
    int? id,
    String? name,
    String? sku,
    String? category,
    String? color,
    String? size,
    int? quantity,
    double? sellingPrice,
    bool? isFavorite,
  }) {
    return ClothingProduct(
      id: id ?? this.id,
      name: name ?? this.name,
      sku: sku ?? this.sku,
      category: category ?? this.category,
      color: color ?? this.color,
      size: size ?? this.size,
      quantity: quantity ?? this.quantity,
      sellingPrice: sellingPrice ?? this.sellingPrice,
      isFavorite: isFavorite ?? this.isFavorite,
    );
  }

  Map<String, dynamic> toJson() => {
        'id': id,
        'name': name,
        'sku': sku,
        'category': category,
        'color': color,
        'size': size,
        'quantity': quantity,
        'sellingPrice': sellingPrice,
        'isFavorite': isFavorite,
      };

  factory ClothingProduct.fromJson(Map<String, dynamic> json) {
    return ClothingProduct(
      id: json['id'] as int,
      name: json['name'] as String,
      sku: json['sku'] as String,
      category: json['category'] as String,
      color: json['color'] as String,
      size: json['size'] as String,
      quantity: json['quantity'] as int,
      sellingPrice: (json['sellingPrice'] as num).toDouble(),
      isFavorite: (json['isFavorite'] as bool?) ?? false,
    );
  }
}

class StockMovement {
  const StockMovement({
    required this.sku,
    required this.productName,
    required this.delta,
    required this.isInbound,
    required this.note,
    required this.timestampMs,
  });

  final String sku;
  final String productName;
  final int delta;
  final bool isInbound;
  final String note;
  final int timestampMs;

  Map<String, dynamic> toJson() => {
        'sku': sku,
        'productName': productName,
        'delta': delta,
        'isInbound': isInbound,
        'note': note,
        'timestampMs': timestampMs,
      };

  factory StockMovement.fromJson(Map<String, dynamic> json) {
    return StockMovement(
      sku: json['sku'] as String,
      productName: json['productName'] as String,
      delta: json['delta'] as int,
      isInbound: json['isInbound'] as bool,
      note: (json['note'] as String?) ?? '',
      timestampMs: json['timestampMs'] as int,
    );
  }
}

class InventorySummary {
  const InventorySummary({
    required this.totalProducts,
    required this.totalUnits,
    required this.lowStockCount,
    required this.outOfStockCount,
    required this.favoriteCount,
    required this.totalValueEgp,
  });

  final int totalProducts;
  final int totalUnits;
  final int lowStockCount;
  final int outOfStockCount;
  final int favoriteCount;
  final double totalValueEgp;
}
