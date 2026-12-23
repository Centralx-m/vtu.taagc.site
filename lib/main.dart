import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/material.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Firebase.initializeApp();
  runApp(const TaagcDigitalServicesApp());
}

class TaagcDigitalServicesApp extends StatelessWidget {
  const TaagcDigitalServicesApp({super.key});

  @override
  Widget build(BuildContext context) {
    const navy = Color(0xFF10243A);
    const teal = Color(0xFF00A88F);

    return MaterialApp(
      title: 'TAAGC Digital Services',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        useMaterial3: true,
        colorScheme: ColorScheme.fromSeed(
          seedColor: teal,
          primary: navy,
          secondary: teal,
          surface: const Color(0xFFF6F8FA),
        ),
        scaffoldBackgroundColor: const Color(0xFFF6F8FA),
        appBarTheme: const AppBarTheme(
          backgroundColor: Color(0xFFF6F8FA),
          foregroundColor: navy,
          centerTitle: false,
          elevation: 0,
        ),
        cardTheme: CardThemeData(
          color: Colors.white,
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(18),
            side: const BorderSide(color: Color(0xFFE8EDF1)),
          ),
        ),
      ),
      home: const MainNavigation(),
    );
  }
}

class MainNavigation extends StatefulWidget {
  const MainNavigation({super.key});

  @override
  State<MainNavigation> createState() => _MainNavigationState();
}

class _MainNavigationState extends State<MainNavigation> {
  int selectedIndex = 0;

  static const pages = [
    HomeScreen(),
    ServicesScreen(),
    ActivityScreen(),
    AccountScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(child: IndexedStack(index: selectedIndex, children: pages)),
      bottomNavigationBar: NavigationBar(
        selectedIndex: selectedIndex,
        onDestinationSelected: (index) => setState(() => selectedIndex = index),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_outlined), selectedIcon: Icon(Icons.home), label: 'Home'),
          NavigationDestination(icon: Icon(Icons.grid_view_outlined), selectedIcon: Icon(Icons.grid_view), label: 'Services'),
          NavigationDestination(icon: Icon(Icons.receipt_long_outlined), selectedIcon: Icon(Icons.receipt_long), label: 'Activity'),
          NavigationDestination(icon: Icon(Icons.person_outline), selectedIcon: Icon(Icons.person), label: 'Account'),
        ],
      ),
    );
  }
}

