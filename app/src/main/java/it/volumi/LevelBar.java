package it.volumi;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.widget.SeekBar;

/** Barra identica a quelle della configurazione, ma di sola lettura. */
@SuppressLint("ViewConstructor")
final class LevelBar extends SeekBar {
    LevelBar(Context c, int max) {
        super(c);
        setMax(max);
        setPadding(48, 8, 48, 24);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // il livello lo legge l'etichetta
    }

    /** Ignora il tocco e lo lascia allo scorrimento della pagina. */
    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent event) { return false; }
}