package it.volumi;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView[] rows = new TextView[Volumes.Channel.values().length];
    private final LevelBar[] bars = new LevelBar[rows.length];
    private TextView vibrationRow;
    private Volumes volumes;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        volumes = new Volumes(this);
        LinearLayout details = findViewById(R.id.details);
        for (Volumes.Channel c : Volumes.Channel.values()) {
            rows[c.ordinal()] = label();
            bars[c.ordinal()] = new LevelBar(this, volumes.max(c));
            details.addView(new Row(this, c.icon, c.color, rows[c.ordinal()], bars[c.ordinal()]));
        }
        vibrationRow = label();
        details.addView(new Row(this, R.drawable.ic_vibration, R.color.vibration, vibrationRow));
        ((PullScrollView) findViewById(R.id.page)).onPull = this::refresh;
        findViewById(R.id.normal).setOnClickListener(v -> apply(Volumes.Profile.NORMAL));
        findViewById(R.id.silent).setOnClickListener(v -> apply(Volumes.Profile.SILENT));
        findViewById(R.id.config).setOnClickListener(
                v -> startActivityForResult(new Intent(this, ConfigActivity.class), 1));
    }

    private TextView label() {
        TextView row = new TextView(this);
        row.setTextSize(16);
        return row;
    }

    /** I valori si leggono solo all'apertura, al ritorno, trascinando giu' o premendo un profilo. */
    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Fuori dallo schermo l'app non fa nulla. */
    @Override protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        super.onPause();
    }

    /** Dopo "Salva" il profilo attivo viene riapplicato con i nuovi valori. */
    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (result == RESULT_OK && volumes.profile() != null) apply(volumes.profile());
    }

    private void apply(Volumes.Profile profile) {
        boolean ok = volumes.apply(profile);
        refresh();
        handler.postDelayed(this::refresh, 500); // Android puo' completare il cambio poco dopo
        if (!ok && !notifications().isNotificationPolicyAccessGranted()) {
            askAccess(R.string.dnd_needed,
                    new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        } else if (volumes.needsWriteSettings(profile)) {
            askAccess(R.string.write_needed, new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } else if (profile == Volumes.Profile.SILENT && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 2);
        }
    }

    private void askAccess(int message, Intent settings) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton(R.string.open_settings, (d, w) -> startActivity(settings))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private NotificationManager notifications() {
        return getSystemService(NotificationManager.class);
    }

    /** Il raggio del tratto si misura al centro della linea: quello esterno meno mezza cornice. */
    private static GradientDrawable ring(float width, float outerRadius, int color) {
        GradientDrawable ring = new GradientDrawable();
        ring.setStroke(Math.round(width), color);
        ring.setCornerRadius(outerRadius - width / 2);
        return ring;
    }

    /** Cornice del colore indicato, o nessuna cornice se match e' null. */
    private void frame(int button, int name, Logic.Match match) {
        View view = findViewById(button);
        if (match == null) {
            view.setForeground(null);
            view.setContentDescription(getString(name));
            return;
        }
        int color = match == Logic.Match.GREEN ? R.color.match_green
                : match == Logic.Match.YELLOW ? R.color.match_yellow : R.color.match_red;
        int text = match == Logic.Match.GREEN ? R.string.match_green
                : match == Logic.Match.YELLOW ? R.string.match_yellow : R.string.match_red;
        float dp = getResources().getDisplayMetrics().density;
        // Un filo bianco all'interno stacca il colore dal pulsante.
        view.setForeground(new LayerDrawable(new Drawable[] {
                ring(8 * dp, 20 * dp, Color.WHITE), ring(6 * dp, 20 * dp, getColor(color))}));
        view.setContentDescription(getString(text, getString(name)));
    }

    private void refresh() {
        Volumes.Profile closest = volumes.closest();
        Logic.Match match = Logic.match(volumes.distance(closest));
        boolean none = match == Logic.Match.RED;
        frame(R.id.normal, R.string.normal,
                none || closest == Volumes.Profile.NORMAL ? match : null);
        frame(R.id.silent, R.string.silent,
                none || closest == Volumes.Profile.SILENT ? match : null);
        SilentIcon.show(this, none ? volumes.ringerOff() : closest == Volumes.Profile.SILENT);
        ((TextView) findViewById(R.id.updated)).setText(getString(R.string.updated,
                DateFormat.getTimeInstance(DateFormat.MEDIUM).format(new Date())));

        // Le differenze si segnalano rispetto al profilo riconosciuto, altrimenti all'ultimo premuto.
        Volumes.Profile profile = none ? volumes.profile() : closest;

        for (Volumes.Channel c : Volumes.Channel.values()) {
            int now = volumes.current(c);
            String line = getString(c.label);
            if (profile != null) {
                if (volumes.linked(c)) line += " " + getString(R.string.linked);
                if (now != volumes.target(profile, c)) {
                    line = "⚠ " + line + " " + getString(R.string.changed);
                }
            }
            bars[c.ordinal()].setProgress(now);
            rows[c.ordinal()].setContentDescription(
                    line + ", " + getString(R.string.level, now, volumes.max(c)));
            rows[c.ordinal()].setText(line);
        }

        Boolean vibrating = volumes.vibrating();
        String line = getString(vibrating == null ? R.string.vibration_phone
                : vibrating ? R.string.vibration_on : R.string.vibration_off);
        if (profile != null && vibrating != null && vibrating != volumes.vibration(profile)) {
            line = "⚠ " + line + getString(
                    volumes.vibration(profile) ? R.string.wanted_on : R.string.wanted_off);
        }
        vibrationRow.setText(line);

        findViewById(R.id.warning).setVisibility(notifications().getCurrentInterruptionFilter()
                > NotificationManager.INTERRUPTION_FILTER_ALL ? View.VISIBLE : View.GONE);
    }
}