class HomeScreen extends StatelessWidget {
  const HomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<User?>(
      stream: FirebaseAuth.instance.authStateChanges(),
      builder: (context, authSnapshot) {
        final user = authSnapshot.data;
        return ListView(
          padding: const EdgeInsets.fromLTRB(20, 18, 20, 28),
          children: [
            Row(
              children: [
                Container(
                  width: 46,
                  height: 46,
                  decoration: BoxDecoration(
                    color: const Color(0xFF10243A),
                    borderRadius: BorderRadius.circular(14),
                  ),
                  child: const Icon(Icons.bolt, color: Color(0xFF42D6BE), size: 28),
                ),
                const SizedBox(width: 12),
                const Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('TAAGC', style: TextStyle(fontSize: 19, fontWeight: FontWeight.w800, letterSpacing: 1.1)),
                      Text('DIGITAL SERVICES', style: TextStyle(fontSize: 10, letterSpacing: 1.5, color: Colors.black54, fontWeight: FontWeight.w600)),
                    ],
                  ),
                ),
                StreamBuilder<QuerySnapshot<Map<String, dynamic>>>(
                  stream: FirebaseAuth.instance.currentUser == null
                      ? null
                      : FirebaseFirestore.instance.collection('customers')
                          .doc(FirebaseAuth.instance.currentUser!.uid)
                          .collection('notifications')
                          .orderBy('createdAt', descending: true).limit(50).snapshots(),
                  builder: (context, snapshot) {
                    final unread = snapshot.data?.docs.where((doc) => doc.data()['isRead'] != true).length ?? 0;
                    return IconButton(
                      tooltip: 'Notifications',
                      onPressed: () => Navigator.of(context).push(
                        MaterialPageRoute(builder: (_) => const NotificationScreen()),
                      ),
                      icon: Stack(clipBehavior: Clip.none, children: [
                        const Icon(Icons.notifications_none_rounded),
                        if (unread > 0) Positioned(
                          right: -5, top: -5,
                          child: Container(
                            padding: const EdgeInsets.all(3),
                            constraints: const BoxConstraints(minWidth: 17, minHeight: 17),
                            decoration: const BoxDecoration(color: Color(0xFFC62828), shape: BoxShape.circle),
                            child: Text(unread > 9 ? '9+' : '$unread',
                              textAlign: TextAlign.center,
                              style: const TextStyle(color: Colors.white, fontSize: 9, fontWeight: FontWeight.w800)),
                          ),
                        ),
                      ]),
                    );
                  },
                ),
              ],
            ),
            const SizedBox(height: 22),
            if (user == null)
              const _WelcomeCard(name: 'Customer')
            else
              StreamBuilder<DocumentSnapshot<Map<String, dynamic>>>(
                stream: FirebaseFirestore.instance.collection('customers').doc(user.uid).snapshots(),
                builder: (context, profileSnapshot) {
                  final profile = profileSnapshot.data?.data();
                  final fullName = (profile?['fullName'] as String?)?.trim();
                  final name = (fullName != null && fullName.isNotEmpty)
                      ? fullName.split(' ').first
                      : (user.displayName?.trim().isNotEmpty == true
                          ? user.displayName!.trim().split(' ').first
                          : 'Customer');
                  return _WelcomeCard(name: name);
                },
              ),
            const SizedBox(height: 16),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(17),
                child: Row(
                  children: [
                    Container(
                      width: 42,
                      height: 42,
                      decoration: BoxDecoration(
                        color: const Color(0xFFE3F5F1),
                        borderRadius: BorderRadius.circular(13),
                      ),
                      child: const Icon(Icons.account_balance_wallet_outlined, color: Color(0xFF087E70)),
                    ),
                    const SizedBox(width: 12),
                    const Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('Wallet', style: TextStyle(fontWeight: FontWeight.w800, fontSize: 15)),
                          SizedBox(height: 3),
                          Text('Wallet services are not activated yet.', style: TextStyle(color: Colors.black54, fontSize: 11)),
                        ],
                      ),
                    ),
                    const Text('Coming soon', style: TextStyle(color: Color(0xFF087E70), fontWeight: FontWeight.w700, fontSize: 11)),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 24),
            const SectionHeading(title: 'Quick services', action: 'View all'),
            const SizedBox(height: 12),
            GridView.count(
              crossAxisCount: 2,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              mainAxisSpacing: 12,
              crossAxisSpacing: 12,
              childAspectRatio: 1.45,
              children: const [
                ServiceTile(title: 'Buy Airtime', subtitle: 'Top up any network', icon: Icons.phone_android, color: Color(0xFFDCF7F0)),
                ServiceTile(title: 'Buy Data', subtitle: 'Data bundles', icon: Icons.wifi, color: Color(0xFFE5EEFF)),
                ServiceTile(title: 'Electricity', subtitle: 'Pay utility bills', icon: Icons.bolt, color: Color(0xFFFFF1D8)),
                ServiceTile(title: 'TV Subscription', subtitle: 'Renew your package', icon: Icons.live_tv, color: Color(0xFFF1E8FF)),
              ],
            ),
            const SizedBox(height: 22),
            const SectionHeading(title: 'Platform status'),
            const SizedBox(height: 10),
            const Card(
              child: ListTile(
                leading: CircleAvatar(backgroundColor: Color(0xFFE1F6F0), child: Icon(Icons.science_outlined, color: Color(0xFF008A75))),
                title: Text('Test version', style: TextStyle(fontWeight: FontWeight.w700)),
                subtitle: Text('Live payments, wallet funding and provider transactions are not enabled.'),
                isThreeLine: true,
              ),
            ),
          ],
        );
      },
    );
  }
}

class _WelcomeCard extends StatelessWidget {
  final String name;
  const _WelcomeCard({required this.name});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(22),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          colors: [Color(0xFF10243A), Color(0xFF174B5A)],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(22),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('WELCOME BACK', style: TextStyle(color: Color(0xFF9DE8DC), fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: 1.5)),
          const SizedBox(height: 8),
          Text(name, style: const TextStyle(color: Colors.white, fontSize: 25, fontWeight: FontWeight.w800)),
          const SizedBox(height: 6),
          const Text('Your digital services hub by TAAGC.', style: TextStyle(color: Colors.white70, fontSize: 13)),
        ],
      ),
    );
  }
}

class SectionHeading extends StatelessWidget {
  final String title;
  final String? action;

  const SectionHeading({super.key, required this.title, this.action});

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Expanded(child: Text(title, style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w800, color: Color(0xFF10243A)))),
        if (action != null) Text(action!, style: const TextStyle(color: Color(0xFF008F7A), fontWeight: FontWeight.w700, fontSize: 12)),
      ],
    );
  }
}

