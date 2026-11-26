package com.safae.prefixblock;

import android.app.Notification;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Silent filter for SMS and WhatsApp. Android does not let a normal app stop an SMS or a
 * WhatsApp message from arriving, but with "notification access" it can remove the
 * notification as soon as it appears. When a notification from a messaging app mentions a
 * blocked business (e.g. "Epiltech"), this service removes it, logs it, and remembers any
 * phone number in it so that calls from that number are rejected by BlockerService.
 */
public class FilterService extends NotificationListenerService {

    private static final String[] SMS_APPS = {
        "com.samsung.android.messaging", "com.google.android.apps.messaging",
        "com.android.mms", "com.android.messaging"
    };
    private static final String[] WHATSAPP_APPS = { "com.whatsapp", "com.whatsapp.w4b" };

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            String app = appLabel(sbn.getPackageName());
            if (app == null) return;
            Notification n = sbn.getNotification();
            if (n == null || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

            Store store = new Store(this);
            if (!store.isEnabled()) return;
            List<String> businesses = store.getBusinesses();
            if (businesses.isEmpty()) return;

            String title = str(n.extras == null ? null : n.extras.getCharSequence(Notification.EXTRA_TITLE));
            String text = collectText(n);
            String business = Rules.matchBusiness(text, businesses);
            if (business == null) return;

            cancelNotification(sbn.getKey());
            removeEmptySummary(sbn);

            String time = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date());
            store.addLog(time + "   " + app + " hidden: " + (title.length() > 0 ? title : "?")
                    + "   (" + business + ")");

            if (store.learnNumbers()) {
                for (String num : Rules.extractNumbers(text)) {
                    if (store.addLearned(num, business)) {
                        store.addLog(time + "   calls from " + num + " now blocked   (" + business + ")");
                    }
                }
            }
        } catch (Throwable ignored) {
            // never interfere with notifications because of an error
        }
    }

    private static String appLabel(String pkg) {
        for (String p : SMS_APPS) if (p.equals(pkg)) return "SMS";
        for (String p : WHATSAPP_APPS) if (p.equals(pkg)) return "WhatsApp";
        return null;
    }

    /** Title, text and every message line of the notification, in one string. */
    private static String collectText(Notification n) {
        StringBuilder sb = new StringBuilder();
        Bundle e = n.extras;
        if (e != null) {
            append(sb, e.getCharSequence(Notification.EXTRA_TITLE));
            append(sb, e.getCharSequence(Notification.EXTRA_TITLE_BIG));
            append(sb, e.getCharSequence(Notification.EXTRA_TEXT));
            append(sb, e.getCharSequence(Notification.EXTRA_BIG_TEXT));
            append(sb, e.getCharSequence(Notification.EXTRA_SUB_TEXT));
            append(sb, e.getCharSequence("android.conversationTitle"));
            CharSequence[] lines = e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lines != null) for (CharSequence l : lines) append(sb, l);
            Parcelable[] msgs = e.getParcelableArray("android.messages"); // MessagingStyle
            if (msgs != null) {
                for (Parcelable p : msgs) {
                    if (p instanceof Bundle) {
                        append(sb, ((Bundle) p).getCharSequence("sender"));
                        append(sb, ((Bundle) p).getCharSequence("text"));
                    }
                }
            }
        }
        append(sb, n.tickerText);
        return sb.toString();
    }

    /** If the hidden message was the last one in its group, also remove the group's summary. */
    private void removeEmptySummary(StatusBarNotification hidden) {
        String group = hidden.getNotification().getGroup();
        if (group == null) return;
        StatusBarNotification[] active = getActiveNotifications();
        if (active == null) return;
        StatusBarNotification summary = null;
        for (StatusBarNotification s : active) {
            if (!s.getPackageName().equals(hidden.getPackageName())) continue;
            if (s.getKey().equals(hidden.getKey())) continue;
            if (!group.equals(s.getNotification().getGroup())) continue;
            if ((s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) summary = s;
            else return; // other messages remain in the group
        }
        if (summary != null) cancelNotification(summary.getKey());
    }

    private static void append(StringBuilder sb, CharSequence cs) {
        if (cs != null && cs.length() > 0) sb.append(cs).append('\n');
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }
}
