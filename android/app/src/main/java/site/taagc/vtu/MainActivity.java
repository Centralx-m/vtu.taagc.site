package site.taagc.vtu;

import android.app.Activity;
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
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(navy);
        LinearLayout topBar = new LinearLayout(this); topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL); topBar.setPadding(18,8,14,0);
        TextView brand = txt("🦅  TAAGC  VTU",23,gold,true);
        topBar.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        Button bell = new Button(this); bell.setText("🔔"); bell.setTextSize(21);
        bell.setAllCaps(false); bell.setTextColor(gold); bell.setMinWidth(52);
        bell.setBackground(shape(panel,gold,18)); bell.setOnClickListener(v->showNotifications());
        topBar.addView(bell,new LinearLayout.LayoutParams(-2,48));
        root.addView(topBar);
        TextView tagline = txt("FAST, SECURE & RELIABLE",10,Color.LTGRAY,true); tagline.setPadding(22,0,18,8); root.addView(tagline);
        TextView heading = txt(title,20,white,true); heading.setPadding(18,5,18,9); root.addView(heading);
        ScrollView scroll = new ScrollView(this); content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL); content.setPadding(16,8,16,18); scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav = new LinearLayout(this); nav.setGravity(Gravity.CENTER); nav.setBackgroundColor(Color.rgb(5,23,55));
        String[] tabs={"⌂\nHome","◷\nActivity","☏\nSupport","●\nProfile"};
        String[] pages={"Home","Activity","Support","Profile"};
        for(int i=0;i<tabs.length;i++){ final String page=pages[i]; Button b=new Button(this);
            b.setText(tabs[i]); b.setTextSize(9); b.setAllCaps(false); b.setTextColor(page.equals(title)?gold:white);
            b.setBackgroundColor(Color.TRANSPARENT); b.setPadding(0,4,0,4);
            b.setOnClickListener(v->{ if(page.equals("Home"))showHome();else if(page.equals("Profile"))showProfile();else if(page.equals("Activity"))showActivity();else if(page.equals("Notifications"))showNotifications();else if(page.equals("Support"))showSupport();else showInfo(page);});
            nav.addView(b,new LinearLayout.LayoutParams(0,-2,1)); }
        root.addView(nav); setContentView(root);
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
        shell("Home");
        FirebaseUser user=auth.getCurrentUser();
        String account=user==null?"Sign in to access your account":(user.isEmailVerified()?"Verified: "+user.getEmail():"Email verification pending: "+user.getEmail());
        LinearLayout wallet=new LinearLayout(this);
        wallet.setOrientation(LinearLayout.VERTICAL);
        wallet.setPadding(20,18,20,18);
        wallet.setBackground(shape(Color.rgb(8,31,76),gold,24));

        TextView walletLabel=txt("MY WALLET  •  TEST BALANCE (LIVE WALLET NOT CONNECTED)",12,Color.LTGRAY,true);
        wallet.addView(walletLabel);

        TextView balance=txt("₦0.00",32,white,true);
        balance.setPadding(0,8,0,5);
        wallet.addView(balance);

        TextView accountLine=txt(account,11,Color.LTGRAY,false);
        accountLine.setMaxLines(2);
        wallet.addView(accountLine);

        Button fund=new Button(this);
        fund.setText("+   FUND WALLET");
        fund.setTextSize(14);
        fund.setAllCaps(false);
        fund.setTextColor(navy);
        fund.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        fund.setMinHeight(52);
        fund.setBackground(shape(gold,0,16));
        LinearLayout.LayoutParams fundParams=new LinearLayout.LayoutParams(-1,-2);
        fundParams.setMargins(0,16,0,0);
        wallet.addView(fund,fundParams);
        fund.setOnClickListener(v->showService("Wallet Funding","Wallet funding is not active until payment integration is approved."));

        LinearLayout.LayoutParams walletParams=new LinearLayout.LayoutParams(-1,-2);
        walletParams.setMargins(0,0,0,16);
        content.addView(wallet,walletParams);

        TextView label=txt("BUY SERVICES",18,gold,true);
        label.setPadding(3,6,0,10);
        content.addView(label);
        serviceRow("☎","Airtime Top-up","Select network and enter phone number","🌐","Data Bundles","Choose a network and data plan");
        serviceRow("ϟ","Electricity","Select provider and meter details","▣","Cable TV","Choose provider and smartcard number");
        serviceRow("▣","Wallet Funding","Secure wallet funding options","₦","Money Transfer","Transfer availability requires activation");
}

    private EditText input(String hint,int type) {
        EditText e=new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setMinHeight(58);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(white);
        e.setHintTextColor(Color.LTGRAY);
        e.setPadding(16,12,16,12);
        e.setBackground(shape(panel,Color.rgb(80,130,190),16));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,8,0,8);
        content.addView(e,p);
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
        else {shell(tile);card(tile.toUpperCase(),hint+" This feature is not active yet.",panel);return;}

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
        shell("Activity");
        card("TRANSACTION HISTORY","Track your VTU requests, amounts and processing status.",panel);
        TextView loading=txt("Loading your transactions…",14,white,false);
        loading.setPadding(4,12,4,12);
        content.addView(loading);
        FirebaseFirestore.getInstance().collection("customers").document(user.getUid())
            .collection("serviceRequests").orderBy("createdAt",Query.Direction.DESCENDING).limit(40).get()
            .addOnCompleteListener(task->{
                content.removeView(loading);
                if(!task.isSuccessful()){
                    card("UNABLE TO LOAD HISTORY",errorMessage(task.getException())+"\nPlease check your connection and try again.",panel);
                    Button retry=action("Retry"); retry.setOnClickListener(v->showActivity()); return;
                }
                if(task.getResult()==null||task.getResult().isEmpty()){
                    card("NO REQUESTS YET","Your submitted service requests will appear here.",panel); return;
                }
                SimpleDateFormat format=new SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault());
                TextView count=txt(task.getResult().size()+" RECENT TRANSACTIONS",12,Color.LTGRAY,true);
                count.setPadding(3,8,3,10);
                content.addView(count);
                for(QueryDocumentSnapshot doc:task.getResult()){
                    String service=doc.getString("service");
                    String status=doc.getString("status");
                    String recipient=doc.getString("recipient");
                    Long amount=doc.getLong("amount");
                    Timestamp created=doc.getTimestamp("createdAt");
                    String safeService=service==null?"VTU SERVICE":service.toUpperCase();
                    String safeStatus=status==null?"STATUS UNKNOWN":status.replace('_',' ').toUpperCase();
                    int statusColor=safeStatus.contains("COMPLETE")||safeStatus.contains("SUCCESS")?Color.rgb(65,190,125):
                        safeStatus.contains("FAIL")||safeStatus.contains("REJECT")?Color.rgb(245,105,105):gold;

                    LinearLayout transaction=new LinearLayout(this);
                    transaction.setOrientation(LinearLayout.VERTICAL);
                    transaction.setPadding(16,14,16,14);
                    transaction.setBackground(shape(Color.rgb(8,31,76),Color.rgb(47,83,137),20));

                    LinearLayout top=new LinearLayout(this);
                    top.setOrientation(LinearLayout.HORIZONTAL);
                    top.setGravity(Gravity.CENTER_VERTICAL);
                    TextView name=txt(safeService,14,white,true);
                    top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                    TextView state=txt("● "+safeStatus,10,statusColor,true);
                    state.setGravity(Gravity.CENTER);
                    top.addView(state,new LinearLayout.LayoutParams(-2,-2));
                    transaction.addView(top);

                    TextView value=txt("₦"+(amount==null?"—":String.format(Locale.US,"%,d",amount)),24,gold,true);
                    value.setPadding(0,12,0,8);
                    transaction.addView(value);

                    TextView recipientLine=txt("Recipient: "+(recipient==null?"—":recipient),12,Color.LTGRAY,false);
                    transaction.addView(recipientLine);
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
