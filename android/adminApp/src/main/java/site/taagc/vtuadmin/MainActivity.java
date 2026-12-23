package site.taagc.vtuadmin;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final int navy = Color.rgb(6, 17, 38);
    private final int panel = Color.rgb(19, 36, 62);
    private final int gold = Color.rgb(220, 177, 79);
    private LinearLayout content;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        showDashboard();
    }

    private GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(20);
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private void start(String title) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(navy);
        TextView brand = label("TAAGC VTU  /  CONTROL", 20, gold, true);
        brand.setPadding(20, 20, 20, 8);
        root.addView(brand);
        TextView sub = label("ADMINISTRATION • RESTRICTED ACCESS", 10, Color.LTGRAY, true);
        sub.setPadding(20, 0, 20, 16);
        root.addView(sub);
        TextView heading = label(title, 20, Color.WHITE, true);
        heading.setPadding(20, 8, 20, 12);
        root.addView(heading);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(20, 12, 20, 20);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void panel(String title, String description) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(18, 18, 18, 18);
        box.setBackground(shape(panel));
        TextView h = label(title, 16, gold, true);
        box.addView(h);
        TextView d = label(description, 12, Color.WHITE, false);
        d.setPadding(0, 8, 0, 0);
        box.addView(d);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, 12);
        content.addView(box, p);
    }

    private void showDashboard() {
        start("Operations Dashboard");
        panel("SYSTEM STATUS", "Backend connection: not configured in this native build\nLive transactions: disabled\nAuthorization: required");
        panel("SERVICE REQUESTS", "Request queue and status management will load after Firebase Authentication and callable integration.");
        panel("CUSTOMERS", "Customer directory and account controls are protected and not available until admin authorization is connected.");
        panel("TRANSACTIONS & WALLET", "Payment processing and wallet ledger are not active. No balances or financial actions are simulated.");
        panel("STAFF & PERMISSIONS", "Role-based staff access and permission management require verified server-side staff claims.");
        panel("AUDIT ACTIVITY", "Administrative actions will be recorded and displayed after audit integration.");
        Button login = new Button(this);
        login.setText("Admin sign-in");
        login.setAllCaps(false);
        login.setTextColor(navy);
        login.setBackground(shape(gold));
        content.addView(login);
        login.setOnClickListener(v -> showSignIn());
    }

    private void showSignIn() {
        start("Secure Admin Sign-in");
        panel("PROTECTED AREA", "Sign-in is shown here, but authentication is not yet connected. No credentials are accepted or stored by this screen.");
        EditText email = new EditText(this);
        email.setSingleLine(true);
        email.setHint("Admin email");
        email.setTextColor(Color.WHITE);
        email.setHintTextColor(Color.LTGRAY);
        content.addView(email);
        EditText password = new EditText(this);
        password.setSingleLine(true);
        password.setHint("Password");
        password.setInputType(129);
        password.setTextColor(Color.WHITE);
        password.setHintTextColor(Color.LTGRAY);
        content.addView(password);
        Button signIn = new Button(this);
        signIn.setText("Connect authentication");
        signIn.setAllCaps(false);
        content.addView(signIn);
        signIn.setOnClickListener(v -> Toast.makeText(this,
            "Firebase Admin Authentication integration is pending. Access remains locked.",
            Toast.LENGTH_LONG).show());
    }
}
