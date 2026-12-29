package it.volumi;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;

/** Legge e imposta volumi e vibrazione del telefono in base al profilo scelto. */
final class Volumes {
    enum Profile { NORMAL, SILENT }

    /** L'ordine conta: la suoneria va per ultima, perche' puo' trascinare notifiche e sistema. */
    enum Channel {
        MEDIA(AudioManager.STREAM_MUSIC, R.string.media,
                R.drawable.ic_music, R.color.media, 70, 0),
        CALL(AudioManager.STREAM_VOICE_CALL, R.string.call,
                R.drawable.ic_call, R.color.call, 70, 0),
        ALARM(AudioManager.STREAM_ALARM, R.string.alarm,
                R.drawable.ic_alarm, R.color.alarm, 10, 50),
        SYSTEM(AudioManager.STREAM_SYSTEM, R.string.system,
                R.drawable.ic_system, R.color.system, 70, 0),
        NOTIFICATION(AudioManager.STREAM_NOTIFICATION, R.string.notification,
                R.drawable.ic_notification, R.color.notification, 70, 0),
        RING(AudioManager.STREAM_RING, R.string.ring,
                R.drawable.ic_ring, R.color.ring, 70, 0);

        final int stream, label, icon, color;
        private final int normal, silent;

        Channel(int stream, int label, int icon, int color, int normal, int silent) {
            this.stream = stream;
            this.label = label;
            this.icon = icon;
            this.color = color;
            this.normal = normal;
            this.silent = silent;
        }

        int initial(Profile p) { return p == Profile.NORMAL ? normal : silent; }

        /** Con la suoneria a zero Android azzera anche questi. */
        boolean followsRinger() { return this == SYSTEM || this == NOTIFICATION; }
    }

    private final Context context;
    private final AudioManager audio;
    private final SharedPreferences prefs;

    Volumes(Context c) {
        context = c;
        audio = c.getSystemService(AudioManager.class);
        prefs = c.getSharedPreferences("volumi", Context.MODE_PRIVATE);
    }

    // --- Configurazione salvata (chiavi compatibili con le versioni 1.0 e 1.1) ---

    /** @return il profilo scelto, o null se non ne e' stato ancora scelto uno. */
    Profile profile() {
        String saved = prefs.getString("profile", "");
        return saved.equals("standard") ? Profile.NORMAL
                : saved.equals("silent") ? Profile.SILENT : null;
    }

    private static String key(Profile p, Channel c) {
        return p == Profile.NORMAL ? c.name() : "silent_" + c.name();
    }

    int savedLevel(Profile p, Channel c) {
        return level(c, prefs.getInt(key(p, c), c.initial(p)));
    }

    int initialLevel(Profile p, Channel c) { return level(c, c.initial(p)); }

    boolean vibration(Profile p) { return prefs.getBoolean("vibration_" + p.name(), true); }

    void save(Profile p, int[] levels, boolean vibration) {
        SharedPreferences.Editor e = prefs.edit().putBoolean("vibration_" + p.name(), vibration);
        for (Channel c : Channel.values()) {
            e.putInt(key(p, c), percentOf(c, levels[c.ordinal()]));
        }
        e.apply();
    }

    // --- Livelli ---

    int current(Channel c) { return audio.getStreamVolume(c.stream); }

    int max(Channel c) { return audio.getStreamMaxVolume(c.stream); }

    int min(Channel c) { return audio.getStreamMinVolume(c.stream); }

    private int level(Channel c, int percent) { return Logic.targetIndex(percent, min(c), max(c)); }

    int percentOf(Channel c, int level) { return Math.round(level * 100f / max(c)); }

    /** Vero se su questo telefono il canale non e' indipendente dalla suoneria. */
    boolean linked(Channel c) { return prefs.getBoolean("linked_" + c.name(), false); }

    int target(Profile p, Channel c) {
        if (c.followsRinger()) {
            int ring = savedLevel(p, Channel.RING);
            if (ring == 0) return 0;
            if (linked(c)) return Math.round(ring * (float) max(c) / max(Channel.RING));
        }
        return savedLevel(p, c);
    }

    // --- Confronto con i profili ---

    /** Lo scarto peggiore tra i volumi attuali e il profilo; la vibrazione sbagliata vale 100. */
    float distance(Profile p) {
        Boolean vibrating = vibrating();
        float worst = vibrating != null && vibrating != vibration(p) ? 100 : 0;
        for (Channel c : Channel.values()) {
            worst = Math.max(worst, Logic.distance(current(c), target(p, c), max(c)));
        }
        return worst;
    }

