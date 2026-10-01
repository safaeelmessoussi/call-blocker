package com.safae.prefixblock;

import java.util.ArrayList;
import java.util.List;

/** Pure matching logic (no Android dependencies, so it can be unit-tested). */
public final class Rules {
    private Rules() {}

    /** Country code used to turn local numbers (0612...) into international form (+212612...). */
    public static final String DEFAULT_COUNTRY_CODE = "212";

    /**
     * Normalises a phone number or prefix to international form:
     * keeps digits and a leading '+', turns "00" into "+",
     * and turns a local "0..." into "+212...".
     */
    public static String normalize(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
            else if (c == '+' && sb.length() == 0) sb.append(c);
        }
        String s = sb.toString();
        if (s.startsWith("00")) s = "+" + s.substring(2);
        else if (s.startsWith("0")) s = "+" + DEFAULT_COUNTRY_CODE + s.substring(1);
        if (s.equals("+")) return "";
        return s;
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
    public static String matchPrefix(String number, List<String> prefixes) {
        String n = normalize(number);
        if (n.length() == 0) return null;
        for (String p : prefixes) {
            if (n.startsWith(p)) return p;
        }
        return null;
    }

    /** Returns the matching exact number, or null. */
    public static String matchExact(String number, List<String> numbers) {
        String n = normalize(number);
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
