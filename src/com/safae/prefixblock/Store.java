package com.safae.prefixblock;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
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
    private static final String K_BUSINESSES = "businesses";
    private static final String K_LEARNED = "learned";
    private static final String K_LEARN = "learn_numbers";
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

    // ---- blocked businesses (keywords) ----
    public List<String> getBusinesses() {
        List<String> out = new ArrayList<String>();
        for (String line : sp.getString(K_BUSINESSES, "").split("\n")) {
            if (line.trim().length() > 0) out.add(line.trim());
        }
        return out;
    }

    /** Adds a business name/keyword. Returns it, or null if too short or already present. */
    public synchronized String addBusiness(String raw) {
        String name = raw == null ? "" : raw.trim().replace('\n', ' ');
        String key = Rules.compact(name);
        if (key.length() < Rules.MIN_KEYWORD) return null;
        List<String> list = getBusinesses();
        for (String b : list) if (Rules.compact(b).equals(key)) return null;
        list.add(name);
        sp.edit().putString(K_BUSINESSES, Rules.join(list)).commit();
        return name;
    }

    public synchronized void removeBusiness(String name) {
        List<String> list = getBusinesses();
        list.remove(name);
        sp.edit().putString(K_BUSINESSES, Rules.join(list)).commit();
    }

    public boolean learnNumbers() { return sp.getBoolean(K_LEARN, true); }
    public void setLearnNumbers(boolean v) { sp.edit().putBoolean(K_LEARN, v).apply(); }

    // ---- numbers learned from blocked businesses' messages ----
    /** Each entry: {last 9 digits, number as written, business}. */
    public List<String[]> getLearned() {
        List<String[]> out = new ArrayList<String[]>();
        for (String line : sp.getString(K_LEARNED, "").split("\n")) {
            String[] p = line.split("\\|", -1);
            if (p.length == 3 && p[0].length() > 0) out.add(p);
        }
        return out;
    }

    public List<String> getLearnedKeys() {
        List<String> keys = new ArrayList<String>();
        for (String[] e : getLearned()) keys.add(e[0]);
        return keys;
    }

    /** Returns the business a learned number came from, or null. */
    public String learnedBusiness(String key) {
        for (String[] e : getLearned()) if (e[0].equals(key)) return e[2];
        return null;
    }

    /** Remembers a number; returns false if it is too short or already known. */
    public synchronized boolean addLearned(String number, String business) {
        String key = Rules.suffixKey(number);
        if (key == null || getLearnedKeys().contains(key)) return false;
        String clean = number.replace('|', ' ').replace('\n', ' ').trim();
        String biz = business.replace('|', ' ').replace('\n', ' ').trim();
        String old = sp.getString(K_LEARNED, "");
        String line = key + "|" + clean + "|" + biz;
        sp.edit().putString(K_LEARNED, old.length() == 0 ? line : old + "\n" + line).commit();
        return true;
    }

    public synchronized void removeLearned(String key) {
        StringBuilder sb = new StringBuilder();
        for (String[] e : getLearned()) {
            if (e[0].equals(key)) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(e[0]).append('|').append(e[1]).append('|').append(e[2]);
        }
        sp.edit().putString(K_LEARNED, sb.toString()).commit();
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
