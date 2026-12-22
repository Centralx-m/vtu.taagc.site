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
            IconButton(
              onPressed: () => showNotice(context, 'Notifications will be available in a future release.'),
              icon: const Icon(Icons.notifications_none_rounded),
            ),
          ],
        ),
        const SizedBox(height: 26),
        Container(
          padding: const EdgeInsets.all(22),
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              colors: [Color(0xFF10243A), Color(0xFF174B5A)],
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
            ),
            borderRadius: BorderRadius.circular(22),
          ),
          child: const Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('WELCOME', style: TextStyle(color: Color(0xFF9DE8DC), fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: 1.5)),
              SizedBox(height: 8),
              Text('Everyday services,\none simple platform.', style: TextStyle(color: Colors.white, fontSize: 24, height: 1.2, fontWeight: FontWeight.w800)),
              SizedBox(height: 14),
              Text('Your digital services hub by TAAGC.', style: TextStyle(color: Colors.white70, fontSize: 13)),
            ],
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
        Card(
          child: ListTile(
            leading: const CircleAvatar(backgroundColor: Color(0xFFE1F6F0), child: Icon(Icons.science_outlined, color: Color(0xFF008A75))),
            title: const Text('Test version', style: TextStyle(fontWeight: FontWeight.w700)),
            subtitle: const Text('Payments and provider services are not yet connected.'),
            isThreeLine: true,
          ),
        ),
      ],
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
        onTap: () => showNotice(context, '$title is part of the test interface. Live transactions are not enabled.'),
      ),
    );
  }
}

class ActivityScreen extends StatelessWidget {
  const ActivityScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return const EmptyState(
      icon: Icons.receipt_long_outlined,
      title: 'Your activity will appear here',
      message: 'Completed transactions will be listed here after secure backend and provider integration.',
    );
  }
}

class AccountScreen extends StatelessWidget {
  const AccountScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        const Text('Account', style: TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: Color(0xFF10243A))),
        const SizedBox(height: 20),
        const Card(
          child: ListTile(
            leading: CircleAvatar(backgroundColor: Color(0xFFE3F5F1), child: Icon(Icons.person_outline, color: Color(0xFF087E70))),
            title: Text('Guest account', style: TextStyle(fontWeight: FontWeight.w700)),
            subtitle: Text('Registration and secure sign-in are coming next.'),
          ),
        ),
        const SizedBox(height: 12),
        Card(
          child: Column(
            children: [
              ListTile(leading: const Icon(Icons.support_agent), title: const Text('Help and support'), trailing: const Icon(Icons.chevron_right), onTap: () => showNotice(context, 'Support contact: admin@taagc.site')),
              const Divider(height: 1),
              const ListTile(leading: Icon(Icons.privacy_tip_outlined), title: Text('Privacy and security'), trailing: Icon(Icons.chevron_right)),
              const Divider(height: 1),
              const ListTile(leading: Icon(Icons.info_outline), title: Text('About TAAGC Digital Services'), trailing: Icon(Icons.chevron_right)),
            ],
          ),
        ),
        const SizedBox(height: 20),
        const Center(child: Text('A TAAGC company division', style: TextStyle(color: Colors.black45, fontSize: 12))),
      ],
    );
  }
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

void showNotice(BuildContext context, String message) {
  ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(content: Text(message), behavior: SnackBarBehavior.floating),
  );
}