    /** @return il profilo piu' vicino ai valori attuali; a parita', l'ultimo premuto. */
    Profile closest() {
        float normal = distance(Profile.NORMAL), silent = distance(Profile.SILENT);
        if (normal == silent) return profile() == Profile.SILENT ? Profile.SILENT : Profile.NORMAL;
        return normal < silent ? Profile.NORMAL : Profile.SILENT;
    }

    /** Vero se il telefono ora non suona (solo vibrazione o muto). */
    boolean ringerOff() { return audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL; }

    // --- Vibrazione ---

    /**
     * Da Android 13 la vibrazione insieme alla suoneria non e' piu' modificabile dalle app;
     * Samsung conserva l'impostazione precedente.
     */
    static boolean canVibrateWithRing() {
        return Build.VERSION.SDK_INT < 33 || "samsung".equalsIgnoreCase(Build.MANUFACTURER);
    }

    /** @return stato attuale, o null se con la suoneria accesa decide solo il telefono. */
    @SuppressWarnings("deprecation")
    Boolean vibrating() {
        int mode = audio.getRingerMode();
        if (mode != AudioManager.RINGER_MODE_NORMAL) return mode == AudioManager.RINGER_MODE_VIBRATE;
        if (!canVibrateWithRing()) return null;
        return Settings.System.getInt(
                context.getContentResolver(), Settings.System.VIBRATE_WHEN_RINGING, 0) == 1;
    }

    /** Vero se per la vibrazione manca il permesso "Modifica impostazioni di sistema". */
    boolean needsWriteSettings(Profile p) {
        Boolean now = vibrating();
        return audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL
                && now != null && now != vibration(p) && !Settings.System.canWrite(context);
    }

    @SuppressWarnings("deprecation")
    private void setVibrateWithRing(boolean on) {
        if (canVibrateWithRing() && Settings.System.canWrite(context)) {
            Settings.System.putInt(context.getContentResolver(),
                    Settings.System.VIBRATE_WHEN_RINGING, on ? 1 : 0);
        }
    }

    // --- Applicazione ---

    /** @return false se Android ha rifiutato qualcosa (muto totale o "Non disturbare"). */
    boolean apply(Profile p) {
        SharedPreferences.Editor e = prefs.edit()
                .putString("profile", p == Profile.NORMAL ? "standard" : "silent");
        for (Channel c : Channel.values()) e.remove("linked_" + c.name());
        e.apply();

        boolean ringing = savedLevel(p, Channel.RING) > 0;
        int mode = ringing ? AudioManager.RINGER_MODE_NORMAL
                : vibration(p) ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_SILENT;
        boolean ok = attempt(() -> audio.setRingerMode(mode));
        if (ringing) setVibrateWithRing(vibration(p));

        for (Channel c : Channel.values()) {
            if (c == Channel.RING || c.followsRinger()) continue;
            ok &= set(p, c);
        }
        return ok & (ringing ? setRingGroup(p) : clearRingGroup(p));
    }

    /** Suoneria a zero: di solito basta la modalita', ma alcuni telefoni lasciano altri suoni. */
    private boolean clearRingGroup(Profile p) {
        boolean ok = true;
        for (Channel c : new Channel[] {Channel.SYSTEM, Channel.NOTIFICATION, Channel.RING}) {
            if (!settles(c, 0)) ok &= set(p, c);
        }
        return ok;
    }

    /** Imposta la suoneria, poi gli altri: se uno la sposta, su questo telefono sono uniti. */
    private boolean setRingGroup(Profile p) {
        int ring = target(p, Channel.RING);
        boolean ok = set(p, Channel.RING);
        for (Channel c : new Channel[] {Channel.SYSTEM, Channel.NOTIFICATION}) {
            boolean known = settles(Channel.RING, ring);
            ok &= set(p, c);
            pause(50);
            if (known && current(Channel.RING) != ring) {
                prefs.edit().putBoolean("linked_" + c.name(), true).apply();
                ok &= set(p, Channel.RING);
            }
        }
        return ok;
    }

    /** Android aggiorna i volumi con un lieve ritardo: attende al massimo 300 ms. */
    private boolean settles(Channel c, int level) {
        for (int i = 0; i < 30 && current(c) != level; i++) pause(10);
        return current(c) == level;
    }

    private static void pause(int ms) { android.os.SystemClock.sleep(ms); }

    private boolean set(Profile p, Channel c) {
        return attempt(() -> audio.setStreamVolume(c.stream, target(p, c), 0));
    }

    private static boolean attempt(Runnable r) {
        try {
            r.run();
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }
}
