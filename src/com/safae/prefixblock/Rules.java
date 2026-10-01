package com.safae.prefixblock;

import java.util.ArrayList;
import java.util.List;

/** Pure matching logic (no Android dependencies, so it can be unit-tested). */
public final class Rules {
    private Rules() {}

    /** Fallback country code for local numbers when the SIM country is unknown. */
    public static final String DEFAULT_COUNTRY_CODE = "212";

    /** Country calling code for a SIM country ISO code (e.g. "ch" -> "41"), or null. */
    public static String countryCodeForIso(String iso) {
        if (iso == null) return null;
        String[][] map = {
            {"ch", "41"}, {"ma", "212"}, {"fr", "33"}, {"de", "49"}, {"be", "32"}, {"es", "34"},
            {"it", "39"}, {"nl", "31"}, {"at", "43"}, {"gb", "44"}, {"pt", "351"}, {"lu", "352"},
            {"us", "1"}, {"ca", "1"}, {"dz", "213"}, {"tn", "216"}
        };
        String l = iso.trim().toLowerCase();
        for (String[] m : map) if (m[0].equals(l)) return m[1];
        return null;
    }

    /** Normalises using the default country code (+212). */
    public static String normalize(String raw) {
        return normalize(raw, DEFAULT_COUNTRY_CODE);
    }

    /**
     * Normalises a phone number or prefix to international form:
     * keeps digits and a leading '+', turns "00" into "+",
     * and turns a local "0..." into "+<countryCode>...".
     */
    public static String normalize(String raw, String countryCode) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
            else if (c == '+' && sb.length() == 0) sb.append(c);
        }
        String s = sb.toString();
        if (s.startsWith("00")) s = "+" + s.substring(2);
        else if (s.startsWith("0")) s = "+" + digitsOnly(countryCode) + s.substring(1);
        if (s.equals("+")) return "";
        return s;
    }

    public static String digitsOnly(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /** Parses a stored list (one entry per line, or separated by commas/semicolons). */
    public static List<String> parseList(String text) {
        List<String> out = new ArrayList<String>();
        if (text == null) return out;
        String[] parts = text.split("[\\n,;]");
        for (String p : parts) {
            String n = normalize(p);
            if (n.length() == 0) continue;
            if (!out.contains(n)) out.add(n);
        }
        return out;
    }

    /** Returns the matching prefix, or null. */
    public static String matchPrefix(String number, List<String> prefixes, String countryCode) {
        String n = normalize(number, countryCode);
        if (n.length() == 0) return null;
        for (String p : prefixes) {
            if (n.startsWith(p)) return p;
        }
        return null;
    }

    /** Returns the matching exact number, or null. */
    public static String matchExact(String number, List<String> numbers, String countryCode) {
        String n = normalize(number, countryCode);
        if (n.length() == 0) return null;
        for (String x : numbers) {
            if (n.equals(x)) return x;
        }
        return null;
    }

    public static String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (String s : items) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s);
        }
        return sb.toString();
    }
}
