package it.volumi;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.ScrollView;

/** Pagina scorrevole che avvisa quando, dalla cima, viene trascinata verso il basso e rilasciata. */
public final class PullScrollView extends ScrollView {
    Runnable onPull = () -> {};
    private final float threshold = 72 * getResources().getDisplayMetrics().density;
    private float startX, startY;
    private boolean fromTop, pulled;

    public PullScrollView(Context c, AttributeSet attrs) { super(c, attrs); }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = e.getX();
                startY = e.getY();
                fromTop = getScrollY() == 0;
                pulled = false;
                break;
            case MotionEvent.ACTION_MOVE:
                float down = e.getY() - startY;
                if (fromTop && !pulled && getScrollY() == 0 && down > threshold
                        && down > 2 * Math.abs(e.getX() - startX)) {
                    pulled = true;
                    // Il gesto e' un trascinamento: il pulsante sotto il dito non deve scattare.
                    MotionEvent cancel = MotionEvent.obtain(e);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                }
                break;
            case MotionEvent.ACTION_UP:
                if (pulled) onPull.run();
                break;
            default:
        }
        return pulled || super.dispatchTouchEvent(e);
    }
}
