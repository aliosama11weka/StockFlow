import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../logic/inventory_validators.dart';
import '../models/clothing_product.dart';
import '../state/inventory_controller.dart';

class InventoryScreen extends StatefulWidget {
  const InventoryScreen({super.key});

  @override
  State<InventoryScreen> createState() => _InventoryScreenState();
}

class _InventoryScreenState extends State<InventoryScreen> {
  final TextEditingController _searchController = TextEditingController();

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<InventoryController>();
    final products = controller.filteredProducts;

    return Scaffold(
      appBar: AppBar(
        title: const Text('StockFlow Companion'),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _showAddDialog(context, controller),
        icon: const Icon(Icons.add),
        label: const Text('Add SKU'),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
            child: TextField(
              controller: _searchController,
              decoration: InputDecoration(
                hintText: 'Search by product, SKU, or color...',
                prefixIcon: const Icon(Icons.search),
                suffixIcon: _searchController.text.isEmpty
                    ? null
                    : IconButton(
                        icon: const Icon(Icons.clear),
                        onPressed: () {
                          _searchController.clear();
                          controller.setSearchQuery('');
                        },
                      ),
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
                filled: true,
              ),
              onChanged: controller.setSearchQuery,
            ),
          ),
          SizedBox(
            height: 44,
            child: ListView.separated(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              scrollDirection: Axis.horizontal,
              itemCount: InventoryCalculations.categories.length,
              separatorBuilder: (_, __) => const SizedBox(width: 8),
              itemBuilder: (context, index) {
                final category = InventoryCalculations.categories[index];
                final selected = controller.selectedCategory == category;
                return ChoiceChip(
                  label: Text(category),
                  selected: selected,
                  onSelected: (_) => controller.setCategory(category),
                );
              },
            ),
          ),
          const SizedBox(height: 8),
          Expanded(
            child: !controller.isLoaded
                ? const Center(child: CircularProgressIndicator())
                : products.isEmpty
                    ? const Center(
                        child: Text('No matching clothing items found.'),
                      )
                    : ListView.separated(
                        padding: const EdgeInsets.fromLTRB(16, 4, 16, 90),
                        itemCount: products.length,
                        separatorBuilder: (_, __) => const SizedBox(height: 10),
                        itemBuilder: (context, index) {
                          final product = products[index];
                          return _ProductCard(
                            product: product,
                            onStockIn: () => controller.stockIn(product.id),
                            onStockOut: () async {
                              final ok = await controller.stockOut(product.id);
                              if (!ok && context.mounted) {
                                ScaffoldMessenger.of(context).showSnackBar(
                                  const SnackBar(
                                    content: Text('Item is already out of stock.'),
                                  ),
                                );
                              }
                            },
                            onToggleFavorite: () =>
                                controller.toggleFavorite(product.id),
                          );
                        },
                      ),
          ),
        ],
      ),
    );
  }

  Future<void> _showAddDialog(
    BuildContext context,
    InventoryController controller,
  ) async {
    final formKey = GlobalKey<FormState>();
    final nameCtrl = TextEditingController();
    final skuCtrl = TextEditingController();
    final colorCtrl = TextEditingController(text: 'Black');
    final qtyCtrl = TextEditingController(text: '5');
    final priceCtrl = TextEditingController(text: '450');
    var selectedCategory = 'T-Shirts';
    var selectedSize = 'M';

    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (ctx, setDialogState) {
            return AlertDialog(
              title: const Text('Add Clothing SKU'),
              content: SingleChildScrollView(
                child: Form(
                  key: formKey,
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      TextFormField(
                        controller: nameCtrl,
                        decoration: const InputDecoration(labelText: 'Product Name'),
                        validator: (v) =>
                            InventoryValidators.validateName(v ?? ''),
                      ),
                      TextFormField(
                        controller: skuCtrl,
                        decoration: const InputDecoration(labelText: 'SKU (e.g. TS-RED-M)'),
                        textCapitalization: TextCapitalization.characters,
                        validator: (v) =>
                            InventoryValidators.validateSku(v ?? ''),
                      ),
                      DropdownButtonFormField<String>(
                        initialValue: selectedCategory,
                        decoration: const InputDecoration(labelText: 'Category'),
                        items: InventoryCalculations.categories
                            .where((c) => c != 'All')
                            .map((c) => DropdownMenuItem(value: c, child: Text(c)))
                            .toList(),
                        onChanged: (v) {
                          if (v != null) {
                            setDialogState(() => selectedCategory = v);
                          }
                        },
                      ),
                      Row(
                        children: [
                          Expanded(
                            child: TextFormField(
                              controller: colorCtrl,
                              decoration: const InputDecoration(labelText: 'Color'),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: DropdownButtonFormField<String>(
                              initialValue: selectedSize,
                              decoration: const InputDecoration(labelText: 'Size'),
                              items: ['XS', 'S', 'M', 'L', 'XL', 'XXL', 'One Size']
                                  .map((s) => DropdownMenuItem(value: s, child: Text(s)))
                                  .toList(),
                              onChanged: (v) {
                                if (v != null) {
                                  setDialogState(() => selectedSize = v);
                                }
                              },
                            ),
                          ),
                        ],
                      ),
                      Row(
                        children: [
                          Expanded(
                            child: TextFormField(
                              controller: qtyCtrl,
                              decoration: const InputDecoration(labelText: 'Quantity'),
                              keyboardType: TextInputType.number,
                              validator: (v) =>
                                  InventoryValidators.validateQuantity(v ?? ''),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: TextFormField(
                              controller: priceCtrl,
                              decoration: const InputDecoration(labelText: 'Price (EGP)'),
                              keyboardType: TextInputType.number,
                              validator: (v) =>
                                  InventoryValidators.validatePrice(v ?? ''),
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(dialogContext).pop(),
                  child: const Text('Cancel'),
                ),
                FilledButton(
                  onPressed: () async {
                    if (!(formKey.currentState?.validate() ?? false)) return;
                    final error = await controller.addProduct(
                      name: nameCtrl.text,
                      sku: skuCtrl.text,
                      category: selectedCategory,
                      color: colorCtrl.text.trim().isEmpty
                          ? 'Default'
                          : colorCtrl.text.trim(),
                      size: selectedSize,
                      quantity: int.parse(qtyCtrl.text.trim()),
                      sellingPrice: double.parse(priceCtrl.text.trim()),
                    );
                    if (!dialogContext.mounted) return;
                    if (error != null) {
                      ScaffoldMessenger.of(context).showSnackBar(
                        SnackBar(content: Text(error)),
                      );
                    } else {
                      Navigator.of(dialogContext).pop();
                    }
                  },
                  child: const Text('Save'),
                ),
              ],
            );
          },
        );
      },
    );
  }
}

class _ProductCard extends StatelessWidget {
  const _ProductCard({
    required this.product,
    required this.onStockIn,
    required this.onStockOut,
    required this.onToggleFavorite,
  });

  final ClothingProduct product;
  final VoidCallback onStockIn;
  final VoidCallback onStockOut;
  final VoidCallback onToggleFavorite;

  @override
  Widget build(BuildContext context) {
    final status = InventoryCalculations.statusFor(product.quantity);
    final Color badgeBg;
    final Color badgeFg;
    switch (status) {
      case StockStatus.outOfStock:
        badgeBg = const Color(0xFFFFEBEE);
        badgeFg = const Color(0xFFC62828);
        break;
      case StockStatus.lowStock:
        badgeBg = const Color(0xFFFFF3E0);
        badgeFg = const Color(0xFFE65100);
        break;
      case StockStatus.inStock:
        badgeBg = const Color(0xFFE8F5E9);
        badgeFg = const Color(0xFF2E7D32);
        break;
    }

    return Card(
      elevation: 1,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        product.name,
                        style: Theme.of(context).textTheme.titleMedium?.copyWith(
                              fontWeight: FontWeight.bold,
                            ),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        '${product.category} · ${product.color} · Size ${product.size}',
                        style: Theme.of(context).textTheme.bodySmall,
                      ),
                      Text(
                        'SKU: ${product.sku} · EGP ${product.sellingPrice.toStringAsFixed(0)}',
                        style: Theme.of(context).textTheme.bodySmall,
                      ),
                    ],
                  ),
                ),
                IconButton(
                  onPressed: onToggleFavorite,
                  icon: Icon(
                    product.isFavorite ? Icons.star : Icons.star_border,
                    color: product.isFavorite ? Colors.amber : Colors.grey,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: badgeBg,
                    borderRadius: BorderRadius.circular(20),
                  ),
                  child: Text(
                    InventoryCalculations.badgeLabel(product.quantity),
                    style: TextStyle(
                      color: badgeFg,
                      fontWeight: FontWeight.w600,
                      fontSize: 12,
                    ),
                  ),
                ),
                Row(
                  children: [
                    OutlinedButton.icon(
                      onPressed: onStockOut,
                      icon: const Icon(Icons.remove, size: 16),
                      label: const Text('Out'),
                    ),
                    const SizedBox(width: 8),
                    FilledButton.icon(
                      onPressed: onStockIn,
                      icon: const Icon(Icons.add, size: 16),
                      label: const Text('In'),
                    ),
                  ],
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