class ServiceTile extends StatelessWidget {
  final String title;
  final String subtitle;
  final IconData icon;
  final Color color;

  const ServiceTile({super.key, required this.title, required this.subtitle, required this.icon, required this.color});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: InkWell(
        borderRadius: BorderRadius.circular(18),
        onTap: () => showNotice(context, '$title will be enabled after secure provider integration.'),
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Container(
                width: 38,
                height: 38,
                decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(12)),
                child: Icon(icon, color: const Color(0xFF10243A), size: 21),
              ),
              const SizedBox(height: 10),
              Text(title, style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 13)),
              const SizedBox(height: 3),
              Text(subtitle, style: const TextStyle(color: Colors.black54, fontSize: 10)),
            ],
          ),
        ),
      ),
    );
  }
}

class ServicesScreen extends StatelessWidget {
  const ServicesScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        const Text('Services', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
        const SizedBox(height: 6),
        const Text('Choose a service to continue.', style: TextStyle(color: Colors.black54)),
        const SizedBox(height: 18),
        const ServiceListItem(title: 'Airtime', subtitle: 'Recharge mobile lines', icon: Icons.phone_android),
        const ServiceListItem(title: 'Mobile data', subtitle: 'Purchase data bundles', icon: Icons.wifi),
        const ServiceListItem(title: 'Electricity', subtitle: 'Electricity bill payment', icon: Icons.bolt),
        const ServiceListItem(title: 'TV subscriptions', subtitle: 'Cable and television packages', icon: Icons.live_tv),
      ],
    );
  }
}

class ServiceListItem extends StatelessWidget {
  final String title;
  final String subtitle;
  final IconData icon;

  const ServiceListItem({super.key, required this.title, required this.subtitle, required this.icon});

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: ListTile(
        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 7),
        leading: CircleAvatar(backgroundColor: const Color(0xFFE3F5F1), child: Icon(icon, color: const Color(0xFF087E70))),
        title: Text(title, style: const TextStyle(fontWeight: FontWeight.w700)),
        subtitle: Text(subtitle),
        trailing: const Icon(Icons.chevron_right),
        onTap: () => Navigator.of(context).push(
          MaterialPageRoute(builder: (_) => ServiceRequestScreen(service: title)),
        ),
      ),
    );
  }
}


class ServiceRequestScreen extends StatefulWidget {
  final String service;
  const ServiceRequestScreen({super.key, required this.service});

  @override
  State<ServiceRequestScreen> createState() => _ServiceRequestScreenState();
}

class _ServiceRequestScreenState extends State<ServiceRequestScreen> {
  final _formKey = GlobalKey<FormState>();
  final _recipientController = TextEditingController();
  final _amountController = TextEditingController();
  String _network = 'MTN';

  bool get _isUtility => widget.service.toLowerCase().contains('electricity') ||
      widget.service.toLowerCase().contains('tv');

  String get _recipientLabel {
    if (widget.service.toLowerCase().contains('electricity')) return 'Meter number';
    if (widget.service.toLowerCase().contains('tv')) return 'Smartcard / IUC number';
    return 'Mobile phone number';
  }

