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

    /**
     * Returns the matching exact number, or null. Two numbers also match when their last
     * 9 digits are equal, so 0522647171 typed with the Swiss country code still matches
     * +212522647171 (the national part is what counts).
     */
    public static String matchExact(String number, List<String> numbers, String countryCode) {
        String n = normalize(number, countryCode);
        if (n.length() == 0) return null;
        String key = suffixKey(n);
        for (String x : numbers) {
            if (n.equals(x)) return x;
            if (key != null && key.equals(suffixKey(x))) return x;
        }
        return null;
    }

    // ---------------- business filter ----------------

    /** Number of trailing digits used to recognise a number whatever its country prefix. */
    public static final int KEY_DIGITS = 9;

    /** Last 9 digits of a number, or null if it has fewer than 9 digits. */
    public static String suffixKey(String number) {
        String d = digitsOnly(number);
        if (d.length() < KEY_DIGITS) return null;
        return d.substring(d.length() - KEY_DIGITS);
    }

    /** Lower-case, accents removed, only letters and digits kept: "Épil Tech!" -> "epiltech". */
    public static String compact(String s) {
        if (s == null) return "";
        String t = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) sb.append(c);
        }
        return sb.toString();
    }

    /** Minimum length of a business keyword, to avoid hiding messages by accident. */
    public static final int MIN_KEYWORD = 3;

    /** Returns the first business keyword found in the text (ignoring case, accents, spaces), or null. */
    public static String matchBusiness(String text, List<String> businesses) {
        String hay = compact(text);
        if (hay.length() == 0) return null;
        for (String b : businesses) {
            String k = compact(b);
            if (k.length() >= MIN_KEYWORD && hay.contains(k)) return b;
        }
        return null;
    }

    private static final java.util.regex.Pattern PHONE =
            java.util.regex.Pattern.compile("\\+?\\d[\\d .\\-()]{6,}\\d");

    /** Phone numbers (9 to 15 digits) written in a text, as found (e.g. "0522647171", "+41 79 123 45 67"). */
    public static List<String> extractNumbers(String text) {
        List<String> out = new ArrayList<String>();
        if (text == null) return out;
        java.util.regex.Matcher m = PHONE.matcher(text);
        while (m.find()) {
            String raw = m.group();
            int digits = digitsOnly(raw).length();
            if (digits >= 9 && digits <= 15 && !out.contains(raw.trim())) out.add(raw.trim());
        }
        return out;
    }

    /** Returns the matching learned key (last 9 digits), or null. */
    public static String matchLearned(String number, List<String> keys) {
        String k = suffixKey(number);
        if (k == null) return null;
        return keys.contains(k) ? k : null;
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
