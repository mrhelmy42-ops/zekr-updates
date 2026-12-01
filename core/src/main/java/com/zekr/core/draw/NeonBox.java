package com.zekr.core.draw;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;

/** مربع بخلفية شفافة/مستديرة/متدرجة وإطار نيون (ثابت / نابض / ألوان متغيرة). الـ padding = مساحة التوهج */
public class NeonBox extends FrameLayout {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float radius, stroke;
    private boolean neon, grad;
    private int fillC, fillC2, gdir, neonC, pulse;
    private float phase = 0f;
    private ValueAnimator anim;
    private final LedRing led = new LedRing();
    public LedRing led() { return led; }

    public NeonBox(Context c) {
        super(c);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        glow.setStyle(Paint.Style.STROKE);
        line.setStyle(Paint.Style.STROKE);
    }

    public void style(int fillColor, int fillColor2, boolean grad, int gdir, float radius,
                      boolean neon, int neonColor, float glowR, float stroke, int pulse) {
        this.fillC = fillColor; this.fillC2 = fillColor2; this.grad = grad; this.gdir = gdir;
        this.radius = radius; this.neon = neon; this.neonC = neonColor; this.stroke = stroke; this.pulse = pulse;
        glow.setMaskFilter(new BlurMaskFilter(Math.max(1f, glowR), BlurMaskFilter.Blur.NORMAL));
        line.setStrokeWidth(stroke);
        restartAnim();
        invalidate();
    }

    private void restartAnim() {
        if (anim != null) { anim.cancel(); anim = null; }
        if (!neon || pulse == 0 || !isAttachedToWindow()) return;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(pulse == 1 ? 2200 : 14000);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(pulse == 1 ? ValueAnimator.REVERSE : ValueAnimator.RESTART);
        anim.setInterpolator(pulse == 1 ? new AccelerateDecelerateInterpolator() : new LinearInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                phase = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); restartAnim(); }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) { anim.cancel(); anim = null; }
        super.onDetachedFromWindow();
    }

    private static int light(int c) {
        return Color.argb(255, (Color.red(c) + 255) / 2, (Color.green(c) + 255) / 2, (Color.blue(c) + 255) / 2);
    }

    @Override protected void dispatchDraw(Canvas c) {
        r.set(getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingRight(), getHeight() - getPaddingBottom());
        if (grad) {
            LinearGradient sh;
            if (gdir == 0) sh = new LinearGradient(r.left, 0, r.right, 0, fillC, fillC2, Shader.TileMode.CLAMP);
            else if (gdir == 1) sh = new LinearGradient(0, r.top, 0, r.bottom, fillC, fillC2, Shader.TileMode.CLAMP);
            else sh = new LinearGradient(r.left, r.top, r.right, r.bottom, fillC, fillC2, Shader.TileMode.CLAMP);
            fill.setShader(sh);
        } else {
            fill.setShader(null);
            fill.setColor(fillC);
        }
        c.drawRoundRect(r, radius, radius, fill);
        if (neon) {
            int col = neonC, ga = 255;
            float gw = stroke * 2f;
            if (pulse == 2) {
                col = Color.HSVToColor(new float[]{phase * 360f, 0.85f, 1f});
            } else if (pulse == 1) {
                ga = (int) (90 + 165 * phase);
                gw = stroke * (1.4f + 1.2f * phase);
            }
            glow.setColor(col);
            glow.setAlpha(ga);
            glow.setStrokeWidth(gw);
            line.setColor(light(col));
            c.drawRoundRect(r, radius, radius, glow);
            c.drawRoundRect(r, radius, radius, glow);
            c.drawRoundRect(r, radius, radius, line);
        }
        if (led.active()) {
            led.draw(c, r, radius);
            if (led.perf) postInvalidateDelayed(66); else postInvalidateOnAnimation();
        }
        super.dispatchDraw(c);
    }
}
