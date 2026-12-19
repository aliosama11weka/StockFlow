import 'package:flutter/foundation.dart';
import '../data/inventory_storage.dart';
import '../logic/inventory_validators.dart';
import '../models/clothing_product.dart';

class InventoryController extends ChangeNotifier {
  InventoryController({InventoryStorage? storage})
      : _storage = storage ?? InventoryStorage();

  final InventoryStorage _storage;

  List<ClothingProduct> _products = [];
  List<StockMovement> _movements = [];
  String _selectedCategory = 'All';
  String _searchQuery = '';
  bool _loaded = false;

  bool get isLoaded => _loaded;
  String get selectedCategory => _selectedCategory;
  String get searchQuery => _searchQuery;
  List<ClothingProduct> get allProducts => List.unmodifiable(_products);
  List<StockMovement> get movements => List.unmodifiable(_movements);

  InventorySummary get summary => InventoryCalculations.summarize(_products);

  List<ClothingProduct> get filteredProducts {
    final q = _searchQuery.trim().toLowerCase();
    return _products.where((p) {
      final matchesCategory =
          _selectedCategory == 'All' || p.category == _selectedCategory;
      final matchesQuery = q.isEmpty ||
          p.name.toLowerCase().contains(q) ||
          p.sku.toLowerCase().contains(q) ||
          p.color.toLowerCase().contains(q);
      return matchesCategory && matchesQuery;
    }).toList();
  }

  List<ClothingProduct> get restockQueue => _products
      .where((p) => p.quantity <= InventoryCalculations.lowStockLimit)
      .toList()
    ..sort((a, b) => a.quantity.compareTo(b.quantity));

  Future<void> initialize() async {
    _products = await _storage.loadProducts();
    _movements = await _storage.loadMovements();
    _loaded = true;
    notifyListeners();
  }

  void setCategory(String category) {
    _selectedCategory = category;
    notifyListeners();
  }

  void setSearchQuery(String query) {
    _searchQuery = query;
    notifyListeners();
  }

  Future<bool> stockIn(int productId, {int delta = 1, String note = 'Quick restock'}) async {
    if (delta <= 0) return false;
    final idx = _products.indexWhere((p) => p.id == productId);
    if (idx == -1) return false;
    final current = _products[idx];
    final updated = current.copyWith(quantity: current.quantity + delta);
    _products = List.of(_products)..[idx] = updated;
    _movements = [
      StockMovement(
        sku: current.sku,
        productName: current.name,
        delta: delta,
        isInbound: true,
        note: note,
        timestampMs: DateTime.now().millisecondsSinceEpoch,
      ),
      ..._movements,
    ];
    notifyListeners();
    await _storage.saveProducts(_products);
    await _storage.saveMovements(_movements);
    return true;
  }

  Future<bool> stockOut(int productId, {int delta = 1, String note = 'Quick sale'}) async {
    if (delta <= 0) return false;
    final idx = _products.indexWhere((p) => p.id == productId);
    if (idx == -1) return false;
    final current = _products[idx];
    if (current.quantity < delta) return false;
    final updated = current.copyWith(quantity: current.quantity - delta);
    _products = List.of(_products)..[idx] = updated;
    _movements = [
      StockMovement(
        sku: current.sku,
        productName: current.name,
        delta: delta,
        isInbound: false,
        note: note,
        timestampMs: DateTime.now().millisecondsSinceEpoch,
      ),
      ..._movements,
    ];
    notifyListeners();
    await _storage.saveProducts(_products);
    await _storage.saveMovements(_movements);
    return true;
  }

  Future<void> toggleFavorite(int productId) async {
    final idx = _products.indexWhere((p) => p.id == productId);
    if (idx == -1) return;
    final current = _products[idx];
    _products = List.of(_products)
      ..[idx] = current.copyWith(isFavorite: !current.isFavorite);
    notifyListeners();
    await _storage.saveProducts(_products);
  }

  Future<String?> addProduct({
    required String name,
    required String sku,
    required String category,
    required String color,
    required String size,
    required int quantity,
    required double sellingPrice,
  }) async {
    final normalizedSku = sku.trim().toUpperCase();
    if (_products.any((p) => p.sku.toUpperCase() == normalizedSku)) {
      return 'SKU $normalizedSku already exists';
    }
    final nextId = _products.isEmpty
        ? 1
        : (_products.map((p) => p.id).reduce((a, b) => a > b ? a : b) + 1);
    final created = ClothingProduct(
      id: nextId,
      name: name.trim(),
      sku: normalizedSku,
      category: category,
      color: color.trim(),
      size: size,
      quantity: quantity,
      sellingPrice: sellingPrice,
    );
    _products = [created, ..._products];
    notifyListeners();
    await _storage.saveProducts(_products);
    return null;
  }

  Future<void> deleteProduct(int productId) async {
    _products = _products.where((p) => p.id != productId).toList();
    notifyListeners();
    await _storage.saveProducts(_products);
  }

  Future<void> resetDefaults() async {
    _products = InventoryStorage.defaultProducts();
    _movements = [];
    notifyListeners();
    await _storage.saveProducts(_products);
    await _storage.saveMovements(_movements);
  }
}
