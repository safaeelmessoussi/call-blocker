package com.safae.prefixblock;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;

/** Settings, block rules and the blocked-calls log. Every change is saved immediately. */
public final class Store {
    private static final String PREFS = "prefixblock";
    private static final String K_ENABLED = "enabled";
    private static final String K_PREFIXES = "prefixes";
    private static final String K_NUMBERS = "numbers";
    private static final String K_HIDDEN = "block_hidden";
    private static final String K_CALLLOG = "show_in_call_log";
    private static final String K_LOG = "log";
    private static final String K_CC = "country_code";
    private static final int MAX_LOG = 100;

    private final SharedPreferences sp;
    private final Context ctx;

    public Store(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        sp = this.ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---- country code for local numbers (0...) ----
    /** Saved value, or the SIM's country, or +212. Digits only, e.g. "41". */
    public String getCountryCode() {
        String saved = sp.getString(K_CC, null);
        if (saved != null && Rules.digitsOnly(saved).length() > 0) return Rules.digitsOnly(saved);
        try {
            android.telephony.TelephonyManager tm =
                    (android.telephony.TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
            String cc = tm == null ? null : Rules.countryCodeForIso(tm.getSimCountryIso());
            if (cc != null) return cc;
        } catch (Throwable ignored) { }
        return Rules.DEFAULT_COUNTRY_CODE;
    }

    /** Returns false if the value has no digits. */
    public boolean setCountryCode(String raw) {
        String d = Rules.digitsOnly(raw);
        if (d.length() == 0 || d.length() > 4) return false;
        sp.edit().putString(K_CC, d).apply();
        return true;
    }

    // ---- toggles ----
    public boolean isEnabled() { return sp.getBoolean(K_ENABLED, true); }
    public void setEnabled(boolean v) { sp.edit().putBoolean(K_ENABLED, v).apply(); }
    public boolean blockHidden() { return sp.getBoolean(K_HIDDEN, false); }
    public void setBlockHidden(boolean v) { sp.edit().putBoolean(K_HIDDEN, v).apply(); }
    public boolean showInCallLog() { return sp.getBoolean(K_CALLLOG, false); }
    public void setShowInCallLog(boolean v) { sp.edit().putBoolean(K_CALLLOG, v).apply(); }

    // ---- rules ----
    public List<String> getPrefixes() { return Rules.parseList(sp.getString(K_PREFIXES, "+49")); }
    public List<String> getNumbers() { return Rules.parseList(sp.getString(K_NUMBERS, "")); }

    /** Adds an entry. Returns the normalised value, or null if it was empty / already present. */
    public synchronized String add(boolean prefix, String raw) {
        String n = Rules.normalize(raw, getCountryCode());
        if (n.length() == 0) return null;
        List<String> list = prefix ? getPrefixes() : getNumbers();
        if (list.contains(n)) return null;
        list.add(n);
        sp.edit().putString(prefix ? K_PREFIXES : K_NUMBERS, Rules.join(list)).commit();
        return n;
    }

    public synchronized void remove(boolean prefix, String value) {
        List<String> list = prefix ? getPrefixes() : getNumbers();
        list.remove(value);
        sp.edit().putString(prefix ? K_PREFIXES : K_NUMBERS, Rules.join(list)).commit();
    }

    // ---- log ----
    public synchronized void addLog(String line) {
        String old = sp.getString(K_LOG, "");
        String all = old.length() == 0 ? line : line + "\n" + old;
        String[] lines = all.split("\n");
        if (lines.length > MAX_LOG) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < MAX_LOG; i++) {
                if (i > 0) sb.append('\n');
                sb.append(lines[i]);
            }
            all = sb.toString();
        }
        sp.edit().putString(K_LOG, all).apply();
    }

    public String getLog() { return sp.getString(K_LOG, ""); }
    public void clearLog() { sp.edit().putString(K_LOG, "").apply(); }
}