  @override
  void dispose() {
    _recipientController.dispose();
    _amountController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(widget.service)),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const Text('Service request preview', style: TextStyle(fontSize: 23, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
          const SizedBox(height: 7),
          const Text('Enter sample details to preview the request form. Nothing will be purchased or charged.', style: TextStyle(color: Colors.black54)),
          const SizedBox(height: 20),
          Form(
            key: _formKey,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                if (!_isUtility) ...[
                  const Text('Network', style: TextStyle(fontWeight: FontWeight.w700)),
                  const SizedBox(height: 8),
                  DropdownButtonFormField<String>(
                    value: _network,
                    decoration: const InputDecoration(border: OutlineInputBorder()),
                    items: const ['MTN', 'Airtel', 'Glo', '9mobile'].map((n) => DropdownMenuItem(value: n, child: Text(n))).toList(),
                    onChanged: (value) => setState(() => _network = value ?? 'MTN'),
                  ),
                  const SizedBox(height: 16),
                ],
                Text(_recipientLabel, style: const TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: 8),
                TextFormField(
                  controller: _recipientController,
                  keyboardType: TextInputType.number,
                  decoration: InputDecoration(hintText: 'Enter $_recipientLabel', border: const OutlineInputBorder()),
                  validator: (value) => value == null || value.trim().length < 6 ? 'Enter a valid number' : null,
                ),
                const SizedBox(height: 16),
                const Text('Amount (₦)', style: TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: 8),
                TextFormField(
                  controller: _amountController,
                  keyboardType: const TextInputType.numberWithOptions(decimal: true),
                  decoration: const InputDecoration(hintText: 'Enter amount', border: OutlineInputBorder()),
                  validator: (value) {
                    final amount = num.tryParse(value ?? '');
                    return amount == null || amount <= 0 ? 'Enter a valid amount' : null;
                  },
                ),
                const SizedBox(height: 20),
                FilledButton(
                  onPressed: () {
                    if (!_formKey.currentState!.validate()) return;
                    showDialog<void>(
                      context: context,
                      builder: (dialogContext) => AlertDialog(
                        title: const Text('Preview only'),
                        content: const Text('Your details passed the form checks. This is a test interface: no transaction was created, no provider was contacted and no payment was taken.'),
                        actions: [TextButton(onPressed: () => Navigator.pop(dialogContext), child: const Text('Close'))],
                      ),
                    );
                  },
                  child: const Text('Preview request'),
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          const Card(
            child: ListTile(
              leading: Icon(Icons.info_outline, color: Color(0xFF087E70)),
              title: Text('Test mode'),
              subtitle: Text('Live provider connection, payment and transaction processing are disabled.'),
            ),
          ),
        ],
      ),
    );
  }
}

class ActivityScreen extends StatelessWidget {
  const ActivityScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<User?>(
      stream: FirebaseAuth.instance.authStateChanges(),
      builder: (context, authSnapshot) {
        if (authSnapshot.connectionState == ConnectionState.waiting) {
          return const Center(child: CircularProgressIndicator());
        }
        final user = authSnapshot.data;
        if (user == null) {
          return const EmptyState(
            icon: Icons.lock_outline,
            title: 'Sign in to view activity',
            message: 'Your transaction history is private and available only to your account.',
          );
        }

        final transactions = FirebaseFirestore.instance
            .collection('customers')
            .doc(user.uid)
            .collection('transactions')
            .orderBy('createdAt', descending: true);

        return StreamBuilder<QuerySnapshot<Map<String, dynamic>>>(
          stream: transactions.snapshots(),
          builder: (context, snapshot) {
            if (snapshot.connectionState == ConnectionState.waiting) {
              return const Center(child: CircularProgressIndicator());
            }
            if (snapshot.hasError) {
              return const EmptyState(
                icon: Icons.cloud_off_outlined,
                title: 'Activity is temporarily unavailable',
                message: 'Please try again later. Your account access remains protected.',
              );
            }
            final docs = snapshot.data?.docs ?? [];
            if (docs.isEmpty) {
              return const EmptyState(
                icon: Icons.receipt_long_outlined,
                title: 'No transactions yet',
                message: 'When secure provider transactions become available, your receipts and transaction statuses will appear here.',
              );
            }

            return ListView(
              padding: const EdgeInsets.fromLTRB(20, 22, 20, 28),
              children: [
                const Text('Activity', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
                const SizedBox(height: 6),
                const Text('Your transaction history and receipts.', style: TextStyle(color: Colors.black54)),
                const SizedBox(height: 18),
                ...docs.map((doc) => _TransactionTile(data: doc.data(), id: doc.id)),
              ],
            );
          },
        );
      },
    );
  }
}

class _TransactionTile extends StatelessWidget {
  final Map<String, dynamic> data;
  final String id;

  const _TransactionTile({required this.data, required this.id});

