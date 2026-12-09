import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../../../aplicativo/providers.dart';
import '../../../nucleo/utilitarios/currency.dart';
import '../../../compartilhado/componentes/async_button.dart';
import '../dominio/order_summary.dart';
import 'order_tracking_page.dart';

class OrderLookupPage extends ConsumerStatefulWidget {
  const OrderLookupPage({super.key});

  @override
  ConsumerState<OrderLookupPage> createState() => _OrderLookupPageState();
}

class _OrderLookupPageState extends ConsumerState<OrderLookupPage> {
  final _orderId = TextEditingController();
  bool _isLoading = false;
  late Future<(List<OrderSummary>, List<OrderSummary>)> _ordersFuture;

  @override
  void initState() {
    super.initState();
    _ordersFuture = _loadOrders();
  }

  Future<(List<OrderSummary>, List<OrderSummary>)> _loadOrders() async {
    final allOrders = await ref.read(orderRepositoryProvider).fetchMyOrders();
    final active = allOrders.where((o) => o.status.isActive).toList();
    final history = allOrders.where((o) => !o.status.isActive).toList();
    return (active, history);
  }

  @override
  void dispose() {
    _orderId.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Meus Pedidos')),
      body: RefreshIndicator(
        onRefresh: () async {
          setState(() => _ordersFuture = _loadOrders());
        },
        child: FutureBuilder<(List<OrderSummary>, List<OrderSummary>)>(
          future: _ordersFuture,
          builder: (context, snapshot) {
            if (snapshot.connectionState == ConnectionState.waiting) {
              return const Center(child: CircularProgressIndicator());
            }

            if (snapshot.hasError) {
              return ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(12),
                      child: Text(snapshot.error.toString()),
                    ),
                  ),
                ],
              );
            }

            final (activeOrders, historyOrders) = snapshot.data ?? ([], []);

            return ListView(
              padding: const EdgeInsets.all(16),
              children: [
                _SectionHeader(
                  title: 'Pedidos ativos',
                  onRefresh: () {
                    setState(() => _ordersFuture = _loadOrders());
                  },
                ),
                if (activeOrders.isEmpty)
                  const _EmptyState(message: 'Nenhum pedido ativo no momento.')
                else
                  ...activeOrders.map((order) => _OrderCard(order: order)),
                const SizedBox(height: 24),
                const _SectionHeader(title: 'Histórico de pedidos'),
                if (historyOrders.isEmpty)
                  const _EmptyState(message: 'Você ainda não possui histórico.')
                else
                  ...historyOrders.map((order) => _OrderCard(order: order)),
              ],
            );
          },
        ),
      ),
    );
  }

  Future<void> _openOrder(int id, {OrderSummary? initialOrder}) async {
    if (!mounted) return;
    await Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) =>
            OrderTrackingPage(orderId: id, initialOrder: initialOrder),
      ),
    );
  }
}

class _SectionHeader extends StatelessWidget {
  const _SectionHeader({required this.title, this.onRefresh});

  final String title;
  final VoidCallback? onRefresh;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: Row(
        children: [
          Expanded(
            child: Text(
              title,
              style: Theme.of(context).textTheme.titleLarge?.copyWith(
                    fontWeight: FontWeight.bold,
                  ),
            ),
          ),
          if (onRefresh != null)
            IconButton(
              tooltip: 'Atualizar',
              onPressed: onRefresh,
              icon: const Icon(Icons.refresh),
            ),
        ],
      ),
    );
  }
}

class _EmptyState extends StatelessWidget {
  const _EmptyState({required this.message});

  final String message;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Text(
          message,
          style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                color: Colors.grey[600],
              ),
        ),
      ),
    );
  }
}

class _OrderCard extends StatelessWidget {
  const _OrderCard({required this.order});

  final OrderSummary order;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 8),
      child: ListTile(
        leading: Icon(
          order.status.isActive
              ? Icons.receipt_long_outlined
              : Icons.history_outlined,
          color: order.status.isActive
              ? Theme.of(context).colorScheme.primary
              : null,
        ),
        title: Text('Pedido #${order.id}'),
        subtitle: Text(order.status.label),
        trailing: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            Text(
              money(order.total),
              style: const TextStyle(fontWeight: FontWeight.bold),
            ),
            if (order.createdAt != null)
              Text(
                DateFormat('dd/MM/HH:mm').format(order.createdAt!),
                style: Theme.of(context).textTheme.labelSmall,
              ),
          ],
        ),
        onTap: () {
          Navigator.of(context).push(
            MaterialPageRoute<void>(
              builder: (_) => OrderTrackingPage(
                orderId: order.id,
                initialOrder: order,
              ),
            ),
          );
        },
      ),
    );
  }
}
