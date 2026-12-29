package it.volumi;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Volumi e vibrazione dei due profili: i cursori si muovono sui livelli reali del telefono. */
public class ConfigActivity extends Activity {
    private Volumes volumes;
    private Section normal, silent;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.config);
        volumes = new Volumes(this);
        normal = new Section(Volumes.Profile.NORMAL);
        silent = new Section(Volumes.Profile.SILENT);
        select(volumes.profile() == Volumes.Profile.SILENT ? silent : normal);

        findViewById(R.id.tab_normal).setOnClickListener(v -> select(normal));
        findViewById(R.id.tab_silent).setOnClickListener(v -> select(silent));
        findViewById(R.id.reset).setOnClickListener(
                v -> (normal.view.getVisibility() == View.VISIBLE ? normal : silent).reset());
        findViewById(R.id.phone_sound).setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS)));
        findViewById(R.id.save).setOnClickListener(v -> {
            normal.save();
            silent.save();
            setResult(RESULT_OK);
            finish();
        });
    }

    private void select(Section chosen) {
        normal.view.setVisibility(chosen == normal ? View.VISIBLE : View.GONE);
        silent.view.setVisibility(chosen == silent ? View.VISIBLE : View.GONE);
        findViewById(R.id.tab_normal).setSelected(chosen == normal);
        findViewById(R.id.tab_silent).setSelected(chosen == silent);
    }

    /** I cursori e l'interruttore di un profilo. */
    private final class Section {
        final LinearLayout view = new LinearLayout(ConfigActivity.this);
        private final Volumes.Profile profile;
        private final Switch vibration = new Switch(ConfigActivity.this);
        private final TextView note = new TextView(ConfigActivity.this);
        private final TextView[] labels = new TextView[Volumes.Channel.values().length];
        private final SeekBar[] bars = new SeekBar[labels.length];
        private final Row[] rows = new Row[labels.length];

        Section(Volumes.Profile profile) {
            this.profile = profile;
            view.setOrientation(LinearLayout.VERTICAL);

            vibration.setTextSize(16);
            // Disegno proprio: quello di alcuni telefoni non distingue acceso e spento.
            vibration.setThumbTintList(null);
            vibration.setTrackTintList(null);
            vibration.setThumbDrawable(getDrawable(R.drawable.switch_thumb));
            vibration.setTrackDrawable(getDrawable(R.drawable.switch_track));
            vibration.setSwitchMinWidth(Math.round(60 * getResources().getDisplayMetrics().density));
            vibration.setChecked(volumes.vibration(profile));
            vibration.setOnCheckedChangeListener((v, on) -> update());
            note.setTextSize(14);
            note.setText(R.string.vibration_note);

            for (Volumes.Channel c : Volumes.Channel.values()) {
                TextView label = new TextView(ConfigActivity.this);
                label.setTextSize(16);
                SeekBar bar = new SeekBar(ConfigActivity.this);
                bar.setMax(volumes.max(c));
                bar.setPadding(36, 20, 36, 20);
                bar.setProgress(volumes.savedLevel(profile, c));
                labels[c.ordinal()] = label;
                bars[c.ordinal()] = bar;
                rows[c.ordinal()] = new Row(ConfigActivity.this, c.icon, c.color, label, bar);
                view.addView(rows[c.ordinal()]);
            }
            view.addView(new Row(ConfigActivity.this, R.drawable.ic_vibration, R.color.vibration,
                    vibration, note));
            update();
            for (Volumes.Channel c : Volumes.Channel.values()) {
                SeekBar bar = bars[c.ordinal()];
                bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onProgressChanged(SeekBar b, int value, boolean user) {
                        // Alcuni volumi (chiamate, sveglie) non possono arrivare a zero.
                        if (value < volumes.min(c)) b.setProgress(volumes.min(c));
                        update();
                    }
                    @Override public void onStartTrackingTouch(SeekBar b) {}
                    @Override public void onStopTrackingTouch(SeekBar b) {}
                });
            }
            ((LinearLayout) findViewById(R.id.sections)).addView(view);
        }

        private void update() {
            boolean ringing = bars[Volumes.Channel.RING.ordinal()].getProgress() > 0;
            for (Volumes.Channel c : Volumes.Channel.values()) {
                boolean muted = c.followsRinger() && !ringing;
                int level = muted ? 0 : bars[c.ordinal()].getProgress();
                String text = getString(R.string.row, getString(c.label), level, volumes.max(c),
                        volumes.percentOf(c, level));
                labels[c.ordinal()].setText(
                        muted ? text + " " + getString(R.string.linked) : text);
                bars[c.ordinal()].setEnabled(!muted);
                rows[c.ordinal()].setDimmed(muted);
            }
            boolean phoneDecides = ringing && !Volumes.canVibrateWithRing();
            vibration.setText(vibration.isChecked()
                    ? R.string.vibration_on : R.string.vibration_off);
            vibration.setVisibility(phoneDecides ? View.GONE : View.VISIBLE);
            note.setVisibility(phoneDecides ? View.VISIBLE : View.GONE);
        }

        void reset() {
            vibration.setChecked(true);
            for (Volumes.Channel c : Volumes.Channel.values()) {
                bars[c.ordinal()].setProgress(volumes.initialLevel(profile, c));
            }
        }

        void save() {
            int[] levels = new int[bars.length];
            for (int i = 0; i < bars.length; i++) levels[i] = bars[i].getProgress();
            volumes.save(profile, levels, vibration.isChecked());
        }
    }
}