  @override
  Widget build(BuildContext context) {
    final service = (data['serviceType'] ?? data['service'] ?? 'Service').toString();
    final reference = (data['reference'] ?? id).toString();
    final status = (data['status'] ?? 'Pending').toString();
    final amountValue = data['amount'];
    final amount = amountValue is num ? amountValue.toStringAsFixed(2) : (amountValue?.toString() ?? '—');
    final createdAt = data['createdAt'];
    final date = createdAt is Timestamp
        ? '${createdAt.toDate().day.toString().padLeft(2, '0')}/${createdAt.toDate().month.toString().padLeft(2, '0')}/${createdAt.toDate().year}'
        : 'Date unavailable';
    final normalizedStatus = status.toLowerCase();
    final isSuccess = normalizedStatus == 'successful' || normalizedStatus == 'success' || normalizedStatus == 'completed';
    final isFailed = normalizedStatus == 'failed' || normalizedStatus == 'error';
    final statusColor = isSuccess ? const Color(0xFF087E70) : (isFailed ? const Color(0xFFB42318) : const Color(0xFF9A6700));
    final statusBackground = isSuccess ? const Color(0xFFE3F5F1) : (isFailed ? const Color(0xFFFEECEB) : const Color(0xFFFFF4D6));

    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: ListTile(
        contentPadding: const EdgeInsets.symmetric(horizontal: 15, vertical: 8),
        leading: const CircleAvatar(
          backgroundColor: Color(0xFFE3F5F1),
          child: Icon(Icons.receipt_long_outlined, color: Color(0xFF087E70)),
        ),
        title: Text(service, style: const TextStyle(fontWeight: FontWeight.w700)),
        subtitle: Padding(
          padding: const EdgeInsets.only(top: 5),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Ref: $reference', maxLines: 1, overflow: TextOverflow.ellipsis),
              Text(date),
              const SizedBox(height: 5),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                decoration: BoxDecoration(color: statusBackground, borderRadius: BorderRadius.circular(20)),
                child: Text(status, style: TextStyle(color: statusColor, fontSize: 11, fontWeight: FontWeight.w700)),
              ),
            ],
          ),
        ),
        trailing: Text('₦$amount', style: const TextStyle(fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
        isThreeLine: true,
      ),
    );
  }
}

class NotificationScreen extends StatelessWidget {
  const NotificationScreen({super.key});

  String _dateLabel(dynamic value) {
    if (value is! Timestamp) return 'Just now';
    final date = value.toDate().toLocal();
    String two(int n) => n.toString().padLeft(2, '0');
    return '${two(date.day)}/${two(date.month)}/${date.year}  ${two(date.hour)}:${two(date.minute)}';
  }

  @override
  Widget build(BuildContext context) {
    final user = FirebaseAuth.instance.currentUser;
    if (user == null) {
      return Scaffold(appBar: AppBar(title: const Text('Notifications')),
        body: const EmptyState(icon: Icons.lock_outline, title: 'Sign in to view notifications',
          message: 'Your notifications are private to your account.'));
    }
    final stream = FirebaseFirestore.instance.collection('customers').doc(user.uid)
        .collection('notifications').orderBy('createdAt', descending: true).limit(50).snapshots();

    return Scaffold(
      appBar: AppBar(title: const Text('Notifications')),
      body: StreamBuilder<QuerySnapshot<Map<String, dynamic>>>(
        stream: stream,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) return const Center(child: CircularProgressIndicator());
          if (snapshot.hasError) return const EmptyState(icon: Icons.cloud_off_outlined,
            title: 'Notifications unavailable', message: 'Please try again later.');
          final docs = snapshot.data?.docs ?? [];
          if (docs.isEmpty) return const EmptyState(icon: Icons.notifications_none_rounded,
            title: 'No notifications yet', message: 'Important account and service updates will appear here.');
          return ListView.separated(
            padding: const EdgeInsets.all(16), itemCount: docs.length,
            separatorBuilder: (_, __) => const SizedBox(height: 8),
            itemBuilder: (context, index) {
              final doc = docs[index];
              final data = doc.data();
              final isRead = data['isRead'] == true;
              return Card(child: ListTile(
                leading: CircleAvatar(
                  backgroundColor: isRead ? const Color(0xFFECEFF1) : const Color(0xFFE3F5F1),
                  child: Icon(isRead ? Icons.notifications_none : Icons.notifications_active_outlined,
                    color: isRead ? Colors.black54 : const Color(0xFF087E70))),
                title: Text((data['title'] as String?) ?? 'TAAGC update',
                  style: TextStyle(fontWeight: isRead ? FontWeight.w600 : FontWeight.w800)),
                subtitle: Padding(padding: const EdgeInsets.only(top: 5),
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text((data['body'] as String?) ?? ''),
                    const SizedBox(height: 6),
                    Text(_dateLabel(data['createdAt']), style: const TextStyle(fontSize: 11, color: Colors.black54)),
                  ])),
                trailing: isRead ? null : const Icon(Icons.circle, size: 9, color: Color(0xFF00A88F)),
                isThreeLine: true,
                onTap: isRead ? null : () async {
                  try {
                    await doc.reference.update({'isRead': true, 'readAt': FieldValue.serverTimestamp()});
                  } on FirebaseException {
                    if (context.mounted) showNotice(context, 'Could not update this notification.');
                  }
                },
              ));
            },
          );
        },
      ),
    );
  }
}

