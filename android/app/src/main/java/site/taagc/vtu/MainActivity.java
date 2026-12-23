package site.taagc.vtu;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final int navy = Color.rgb(4, 16, 43);
    private final int panel = Color.rgb(8, 31, 76);
    private final int gold = Color.rgb(245, 190, 25);
    private final int white = Color.WHITE;
    private LinearLayout root, content;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        showHome();
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(2, stroke);
        return d;
    }

    private TextView txt(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private void shell(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(navy);
        TextView brand = txt("🦅  TAAGC  VTU", 25, gold, true);
        brand.setPadding(18, 13, 18, 2);
        root.addView(brand);
        TextView tagline = txt("FAST, SECURE & RELIABLE", 10, Color.LTGRAY, true);
        tagline.setPadding(22, 0, 18, 9);
        root.addView(tagline);
        TextView heading = txt(title, 20, white, true);
        heading.setPadding(18, 7, 18, 9);
        root.addView(heading);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 8, 16, 18);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Color.rgb(5, 23, 55));
        String[] tabs = {"⌂\nHome", "◷\nActivity", "♢\nNotifications", "☏\nSupport", "●\nProfile"};
        String[] pages = {"Home", "Activity", "Notifications", "Support", "Profile"};
        for (int i=0;i<tabs.length;i++) {
            final String page=pages[i];
            Button b = new Button(this);
            b.setText(tabs[i]); b.setTextSize(9); b.setAllCaps(false);
            b.setTextColor(page.equals(title) ? gold : white);
            b.setBackgroundColor(Color.TRANSPARENT);
            b.setPadding(0, 4, 0, 4);
            b.setOnClickListener(v -> {
                if (page.equals("Home")) showHome(); else showInfo(page);
            });
            nav.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(nav);
        setContentView(root);
    }

    private LinearLayout card(String title, String detail, int background) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(16, 13, 16, 13);
        box.setBackground(shape(background, gold, 22));
        TextView h=txt(title,16,gold,true); box.addView(h);
        TextView d=txt(detail,13,white,false); d.setPadding(0,5,0,0); box.addView(d);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,0,0,12); content.addView(box,p);
        return box;
    }

    private void serviceTile(LinearLayout row, String icon, String name, String hint) {
        Button b=new Button(this);
        b.setText(icon+"\n"+name); b.setAllCaps(false); b.setTextSize(13);
        b.setTextColor(white); b.setGravity(Gravity.CENTER);
        b.setMinHeight(105); b.setBackground(shape(panel, Color.rgb(71,151,255),18));
        b.setOnClickListener(v -> showService(name,hint));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(3,3,3,3); row.addView(b,p);
    }

    private void serviceRow(String i1,String n1,String h1,String i2,String n2,String h2) {
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        serviceTile(row,i1,n1,h1); serviceTile(row,i2,n2,h2);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,0,0,7); content.addView(row,p);
    }

    private void showHome() {
        shell("Home");
        LinearLayout wallet=card("WALLET BALANCE","₦0.00     •     Balance loads after secure sign-in",Color.rgb(8,28,69));
        Button fund=new Button(this); fund.setText("+  Fund Wallet"); fund.setAllCaps(false);
        fund.setTextColor(navy); fund.setBackground(shape(gold,0,16));
        wallet.addView(fund);
        fund.setOnClickListener(v -> showService("Wallet Funding","Wallet funding is not active until payment integration is approved."));
        TextView quick=txt("QUICK ACCESS",14,white,true); quick.setPadding(3,9,0,7); content.addView(quick);
        serviceRow("▤","Transactions","View your transaction history","☏","Customer Support","Contact TAAGC customer support");
        serviceRow("🎁","Special Offers","Offers will appear when available","↗","Refer & Earn","Referral programme details");
        TextView label=txt("OUR SERVICES",17,gold,true); label.setPadding(3,10,0,8); content.addView(label);
        serviceRow("☎","Airtime Top-up","Select network and enter phone number","🌐","Data Bundles","Choose a network and data plan");
        serviceRow("ϟ","Electricity","Select provider and meter details","▣","Cable TV","Choose provider and smartcard number");
        serviceRow("▣","Wallet Funding","Secure wallet funding options","₦","Money Transfer","Transfer availability requires activation");
        card("TRUSTED PLATFORM","Your security is our priority. Customer support is available through TAAGC channels.",Color.rgb(10,42,96));
        card("ACCOUNT STATUS","Sign-in and live wallet connection are the next integration stage. No live payment is processed in this build.",panel);
    }

    private void field(String hint, int type) {
        EditText e=new EditText(this); e.setSingleLine(true); e.setHint(hint);
        e.setInputType(type); e.setTextColor(white); e.setHintTextColor(Color.LTGRAY);
        e.setPadding(14,10,14,10); e.setBackground(shape(panel,Color.rgb(80,130,190),14));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,7,0,7); content.addView(e,p);
    }

    private void showService(String service,String hint) {
        shell(service);
        card(service.toUpperCase(),hint,panel);
        if (service.contains("Airtime") || service.contains("Data")) field("Mobile number",InputType.TYPE_CLASS_PHONE);
        if (service.contains("Electricity")) field("Meter number",InputType.TYPE_CLASS_NUMBER);
        if (service.contains("Cable")) field("Smartcard / IUC number",InputType.TYPE_CLASS_NUMBER);
        if (service.contains("Transfer")) field("Recipient account / phone",InputType.TYPE_CLASS_TEXT);
        if (service.contains("Airtime") || service.contains("Data") || service.contains("Electricity") || service.contains("Cable") || service.contains("Transfer")) field("Amount (₦)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        Button submit=new Button(this); submit.setText("Continue"); submit.setAllCaps(false);
        submit.setTextColor(navy); submit.setBackground(shape(gold,0,16)); content.addView(submit);
        submit.setOnClickListener(v -> Toast.makeText(this,"Test mode: authentication, validation and live provider processing are not connected yet.",Toast.LENGTH_LONG).show());
    }

    private void showInfo(String page) {
        shell(page);
        String detail;
        if(page.equals("Activity")) detail="Your airtime, data, bill payment and wallet transaction history will appear here after account integration.";
        else if(page.equals("Notifications")) detail="Service updates, payment receipts and important TAAGC announcements will appear here.";
        else if(page.equals("Support")) detail="TAAGC Customer Support\nEmail: admin@taagc.site\nSupport requests will be connected to the customer account.";
        else detail="Customer sign-in, registration, security settings and profile management will be connected through Firebase Authentication.";
        card(page.toUpperCase(),detail,panel);
        if(page.equals("Support")) {
            Button email=new Button(this); email.setText("Support contact: admin@taagc.site");
            email.setAllCaps(false); content.addView(email);
        }
    }
}
