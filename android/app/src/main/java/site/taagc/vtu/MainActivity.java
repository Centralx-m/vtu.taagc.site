package site.taagc.vtu;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final int navy = Color.rgb(7, 21, 46);
    private final int panel = Color.rgb(17, 36, 66);
    private final int gold = Color.rgb(220, 177, 79);
    private LinearLayout root;
    private LinearLayout content;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        showHome();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(20, 16, 20, 16);
        return l;
    }

    private void shell(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(navy);
        TextView brand = text("TAAGC VTU", 23, gold, true);
        brand.setPadding(20, 18, 20, 2);
        root.addView(brand);
        TextView tagline = text("FAST, SECURE & RELIABLE  •  CUSTOMER", 10, Color.LTGRAY, true);
        tagline.setPadding(20, 0, 20, 14);
        root.addView(tagline);
        TextView heading = text(title, 19, Color.WHITE, true);
        heading.setPadding(20, 8, 20, 8);
        root.addView(heading);
        ScrollView scroll = new ScrollView(this);
        content = column();
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(8, 8, 8, 8);
        nav.setBackgroundColor(Color.rgb(10, 28, 55));
        String[] tabs = {"Home", "Activity", "Support", "Profile"};
        for (String tab : tabs) {
            Button b = new Button(this);
            b.setText(tab);
            b.setTextSize(10);
            b.setTextColor(tab.equals(title) ? gold : Color.WHITE);
            b.setBackgroundColor(Color.TRANSPARENT);
            b.setOnClickListener(v -> {
                if (tab.equals("Home")) showHome();
                else showInfo(tab);
            });
            nav.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(nav);
        setContentView(root);
    }

    private void card(LinearLayout parent, String title, String detail) {
        LinearLayout box = column();
        box.setBackground(shape(panel, 22));
        TextView h = text(title, 16, gold, true);
        box.addView(h);
        TextView d = text(detail, 12, Color.WHITE, false);
        d.setPadding(0, 6, 0, 0);
        box.addView(d);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, 12);
        parent.addView(box, p);
    }

    private void action(String label, String hint) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(navy);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setBackground(shape(gold, 16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 5, 0, 10);
        content.addView(b, p);
        b.setOnClickListener(v -> showService(label, hint));
    }

    private void showHome() {
        shell("Home");
        LinearLayout wallet = column();
        wallet.setBackground(shape(Color.rgb(28, 49, 79), 24));
        wallet.addView(text("WALLET BALANCE", 11, Color.LTGRAY, true));
        wallet.addView(text("Not connected", 25, gold, true));
        wallet.addView(text("Wallet services will appear after secure account integration.", 11, Color.WHITE, false));
        content.addView(wallet, new LinearLayout.LayoutParams(-1, -2));
        TextView services = text("PAYMENT SERVICES", 14, Color.WHITE, true);
        services.setPadding(0, 18, 0, 10);
        content.addView(services);
        action("Airtime Top-up", "Enter network and phone number");
        action("Mobile Data", "Choose network and data bundle");
        action("Electricity", "Choose distribution company and meter number");
        action("Cable TV", "Choose provider and smartcard number");
        action("Wallet Funding", "Wallet funding is not active yet");
        action("Money Transfer", "Transfers are not active yet");
        card(content, "TEST MODE", "No payment is collected and no live VTU provider is contacted.");
    }

    private void showService(String service, String hint) {
        shell(service);
        content.addView(text(hint, 14, Color.WHITE, false));
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setHint("Enter required details");
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(Color.LTGRAY);
        field.setBackground(shape(panel, 14));
        field.setPadding(16, 12, 16, 12);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 16, 0, 16);
        content.addView(field, p);
        Button submit = new Button(this);
        submit.setText("Continue");
        submit.setAllCaps(false);
        submit.setTextColor(navy);
        submit.setBackground(shape(gold, 16));
        content.addView(submit);
        submit.setOnClickListener(v -> Toast.makeText(this,
            "Service requests are in test mode. Account and backend integration is still required.",
            Toast.LENGTH_LONG).show());
    }

    private void showInfo(String page) {
        shell(page);
        String message = page.equals("Activity")
            ? "Your transaction and service-request history will appear here after customer authentication is connected."
            : page.equals("Support")
            ? "TAAGC support: admin@taagc.site"
            : "Customer sign-in, registration and profile management are pending native Firebase Authentication integration.";
        card(content, page.toUpperCase(), message);
    }
}