class AccountScreen extends StatelessWidget {
  const AccountScreen({super.key});
  @override
  Widget build(BuildContext context) {
    return StreamBuilder<User?>(
      stream: FirebaseAuth.instance.authStateChanges(),
      builder: (context, snapshot) {
        final user = snapshot.data;
        if (snapshot.connectionState == ConnectionState.waiting) return const Center(child: CircularProgressIndicator());
        if (user == null) {
          return ListView(padding: const EdgeInsets.all(20), children: [
            const Text('Account', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
            const SizedBox(height: 20),
            const Card(child: ListTile(leading: CircleAvatar(backgroundColor: Color(0xFFE3F5F1), child: Icon(Icons.person_outline, color: Color(0xFF087E70))), title: Text('Welcome to TAAGC', style: TextStyle(fontWeight: FontWeight.w700)), subtitle: Text('Create an account or sign in to access your customer profile.'))),
            const SizedBox(height: 12),
            FilledButton.icon(onPressed: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const AuthScreen())), icon: const Icon(Icons.person_add_alt_1), label: const Text('Register / Sign in'), style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(52))),
            const SizedBox(height: 20),
            const Center(child: Text('A TAAGC company division', style: TextStyle(color: Colors.black45, fontSize: 12))),
          ]);
        }
        return ListView(padding: const EdgeInsets.all(20), children: [
          const Text('Account', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
          const SizedBox(height: 20),
          Card(
            child: Column(
              children: [
                ListTile(
                  leading: const CircleAvatar(backgroundColor: Color(0xFFE3F5F1), child: Icon(Icons.person, color: Color(0xFF087E70))),
                  title: const Text('Full name', style: TextStyle(color: Colors.black54, fontSize: 12)),
                  subtitle: Text(user.displayName?.trim().isNotEmpty == true ? user.displayName!.trim() : 'Customer account', style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15)),
                ),
                const Divider(height: 1),
                ListTile(
                  leading: const Icon(Icons.email_outlined, color: Color(0xFF087E70)),
                  title: const Text('Email address', style: TextStyle(color: Colors.black54, fontSize: 12)),
                  subtitle: Text(user.email ?? 'Email unavailable', style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 14)),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          Card(child: Column(children: [
            ListTile(leading: const Icon(Icons.mark_email_unread_outlined), title: Text(user.emailVerified ? 'Email verified' : 'Email not verified'), subtitle: user.emailVerified ? null : const Text('Check your inbox for a verification link.'), trailing: user.emailVerified ? const Icon(Icons.verified, color: Colors.green) : TextButton(onPressed: () async { try { await user.sendEmailVerification(); if (context.mounted) showNotice(context, 'Verification email sent.'); } on FirebaseAuthException catch (e) { if (context.mounted) showNotice(context, e.message ?? 'Could not send verification email.'); } }, child: const Text('Send'))),
            const Divider(height: 1),
            ListTile(leading: const Icon(Icons.support_agent), title: const Text('Help and support'), subtitle: const Text('Send a request to the TAAGC support team'), trailing: const Icon(Icons.chevron_right), onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const SupportScreen()))),
            const Divider(height: 1),
            const ListTile(leading: Icon(Icons.privacy_tip_outlined), title: Text('Privacy and security')),
            const Divider(height: 1),
            ListTile(leading: const Icon(Icons.logout), title: const Text('Sign out'), onTap: () async { await FirebaseAuth.instance.signOut(); }),
          ])),
          const SizedBox(height: 20),
          const Center(child: Text('A TAAGC company division', style: TextStyle(color: Colors.black45, fontSize: 12))),
        ]);
      },
    );
  }
}

class SupportScreen extends StatefulWidget {
  const SupportScreen({super.key});

  @override
  State<SupportScreen> createState() => _SupportScreenState();
}

class _SupportScreenState extends State<SupportScreen> {
  final _formKey = GlobalKey<FormState>();
  final _subject = TextEditingController();
  final _message = TextEditingController();
  String _category = 'General enquiry';
  bool _submitting = false;

  static const _categories = [
    'General enquiry',
    'Account and login',
    'Airtime or data',
    'Electricity or TV',
    'Payment and billing',
    'Report a problem',
  ];

