package com.safae.prefixblock;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private static final String ROLE = "android.app.role.CALL_SCREENING";
    private static final int REQ_ROLE = 1;

    private Store store;
    private TextView status;
    private Button activate;
    private LinearLayout prefixList, numberList;
    private TextView log;
    private TextView countryHint;
    private TextView filterStatus;
    private Button filterAccess;
    private LinearLayout businessList, learnedList;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        root.addView(text("Call Blocker", 24, true));
        root.addView(text("Rejects matching calls before your phone rings. Changes are saved automatically.", 14, false));
        root.addView(space(16));

        // Activation status
        status = text("", 16, true);
        status.setPadding(dp(14), dp(12), dp(14), dp(12));
        root.addView(status);
        activate = new Button(this);
        activate.setText("Activate blocking");
        activate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { requestRole(); }
        });
        root.addView(activate);
        root.addView(space(8));

        // Toggles (saved instantly)
        CheckBox enabled = checkbox("Blocking on", store.isEnabled());
        enabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton c, boolean v) { store.setEnabled(v); }
        });
        root.addView(enabled);
        CheckBox hidden = checkbox("Also block hidden / private numbers", store.blockHidden());
        hidden.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton c, boolean v) { store.setBlockHidden(v); }
        });
        root.addView(hidden);
        CheckBox callLog = checkbox("Show blocked calls in the phone's call log", store.showInCallLog());
        callLog.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton c, boolean v) { store.setShowInCallLog(v); }
        });
        root.addView(callLog);
        root.addView(space(12));

        // Country code for local numbers
        root.addView(text("My country code (for numbers typed without +)", 15, true));
        LinearLayout ccRow = new LinearLayout(this);
        ccRow.setOrientation(LinearLayout.HORIZONTAL);
        ccRow.setGravity(Gravity.CENTER_VERTICAL);
        ccRow.addView(text("+", 18, true));
        final EditText cc = new EditText(this);
        cc.setInputType(InputType.TYPE_CLASS_NUMBER);
        cc.setSingleLine(true);
        cc.setText(store.getCountryCode());
        cc.setImeOptions(EditorInfo.IME_ACTION_DONE);
        ccRow.addView(cc, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button ccSave = new Button(this);
        ccSave.setText("Set");
        ccRow.addView(ccSave);
        final Runnable saveCc = new Runnable() {
            public void run() {
                if (store.setCountryCode(cc.getText().toString())) {
                    cc.setText(store.getCountryCode());
                    Toast.makeText(MainActivity.this, "Country code set to +" + store.getCountryCode(), Toast.LENGTH_SHORT).show();
                    hideKeyboard(cc);
                    refresh();
                } else {
                    Toast.makeText(MainActivity.this, "Enter digits only, e.g. 41 or 212", Toast.LENGTH_SHORT).show();
                }
            }
        };
        ccSave.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveCc.run(); }
        });
        cc.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) { saveCc.run(); return true; }
        });
        root.addView(ccRow);
        countryHint = text("", 13, false);
        root.addView(countryHint);
        root.addView(space(20));

        // Blocked businesses (SMS / WhatsApp filter)
        root.addView(text("Blocked businesses", 18, true));
        root.addView(text("SMS and WhatsApp messages that mention one of these names are hidden as soon as they arrive. "
                + "Phone numbers written in them are blocked for calls.", 13, false));
        filterStatus = text("", 15, true);
        filterStatus.setPadding(dp(14), dp(10), dp(14), dp(10));
        root.addView(filterStatus);
        filterAccess = new Button(this);
        filterAccess.setText("Allow notification access");
        filterAccess.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openNotificationAccess(); }
        });
        root.addView(filterAccess);
        root.addView(addBusinessRow());
        businessList = new LinearLayout(this);
        businessList.setOrientation(LinearLayout.VERTICAL);
        root.addView(businessList);
        CheckBox learn = checkbox("Block calls from numbers found in their messages", store.learnNumbers());
        learn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton c, boolean v) { store.setLearnNumbers(v); }
        });
        root.addView(learn);
        root.addView(text("Numbers learned from blocked businesses", 15, true));
        learnedList = new LinearLayout(this);
        learnedList.setOrientation(LinearLayout.VERTICAL);
        root.addView(learnedList);
        root.addView(space(20));

        // Prefix rules
        root.addView(text("Block numbers starting with", 18, true));
        root.addView(addRow(true, "e.g. +49"));
        prefixList = new LinearLayout(this);
        prefixList.setOrientation(LinearLayout.VERTICAL);
        root.addView(prefixList);
        root.addView(space(20));

        // Exact numbers
        root.addView(text("Block specific numbers", 18, true));
        root.addView(addRow(false, "e.g. +4915112345678"));
        numberList = new LinearLayout(this);
        numberList.setOrientation(LinearLayout.VERTICAL);
        root.addView(numberList);
        root.addView(space(24));

        // Log
        root.addView(text("Blocked calls", 18, true));
        log = text("", 14, false);
        log.setTypeface(Typeface.MONOSPACE);
        root.addView(log);
        Button clear = new Button(this);
        clear.setText("Clear list");
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { store.clearLog(); refresh(); }
        });
        root.addView(clear);
        root.addView(space(24));

        root.addView(text("Note: numbers saved in your contacts are never blocked (Android rule). "
                + "To make blocked callers hear \"number not available\" instead of your voicemail, "
                + "turn off voicemail / call forwarding (dial ##002#).", 13, false));

        setContentView(scroll);
    }

    /** An input field + "Add" button. */
    private LinearLayout addRow(final boolean prefix, String hint) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_PHONE);
        input.setSingleLine(true);
        input.setHint(hint);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        row.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button add = new Button(this);
        add.setText("Add");
        row.addView(add);

        final Runnable doAdd = new Runnable() {
            public void run() {
                String raw = input.getText().toString();
                if (raw.trim().length() == 0) return;
                String n = store.add(prefix, raw);
                if (n == null) {
                    Toast.makeText(MainActivity.this, "Already in the list or not a valid number", Toast.LENGTH_SHORT).show();
                } else {
                    input.setText("");
                    Toast.makeText(MainActivity.this, "Added " + n, Toast.LENGTH_SHORT).show();
                    hideKeyboard(input);
                }
                refresh();
            }
        };
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { doAdd.run(); }
        });
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) {
                doAdd.run();
                return true;
            }
        });
        return row;
    }

    /** Text input + "Add" for business names (normal keyboard, not the phone keypad). */
    private LinearLayout addBusinessRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setSingleLine(true);
        input.setHint("e.g. Epiltech");
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        row.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button add = new Button(this);
        add.setText("Add");
        row.addView(add);
        final Runnable doAdd = new Runnable() {
            public void run() {
                String raw = input.getText().toString();
                if (raw.trim().length() == 0) return;
                String b = store.addBusiness(raw);
                if (b == null) {
                    Toast.makeText(MainActivity.this, "Already in the list, or shorter than 3 letters", Toast.LENGTH_SHORT).show();
                } else {
                    input.setText("");
                    Toast.makeText(MainActivity.this, "Blocking messages from " + b, Toast.LENGTH_SHORT).show();
                    hideKeyboard(input);
                }
                refresh();
            }
        };
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { doAdd.run(); }
        });
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) { doAdd.run(); return true; }
        });
        return row;
    }

    private void fillBusinesses() {
        businessList.removeAllViews();
        List<String> items = store.getBusinesses();
        if (items.isEmpty()) {
            TextView t = text("No businesses yet.", 14, false);
            t.setAlpha(0.6f);
            businessList.addView(t);
        }
        for (final String b : items) {
            businessList.addView(listRow(b, new Runnable() {
                public void run() { store.removeBusiness(b); }
            }));
        }
        learnedList.removeAllViews();
        List<String[]> learned = store.getLearned();
        if (learned.isEmpty()) {
            TextView t = text("None yet.", 14, false);
            t.setAlpha(0.6f);
            learnedList.addView(t);
        }
        for (final String[] e : learned) {
            learnedList.addView(listRow(e[1] + "  (" + e[2] + ")", new Runnable() {
                public void run() { store.removeLearned(e[0]); }
            }));
        }
    }

    private LinearLayout listRow(final String label, final Runnable onRemove) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = text(label, 16, false);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button del = new Button(this);
        del.setText("Remove");
        del.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onRemove.run();
                Toast.makeText(MainActivity.this, "Removed", Toast.LENGTH_SHORT).show();
                refresh();
            }
        });
        row.addView(del);
        return row;
    }

    private boolean filterAllowed() {
        try {
            String flat = android.provider.Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            return flat != null && flat.contains(getPackageName() + "/");
        } catch (Throwable t) {
            return false;
        }
    }

    private void openNotificationAccess() {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (Throwable t) {
            Toast.makeText(this, "Open Settings > Notifications > Advanced settings > Notification access", Toast.LENGTH_LONG).show();
        }
    }

    private void fillList(LinearLayout container, final boolean prefix, List<String> items, String empty) {
        container.removeAllViews();
        if (items.isEmpty()) {
            TextView t = text(empty, 14, false);
            t.setAlpha(0.6f);
            container.addView(t);
            return;
        }
        for (final String item : items) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView t = text((prefix ? item + "…" : item), 17, false);
            t.setTypeface(Typeface.MONOSPACE);
            row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button del = new Button(this);
            del.setText("Remove");
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    store.remove(prefix, item);
                    Toast.makeText(MainActivity.this, "Removed " + item, Toast.LENGTH_SHORT).show();
                    refresh();
                }
            });
            row.addView(del);
            container.addView(row);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        refresh();
    }

    private void requestRole() {
        try {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(ROLE)) {
                startActivityForResult(rm.createRequestRoleIntent(ROLE), REQ_ROLE);
                return;
            }
        } catch (Throwable ignored) { }
        try {
            startActivity(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"));
        } catch (Throwable t) {
            Toast.makeText(this, "Open Settings > Apps > Default apps > Caller ID & spam app", Toast.LENGTH_LONG).show();
        }
    }

    private boolean roleHeld() {
        try {
            RoleManager rm = getSystemService(RoleManager.class);
            return rm != null && rm.isRoleHeld(ROLE);
        } catch (Throwable t) {
            return false;
        }
    }

    private void refresh() {
        boolean active = roleHeld();
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        if (active) {
            status.setText("✓ Active: calls are screened before ringing");
            bg.setColor(Color.parseColor("#1E7A3C"));
            activate.setVisibility(View.GONE);
        } else {
            status.setText("✗ Not active: tap the button below and choose this app");
            bg.setColor(Color.parseColor("#B3261E"));
            activate.setVisibility(View.VISIBLE);
        }
        status.setTextColor(Color.WHITE);
        status.setBackground(bg);

        boolean allowed = filterAllowed();
        GradientDrawable fbg = new GradientDrawable();
        fbg.setCornerRadius(dp(10));
        if (allowed) {
            filterStatus.setText("✓ Message filter on");
            fbg.setColor(Color.parseColor("#1E7A3C"));
            filterAccess.setVisibility(View.GONE);
        } else {
            filterStatus.setText("✗ Message filter off: allow notification access for Call Blocker");
            fbg.setColor(Color.parseColor("#B3261E"));
            filterAccess.setVisibility(View.VISIBLE);
        }
        filterStatus.setTextColor(Color.WHITE);
        filterStatus.setBackground(fbg);
        fillBusinesses();

        fillList(prefixList, true, store.getPrefixes(), "No prefixes yet.");
        fillList(numberList, false, store.getNumbers(), "No numbers yet.");

        String c = store.getCountryCode();
        countryHint.setText("Numbers starting with a single 0 are read as +" + c + " (e.g. 0"
                + ("41".equals(c) ? "79… → +4179…" : "6… → +" + c + "6…") + "). 00 is read as +.");

        String l = store.getLog();
        log.setText(l.length() == 0 ? "No calls blocked yet." : l);
    }

    private void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    private CheckBox checkbox(String label, boolean checked) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setChecked(checked);
        return c;
    }

    private TextView text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private View space(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h)));
        return v;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
