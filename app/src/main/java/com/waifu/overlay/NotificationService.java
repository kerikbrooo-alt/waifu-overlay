package com.waifu.overlay;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class NotificationService extends NotificationListenerService {
    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (pkg.equals("com.waifu.overlay") || pkg.contains("android")) return;

        Bundle extras = sbn.getNotification().extras;
        String title = extras.getString(Notification.EXTRA_TITLE, "");
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);

        if (text != null && FloatingService.getInstance() != null) {
            FloatingService.getInstance().askAi("Хозяину пришло уведомление от [" + pkg + "] с текстом: '" + text + "'. Прокомментируй это кратко и мило.");
        }
    }
}