  @override
  void dispose() {
    _subject.dispose();
    _message.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    final user = FirebaseAuth.instance.currentUser;
    if (user == null) {
      showNotice(context, 'Please sign in before submitting a support request.');
      return;
    }

    setState(() => _submitting = true);
    try {
      await FirebaseFirestore.instance.collection('customers')
          .doc(user.uid).collection('supportRequests').add({
        'uid': user.uid,
        'email': user.email,
        'category': _category,
        'subject': _subject.text.trim(),
        'message': _message.text.trim(),
        'status': 'open',
        'createdAt': FieldValue.serverTimestamp(),
      });
      if (!mounted) return;
      Navigator.of(context).pop();
      showNotice(context, 'Support request submitted successfully.');
    } on FirebaseException catch (e) {
      if (mounted) showNotice(context, e.code == 'permission-denied'
          ? 'Support submission is not enabled yet. Please contact admin@taagc.site.'
          : 'Could not submit your request. Please try again.');
    } catch (_) {
      if (mounted) showNotice(context, 'Could not submit your request. Please try again.');
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Help and support')),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const Text('How can we help?', style: TextStyle(
            fontSize: 24, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
          const SizedBox(height: 7),
          const Text('Send a message to the TAAGC Digital Services support team.',
            style: TextStyle(color: Colors.black54)),
          const SizedBox(height: 20),
          Form(
            key: _formKey,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                const Text('Category', style: TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: 8),
                DropdownButtonFormField<String>(
                  value: _category,
                  decoration: const InputDecoration(border: OutlineInputBorder()),
                  items: _categories.map((item) =>
                    DropdownMenuItem(value: item, child: Text(item))).toList(),
                  onChanged: _submitting ? null : (value) =>
                    setState(() => _category = value ?? _categories.first),
                ),
                const SizedBox(height: 16),
                TextFormField(
                  controller: _subject,
                  maxLength: 100,
                  decoration: const InputDecoration(
                    labelText: 'Subject', border: OutlineInputBorder()),
                  validator: (value) => value == null || value.trim().length < 5
                    ? 'Enter a subject with at least 5 characters.' : null,
                ),
                const SizedBox(height: 12),
                TextFormField(
                  controller: _message,
                  minLines: 5,
                  maxLines: 8,
                  maxLength: 2000,
                  decoration: const InputDecoration(
                    labelText: 'Describe your issue',
                    alignLabelWithHint: true,
                    border: OutlineInputBorder()),
                  validator: (value) => value == null || value.trim().length < 20
                    ? 'Please provide at least 20 characters.' : null,
                ),
                const SizedBox(height: 12),
                FilledButton(
                  onPressed: _submitting ? null : _submit,
                  style: FilledButton.styleFrom(
                    minimumSize: const Size.fromHeight(52)),
                  child: _submitting
                    ? const SizedBox(height: 22, width: 22,
                        child: CircularProgressIndicator(strokeWidth: 2))
                    : const Text('Submit support request'),
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          const Card(child: ListTile(
            leading: Icon(Icons.info_outline, color: Color(0xFF087E70)),
            title: Text('Support contact'),
            subtitle: Text('You can also email admin@taagc.site. Do not include your password or payment PIN.'),
          )),
        ],
      ),
    );
  }
}

