package it.volumi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/** Icona fissa nella barra di stato: la mantiene Android, senza alcun processo dell'app attivo. */
final class SilentIcon {
    private static final String CHANNEL = "silent";
    private static final int ID = 1;

    private SilentIcon() {}

    static void show(Context c, boolean on) {
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        if (!on) {
            manager.cancel(ID);
            return;
        }
        // Con importanza bassa Android nasconde l'icona: normale, ma senza suono ne' vibrazione.
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                c.getString(R.string.silent_channel), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setShowBadge(false);
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
        Intent open = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        manager.notify(ID, new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_silent)
                .setContentTitle(c.getString(R.string.silent_active))
                .setContentText(c.getString(R.string.silent_open))
                .setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .build());
    }
}
