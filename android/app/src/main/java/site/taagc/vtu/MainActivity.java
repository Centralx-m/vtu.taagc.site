// TAAGC VTU customer APK build verification
package site.taagc.vtu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private final int navy = Color.rgb(4, 16, 43), panel = Color.rgb(8, 31, 76);
    private final int gold = Color.rgb(245, 190, 25), white = Color.WHITE;
    private LinearLayout root, content;
    private FirebaseAuth auth;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        auth = FirebaseAuth.getInstance();
        showHome();
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(2, stroke); return d;
    }

    private TextView txt(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }

    private void shell(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(navy);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(12, 8, 14, 4);

        Button menu = new Button(this);
        menu.setText("☰");
        menu.setTextSize(25);
        menu.setAllCaps(false);
        menu.setTextColor(gold);
        menu.setMinWidth(52);
        menu.setBackgroundColor(Color.TRANSPARENT);
        menu.setOnClickListener(v -> showSidebar());
        topBar.addView(menu, new LinearLayout.LayoutParams(54, 50));

        LinearLayout brandBlock = new LinearLayout(this);
        brandBlock.setOrientation(LinearLayout.VERTICAL);
        TextView brand = txt("🦅  TAAGC VTU", 21, gold, true);
        brandBlock.addView(brand);
        TextView tagline = txt("FAST, SECURE & RELIABLE", 9, Color.LTGRAY, true);
        brandBlock.addView(tagline);
        topBar.addView(brandBlock, new LinearLayout.LayoutParams(0, -2, 1));

        Button bell = new Button(this);
        bell.setText("🔔");
        bell.setTextSize(21);
        bell.setAllCaps(false);
        bell.setTextColor(gold);
        bell.setMinWidth(50);
        bell.setBackground(shape(panel, gold, 18));
        bell.setOnClickListener(v -> showNotifications());
        topBar.addView(bell, new LinearLayout.LayoutParams(54, 48));
        root.addView(topBar);

        if (!"Dashboard".equals(title)) {
            TextView heading = txt(title, 20, white, true);
            heading.setPadding(18, 8, 18, 8);
            root.addView(heading);
        }

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(14, 8, 14, 18);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(4, 5, 4, 5);
        nav.setBackgroundColor(Color.rgb(5, 23, 55));
        String[] labels = {"▦\\nDashboard", "▣\\nWallet", "▤\\nTransactions", "●\\nProfile"};
        String[] pages = {"Dashboard", "Wallet", "Transactions", "Profile"};
        for (int i = 0; i < pages.length; i++) {
            final String page = pages[i];
            Button item = new Button(this);
            item.setText(labels[i]);
            item.setTextSize(10);
            item.setAllCaps(false);
            item.setMinHeight(58);
            item.setTextColor(page.equals(title) ? gold : white);
            item.setBackgroundColor(Color.TRANSPARENT);
            item.setPadding(0, 3, 0, 3);
            item.setOnClickListener(v -> {
                if (page.equals("Dashboard")) showHome();
                else if (page.equals("Wallet")) showWallet();
                else if (page.equals("Transactions")) showActivity();
                else showProfile();
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(nav);
        setContentView(root);
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private void showSidebar() {
        android.app.Dialog dialog = new android.app.Dialog(this);
        LinearLayout glass = new LinearLayout(this);
        glass.setOrientation(LinearLayout.VERTICAL);
        glass.setPadding(dp(20), dp(24), dp(20), dp(18));
        GradientDrawable glassBg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(245,18,42,77), Color.argb(238,5,18,43)});
        glassBg.setCornerRadii(new float[]{0,0,dp(28),dp(28),dp(28),dp(28),0,0});
        glassBg.setStroke(dp(1), Color.argb(190, Color.red(gold), Color.green(gold), Color.blue(gold)));
        glass.setBackground(glassBg);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        TextView emblem = txt("🦅  TAAGC VTU", 22, gold, true);
        brand.addView(emblem);
        TextView caption = txt("FAST • SECURE • RELIABLE", 10, Color.LTGRAY, true);
        caption.setPadding(2, dp(4), 0, dp(16));
        brand.addView(caption);
        glass.addView(brand);

        String[] names = {"Dashboard", "My Wallet", "Transactions", "Notifications", "Customer Support", "Profile"};
        String[] icons = {"⌂", "▣", "⇄", "♢", "✉", "◉"};
        for (int i=0; i<names.length; i++) {
            final int index=i;
            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(12), dp(11), dp(10), dp(11));
            item.setBackground(shape(Color.argb(65, 255, 255, 255), Color.argb(70, Color.red(gold), Color.green(gold), Color.blue(gold)), 16));
            TextView icon = txt(icons[i], 22, gold, true);
            icon.setGravity(Gravity.CENTER);
            item.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
            TextView name = txt(names[i], 15, white, true);
            name.setPadding(dp(10),0,0,0);
            item.addView(name, new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1,-2);
            ip.setMargins(0,dp(5),0,dp(5));
            glass.addView(item,ip);
            item.setOnClickListener(v -> {
                dialog.dismiss();
                switch(index) {
                    case 0: showHome(); break;
                    case 1: showWallet(); break;
                    case 2: showActivity(); break;
                    case 3: showNotifications(); break;
                    case 4: showSupport(); break;
                    case 5: showProfile(); break;
                }
            });
        }
        TextView signOut = txt("⇥   Sign Out", 15, Color.rgb(255,150,150), true);
        signOut.setPadding(dp(12),dp(15),dp(8),dp(12));
        glass.addView(signOut);
        signOut.setOnClickListener(v -> {
            dialog.dismiss();
            if (auth.getCurrentUser()!=null) auth.signOut();
            showProfile();
            toast("You have signed out.");
        });
        dialog.setContentView(glass);
        android.view.Window window=dialog.getWindow();
        if(window!=null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            android.view.WindowManager.LayoutParams params=window.getAttributes();
            params.width=dp(310); params.height=-1; params.gravity=Gravity.LEFT|Gravity.CENTER_VERTICAL;
            params.dimAmount=0.62f; window.setAttributes(params);
        }
        dialog.show();
        if(window!=null) window.setLayout(dp(310),-1);
    }

    private LinearLayout card(String title,String detail,int background) {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(16,13,16,13);
        box.setBackground(shape(background,gold,22)); box.addView(txt(title,16,gold,true));
        TextView d=txt(detail,13,white,false); d.setPadding(0,5,0,0); box.addView(d);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,0,0,12); content.addView(box,p); return box;
    }

    private void serviceTile(LinearLayout row,String icon,String name,String hint) {
        LinearLayout tile=new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(10,14,10,14);
        tile.setMinimumHeight(158);
        tile.setBackground(shape(Color.rgb(7,29,70),gold,22));
        tile.setClickable(true);
        tile.setFocusable(true);

        TextView symbol=txt(icon,34,gold,true);
        symbol.setGravity(Gravity.CENTER);
        tile.addView(symbol,new LinearLayout.LayoutParams(-1,48));

        TextView title=txt(name,15,white,true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0,7,0,3);
        tile.addView(title,new LinearLayout.LayoutParams(-1,-2));

        TextView description=txt(hint,11,Color.LTGRAY,false);
        description.setGravity(Gravity.CENTER);
        description.setMaxLines(2);
        description.setPadding(2,3,2,0);
        tile.addView(description,new LinearLayout.LayoutParams(-1,-2));

        tile.setOnClickListener(v->showService(name,hint));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(5,5,5,5);
        row.addView(tile,p);
    }
    private void serviceRow(String i1,String n1,String h1,String i2,String n2,String h2) {
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        serviceTile(row,i1,n1,h1);
        serviceTile(row,i2,n2,h2);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,0,0,10);
        content.addView(row,p);
    }

    private void showHome() {
        shell("Dashboard");
        FirebaseUser user = auth.getCurrentUser();
        String account = user == null ? "Sign in to access your account"
            : (user.isEmailVerified() ? "Verified customer" : "Email verification pending");

        LinearLayout wallet = new LinearLayout(this);
        wallet.setOrientation(LinearLayout.VERTICAL);
        wallet.setPadding(18, 16, 18, 18);
        wallet.setBackground(shape(Color.rgb(8, 31, 76), gold, 24));

        LinearLayout walletTop = new LinearLayout(this);
        walletTop.setOrientation(LinearLayout.HORIZONTAL);
        walletTop.setGravity(Gravity.CENTER_VERTICAL);

        Button visibility = new Button(this);
        visibility.setText("👁");
        visibility.setTextSize(20);
        visibility.setAllCaps(false);
        visibility.setTextColor(gold);
        visibility.setMinWidth(48);
        visibility.setBackgroundColor(Color.TRANSPARENT);
        walletTop.addView(visibility, new LinearLayout.LayoutParams(48, 44));

        TextView walletLabel = txt("TOTAL AVAILABLE BALANCE", 12, Color.LTGRAY, true);
        walletLabel.setGravity(Gravity.CENTER);
        walletTop.addView(walletLabel, new LinearLayout.LayoutParams(0, -2, 1));

        Spinner currency = new Spinner(this);
        ArrayAdapter<String> currencyAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item, new String[]{"NGN", "USD"});
        currencyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        currency.setAdapter(currencyAdapter);
        currency.setBackground(shape(Color.rgb(24, 48, 83), gold, 12));
        walletTop.addView(currency, new LinearLayout.LayoutParams(86, 46));
        wallet.addView(walletTop);

        TextView balance = txt("₦0.00", 34, white, true);
        balance.setGravity(Gravity.CENTER);
        balance.setPadding(0, 13, 0, 5);
        wallet.addView(balance);

        TextView balanceNote = txt("Wallet balance is not live-connected yet.", 11, Color.LTGRAY, false);
        balanceNote.setGravity(Gravity.CENTER);
        wallet.addView(balanceNote);

        final boolean[] visible = {true};
        visibility.setOnClickListener(v -> {
            visible[0] = !visible[0];
            String code = currency.getSelectedItem().toString();
            balance.setText(visible[0] ? (code.equals("USD") ? "$0.00" : "₦0.00") : "••••••••");
            visibility.setText(visible[0] ? "👁" : "🙈");
        });
        final long[] availableMinor = {0L, 0L};
        final boolean[] walletLoaded = {false};
        currency.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                updateWalletBalanceDisplay(balance, balanceNote, currency, visible, availableMinor, walletLoaded[0]);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        visibility.setOnClickListener(v -> {
            visible[0] = !visible[0];
            visibility.setText(visible[0] ? "👁" : "🙈");
            updateWalletBalanceDisplay(balance, balanceNote, currency, visible, availableMinor, walletLoaded[0]);
        });
        loadWalletSummary(balance, balanceNote, currency, visible, availableMinor, walletLoaded);

        LinearLayout walletActions = new LinearLayout(this);
        walletActions.setOrientation(LinearLayout.HORIZONTAL);
        Button topUp = new Button(this);
        topUp.setText("＋  TOP UP");
        topUp.setAllCaps(false);
        topUp.setTextColor(navy);
        topUp.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        topUp.setMinHeight(52);
        topUp.setBackground(shape(gold, 0, 16));
        topUp.setOnClickListener(v -> showWalletTopUp());
        Button withdraw = new Button(this);
        withdraw.setText("↗  WITHDRAW");
        withdraw.setAllCaps(false);
        withdraw.setTextColor(gold);
        withdraw.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        withdraw.setMinHeight(52);
        withdraw.setBackground(shape(panel, gold, 16));
        withdraw.setOnClickListener(v -> showWalletWithdrawal());
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, -2, 1);
        actionParams.setMargins(4, 14, 4, 0);
        walletActions.addView(topUp, actionParams);
        LinearLayout.LayoutParams withdrawParams = new LinearLayout.LayoutParams(0, -2, 1);
        withdrawParams.setMargins(4, 14, 4, 0);
        walletActions.addView(withdraw, withdrawParams);
        wallet.addView(walletActions);

        LinearLayout.LayoutParams walletParams = new LinearLayout.LayoutParams(-1, -2);
        walletParams.setMargins(0, 0, 0, 18);
        content.addView(wallet, walletParams);

        TextView servicesTitle = txt("SERVICES", 19, gold, true);
        servicesTitle.setPadding(3, 3, 0, 10);
        content.addView(servicesTitle);
        serviceRow("📱", "Airtime", "Instant mobile airtime", "📶", "Data", "Data bundles");
        serviceRow("⚡", "Electricity", "Power bill payment", "📺", "Cable TV", "TV subscriptions");
        serviceRow("🎮", "Betting", "Fund supported betting wallets", "⇄", "Money Transfer", "Send money securely");
        serviceRow("＋", "Wallet Funding", "Add money to your wallet", "🌐", "Internet", "Internet subscriptions");
        serviceRow("🎓", "Exam Pins", "Education PIN services", "🎁", "Gift Cards", "Digital gift cards");

        LinearLayout trust = new LinearLayout(this);
        trust.setOrientation(LinearLayout.VERTICAL);
        trust.setPadding(16, 14, 16, 14);
        trust.setBackground(shape(Color.rgb(8, 31, 76), Color.rgb(65, 94, 135), 18));
        trust.addView(txt("🛡  TAAGC CUSTOMER PROTECTION", 13, gold, true));
        trust.addView(txt("Track requests and contact support from your account. Only services marked live will process real transactions.", 12, white, false));
        LinearLayout.LayoutParams trustParams = new LinearLayout.LayoutParams(-1, -2);
        trustParams.setMargins(0, 4, 0, 8);
        content.addView(trust, trustParams);
    }

    private void updateWalletBalanceDisplay(TextView balance, TextView note, Spinner currency,
            boolean[] visible, long[] availableMinor, boolean loaded) {
        String code = currency.getSelectedItem() == null ? "NGN" : currency.getSelectedItem().toString();
        int index = "USD".equals(code) ? 1 : 0;
        String symbol = index == 1 ? "$" : "₦";
        balance.setText(!visible[0] ? "••••••••"
            : symbol + String.format(Locale.US, "%,.2f", availableMinor[index] / 100.0));
        if (!loaded) note.setText("Loading secure wallet balance…");
        else note.setText("Secure wallet ledger • " + code + " available balance");
    }

    private void loadWalletSummary(TextView balance, TextView note, Spinner currency,
            boolean[] visible, long[] availableMinor, boolean[] walletLoaded) {
        FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("getWalletSummary")
            .call().addOnCompleteListener(task -> {
                if (!task.isSuccessful() || task.getResult() == null
                        || !(task.getResult().getData() instanceof Map)) {
                    note.setText("Wallet balance unavailable • please retry");
                    return;
                }
                Map<?,?> response = (Map<?,?>) task.getResult().getData();
                Object rawBalances = response.get("balances");
                if (rawBalances instanceof Map) {
                    Map<?,?> balances = (Map<?,?>) rawBalances;
                    for (int i = 0; i < 2; i++) {
                        String code = i == 0 ? "NGN" : "USD";
                        Object rawItem = balances.get(code);
                        if (rawItem instanceof Map) {
                            Object rawAmount = ((Map<?,?>) rawItem).get("availableMinor");
                            if (rawAmount instanceof Number) {
                                long amount = ((Number) rawAmount).longValue();
                                availableMinor[i] = Math.max(0L, amount);
                            }
                        }
                    }
                }
                walletLoaded[0] = true;
                updateWalletBalanceDisplay(balance, note, currency, visible, availableMinor, true);
            });
    }

    private void showWalletTopUp() {
        shell("Wallet Top Up");
        card("FUND YOUR WALLET", "Pay securely through Paystack. Your wallet is credited only after server-side payment verification.", panel);
        EditText amount = input("Amount in NGN (minimum ₦100)", InputType.TYPE_CLASS_NUMBER);
        Button pay = action("CONTINUE TO SECURE PAYMENT");
        pay.setOnClickListener(v -> {
            String value = amount.getText().toString().trim();
            int naira;
            try { naira = Integer.parseInt(value); }
            catch (Exception e) { amount.setError("Enter a valid amount"); return; }
            if (naira < 100 || naira > 1000000) { amount.setError("Enter ₦100 to ₦1,000,000"); return; }
            pay.setEnabled(false);
            Map<String,Object> data = new HashMap<>();
            data.put("amountNaira", naira);
            FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("initializeWalletTopUp")
                .call(data).addOnCompleteListener(task -> {
                    pay.setEnabled(true);
                    if (!task.isSuccessful() || task.getResult() == null
                            || !(task.getResult().getData() instanceof Map)) {
                        Toast.makeText(this, "Payment could not be initialized. No funds were added.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    Map<?,?> result = (Map<?,?>) task.getResult().getData();
                    String reference = String.valueOf(result.get("reference"));
                    String url = String.valueOf(result.get("authorizationUrl"));
                    if (reference.isEmpty() || url.isEmpty()) {
                        Toast.makeText(this, "Invalid payment response.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    showPaymentVerification(reference, url);
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                    catch (Exception e) { Toast.makeText(this, "Unable to open payment page.", Toast.LENGTH_LONG).show(); }
                });
        });
    }

    private void showPaymentVerification(String reference, String paymentUrl) {
        shell("Verify Payment");
        card("PAYMENT IN PROGRESS", "Complete payment in the secure Paystack page. Return here and verify the transaction. Reference: " + reference, panel);
        Button open = action("OPEN PAYMENT PAGE");
        open.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(paymentUrl))); }
            catch (Exception e) { Toast.makeText(this, "Unable to open payment page.", Toast.LENGTH_LONG).show(); }
        });
        Button verify = action("VERIFY PAYMENT");
        verify.setOnClickListener(v -> {
            verify.setEnabled(false);
            Map<String,Object> data = new HashMap<>();
            data.put("reference", reference);
            FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("verifyWalletTopUp")
                .call(data).addOnCompleteListener(task -> {
                    verify.setEnabled(true);
                    if (!task.isSuccessful() || task.getResult() == null
                            || !(task.getResult().getData() instanceof Map)) {
                        Toast.makeText(this, "Payment not verified. Your wallet has not been credited.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    Map<?,?> result = (Map<?,?>) task.getResult().getData();
                    String status = String.valueOf(result.get("status"));
                    if ("success".equals(status)) {
                        Toast.makeText(this, "Payment verified. Wallet credited.", Toast.LENGTH_LONG).show();
                        showWallet();
                    } else {
                        Toast.makeText(this, "Payment status: " + status + ". Wallet not credited.", Toast.LENGTH_LONG).show();
                    }
                });
        });
        Button back = action("BACK TO WALLET");
        back.setOnClickListener(v -> showWallet());
    }

    private void showWalletWithdrawal() {
        FirebaseUser user=auth.getCurrentUser();
        if(user==null||!user.isEmailVerified()) {
            showProfile();
            toast(user==null?"Sign in before requesting a withdrawal.":"Verify your email before requesting a withdrawal.");
            return;
        }
        shell("Wallet Withdrawal");
        card("REQUEST A WITHDRAWAL","Enter your bank details and amount. The requested amount is reserved from your available NGN balance while TAAGC reviews it. Approval does not mean a bank transfer has been made.",panel);
        EditText amount=input("Amount in NGN (₦100–₦1,000,000)",InputType.TYPE_CLASS_NUMBER);
        EditText bank=input("Bank name",InputType.TYPE_CLASS_TEXT);
        EditText accountName=input("Account holder name",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText accountNumber=input("10-digit account number",InputType.TYPE_CLASS_NUMBER);
        Button submit=action("SUBMIT WITHDRAWAL REQUEST");
        submit.setOnClickListener(v->{
            String amountText=amount.getText().toString().trim();
            String bankName=bank.getText().toString().trim();
            String holder=accountName.getText().toString().trim();
            String number=accountNumber.getText().toString().trim();
            long naira;
            try{naira=Long.parseLong(amountText);}catch(Exception e){amount.setError("Enter a valid whole naira amount");return;}
            if(naira<100||naira>1000000){amount.setError("Enter ₦100 to ₦1,000,000");return;}
            if(bankName.length()<2||holder.length()<2||!number.matches("[0-9]{10}")) {
                toast("Enter a bank name, account name and valid 10-digit account number.");return;
            }
            Map<String,Object> data=new HashMap<>();
            data.put("amountNaira",naira);
            data.put("bankName",bankName);
            data.put("accountName",holder);
            data.put("accountNumber",number);
            submit.setEnabled(false);submit.setText("Submitting securely…");
            FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("createWalletWithdrawalRequest")
                .call(data).addOnCompleteListener(task->{
                    submit.setEnabled(true);submit.setText("SUBMIT WITHDRAWAL REQUEST");
                    if(!task.isSuccessful()) {
                        toast("Withdrawal request failed: "+errorMessage(task.getException()));
                        return;
                    }
                    Object raw=task.getResult().getData();
                    String reference=raw instanceof Map?String.valueOf(((Map<?,?>)raw).get("requestId")):"";
                    shell("Withdrawal Submitted");
                    card("REQUEST RECEIVED","Reference: "+reference+"\\nStatus: Pending review\\n\\nThe amount is reserved while TAAGC reviews your request. No bank transfer has been made.",panel);
                    Button back=action("BACK TO WALLET");
                    back.setOnClickListener(view->showWallet());
                });
        });
        Button back=action("CANCEL");
        back.setOnClickListener(v->showWallet());
    }

    private void showWalletAction(String title, String message) {
        shell("Wallet");
        card(title.toUpperCase(), message, panel);
        Button back = action("BACK TO DASHBOARD");
        back.setOnClickListener(v -> showHome());
    }

    private void showWallet() {
        shell("Wallet");
        card("MY WALLET", "Your balance is retrieved from the authenticated, server-managed wallet ledger. Customers cannot edit wallet balances from the app.", panel);
        TextView walletBalance = txt("Loading secure wallet balance…", 28, gold, true);
        walletBalance.setGravity(Gravity.CENTER);
        content.addView(walletBalance);
        TextView walletCurrencyNote = txt("NGN wallet balance", 12, Color.LTGRAY, false);
        walletCurrencyNote.setGravity(Gravity.CENTER);
        content.addView(walletCurrencyNote);
        Spinner walletCurrency = choice("Display currency", new String[]{"NGN", "USD"});
        final long[] walletAmounts = {0L, 0L};
        final boolean[] walletLoaded = {false};
        loadWalletSummary(walletBalance, walletCurrencyNote, walletCurrency, new boolean[]{true}, walletAmounts, walletLoaded);
        walletCurrency.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String code = position == 1 ? "USD" : "NGN";
                long amount = walletAmounts[position == 1 ? 1 : 0];
                walletBalance.setText((position == 1 ? "$" : "₦") + String.format(Locale.US, "%,.2f", amount / 100.0));
                walletCurrencyNote.setText(code + " ledger balance • no automatic currency conversion");
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        card("WALLET STATUS", "Wallet credits and withdrawals remain disabled until verified payment and payout integrations are activated.", panel);
        Button add = action("TOP UP WALLET");
        add.setOnClickListener(v -> showWalletTopUp());
        Button cashOut = action("WITHDRAW FUNDS");
        cashOut.setOnClickListener(v -> showWalletAction("Withdraw", "Withdrawals are awaiting live ledger and payout integration."));
    }

    private EditText input(String hint,int type) {
        EditText e=new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setMinHeight(58);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(white);
        e.setHintTextColor(Color.rgb(166,183,207));
        e.setPadding(18,12,18,12);
        GradientDrawable fieldBg=new GradientDrawable();
        fieldBg.setColor(Color.rgb(12,34,69));
        fieldBg.setCornerRadius( dp(16) );
        fieldBg.setStroke(dp(1),Color.rgb(76,112,159));
        e.setBackground(fieldBg);
        e.setSelectAllOnFocus(false);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(7),0,dp(9));
        content.addView(e,p);
        e.setOnFocusChangeListener((v,focused)->{
            GradientDrawable stateBg=new GradientDrawable();
            stateBg.setColor(Color.rgb(12,34,69));
            stateBg.setCornerRadius(dp(16));
            stateBg.setStroke(dp(focused?2:1),focused?gold:Color.rgb(76,112,159));
            e.setBackground(stateBg);
        });
        return e;
    }
    private Button action(String label) {
        Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextColor(navy);
        b.setBackground(shape(gold,0,16)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,7,0,7); content.addView(b,p); return b;
    }
    private void showProfile() {
        shell("Profile");
        FirebaseUser user=auth.getCurrentUser();

        if(user==null) {
            LinearLayout welcome=new LinearLayout(this);
            welcome.setOrientation(LinearLayout.VERTICAL);
            welcome.setGravity(Gravity.CENTER);
            welcome.setPadding(20,24,20,24);
            welcome.setBackground(shape(panel,gold,24));
            TextView emblem=txt("🦅",48,gold,true);
            emblem.setGravity(Gravity.CENTER);
            welcome.addView(emblem,new LinearLayout.LayoutParams(-1,64));
            TextView heading=txt("WELCOME TO TAAGC VTU",20,white,true);
            heading.setGravity(Gravity.CENTER);
            heading.setPadding(0,12,0,5);
            welcome.addView(heading);
            TextView intro=txt("Sign in or create your customer account to manage your wallet, access VTU services and track every request.",13,Color.LTGRAY,false);
            intro.setGravity(Gravity.CENTER);
            welcome.addView(intro);
            LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-1,-2);
            wp.setMargins(0,0,0,16);
            content.addView(welcome,wp);

            card("CUSTOMER SIGN IN","Use your registered email address and password.",panel);
            EditText email=input("Email address",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            EditText password=input("Password",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
            Button login=action("SIGN IN");
            login.setTextSize(15);
            login.setMinHeight(56);
            login.setOnClickListener(v->{
                String em=email.getText().toString().trim(),pw=password.getText().toString();
                if(!validEmail(em)||pw.isEmpty()){toast("Enter a valid email address and password.");return;}
                login.setEnabled(false);login.setText("Signing in…");
                auth.signInWithEmailAndPassword(em,pw).addOnCompleteListener(task->{
                    login.setEnabled(true);login.setText("SIGN IN");
                    if(task.isSuccessful()){showProfile();toast("Welcome back to TAAGC VTU.");}
                    else toast(errorMessage(task.getException()));
                });
            });
            Button register=action("CREATE CUSTOMER ACCOUNT");
            register.setMinHeight(54);
            register.setOnClickListener(v->{
                String em=email.getText().toString().trim(),pw=password.getText().toString();
                if(!validEmail(em)||pw.length()<6){toast("Enter a valid email and a password of at least 6 characters.");return;}
                register.setEnabled(false);register.setText("Creating account…");
                auth.createUserWithEmailAndPassword(em,pw).addOnCompleteListener(task->{
                    register.setEnabled(true);register.setText("CREATE CUSTOMER ACCOUNT");
                    if(!task.isSuccessful()){toast(errorMessage(task.getException()));return;}
                    FirebaseUser created=auth.getCurrentUser();
                    if(created==null){toast("Account created. Please sign in.");showProfile();return;}
                    created.sendEmailVerification().addOnCompleteListener(mail->{
                        showProfile();
                        toast(mail.isSuccessful()?"Account created. Check your email to verify your account.":"Account created, but the verification email could not be sent. Use Resend verification.");
                    });
                });
            });
            Button reset=action("FORGOT PASSWORD?");
            reset.setTextColor(gold);
            reset.setBackground(shape(Color.TRANSPARENT,gold,16));
            reset.setOnClickListener(v->{
                String em=email.getText().toString().trim();
                if(!validEmail(em)){toast("Enter your registered email address first.");return;}
                auth.sendPasswordResetEmail(em).addOnCompleteListener(task->toast(task.isSuccessful()?"Password reset email sent. Check your inbox.":errorMessage(task.getException())));
            });
            card("ACCOUNT SECURITY","Never share your password or verification links. TAAGC support will not ask you to disclose your password.",panel);
            card("CUSTOMER SUPPORT","For account assistance, contact admin@taagc.site.",panel);
            return;
        }

        String emailAddress=user.getEmail()==null?"Email not available":user.getEmail();
        String displayName=user.getDisplayName();
        if(displayName==null||displayName.trim().isEmpty())displayName="TAAGC Customer";
        boolean verified=user.isEmailVerified();

        LinearLayout identity=new LinearLayout(this);
        identity.setOrientation(LinearLayout.VERTICAL);
        identity.setGravity(Gravity.CENTER);
        identity.setPadding(18,20,18,20);
        identity.setBackground(shape(panel,gold,24));
        TextView avatar=txt("👤",42,gold,true);
        avatar.setGravity(Gravity.CENTER);
        identity.addView(avatar,new LinearLayout.LayoutParams(-1,60));
        TextView customerName=txt(displayName,21,white,true);
        customerName.setGravity(Gravity.CENTER);
        customerName.setPadding(0,10,0,4);
        identity.addView(customerName);
        TextView customerEmail=txt(emailAddress,13,Color.LTGRAY,false);
        customerEmail.setGravity(Gravity.CENTER);
        identity.addView(customerEmail);
        TextView state=txt(verified?"●  VERIFIED CUSTOMER":"●  EMAIL VERIFICATION REQUIRED",12,verified?Color.rgb(75,210,145):gold,true);
        state.setGravity(Gravity.CENTER);
        state.setPadding(0,12,0,0);
        identity.addView(state);
        LinearLayout.LayoutParams identityParams=new LinearLayout.LayoutParams(-1,-2);
        identityParams.setMargins(0,0,0,16);
        content.addView(identity,identityParams);

        card("ACCOUNT OVERVIEW",
            "Account status: "+(verified?"Active — email verified":"Pending email verification")
            +"\nSign-in method: Email and password"
            +"\nCustomer ID: "+user.getUid(),panel);

        card("ACCOUNT VERIFICATION",
            verified?"Your email address has been verified. You can access the customer services currently enabled on the platform."
            :"Verify your email address to unlock customer service requests. Check your inbox and spam folder for the verification link.",panel);

        if(!verified) {
            Button verify=action("RESEND VERIFICATION EMAIL");
            verify.setMinHeight(54);
            verify.setOnClickListener(v->{
                verify.setEnabled(false);
                user.sendEmailVerification().addOnCompleteListener(task->{
                    verify.setEnabled(true);
                    toast(task.isSuccessful()?"Verification email sent. Check your inbox and spam folder.":errorMessage(task.getException()));
                });
            });
            Button refresh=action("I HAVE VERIFIED — REFRESH STATUS");
            refresh.setTextColor(gold);
            refresh.setBackground(shape(Color.TRANSPARENT,gold,16));
            refresh.setOnClickListener(v->user.reload().addOnCompleteListener(task->{
                if(task.isSuccessful()){showProfile();toast(auth.getCurrentUser()!=null&&auth.getCurrentUser().isEmailVerified()?"Email verification confirmed.":"Verification is not confirmed yet. Open the email link and try again.");}
                else toast(errorMessage(task.getException()));
            }));
        }

        card("SECURITY & PASSWORD","If you need to change a forgotten password, request a secure reset link sent to your registered email address.",panel);
        Button reset=action("SEND PASSWORD RESET LINK");
        reset.setOnClickListener(v->{
            reset.setEnabled(false);
            auth.sendPasswordResetEmail(emailAddress).addOnCompleteListener(task->{
                reset.setEnabled(true);
                toast(task.isSuccessful()?"Password reset link sent to "+emailAddress: errorMessage(task.getException()));
            });
        });

        card("HELP & SUPPORT","For account, wallet or service assistance, submit a support request from the Support tab or email admin@taagc.site.",panel);
        Button support=action("CONTACT CUSTOMER SUPPORT");
        support.setTextColor(gold);
        support.setBackground(shape(Color.TRANSPARENT,gold,16));
        support.setOnClickListener(v->showSupport());

        Button signOut=action("SIGN OUT");
        signOut.setTextSize(15);
        signOut.setMinHeight(56);
        signOut.setBackground(shape(Color.rgb(115,35,43),gold,16));
        signOut.setTextColor(white);
        signOut.setOnClickListener(v->{auth.signOut();showProfile();toast("You have signed out securely.");});
    }

    private boolean validEmail(String email){return Patterns.EMAIL_ADDRESS.matcher(email).matches();}
    private String errorMessage(Exception e){return e==null?"Please try again.":(e.getMessage()==null?"Please try again.":e.getMessage());}
    private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}

    private Spinner choice(String label,String[] values) {
        TextView title=txt(label,13,gold,true); title.setPadding(2,8,0,2); content.addView(title);
        Spinner spinner=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter); spinner.setBackground(shape(panel,Color.rgb(80,130,190),12));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,52); p.setMargins(0,4,0,8); content.addView(spinner,p);
        return spinner;
    }

    private void showService(String tile,String hint) {
        FirebaseUser user=auth.getCurrentUser();
        if(user==null||!user.isEmailVerified()){showProfile();toast(user==null?"Sign in before using services.":"Verify your email before using services.");return;}
        String service;
        if(tile.contains("Airtime")) service="Airtime";
        else if(tile.contains("Data")) service="Mobile data";
        else if(tile.contains("Electricity")) service="Electricity";
        else if(tile.contains("Cable")) service="TV subscriptions";
        else {shell(tile);card(tile.toUpperCase(),hint+" This service will only be enabled after its provider API, payment flow and transaction verification are integrated.",panel);Button back=action("BACK TO DASHBOARD");back.setOnClickListener(v->showHome());return;}

        shell(tile);
        card(service.toUpperCase(),"Complete the details below to prepare your "+service.toLowerCase()+" request.\n\nTEST MODE: no payment is taken and no provider is contacted.",panel);

        TextView detailsTitle=txt("TRANSACTION DETAILS",14,gold,true);
        detailsTitle.setPadding(2,8,0,4);
        content.addView(detailsTitle);

        Spinner option=null;
        if(service.equals("Airtime")||service.equals("Mobile data"))
            option=choice("Select mobile network",new String[]{"MTN","Airtel","Glo","9mobile"});
        else if(service.equals("Electricity"))
            option=choice("Select meter type",new String[]{"Prepaid","Postpaid"});
        else option=choice("Select TV provider",new String[]{"DStv","GOtv","StarTimes"});

        TextView recipientLabel=txt(service.equals("Electricity")?"METER NUMBER":service.equals("TV subscriptions")?"SMARTCARD / IUC NUMBER":"RECIPIENT PHONE NUMBER",12,Color.LTGRAY,true);
        recipientLabel.setPadding(2,8,0,0);
        content.addView(recipientLabel);
        EditText recipient=input(service.equals("Electricity")?"Enter meter number":service.equals("TV subscriptions")?"Enter smartcard / IUC number":"Enter mobile number",InputType.TYPE_CLASS_PHONE);

        TextView amountLabel=txt("AMOUNT (NAIRA)",12,Color.LTGRAY,true);
        amountLabel.setPadding(2,8,0,0);
        content.addView(amountLabel);
        EditText amount=input("Enter amount (₦50 - ₦1,000,000)",InputType.TYPE_CLASS_NUMBER);

        TextView quickLabel=txt("QUICK AMOUNTS",11,Color.LTGRAY,true);
        quickLabel.setPadding(2,8,0,2);
        content.addView(quickLabel);
        LinearLayout quickRow=new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] quickAmounts={"100","200","500","1000"};
        for(String value:quickAmounts){
            Button quick=new Button(this);
            quick.setText("₦"+value);
            quick.setTextSize(12);
            quick.setAllCaps(false);
            quick.setTextColor(gold);
            quick.setMinHeight(46);
            quick.setPadding(2,0,2,0);
            quick.setBackground(shape(panel,gold,14));
            quick.setOnClickListener(v->amount.setText(value));
            LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(0,-2,1);
            qp.setMargins(3,5,3,8);
            quickRow.addView(quick,qp);
        }
        content.addView(quickRow);

        Spinner selected=option;
        Button submit=action("CONTINUE  →");
        submit.setTextSize(15);
        submit.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        submit.setMinHeight(58);
        submit.setOnClickListener(v->{
            String number=recipient.getText().toString().trim();
            String amountText=amount.getText().toString().trim();
            if(!number.matches("[0-9]{6,24}")){toast("Enter a valid recipient or account number (6–24 digits).");return;}
            long naira;
            try{naira=Long.parseLong(amountText);}catch(Exception ex){toast("Enter a whole naira amount.");return;}
            if(naira<50||naira>1000000){toast("Amount must be between ₦50 and ₦1,000,000.");return;}
            Map<String,Object> data=new HashMap<>();
            data.put("service",service); data.put("recipient",number); data.put("amount",naira);
            String selectedValue=selected.getSelectedItem().toString();
            if(service.equals("Airtime")||service.equals("Mobile data"))data.put("network",selectedValue);
            else if(service.equals("Electricity"))data.put("meterType",selectedValue);
            else data.put("provider",selectedValue);
            submit.setEnabled(false); submit.setText("Submitting…");
            FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("createTestServiceRequest")
                .call(data).addOnCompleteListener(task->{
                    submit.setEnabled(true); submit.setText("Submit test request");
                    if(!task.isSuccessful()){toast(errorMessage(task.getException()));return;}
                    Object raw=task.getResult().getData();
                    if(raw instanceof Map){
                        Map<?,?> result=(Map<?,?>)raw;
                        String id=String.valueOf(result.get("requestId"));
                        String status=String.valueOf(result.get("status"));
                        shell("Request received");
                        card("TEST REQUEST SAVED","Reference: "+id+"\nStatus: "+status+"\n\nNo payment was taken. No network, electricity or TV provider was contacted.",panel);
                        Button back=action("Back to Home"); back.setOnClickListener(view->showHome());
                    }else toast("Request submitted, but the response could not be displayed.");
                });
        });
    }


    private void showActivity() {
        FirebaseUser user=auth.getCurrentUser();
        if(user==null||!user.isEmailVerified()){showProfile();toast(user==null?"Sign in to view your activity.":"Verify your email to view your activity.");return;}
        shell("Transactions");
        card("TRANSACTION HISTORY","Wallet funding and VTU service requests are shown separately with their own references and statuses.",panel);

        loadMyWithdrawalHistory();

        TextView walletLoading=txt("Loading wallet transactions…",14,white,false);
        walletLoading.setPadding(4,10,4,8);
        content.addView(walletLoading);
        FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("getWalletSummary")
            .call().addOnCompleteListener(walletTask->{
                content.removeView(walletLoading);
                if(!walletTask.isSuccessful()||walletTask.getResult()==null
                        ||!(walletTask.getResult().getData() instanceof Map)){
                    card("WALLET HISTORY UNAVAILABLE","Unable to load wallet ledger entries. Please retry.",panel);
                    Button retry=action("RETRY WALLET HISTORY"); retry.setOnClickListener(v->showActivity());
                    return;
                }
                Map<?,?> response=(Map<?,?>)walletTask.getResult().getData();
                Object rawEntries=response.get("entries");
                if(!(rawEntries instanceof java.util.List)||((java.util.List<?>)rawEntries).isEmpty()){
                    card("NO WALLET TRANSACTIONS","Successful wallet funding and other wallet ledger entries will appear here.",panel);
                    return;
                }
                java.util.List<?> entries=(java.util.List<?>)rawEntries;
                TextView heading=txt("WALLET LEDGER • "+entries.size()+" RECENT ENTRIES",12,gold,true);
                heading.setPadding(3,8,3,10);
                content.addView(heading);
                for(Object raw:entries){
                    if(!(raw instanceof Map))continue;
                    Map<?,?> entry=(Map<?,?>)raw;
                    String type=String.valueOf(entry.get("type") == null ? "Wallet transaction" : entry.get("type"));
                    String status=String.valueOf(entry.get("status") == null ? "unknown" : entry.get("status"));
                    String currency=String.valueOf(entry.get("currency") == null ? "NGN" : entry.get("currency"));
                    Object amountRaw=entry.get("amountMinor");
                    long minor=amountRaw instanceof Number?((Number)amountRaw).longValue():0L;
                    String symbol="USD".equals(currency)?"$":"₦";
                    String amountText=symbol+String.format(Locale.US,"%,.2f",minor/100.0);
                    String reference=String.valueOf(entry.get("reference") == null ? entry.get("id") : entry.get("reference"));
                    String date=entry.get("createdAt")==null?"":String.valueOf(entry.get("createdAt"));
                    String dateText=date;
                    try {
                        java.text.DateFormat parser=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US);
                        java.util.Date parsed=parser.parse(date);
                        if(parsed!=null)dateText=new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault()).format(parsed);
                    } catch(Exception ignored) { }
                    String label=type.replace('_',' ').toUpperCase(Locale.US);
                    int stateColor=status.equalsIgnoreCase("completed")||status.equalsIgnoreCase("success")
                        ?Color.rgb(65,190,125):status.equalsIgnoreCase("failed")?Color.rgb(245,105,105):gold;
                    LinearLayout item=new LinearLayout(this);
                    item.setOrientation(LinearLayout.VERTICAL);
                    item.setPadding(16,14,16,14);
                    item.setBackground(shape(Color.rgb(8,31,76),Color.rgb(47,83,137),20));
                    LinearLayout top=new LinearLayout(this);
                    top.setOrientation(LinearLayout.HORIZONTAL);
                    top.setGravity(Gravity.CENTER_VERTICAL);
                    top.addView(txt(label,13,white,true),new LinearLayout.LayoutParams(0,-2,1));
                    TextView state=txt("● "+status.replace('_',' ').toUpperCase(Locale.US),10,stateColor,true);
                    top.addView(state);
                    item.addView(top);
                    TextView value=txt(amountText,23,gold,true);
                    value.setPadding(0,10,0,6);
                    item.addView(value);
                    item.addView(txt("Provider: PAYSTACK / WALLET",11,Color.LTGRAY,false));
                    TextView ref=txt("Reference: "+reference,10,Color.LTGRAY,false);
                    ref.setPadding(0,5,0,0);
                    item.addView(ref);
                    if(!dateText.isEmpty()){
                        TextView when=txt(dateText,10,Color.LTGRAY,false);
                        when.setPadding(0,5,0,0);
                        item.addView(when);
                    }
                    LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
                    params.setMargins(0,0,0,10);
                    content.addView(item,params);
                }
            });

        TextView serviceLoading=txt("Loading VTU service requests…",14,white,false);
        serviceLoading.setPadding(4,14,4,8);
        content.addView(serviceLoading);
        FirebaseFirestore.getInstance().collection("customers").document(user.getUid())
            .collection("serviceRequests").orderBy("createdAt",Query.Direction.DESCENDING).limit(40).get()
            .addOnCompleteListener(task->{
                content.removeView(serviceLoading);
                if(!task.isSuccessful()){
                    card("SERVICE HISTORY UNAVAILABLE",errorMessage(task.getException())+"\\nPlease check your connection and retry.",panel);
                    Button retry=action("RETRY SERVICE HISTORY"); retry.setOnClickListener(v->showActivity()); return;
                }
                if(task.getResult()==null||task.getResult().isEmpty()){
                    card("NO VTU REQUESTS","Your airtime, data, electricity and TV requests will appear here.",panel);
                    return;
                }
                SimpleDateFormat format=new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault());
                TextView count=txt(task.getResult().size()+" RECENT VTU REQUESTS",12,gold,true);
                count.setPadding(3,10,3,10);
                content.addView(count);
                for(QueryDocumentSnapshot doc:task.getResult()){
                    String service=doc.getString("service");
                    String status=doc.getString("status");
                    String recipient=doc.getString("recipient");
                    Long amount=doc.getLong("amount");
                    Timestamp created=doc.getTimestamp("createdAt");
                    String safeService=service==null?"VTU SERVICE":service.toUpperCase(Locale.US);
                    String safeStatus=status==null?"STATUS UNKNOWN":status.replace('_',' ').toUpperCase(Locale.US);
                    int statusColor=safeStatus.contains("COMPLETE")||safeStatus.contains("SUCCESS")?Color.rgb(65,190,125):
                        safeStatus.contains("FAIL")||safeStatus.contains("REJECT")?Color.rgb(245,105,105):gold;
                    LinearLayout transaction=new LinearLayout(this);
                    transaction.setOrientation(LinearLayout.VERTICAL);
                    transaction.setPadding(16,14,16,14);
                    transaction.setBackground(shape(Color.rgb(8,31,76),Color.rgb(47,83,137),20));
                    LinearLayout top=new LinearLayout(this);
                    top.setOrientation(LinearLayout.HORIZONTAL);
                    top.setGravity(Gravity.CENTER_VERTICAL);
                    top.addView(txt(safeService,14,white,true),new LinearLayout.LayoutParams(0,-2,1));
                    top.addView(txt("● "+safeStatus,10,statusColor,true));
                    transaction.addView(top);
                    TextView value=txt("₦"+(amount==null?"—":String.format(Locale.US,"%,d",amount)),24,gold,true);
                    value.setPadding(0,12,0,8);
                    transaction.addView(value);
                    transaction.addView(txt("Recipient: "+(recipient==null?"—":recipient),12,Color.LTGRAY,false));
                    TextView reference=txt("Reference: "+doc.getId(),10,Color.LTGRAY,false);
                    reference.setPadding(0,5,0,0);
                    transaction.addView(reference);
                    if(created!=null){
                        TextView date=txt(format.format(created.toDate()),10,Color.LTGRAY,false);
                        date.setPadding(0,5,0,0);
                        transaction.addView(date);
                    }
                    LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);
                    tp.setMargins(0,0,0,12);
                    content.addView(transaction,tp);
                }
            });
    }



    private void loadMyWithdrawalHistory() {
        TextView heading=txt("WITHDRAWAL REQUESTS",12,gold,true);
        heading.setPadding(3,14,3,10);
        content.addView(heading);
        TextView loading=txt("Loading withdrawal status…",13,Color.LTGRAY,false);
        content.addView(loading);
        FirebaseFunctions.getInstance("europe-west1").getHttpsCallable("listMyWalletWithdrawals")
            .call().addOnCompleteListener(task->{
                content.removeView(loading);
                if(!task.isSuccessful()||task.getResult()==null||!(task.getResult().getData() instanceof Map)){
                    card("WITHDRAWAL HISTORY UNAVAILABLE","Unable to load withdrawal requests. Please retry.",panel);
                    Button retry=action("RETRY WITHDRAWAL HISTORY");
                    retry.setOnClickListener(v->showActivity());
                    return;
                }
                Object raw=((Map<?,?>)task.getResult().getData()).get("requests");
                if(!(raw instanceof java.util.List)||((java.util.List<?>)raw).isEmpty()){
                    card("NO WITHDRAWAL REQUESTS","Your wallet withdrawal requests and review status will appear here.",panel);
                    return;
                }
                for(Object value:(java.util.List<?>)raw){
                    if(!(value instanceof Map))continue;
                    Map<?,?> item=(Map<?,?>)value;
                    String status=String.valueOf(item.get("status")==null?"pending_review":item.get("status"));
                    String bank=String.valueOf(item.get("bankName")==null?"Bank not specified":item.get("bankName"));
                    String reference=String.valueOf(item.get("requestId")==null?"—":item.get("requestId"));
                    String note=String.valueOf(item.get("reviewNote")==null?"":item.get("reviewNote"));
                    long minor=item.get("amountMinor") instanceof Number?((Number)item.get("amountMinor")).longValue():0L;
                    String amount="₦"+String.format(Locale.US,"%,.2f",minor/100.0);
                    int color=status.equals("rejected")?Color.rgb(245,105,105):
                        status.equals("approved_pending_payout")?Color.rgb(65,190,125):gold;
                    LinearLayout cardView=new LinearLayout(this);
                    cardView.setOrientation(LinearLayout.VERTICAL);
                    cardView.setPadding(16,14,16,14);
                    cardView.setBackground(shape(Color.rgb(8,31,76),Color.rgb(47,83,137),20));
                    cardView.addView(txt(amount,23,gold,true));
                    TextView state=txt("● "+status.replace('_',' ').toUpperCase(Locale.US),12,color,true);
                    state.setPadding(0,7,0,7);
                    cardView.addView(state);
                    cardView.addView(txt("Bank: "+bank,12,Color.LTGRAY,false));
                    cardView.addView(txt("Reference: "+reference,10,Color.LTGRAY,false));
                    if(!note.isEmpty())cardView.addView(txt("Review note: "+note,11,Color.LTGRAY,false));
                    if(status.equals("approved_pending_payout")){
                        cardView.addView(txt("Approved for payout processing. Bank transfer is not yet confirmed.",11,gold,false));
                    } else if(status.equals("pending_review")){
                        cardView.addView(txt("Your funds are reserved while TAAGC reviews this request.",11,Color.LTGRAY,false));
                    }
                    LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
                    params.setMargins(0,0,0,10);
                    content.addView(cardView,params);
                }
            });
    }

    private void showNotifications() {
        FirebaseUser user=auth.getCurrentUser();
        if(user==null||!user.isEmailVerified()){showProfile();toast(user==null?"Sign in to view notifications.":"Verify your email to view notifications.");return;}
        shell("Notifications");
        card("SERVICE UPDATES","Service progress and replies from TAAGC support appear here.",panel);
        TextView noticesLoading=txt("Loading account notifications…",14,white,false); content.addView(noticesLoading);
        FirebaseFirestore.getInstance().collection("customers").document(user.getUid())
            .collection("notifications").orderBy("createdAt",Query.Direction.DESCENDING).limit(30).get()
            .addOnCompleteListener(noticeTask->{
                content.removeView(noticesLoading);
                if(noticeTask.isSuccessful()&&noticeTask.getResult()!=null){
                    SimpleDateFormat noticeFormat=new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault());
                    for(QueryDocumentSnapshot notice:noticeTask.getResult()){
                        String title=notice.getString("title");
                        String body=notice.getString("message");
                        Timestamp created=notice.getTimestamp("createdAt");
                        card(title==null?"ACCOUNT NOTIFICATION":title.toUpperCase(),
                            (body==null?"":body)+(created==null?"":"\\n"+noticeFormat.format(created.toDate())),panel);
                    }
                } else if(!noticeTask.isSuccessful()) {
                    card("ACCOUNT NOTIFICATIONS UNAVAILABLE",errorMessage(noticeTask.getException()),panel);
                }
            });
        TextView loading=txt("Loading service status updates…",14,white,false); content.addView(loading);
        FirebaseFirestore.getInstance().collection("customers").document(user.getUid())
            .collection("serviceRequests").orderBy("createdAt",Query.Direction.DESCENDING).limit(40).get()
            .addOnCompleteListener(task->{
                content.removeView(loading);
                if(!task.isSuccessful()){
                    card("UNABLE TO LOAD UPDATES",errorMessage(task.getException())+"\\nPlease check your connection and try again.",panel);
                    Button retry=action("Retry"); retry.setOnClickListener(v->showNotifications()); return;
                }
                if(task.getResult()==null||task.getResult().isEmpty()){
                    card("NO UPDATES YET","When a service request is submitted or its status changes, the update will appear here.",panel); return;
                }
                SimpleDateFormat format=new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault());
                int count=0;
                for(QueryDocumentSnapshot doc:task.getResult()){
                    Object raw=doc.get("statusHistory");
                    if(!(raw instanceof java.util.List)) continue;
                    java.util.List<?> history=(java.util.List<?>)raw;
                    for(int i=history.size()-1;i>=0;i--){
                        Object entryRaw=history.get(i);
                        if(!(entryRaw instanceof Map)) continue;
                        Map<?,?> entry=(Map<?,?>)entryRaw;
                        String status=String.valueOf(entry.get("status"));
                        String note=entry.get("note")==null?"":String.valueOf(entry.get("note"));
                        Object time=entry.get("at");
                        String date="";
                        if(time instanceof Timestamp) date="\\n"+format.format(((Timestamp)time).toDate());
                        String service=doc.getString("service");
                        String message=(service==null?"Service request":service)+"\\nStatus: "+status
                            +(note.isEmpty()?"":"\\n"+note)+"\\nReference: "+doc.getId()+date;
                        card("REQUEST UPDATE",message,panel);
                        count++;
                    }
                }
                if(count==0) card("NO UPDATES YET","There are no recorded status updates yet.",panel);
            });
    }


    private void showSupport() {
        FirebaseUser user=auth.getCurrentUser();
        if(user==null||!user.isEmailVerified()){showProfile();toast(user==null?"Sign in to contact support.":"Verify your email before submitting a support request.");return;}
        shell("Support");
        card("TAAGC CUSTOMER SUPPORT","Send a message to our support team. Your request will be saved securely under your customer account.",panel);
        Spinner category=choice("Request category",new String[]{"info","partnership","support","report"});
        EditText subject=input("Subject (5–100 characters)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText message=new EditText(this); message.setHint("Describe how we can help (20–2000 characters)");
        message.setTextColor(white); message.setHintTextColor(Color.LTGRAY); message.setGravity(Gravity.TOP|Gravity.START);
        message.setMinLines(5); message.setMaxLines(8); message.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        message.setPadding(14,12,14,12); message.setBackground(shape(panel,Color.rgb(80,130,190),14));
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2); mp.setMargins(0,8,0,8); content.addView(message,mp);
        Button send=action("Submit support request");
        send.setOnClickListener(v->{
            String title=subject.getText().toString().trim();
            String body=message.getText().toString().trim();
            if(title.length()<5||title.length()>100){toast("Subject must be 5–100 characters.");return;}
            if(body.length()<20||body.length()>2000){toast("Message must be 20–2,000 characters.");return;}
            Map<String,Object> data=new HashMap<>();
            data.put("uid",user.getUid());
            data.put("email",user.getEmail());
            data.put("category",category.getSelectedItem().toString());
            data.put("subject",title);
            data.put("message",body);
            data.put("status","open");
            data.put("createdAt",FieldValue.serverTimestamp());
            send.setEnabled(false);send.setText("Sending…");
            FirebaseFirestore.getInstance().collection("customers").document(user.getUid())
                .collection("supportRequests").add(data).addOnCompleteListener(task->{
                    send.setEnabled(true);send.setText("Submit support request");
                    if(!task.isSuccessful()){toast("Unable to send support request: "+errorMessage(task.getException()));return;}
                    String reference=task.getResult().getId();
                    showSupport();
                    toast("Support request saved. Reference: "+reference);
                });
        });
        card("DIRECT CONTACT","Email: admin@taagc.site",panel);
        loadSupportRequests(user);
    }

    private void loadSupportRequests(FirebaseUser user) {
        card("MY SUPPORT REQUESTS","Your recent messages and their current status.",panel);
        TextView loading=txt("Loading support requests…",14,white,false); content.addView(loading);
        FirebaseFirestore.getInstance().collection("customers").document(user.getUid())
            .collection("supportRequests").orderBy("createdAt",Query.Direction.DESCENDING).limit(20).get()
            .addOnCompleteListener(task->{
                content.removeView(loading);
                if(!task.isSuccessful()){
                    card("HISTORY UNAVAILABLE",errorMessage(task.getException()),panel);return;
                }
                if(task.getResult()==null||task.getResult().isEmpty()){
                    card("NO SUPPORT REQUESTS","You have not submitted any support messages yet.",panel);return;
                }
                SimpleDateFormat format=new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault());
                for(QueryDocumentSnapshot doc:task.getResult()){
                    String category=doc.getString("category");
                    String subject=doc.getString("subject");
                    String status=doc.getString("status");
                    String response=doc.getString("response");
                    Timestamp created=doc.getTimestamp("createdAt");
                    String details=(subject==null?"Support request":subject)
                        +"\\nCategory: "+(category==null?"—":category)
                        +"\\nStatus: "+(status==null?"open":status)
                        +"\\nReference: "+doc.getId()
                        +(created==null?"":"\\nSubmitted: "+format.format(created.toDate()))
                        +(response==null?"":"\\n\\nTAAGC RESPONSE:\\n"+response);
                    card("SUPPORT REQUEST",details,panel);
                }
            });
    }

    private void showInfo(String page) {



        shell(page); String detail;
        if(page.equals("Activity"))detail="Your service request history is available from the Activity tab.";
        else if(page.equals("Notifications"))detail="Service updates, payment receipts and important TAAGC announcements will appear here.";
        else detail="TAAGC Customer Support\nEmail: admin@taagc.site";
        card(page.toUpperCase(),detail,panel);
    }
}
