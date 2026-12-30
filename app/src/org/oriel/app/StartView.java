package org.oriel.app;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;

/** Over the desktop while Windows starts: the window, whose light comes on, until there is something to see. */
final class StartView extends FrameLayout {
    private final OrielView window;
    private boolean leaving;

    StartView(Context ctx) {
        super(ctx);
        setBackgroundColor(ctx.getColor(R.color.start));
        setClickable(true);  // nothing below it is to be touched yet
        float dp = getResources().getDisplayMetrics().density;
        window = new OrielView(ctx);
        addView(window, new LayoutParams(Math.round(220 * dp), Math.round(180 * dp), Gravity.CENTER));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(() -> {
            if (!leaving) window.show(OrielView.State.STARTING);
        });
    }

    /** What is below can be seen: the light stays on, and the rest goes away. */
    void ready() {
        if (leaving) return;
        leaving = true;
        window.show(OrielView.State.ON);
        animate().alpha(0).setStartDelay(250).setDuration(300).withEndAction(() -> {
            if (getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) getParent()).removeView(this);
        }).start();
    }
}
