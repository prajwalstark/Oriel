package org.oriel.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.PathInterpolator;

/**
 * An oriel, the bay window that the app is named after. There is light in it while Windows runs, its blinds are down
 * while Windows sleeps, and it is dark without it.
 */
class OrielView extends View {
    enum State { OFF, STARTING, ON, ASLEEP }

    private static final float WIDTH = 200, HEIGHT = 164;
    private static final int LAMP = 0xFFFFD48A, LAMP_LOW = 0xFFF0A244, WOOD = 0xFFF1EDE4, WOOD_SHADE = 0xFFCFC8BA, GLASS = 0xFF20403B, GLASS_LOW = 0xFF15302C,
            BLIND = 0xFFE4DDCF;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Shader dark = down(34, 122, GLASS, GLASS_LOW), lit = down(34, 122, LAMP, LAMP_LOW);
    private final Shader glow = new RadialGradient(100, 80, 100, new int[] {0x66FFCF80, 0x22FFCF80, 0}, new float[] {0, .55f, 1}, Shader.TileMode.CLAMP);
    private State state = State.OFF;
    private float light, blinds;
    private ValueAnimator change;

    OrielView(Context ctx) {
        super(ctx);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);  // the words beside it say the same
    }

    private static Shader down(float top, float bottom, int from, int to) {
        return new LinearGradient(0, top, 0, bottom, from, to, Shader.TileMode.CLAMP);
    }

    void show(State next) {
        if (next == state) return;
        state = next;
        float toLight = next == State.ON ? 1 : next == State.STARTING ? .75f : next == State.ASLEEP ? .35f : 0, toBlinds = next == State.ASLEEP ? 1 : 0;
        if (change != null) change.cancel();
        if (!isAttachedToWindow() || !ValueAnimator.areAnimatorsEnabled()) {
            light = toLight;
            blinds = toBlinds;
            invalidate();
            return;
        }
        float fromLight = light, fromBlinds = blinds;
        change = ValueAnimator.ofFloat(0, 1).setDuration(next == State.STARTING ? 1100 : 600);
        change.setInterpolator(new PathInterpolator(.2f, 0, 0, 1));
        change.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            light = fromLight + (toLight - fromLight) * t;
            blinds = fromBlinds + (toBlinds - fromBlinds) * t;
            invalidate();
        });
        if (next == State.STARTING) {  // until it runs, the light comes and goes
            change.setRepeatCount(ValueAnimator.INFINITE);
            change.setRepeatMode(ValueAnimator.REVERSE);
        }
        change.start();
    }

    State state() {
        return state;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (change != null) change.cancel();
        change = null;
    }

    private void shape(Canvas c, int colour, float... at) {
        path.rewind();
        path.moveTo(at[0], at[1]);
        for (int i = 2; i < at.length; i += 2) path.lineTo(at[i], at[i + 1]);
        path.close();
        fill.setShader(null);
        fill.setColor(colour);
        c.drawPath(path, fill);
    }

    /** One of the three sides, with what is behind its glass. */
    private void side(Canvas c, float shade, float... at) {
        path.rewind();
        path.moveTo(at[0], at[1]);
        for (int i = 2; i < at.length; i += 2) path.lineTo(at[i], at[i + 1]);
        path.close();
        fill.setColor(0xFF000000);
        fill.setShader(dark);
        c.drawPath(path, fill);
        if (light > 0) {
            fill.setShader(lit);
            fill.setAlpha(Math.round(255 * light * shade));
            c.drawPath(path, fill);
        }
        fill.setShader(null);
        if (blinds <= 0) return;
        c.save();
        c.clipPath(path);
        fill.setColor(BLIND);
        fill.setAlpha(225);
        float end = 34 + 74 * blinds;
        for (float y = 34; y < end; y += 7) c.drawRect(0, y, WIDTH, Math.min(end, y + 5.4f), fill);
        c.restore();
    }

    @Override
    protected void onDraw(Canvas c) {
        float k = Math.min(getWidth() / WIDTH, getHeight() / HEIGHT);
        c.save();
        c.translate((getWidth() - WIDTH * k) / 2, (getHeight() - HEIGHT * k) / 2);
        c.scale(k, k);
        if (light > 0) {
            fill.setShader(glow);
            fill.setAlpha(Math.round(255 * light * (1 - .6f * blinds)));
            c.drawCircle(100, 80, 100, fill);
            fill.setAlpha(255);
        }
        // the roof and the wood around the glass, then the glass, and the bars in front of it
        shape(c, WOOD_SHADE, 54, 10, 146, 10, 166, 26, 34, 26);
        shape(c, WOOD, 22, 32, 64, 26, 136, 26, 178, 32, 178, 118, 136, 130, 64, 130, 22, 118);
        side(c, .78f, 28, 38, 62, 33, 62, 123, 28, 113.5f);
        side(c, 1, 69, 33, 131, 33, 131, 123, 69, 123);
        side(c, .78f, 138, 33, 172, 38, 172, 113.5f, 138, 123);
        shape(c, WOOD, 98.2f, 33, 101.8f, 33, 101.8f, 123, 98.2f, 123);
        shape(c, WOOD, 69, 60, 131, 60, 131, 63.4f, 69, 63.4f);
        shape(c, WOOD, 28, 62.6f, 62, 60, 62, 63.4f, 28, 65.6f);
        shape(c, WOOD, 138, 60, 172, 62.6f, 172, 65.6f, 138, 63.4f);
        // the sill, and what carries it
        shape(c, WOOD_SHADE, 16, 118, 62, 131, 138, 131, 184, 118, 184, 125, 138, 139, 62, 139, 16, 125);
        shape(c, WOOD, 58, 139, 142, 139, 118, 156, 82, 156);
        c.restore();
    }
}