class AuthScreen extends StatefulWidget {
  const AuthScreen({super.key});
  @override
  State<AuthScreen> createState() => _AuthScreenState();
}
class _AuthScreenState extends State<AuthScreen> {
  final _formKey = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _register = true, _busy = false, _hidePassword = true;
  @override
  void dispose() { _name.dispose(); _email.dispose(); _password.dispose(); super.dispose(); }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() => _busy = true);
    try {
      final auth = FirebaseAuth.instance;
      if (_register) {
        final result = await auth.createUserWithEmailAndPassword(email: _email.text.trim(), password: _password.text);
        final displayName = _name.text.trim();
        if (displayName.isNotEmpty) await result.user?.updateDisplayName(displayName);
        await saveCustomerProfile(result.user!, displayName: displayName);
        await result.user?.sendEmailVerification();
        if (mounted) showNotice(context, 'Account created. Check your email for verification.');
      } else {
        final credential = await auth.signInWithEmailAndPassword(email: _email.text.trim(), password: _password.text);
        if (credential.user != null) await saveCustomerProfile(credential.user!);
        if (mounted) showNotice(context, 'You are now signed in.');
      }
      if (mounted) Navigator.of(context).pop();
    } on FirebaseAuthException catch (e) {
      if (mounted) showNotice(context, e.message ?? 'Authentication failed. Please try again.');
    } catch (_) {
      if (mounted) showNotice(context, 'Something went wrong. Please try again.');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _resetPassword() async {
    final address = _email.text.trim();
    if (!address.contains('@')) { showNotice(context, 'Enter your email address first.'); return; }
    try {
      await FirebaseAuth.instance.sendPasswordResetEmail(email: address);
      if (mounted) showNotice(context, 'Password reset link sent to your email.');
    } on FirebaseAuthException catch (e) {
      if (mounted) showNotice(context, e.message ?? 'Could not send password reset email.');
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: Text(_register ? 'Create account' : 'Sign in')),
    body: SafeArea(child: ListView(padding: const EdgeInsets.all(22), children: [
      const SizedBox(height: 12),
      const Icon(Icons.bolt, size: 54, color: Color(0xFF00A88F)),
      const SizedBox(height: 12),
      Text(_register ? 'Join TAAGC Digital Services' : 'Welcome back', textAlign: TextAlign.center, style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
      const SizedBox(height: 8),
      Text(_register ? 'Create your customer account securely.' : 'Sign in with your registered email and password.', textAlign: TextAlign.center, style: const TextStyle(color: Colors.black54)),
      const SizedBox(height: 26),
      Form(key: _formKey, child: Column(children: [
        if (_register) TextFormField(controller: _name, textCapitalization: TextCapitalization.words, decoration: const InputDecoration(labelText: 'Full name', prefixIcon: Icon(Icons.person_outline), border: OutlineInputBorder()), validator: (v) => _register && (v == null || v.trim().isEmpty) ? 'Enter your full name.' : null),
        if (_register) const SizedBox(height: 14),
        TextFormField(controller: _email, keyboardType: TextInputType.emailAddress, autocorrect: false, decoration: const InputDecoration(labelText: 'Email address', prefixIcon: Icon(Icons.email_outlined), border: OutlineInputBorder()), validator: (v) => v == null || !RegExp(r'^[^@\s]+@[^@\s]+\.[^@\s]+$').hasMatch(v.trim()) ? 'Enter a valid email address.' : null),
        const SizedBox(height: 14),
        TextFormField(controller: _password, obscureText: _hidePassword, decoration: InputDecoration(labelText: 'Password', prefixIcon: const Icon(Icons.lock_outline), border: const OutlineInputBorder(), suffixIcon: IconButton(onPressed: () => setState(() => _hidePassword = !_hidePassword), icon: Icon(_hidePassword ? Icons.visibility_outlined : Icons.visibility_off_outlined))), validator: (v) => v == null || v.length < 6 ? 'Password must be at least 6 characters.' : null),
        if (!_register) Align(alignment: Alignment.centerRight, child: TextButton(onPressed: _resetPassword, child: const Text('Forgot password?'))),
        const SizedBox(height: 18),
        FilledButton(onPressed: _busy ? null : _submit, style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(52)), child: _busy ? const SizedBox(height: 22, width: 22, child: CircularProgressIndicator(strokeWidth: 2)) : Text(_register ? 'Create account' : 'Sign in')),
      ])),
      const SizedBox(height: 14),
      TextButton(onPressed: _busy ? null : () => setState(() => _register = !_register), child: Text(_register ? 'Already registered? Sign in' : 'New customer? Create an account')),
    ])),
  );
}

class EmptyState extends StatelessWidget {
  final IconData icon;
  final String title;
  final String message;

  const EmptyState({super.key, required this.icon, required this.title, required this.message});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Icon(icon, size: 54, color: const Color(0xFF00A88F)),
            const SizedBox(height: 16),
            Text(title, textAlign: TextAlign.center, style: const TextStyle(fontSize: 19, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
            const SizedBox(height: 8),
            Text(message, textAlign: TextAlign.center, style: const TextStyle(color: Colors.black54, height: 1.5)),
          ],
        ),
      ),
    );
  }
}

Future<void> saveCustomerProfile(User user, {String? displayName}) async {
  final profile = FirebaseFirestore.instance.collection('customers').doc(user.uid);
  final existing = await profile.get();
  final data = <String, dynamic>{
    'uid': user.uid,
    'fullName': (displayName ?? user.displayName ?? '').trim(),
    'email': user.email,
    'emailVerified': user.emailVerified,
    'updatedAt': FieldValue.serverTimestamp(),
  };
  if (!existing.exists) {
    data['accountStatus'] = 'active';
    data['createdAt'] = FieldValue.serverTimestamp();
  }
  await profile.set(data, SetOptions(merge: true));
}

void showNotice(BuildContext context, String message) {
  ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(content: Text(message), behavior: SnackBarBehavior.floating),
  );
}
