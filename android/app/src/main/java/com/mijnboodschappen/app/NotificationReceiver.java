package com.mijnboodschappen.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class NotificationReceiver extends BroadcastReceiver {
    public static final String ACTION_WEEKLY_REMINDER =
            "com.mijnboodschappen.app.WEEKLY_SHOPPING_REMINDER";
    public static final String ACTION_PANTRY_ALERT =
            "com.mijnboodschappen.app.PANTRY_ALERT";
    public static final String ACTION_DEAL_ALERT =
            "com.mijnboodschappen.app.DEAL_ALERT";
    public static final String EXTRA_ALERT = "alert";

    // Extra's waarmee een tik op de melding (of een knop) de app opent.
    public static final String EXTRA_ACTION = "mbAction";
    public static final String EXTRA_IDS = "mbIds";
    public static final String EXTRA_NOTIFICATION_ID = "mbNid";

    private static final String CHANNEL_ID = "shopping_reminders";
    static final String PANTRY_CHANNEL_ID = "pantry_alerts";
    static final String DEAL_CHANNEL_ID = "deal_alerts";

    /** Statusbalk-icoon; valt terug op het app-icoon als ic_notification ontbreekt. */
    static int smallIcon(Context context) {
        int id = context.getResources().getIdentifier("ic_notification", "drawable", context.getPackageName());
        return id != 0 ? id : context.getApplicationInfo().icon;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        String action = intent == null ? null : intent.getAction();
        if (ACTION_DEAL_ALERT.equals(action)) {
            showDealAlert(context, intent.getStringExtra(EXTRA_ALERT));
            return;
        }
        if (ACTION_PANTRY_ALERT.equals(action)) {
            showPantryAlert(context, intent.getStringExtra(EXTRA_ALERT));
            return;
        }
        showWeeklyReminder(context);
    }

    private void showWeeklyReminder(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    Lang.t(context, "Boodschappenherinneringen", "Shopping reminders"),
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(Lang.t(context, "Wekelijkse herinnering om je boodschappenlijst te bekijken.", "Weekly reminder to check your shopping list."));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        Intent launchIntent = context.getPackageManager()
                .getLaunchIntentForPackage(context.getPackageName());
        PendingIntent contentIntent = null;
        if (launchIntent != null) {
            launchIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            contentIntent = PendingIntent.getActivity(
                    context, 3001, launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
        }

        android.app.Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new android.app.Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new android.app.Notification.Builder(context)
                    .setPriority(android.app.Notification.PRIORITY_HIGH);
        }
        builder.setSmallIcon(smallIcon(context))
                .setContentTitle(Lang.t(context, "Tijd voor je boodschappen", "Time for your groceries"))
                .setContentText(Lang.t(context, "Bekijk je boodschappenlijst en werk deze bij.", "Check your shopping list and update it."))
                .setAutoCancel(true);
        if (contentIntent != null) builder.setContentIntent(contentIntent);

        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(4101, builder.build());
    }

    private static PendingIntent openAppIntent(Context context, String action, String ids, int notificationId, int requestCode) {
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra(EXTRA_ACTION, action);
        open.putExtra(EXTRA_IDS, ids == null ? "" : ids);
        open.putExtra(EXTRA_NOTIFICATION_ID, notificationId);
        return PendingIntent.getActivity(
                context, requestCode, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private void showPantryAlert(Context context, String json) {
        JSONObject alert;
        try {
            alert = new JSONObject(json == null ? "{}" : json);
        } catch (Exception e) {
            return;
        }
        String title = alert.optString("title", Lang.t(context, "Voorraad", "Pantry"));
        String text = alert.optString("text", "");
        String ids = alert.optString("ids", "");
        int notificationId = 6000 + (alert.optInt("nid", 0) & 0xfff);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    PANTRY_CHANNEL_ID,
                    Lang.t(context, "Voorraad", "Pantry"),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription(Lang.t(context, "Meldingen over producten die bijna over de datum of bijna op zijn.", "Notifications about products that are almost expired or almost gone."));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        android.app.Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new android.app.Notification.Builder(context, PANTRY_CHANNEL_ID);
        } else {
            builder = new android.app.Notification.Builder(context);
        }
        builder.setSmallIcon(smallIcon(context))
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new android.app.Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "open", ids, notificationId, notificationId * 10));

        JSONArray actions = alert.optJSONArray("actions");
        if (actions != null) {
            for (int i = 0; i < actions.length() && i < 3; i++) {
                JSONObject a = actions.optJSONObject(i);
                if (a == null) continue;
                String key = a.optString("a", "open");
                String label = a.optString("label", Lang.t(context, "Openen", "Open"));
                PendingIntent pi = openAppIntent(context, key, ids, notificationId, notificationId * 10 + i + 1);
                builder.addAction(new android.app.Notification.Action.Builder(
                        smallIcon(context), label, pi).build());
            }
        }

        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(notificationId, builder.build());
    }

    /** Update 2: "3 van je vaste producten zijn in de aanbieding". Een tik opent Overzicht bij de kaart. */
    private void showDealAlert(Context context, String json) {
        JSONObject alert;
        try {
            alert = new JSONObject(json == null ? "{}" : json);
        } catch (Exception e) {
            return;
        }
        AlertScheduler.prefs(context).edit().remove(AlertScheduler.KEY_DEAL).apply();
        String title = alert.optString("title", Lang.t(context, "Je vaste producten zijn in de aanbieding", "Your regular products are on sale"));
        String text = alert.optString("text", "");
        int notificationId = 4201;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    DEAL_CHANNEL_ID,
                    Lang.t(context, "Aanbiedingen", "Deals"),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription(Lang.t(context, "Eén melding per week als je vaste producten in de aanbieding zijn.", "One notification a week when your regular products are on sale."));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
        android.app.Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new android.app.Notification.Builder(context, DEAL_CHANNEL_ID);
        } else {
            builder = new android.app.Notification.Builder(context);
        }
        builder.setSmallIcon(smallIcon(context))
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new android.app.Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "deals", "", notificationId, 42010));
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(notificationId, builder.build());
    }
}
