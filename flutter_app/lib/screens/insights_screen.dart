import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/inventory_controller.dart';

class InsightsScreen extends StatelessWidget {
  const InsightsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final controller = context.watch<InventoryController>();
    final summary = controller.summary;
    final restockQueue = controller.restockQueue;
    final movements = controller.movements;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Restock & Ledger'),
        actions: [
          IconButton(
            tooltip: 'Restore starter catalog',
            onPressed: () => controller.resetDefaults(),
            icon: const Icon(Icons.refresh),
          ),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Warehouse Snapshot',
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(
                          fontWeight: FontWeight.bold,
                        ),
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      _StatTile(label: 'SKUs', value: '${summary.totalProducts}'),
                      _StatTile(label: 'Units', value: '${summary.totalUnits}'),
                      _StatTile(label: 'Low', value: '${summary.lowStockCount}'),
                      _StatTile(label: 'Out', value: '${summary.outOfStockCount}'),
                    ],
                  ),
                  const Divider(height: 24),
                  Text(
                    'Estimated Inventory Value: EGP ${summary.totalValueEgp.toStringAsFixed(0)}',
                    style: Theme.of(context).textTheme.titleSmall?.copyWith(
                          color: const Color(0xFF1565C0),
                          fontWeight: FontWeight.w600,
                        ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Text(
            'Restock Priority (${restockQueue.length})',
            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                  fontWeight: FontWeight.bold,
                ),
          ),
          const SizedBox(height: 8),
          if (restockQueue.isEmpty)
            const Card(
              child: Padding(
                padding: EdgeInsets.all(16),
                child: Text('All clothing SKUs are above the low-stock threshold.'),
              ),
            )
          else
            ...restockQueue.map(
              (item) => Card(
                child: ListTile(
                  title: Text(item.name),
                  subtitle: Text('${item.sku} · ${item.quantity} units left'),
                  trailing: FilledButton(
                    onPressed: () => controller.stockIn(
                      item.id,
                      delta: 5,
                      note: 'Restock +5',
                    ),
                    child: const Text('+5 Units'),
                  ),
                ),
              ),
            ),
          const SizedBox(height: 16),
          Text(
            'Recent Movements (${movements.length})',
            style: Theme.of(context).textTheme.titleMedium?.copyWith(
                  fontWeight: FontWeight.bold,
                ),
          ),
          const SizedBox(height: 8),
          if (movements.isEmpty)
            const Card(
              child: Padding(
                padding: EdgeInsets.all(16),
                child: Text('No stock changes recorded in this session yet.'),
              ),
            )
          else
            ...movements.take(15).map(
              (m) => Card(
                child: ListTile(
                  leading: Icon(
                    m.isInbound ? Icons.arrow_downward : Icons.arrow_upward,
                    color: m.isInbound ? Colors.green : Colors.red,
                  ),
                  title: Text('${m.productName} (${m.sku})'),
                  subtitle: Text(m.note),
                  trailing: Text(
                    '${m.isInbound ? '+' : '-'}${m.delta}',
                    style: TextStyle(
                      fontWeight: FontWeight.bold,
                      color: m.isInbound ? Colors.green : Colors.red,
                    ),
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _StatTile extends StatelessWidget {
  const _StatTile({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: Column(
        children: [
          Text(
            value,
            style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                  fontWeight: FontWeight.bold,
                  color: const Color(0xFF1565C0),
                ),
          ),
          Text(label, style: Theme.of(context).textTheme.bodySmall),
        ],
      ),
    );
  }
}
