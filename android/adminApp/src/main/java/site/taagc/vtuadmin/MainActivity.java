package site.taagc.vtuadmin;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.android.gms.tasks.Task;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private final int navy=Color.rgb(6,17,38), panel=Color.rgb(19,36,62), gold=Color.rgb(220,177,79);
    private LinearLayout content;
    private FirebaseAuth auth;
    private FirebaseFunctions functions;
    private String staffRole="";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy); getWindow().setNavigationBarColor(navy);
        try {
            if(FirebaseApp.getApps(this).isEmpty()) {
                FirebaseOptions options=new FirebaseOptions.Builder()
                    .setApplicationId("1:635114489796:android:a146f544d02caee0870691")
                    .setApiKey("AIzaSyB5OLcbZ8qcdinFHopdYzc8oBRsJ4C0tvA")
                    .setProjectId("devadvance")
                    .setStorageBucket("devadvance.firebasestorage.app").build();
                FirebaseApp.initializeApp(this,options);
            }
            auth=FirebaseAuth.getInstance();
            functions=FirebaseFunctions.getInstance("europe-west1");
            if(auth.getCurrentUser()!=null) verifyStaff(auth.getCurrentUser()); else showSignIn();
        } catch(Exception e) { showError("Firebase setup failed: "+e.getMessage()); }
    }

    private GradientDrawable shape(int color) { GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(20);return d; }
    private TextView label(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private void start(String title) {
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(navy);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(12),dp(12),dp(16),dp(8));
        Button menu=new Button(this);menu.setText("☰");menu.setTextSize(25);menu.setAllCaps(false);menu.setTextColor(gold);
        menu.setMinWidth(dp(54));menu.setBackgroundColor(Color.TRANSPARENT);menu.setOnClickListener(v->showAdminSidebar());
        top.addView(menu,new LinearLayout.LayoutParams(dp(56),dp(52)));
        LinearLayout identity=new LinearLayout(this);identity.setOrientation(LinearLayout.VERTICAL);
        identity.addView(label("TAAGC VTU  /  CONTROL",19,gold,true));
        identity.addView(label("ADMINISTRATION • RESTRICTED ACCESS",9,Color.LTGRAY,true));
        top.addView(identity,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(top);
        TextView heading=label(title,20,Color.WHITE,true);heading.setPadding(dp(20),dp(8),dp(20),dp(12));root.addView(heading);
        ScrollView scroll=new ScrollView(this);content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(12),dp(18),dp(20));scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }

    private void showAdminSidebar() {
        android.app.Dialog dialog=new android.app.Dialog(this);
        LinearLayout glass=new LinearLayout(this);glass.setOrientation(LinearLayout.VERTICAL);
        glass.setPadding(dp(20),dp(24),dp(20),dp(18));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(246,27,48,75),Color.argb(240,5,17,38)});
        bg.setCornerRadii(new float[]{0,0,dp(26),dp(26),dp(26),dp(26),0,0});
        bg.setStroke(dp(1),Color.argb(190, Color.red(gold), Color.green(gold), Color.blue(gold)));glass.setBackground(bg);
        glass.addView(label("🦅  TAAGC VTU",22,gold,true));
        TextView subtitle=label("ADMIN CONTROL CENTRE",10,Color.LTGRAY,true);subtitle.setPadding(0,dp(5),0,dp(18));glass.addView(subtitle);
        addAdminMenuItem(glass,dialog,"⌂","Dashboard",()->showDashboard());
        addAdminMenuItem(glass,dialog,"▤","Service Requests",()->loadServiceQueue());
        addAdminMenuItem(glass,dialog,"✉","Customer Support",()->loadSupportQueue());
        if("admin".equals(staffRole)||"super_admin".equals(staffRole))
            addAdminMenuItem(glass,dialog,"▣","Withdrawal Reviews",()->loadWithdrawalQueue());
        if("admin".equals(staffRole)||"super_admin".equals(staffRole))
            addAdminMenuItem(glass,dialog,"₦","Service Pricing",()->showServicePricing());
        if("super_admin".equals(staffRole))
            addAdminMenuItem(glass,dialog,"♙","Staff Management",()->showStaffManagement());
        TextView logout=label("⇥   Sign Out",15,Color.rgb(255,150,150),true);
        logout.setPadding(dp(12),dp(18),0,dp(10));glass.addView(logout);
        logout.setOnClickListener(v->{dialog.dismiss();auth.signOut();staffRole="";showSignIn();});
        dialog.setContentView(glass);
        android.view.Window w=dialog.getWindow();
        if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            android.view.WindowManager.LayoutParams p=w.getAttributes();p.width=dp(310);p.height=-1;p.gravity=Gravity.LEFT|Gravity.CENTER_VERTICAL;p.dimAmount=.62f;w.setAttributes(p);}
        dialog.show();if(w!=null)w.setLayout(dp(310),-1);
    }

    private void addAdminMenuItem(LinearLayout parent,android.app.Dialog dialog,String icon,String title,Runnable action) {
        LinearLayout item=new LinearLayout(this);item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(12),dp(11),dp(10),dp(11));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(Color.argb(65, 255, 255, 255));bg.setCornerRadius(dp(15));bg.setStroke(dp(1),Color.argb(65, Color.red(gold), Color.green(gold), Color.blue(gold)));item.setBackground(bg);
        TextView symbol=label(icon,22,gold,true);symbol.setGravity(Gravity.CENTER);item.addView(symbol,new LinearLayout.LayoutParams(dp(38),dp(38)));
        TextView text=label(title,15,Color.WHITE,true);text.setPadding(dp(10),0,0,0);item.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,dp(5));parent.addView(item,p);
        item.setOnClickListener(v->{dialog.dismiss();action.run();});
    }
    private void panel(String title,String description) {
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(18,18,18,18);box.setBackground(shape(panel));
        box.addView(label(title,16,gold,true));TextView d=label(description,13,Color.WHITE,false);d.setPadding(0,8,0,0);box.addView(d);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,12);content.addView(box,p);
    }
    private Button button(String title) {
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(navy);b.setBackground(shape(gold));return b;
    }
    private EditText field(String hint,boolean multi) {
        EditText e=new EditText(this);e.setHint(hint);e.setTextSize(16);e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.rgb(166,183,207));
        e.setInputType(multi?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES:InputType.TYPE_CLASS_TEXT);
        e.setMinLines(multi?4:1);e.setMinHeight(multi?dp(112):dp(58));e.setPadding(dp(17),dp(13),dp(17),dp(13));
        android.graphics.drawable.GradientDrawable fieldBg=new android.graphics.drawable.GradientDrawable();
        fieldBg.setColor(Color.rgb(12,29,53));fieldBg.setCornerRadius(dp(16));fieldBg.setStroke(dp(1),Color.rgb(78,105,140));e.setBackground(fieldBg);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(7),0,dp(9));content.addView(e,p);
        e.setOnFocusChangeListener((v,focused)->{android.graphics.drawable.GradientDrawable state=new android.graphics.drawable.GradientDrawable();
            state.setColor(Color.rgb(12,29,53));state.setCornerRadius(dp(16));state.setStroke(dp(focused?2:1),focused?gold:Color.rgb(78,105,140));e.setBackground(state);});
        return e;
    }
    private void showError(String message) { start("Connection error");panel("ADMIN APP",message);Button retry=button("Retry");content.addView(retry);retry.setOnClickListener(v->showSignIn()); }

    private void showSignIn() {
        start("Secure Admin Sign-in");
        panel("AUTHORIZED STAFF ONLY","Use your registered TAAGC staff account. Customer accounts cannot access this workspace.");
        EditText email=field("Admin email",false);email.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password=field("Password",false);password.setInputType(129);
        Button sign=button("Sign in securely");content.addView(sign);
        sign.setOnClickListener(v->{
            String address=email.getText().toString().trim(),secret=password.getText().toString();
            if(address.isEmpty()||secret.isEmpty()){toast("Enter your staff email and password.");return;}
            sign.setEnabled(false);sign.setText("Signing in…");
            auth.signInWithEmailAndPassword(address,secret).addOnCompleteListener(task->{
                if(!task.isSuccessful()){sign.setEnabled(true);sign.setText("Sign in securely");toast("Sign-in failed: "+message(task.getException()));return;}
                verifyStaff(auth.getCurrentUser());
            });
        });
    }

    private void verifyStaff(FirebaseUser user) {
        if(user==null){showSignIn();return;}
        user.getIdToken(true).addOnCompleteListener(task->{
            if(!task.isSuccessful()){auth.signOut();showError("Could not verify staff permissions: "+message(task.getException()));return;}
            Map<String,Object> claims=task.getResult().getClaims();
            if(Boolean.TRUE.equals(claims.get("super_admin"))) staffRole="super_admin";
            else if(Boolean.TRUE.equals(claims.get("admin"))||"admin".equals(claims.get("staffRole"))) staffRole="admin";
            else if("operations".equals(claims.get("staffRole"))) staffRole="operations";
            else if("support".equals(claims.get("staffRole"))) staffRole="support";
            else {auth.signOut();staffRole="";showSignIn();toast("Access denied. This account has no authorized TAAGC staff role.");return;}
            showDashboard();
        });
    }

    private void showDashboard() {
        start("Support Operations");
        panel("SIGNED IN",auth.getCurrentUser().getEmail()+"\nStaff role: "+staffRole);
        Button serviceQueue=button("Manage VTU service requests");content.addView(serviceQueue);
        serviceQueue.setOnClickListener(v->loadServiceQueue());
        Button supportQueue=button("Customer support inbox");content.addView(supportQueue);
        supportQueue.setOnClickListener(v->loadSupportQueue());
        if("admin".equals(staffRole)||"super_admin".equals(staffRole)) {
            Button withdrawals=button("Wallet withdrawal approvals");
            content.addView(withdrawals);
            withdrawals.setOnClickListener(v->loadWithdrawalQueue());
        }
        if("admin".equals(staffRole)||"super_admin".equals(staffRole)) {
            Button pricing=button("Manage VTU service pricing");content.addView(pricing);
            pricing.setOnClickListener(v->showServicePricing());
        }
        if("super_admin".equals(staffRole)) {
            Button staff=button("Manage staff access");content.addView(staff);
            staff.setOnClickListener(v->showStaffManagement());
        }
        Button logout=button("Sign out");content.addView(logout);logout.setOnClickListener(v->{auth.signOut();staffRole="";showSignIn();});
        loadServiceQueue();
    }


    private void loadWithdrawalQueue() {
        if(!("admin".equals(staffRole)||"super_admin".equals(staffRole))) {
            toast("Only Admin or Super Admin can review withdrawals.");return;
        }
        start("Wallet Withdrawal Reviews");
        panel("PAYOUT CONTROL","Approving a request only authorizes payout processing. It does not send money. Confirm the bank transfer separately before marking any payout complete.");
        TextView loading=label("Loading withdrawal requests…",14,Color.WHITE,false);content.addView(loading);
        functions.getHttpsCallable("listAdminWalletWithdrawals").call().addOnCompleteListener(task->{
            content.removeView(loading);
            if(!task.isSuccessful()){panel("WITHDRAWAL QUEUE UNAVAILABLE",message(task.getException()));return;}
            Object raw=((Map<?,?>)task.getResult().getData()).get("requests");
            if(!(raw instanceof List)||((List<?>)raw).isEmpty()){
                panel("NO WITHDRAWALS","There are no withdrawal requests awaiting review.");
            } else {
                for(Object item:(List<?>)raw) {
                    if(!(item instanceof Map))continue;
                    Map<?,?> request=(Map<?,?>)item;
                    String id=str(request.get("requestId"));
                    String status=str(request.get("status"));
                    long minor=request.get("amountMinor") instanceof Number?((Number)request.get("amountMinor")).longValue():0L;
                    String amount="₦"+String.format(java.util.Locale.US,"%,.2f",minor/100.0);
                    String details="Amount: "+amount
                        +"\\nCustomer UID: "+str(request.get("uid"))
                        +"\\nBank: "+str(request.get("bankName"))
                        +"\\nAccount name: "+str(request.get("accountName"))
                        +"\\nAccount number: "+str(request.get("accountNumber"))
                        +"\\nStatus: "+status
                        +"\\nReference: "+id
                        +"\\nSubmitted: "+str(request.get("createdAt"));
                    panel("WITHDRAWAL REQUEST",details);
                    if("pending_review".equals(status)) {
                        EditText note=field("Review note (optional)",false);
                        Button approve=button("Approve for payout");
                        content.addView(approve);
                        approve.setOnClickListener(v->reviewWithdrawal(id,"approve",note,approve));
                        Button reject=button("Reject and release funds");
                        content.addView(reject);
                        reject.setOnClickListener(v->reviewWithdrawal(id,"reject",note,reject));
                    }
                    else if("approved_pending_payout".equals(status)) {
                        EditText transfer=field("Bank transfer reference (required to mark paid)",false);
                        EditText payoutNote=field("Payout note / failure reason",false);
                        Button paid=button("Confirm bank transfer completed");
                        content.addView(paid);
                        paid.setOnClickListener(v->settleWithdrawal(id,"paid",transfer,payoutNote,paid));
                        Button failed=button("Mark payout failed and release funds");
                        content.addView(failed);
                        failed.setOnClickListener(v->settleWithdrawal(id,"failed",transfer,payoutNote,failed));
                    }
                }
            }
            Button refresh=button("Refresh withdrawal queue");content.addView(refresh);
            refresh.setOnClickListener(v->loadWithdrawalQueue());
            Button home=button("Back to dashboard");content.addView(home);
            home.setOnClickListener(v->showDashboard());
        });
    }


    private void settleWithdrawal(String requestId,String outcome,EditText transfer,EditText note,Button control) {
        if(!("admin".equals(staffRole)||"super_admin".equals(staffRole))) {
            toast("Permission denied.");return;
        }
        String transferReference=transfer.getText().toString().trim();
        if("paid".equals(outcome)&&transferReference.length()<3) {
            toast("Enter the bank transfer reference after confirming the transfer.");return;
        }
        Map<String,Object> data=new HashMap<>();
        data.put("requestId",requestId);
        data.put("outcome",outcome);
        data.put("transferReference",transferReference);
        data.put("note",note.getText().toString().trim());
        control.setEnabled(false);control.setText("Saving payout result…");
        functions.getHttpsCallable("completeAdminWalletWithdrawal").call(data).addOnCompleteListener(task->{
            if(!task.isSuccessful()) {
                control.setEnabled(true);
                control.setText("paid".equals(outcome)?"Confirm bank transfer completed":"Mark payout failed and release funds");
                toast("Payout update failed: "+message(task.getException()));return;
            }
            toast("paid".equals(outcome)
                ?"Withdrawal marked paid with transfer reference."
                :"Payout marked failed; reserved funds returned to customer wallet.");
            loadWithdrawalQueue();
        });
    }

    private void reviewWithdrawal(String requestId,String decision,EditText note,Button control) {
        if(!("admin".equals(staffRole)||"super_admin".equals(staffRole))) {
            toast("Permission denied.");return;
        }
        Map<String,Object> data=new HashMap<>();
        data.put("requestId",requestId);
        data.put("decision",decision);
        data.put("note",note.getText().toString().trim());
        control.setEnabled(false);control.setText("Saving review…");
        functions.getHttpsCallable("reviewAdminWalletWithdrawal").call(data).addOnCompleteListener(task->{
            if(!task.isSuccessful()) {
                control.setEnabled(true);
                control.setText(decision.equals("approve")?"Approve for payout":"Reject and release funds");
                toast("Withdrawal review failed: "+message(task.getException()));return;
            }
            toast(decision.equals("approve")
                ?"Approved for payout processing. No bank transfer was made."
                :"Request rejected; reserved funds returned to customer wallet.");
            loadWithdrawalQueue();
        });
    }

    private void showServicePricing() {
        if(!("admin".equals(staffRole)||"super_admin".equals(staffRole))) {
            toast("Only Admin or Super Admin can view service pricing.");return;
        }
        start("VTU Service Pricing");
        boolean canManage="super_admin".equals(staffRole);
        panel("MANAGEMENT-CONTROLLED PRICING",canManage
            ? "Set markup percentage and fixed fee for each service. Values are saved in NGN and converted to kobo on the server."
            : "Read-only pricing controls. Only the Super Admin can change approved pricing rules.");
        String[] services={"Airtime","Mobile data","Electricity","TV subscriptions"};
        Map<String,EditText[]> fields=new HashMap<>();
        for(String service:services) {
            panel(service.toUpperCase(),"TAAGC customer price is calculated from provider cost plus the configured markup and fee.");
            EditText markup=field("Markup percentage (e.g. 5.00)",false);
            markup.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            EditText fee=field("Fixed fee in NGN (e.g. 1.00)",false);
            fee.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            EditText enabled=field("Enabled: yes or no",false);
            enabled.setInputType(InputType.TYPE_CLASS_TEXT);
            if(!canManage){markup.setEnabled(false);fee.setEnabled(false);enabled.setEnabled(false);}
            fields.put(service,new EditText[]{markup,fee,enabled});
        }
        TextView loading=label("Loading saved pricing rules…",14,Color.WHITE,false);content.addView(loading);
        functions.getHttpsCallable("getAdminServicePricing").call().addOnCompleteListener(task->{
            content.removeView(loading);
            if(!task.isSuccessful()){panel("PRICING UNAVAILABLE",message(task.getException()));return;}
            Object raw=((Map<?,?>)task.getResult().getData()).get("rules");
            if(raw instanceof Map) {
                Map<?,?> rules=(Map<?,?>)raw;
                for(String service:services) {
                    Object item=rules.get(service);
                    if(!(item instanceof Map))continue;
                    Map<?,?> rule=(Map<?,?>)item;
                    EditText[] row=fields.get(service);
                    Object basis=rule.get("markupBasisPoints");
                    Object fixed=rule.get("fixedFeeMinor");
                    row[0].setText(basis instanceof Number
                        ? new java.math.BigDecimal(((Number)basis).toString()).movePointLeft(2).stripTrailingZeros().toPlainString() : "0");
                    row[1].setText(fixed instanceof Number
                        ? new java.math.BigDecimal(((Number)fixed).toString()).movePointLeft(2).setScale(2,java.math.RoundingMode.UNNECESSARY).toPlainString() : "0.00");
                    row[2].setText(Boolean.TRUE.equals(rule.get("enabled"))?"yes":"no");
                }
            }
            if(canManage) {
                Button save=button("Save pricing rules");content.addView(save);
                save.setOnClickListener(v->saveServicePricing(fields,save));
            } else {
                panel("ACCESS LEVEL","You have read-only pricing access. Contact the Super Admin for changes.");
            }
            Button refresh=button("Refresh pricing");content.addView(refresh);
            refresh.setOnClickListener(v->showServicePricing());
            Button home=button("Back to dashboard");content.addView(home);home.setOnClickListener(v->showDashboard());
        });
    }

    private void saveServicePricing(Map<String,EditText[]> fields,Button save) {
        if(!"super_admin".equals(staffRole)){toast("Only the Super Admin can change pricing.");return;}
        Map<String,Object> rules=new HashMap<>();
        try {
            for(String service:new String[]{"Airtime","Mobile data","Electricity","TV subscriptions"}) {
                EditText[] row=fields.get(service);
                java.math.BigDecimal percent=new java.math.BigDecimal(row[0].getText().toString().trim());
                java.math.BigDecimal fee=new java.math.BigDecimal(row[1].getText().toString().trim());
                int basisPoints=percent.movePointRight(2).setScale(0,java.math.RoundingMode.UNNECESSARY).intValueExact();
                int fixedMinor=fee.movePointRight(2).setScale(0,java.math.RoundingMode.UNNECESSARY).intValueExact();
                String active=row[2].getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
                if(!"yes".equals(active)&&!"no".equals(active))throw new IllegalArgumentException("Enabled must be yes or no for "+service+".");
                if(basisPoints<0||basisPoints>5000||fixedMinor<0||fixedMinor>100000)
                    throw new IllegalArgumentException("Pricing values are outside the permitted limits for "+service+".");
                Map<String,Object> rule=new HashMap<>();
                rule.put("markupBasisPoints",basisPoints);
                rule.put("fixedFeeMinor",fixedMinor);
                rule.put("enabled","yes".equals(active));
                rules.put(service,rule);
            }
        } catch(Exception error) {
            toast("Check pricing values: "+(error.getMessage()==null?"Invalid number or decimal precision.":error.getMessage()));return;
        }
        Map<String,Object> data=new HashMap<>();data.put("rules",rules);
        save.setEnabled(false);save.setText("Saving approved pricing…");
        functions.getHttpsCallable("saveAdminServicePricing").call(data).addOnCompleteListener(task->{
            save.setEnabled(true);save.setText("Save pricing rules");
            if(!task.isSuccessful()){toast("Pricing save failed: "+message(task.getException()));return;}
            toast("Pricing rules saved successfully.");
            showServicePricing();
        });
    }

    private void showStaffManagement() {
        if(!"super_admin".equals(staffRole)){toast("Only the super administrator can manage staff access.");return;}
        start("Staff Access Management");
        panel("ROLE CONTROL","Assign or remove Support, Operations and Admin roles. Changes take effect after the staff member signs in again.");
        EditText uid=field("Firebase user UID",false);
        Button support=button("Assign SUPPORT role");content.addView(support);
        support.setOnClickListener(v->changeStaffRole(uid,"support",support));
        Button operations=button("Assign OPERATIONS role");content.addView(operations);
        operations.setOnClickListener(v->changeStaffRole(uid,"operations",operations));
        Button admin=button("Assign ADMIN role");content.addView(admin);
        admin.setOnClickListener(v->changeStaffRole(uid,"admin",admin));
        Button remove=button("REMOVE STAFF ACCESS");content.addView(remove);
        remove.setOnClickListener(v->changeStaffRole(uid,null,remove));
        Button refresh=button("Refresh staff list");content.addView(refresh);
        refresh.setOnClickListener(v->loadStaffList());
        loadStaffList();
    }

    private void changeStaffRole(EditText uidField,String role,Button control) {
        if(!"super_admin".equals(staffRole)){toast("Permission denied.");return;}
        String uid=uidField.getText().toString().trim();
        if(uid.isEmpty()){toast("Enter the staff member Firebase UID.");return;}
        Map<String,Object> data=new HashMap<>();data.put("uid",uid);data.put("role",role);
        control.setEnabled(false);control.setText("Updating access…");
        functions.getHttpsCallable("setStaffAccess").call(data).addOnCompleteListener(task->{
            control.setEnabled(true);
            control.setText(role==null?"REMOVE STAFF ACCESS":"Assign "+role.toUpperCase()+" role");
            if(!task.isSuccessful()){toast("Staff access update failed: "+message(task.getException()));return;}
            toast(role==null?"Staff access removed.":"Staff role assigned. The staff member must sign in again.");
            loadStaffList();
        });
    }

    private void loadStaffList() {
        if(!"super_admin".equals(staffRole)){toast("Permission denied.");return;}
        functions.getHttpsCallable("listStaffAccess").call().addOnCompleteListener(task->{
            if(!task.isSuccessful()){panel("STAFF LIST UNAVAILABLE",message(task.getException()));return;}
            Object raw=((Map<?,?>)task.getResult().getData()).get("staff");
            if(!(raw instanceof List)||((List<?>)raw).isEmpty()){panel("NO STAFF RECORDS","No staff access records were returned.");return;}
            for(Object item:(List<?>)raw) {
                if(!(item instanceof Map))continue;
                Map<?,?> person=(Map<?,?>)item;
                panel("STAFF MEMBER", "Email: "+str(person.get("email"))
                    +"\\nRole: "+str(person.get("role"))
                    +"\\nUID: "+str(person.get("uid"))
                    +"\\nStatus: "+(Boolean.TRUE.equals(person.get("active"))?"Active":"Inactive"));
            }
        });
    }

    private void loadServiceQueue() {
        if(auth.getCurrentUser()==null){showSignIn();return;}
        start("VTU Service Requests");
        panel("STAFF ROLE",staffRole+" • Test-mode requests only");
        TextView loading=label("Loading service requests…",14,Color.WHITE,false);content.addView(loading);
        functions.getHttpsCallable("listAdminServiceRequests").call().addOnCompleteListener(task->{
            content.removeView(loading);
            if(!task.isSuccessful()){panel("REQUESTS UNAVAILABLE",message(task.getException()));return;}
            Object raw=((Map<?,?>)task.getResult().getData()).get("requests");
            if(!(raw instanceof List)||((List<?>)raw).isEmpty()){
                panel("NO REQUESTS","There are no VTU service requests to display.");
            } else {
                for(Object item:(List<?>)raw) {
                    if(!(item instanceof Map))continue;
                    Map<?,?> request=(Map<?,?>)item;
                    String uid=str(request.get("uid")),id=str(request.get("requestId"));
                    String status=str(request.get("status"));
                    String details="Service: "+str(request.get("service"))
                        +"\\nRecipient: "+str(request.get("recipient"))
                        +"\\nAmount: ₦"+str(request.get("amount"))
                        +"\\nNetwork: "+str(request.get("network"))
                        +"\\nProvider: "+str(request.get("provider"))
                        +"\\nMeter type: "+str(request.get("meterType"))
                        +"\\nStatus: "+status
                        +"\\nReference: "+id
                        +"\\nSubmitted: "+str(request.get("createdAt"));
                    panel("SERVICE REQUEST",details);
                    if("operations".equals(staffRole)||"admin".equals(staffRole)||"super_admin".equals(staffRole)) {
                        Button processing=button("Mark processing");content.addView(processing);
                        processing.setOnClickListener(v->updateServiceStatus(uid,id,"processing",processing));
                        Button completed=button("Mark completed");content.addView(completed);
                        completed.setOnClickListener(v->updateServiceStatus(uid,id,"completed",completed));
                        Button failed=button("Mark failed");content.addView(failed);
                        failed.setOnClickListener(v->updateServiceStatus(uid,id,"failed",failed));
                        Button cancelled=button("Cancel request");content.addView(cancelled);
                        cancelled.setOnClickListener(v->updateServiceStatus(uid,id,"cancelled",cancelled));
                    }
                }
            }
            Button refresh=button("Refresh service requests");content.addView(refresh);
            refresh.setOnClickListener(v->loadServiceQueue());
            Button support=button("Open customer support inbox");content.addView(support);
            support.setOnClickListener(v->loadSupportQueue());
        });
    }

    private void updateServiceStatus(String uid,String requestId,String status,Button control) {
        if(!("operations".equals(staffRole)||"admin".equals(staffRole)||"super_admin".equals(staffRole))) {
            toast("Your staff role cannot update service requests.");return;
        }
        Map<String,Object> data=new HashMap<>();
        data.put("uid",uid);data.put("requestId",requestId);data.put("status",status);
        data.put("note","Updated by authorized staff in the admin app. This does not execute a live provider transaction.");
        control.setEnabled(false);control.setText("Updating…");
        functions.getHttpsCallable("updateAdminServiceRequestStatus").call(data).addOnCompleteListener(task->{
            if(!task.isSuccessful()){
                control.setEnabled(true);control.setText("Mark "+status);
                toast("Status update failed: "+message(task.getException()));return;
            }
            toast("Request status updated to "+status+". No live VTU transaction was executed.");
            loadServiceQueue();
        });
    }

    private void loadSupportQueue() {
        if(auth.getCurrentUser()==null){showSignIn();return;}
        start("Customer Support Queue");panel("STAFF ROLE",staffRole+" • Secure server-authorized access");
        TextView loading=label("Loading support requests…",14,Color.WHITE,false);content.addView(loading);
        functions.getHttpsCallable("listAdminSupportRequests").call().addOnCompleteListener(task->{
            content.removeView(loading);
            if(!task.isSuccessful()){panel("QUEUE UNAVAILABLE",message(task.getException()));return;}
            Object raw=((Map<?,?>)task.getResult().getData()).get("requests");
            if(!(raw instanceof List)||((List<?>)raw).isEmpty()){panel("QUEUE CLEAR","There are no customer support requests.");return;}
            for(Object item:(List<?>)raw) {
                if(!(item instanceof Map))continue;
                Map<?,?> request=(Map<?,?>)item;
                String uid=str(request.get("uid")),id=str(request.get("requestId"));
                String status=str(request.get("status"));
                String details="Category: "+str(request.get("category"))+"\nCustomer: "+str(request.get("email"))
                    +"\nSubject: "+str(request.get("subject"))+"\nMessage: "+str(request.get("message"))
                    +"\nStatus: "+status+"\nReference: "+id;
                panel("CUSTOMER SUPPORT REQUEST",details);
                if("support".equals(staffRole)||"admin".equals(staffRole)||"super_admin".equals(staffRole)) {
                    EditText reply=field("Write reply (2–2,000 characters)",true);
                    Button send=button("Send reply");content.addView(send);
                    send.setOnClickListener(v->sendReply(uid,id,reply,send));
                }
            }
            Button back=button("Refresh queue");content.addView(back);back.setOnClickListener(v->loadSupportQueue());
        });
    }

    private void sendReply(String uid,String requestId,EditText input,Button send) {
        String response=input.getText().toString().trim();
        if(response.length()<2||response.length()>2000){toast("Reply must be 2–2,000 characters.");return;}
        Map<String,Object> data=new HashMap<>();data.put("uid",uid);data.put("requestId",requestId);data.put("response",response);
        send.setEnabled(false);send.setText("Sending…");
        functions.getHttpsCallable("replyAdminSupportRequest").call(data).addOnCompleteListener(task->{
            if(!task.isSuccessful()){send.setEnabled(true);send.setText("Send reply");toast("Reply failed: "+message(task.getException()));return;}
            toast("Reply sent to customer.");loadSupportQueue();
        });
    }
    private String str(Object value){return value==null?"—":String.valueOf(value);}
    private String message(Exception e){return e==null?"Unknown error":e.getMessage()==null?e.toString():e.getMessage();}
    private void toast(String value){Toast.makeText(this,value,Toast.LENGTH_LONG).show();}
}
