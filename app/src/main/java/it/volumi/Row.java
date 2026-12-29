package it.volumi;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;

/** Riga decorata: icona colorata a sinistra, contenuto a destra. */
@SuppressLint("ViewConstructor")
final class Row extends LinearLayout {
    private final LinearLayout content;

    Row(Context c, int icon, int colorRes, View... views) {
        super(c);
        float dp = getResources().getDisplayMetrics().density;
        int color = c.getColor(colorRes);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(0, Math.round(5 * dp), 0, Math.round(5 * dp));

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        ImageView image = new ImageView(c);
        image.setImageResource(icon);
        image.setBackground(circle);
        int pad = Math.round(9 * dp), size = Math.round(40 * dp);
        image.setPadding(pad, pad, pad, pad);
        addView(image, new LayoutParams(size, size));

        content = new LinearLayout(c);
        content.setOrientation(VERTICAL);
        LayoutParams rest = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        rest.setMarginStart(Math.round(12 * dp));
        addView(content, rest);

        for (View view : views) {
            if (view instanceof SeekBar) {
                SeekBar bar = (SeekBar) view;
                bar.setProgressTintList(ColorStateList.valueOf(color));
                bar.setThumbTintList(ColorStateList.valueOf(color));
            }
            content.addView(view, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }
    }

    /** Attenua la riga quando non e' modificabile. */
    void setDimmed(boolean dimmed) { setAlpha(dimmed ? 0.45f : 1); }
}
