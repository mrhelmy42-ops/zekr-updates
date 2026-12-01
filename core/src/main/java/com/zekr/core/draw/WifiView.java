package com.zekr.core.draw;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * مؤشر الشبكة. الأشكال: ٠ واي فاي، ١ نقطة، ٢ نقطة وامضة، ٣ واي فاي وامض، ٤ أعمدة إشارة،
 * ٥ قلب نابض، ٦ جمجمة، ٧ عين، ٨ صاعقة، ٩ شعلة، ١٠ صاروخ، ١١ درع (الأشكال الجديدة بتنبض بالسرعة المختارة).
 * اللون بيتحدد من برّه (سليم / مشكلة). وبتتشطب لو مفيش شبكة خالص.
 */
public class WifiView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private int color = 0xFFFF9100, style = 0;
    private boolean slash, glow;
    private ValueAnimator blink;
    private int pulseSpeed = 5, eyeColor = 0xFFFF1744;
    private float phase = 0f;
    private final android.graphics.Path path = new android.graphics.Path();

    /** سرعة النبض (٠ = بدون) ولون العيون/اللهب الداخلي */
    public void setFx(int speed, int eye) {
        this.pulseSpeed = speed;
        this.eyeColor = eye;
    }

    public WifiView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void set(int color, boolean slash, boolean glow, int style) {
        this.color = color; this.slash = slash; this.glow = glow; this.style = style;
        restartBlink();
        invalidate();
    }

    private void restartBlink() {
        if (blink != null) { blink.cancel(); blink = null; }
        setAlpha(1f);
        phase = 0f;
        if (style >= 5 && pulseSpeed > 0 && isAttachedToWindow()) {
            blink = ValueAnimator.ofFloat(0f, 1f);
            blink.setDuration(Math.max(180, 3000 / pulseSpeed));
            blink.setRepeatCount(ValueAnimator.INFINITE);
            blink.setRepeatMode(ValueAnimator.REVERSE);
            blink.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) { phase = (Float) a.getAnimatedValue(); invalidate(); }
            });
            blink.start();
        } else if ((style == 2 || style == 3) && isAttachedToWindow()) {
            blink = ValueAnimator.ofFloat(1f, 0.2f);
            blink.setDuration(700);
            blink.setRepeatCount(ValueAnimator.INFINITE);
            blink.setRepeatMode(ValueAnimator.REVERSE);
            blink.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) { setAlpha((Float) a.getAnimatedValue()); }
            });
            blink.start();
        }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); restartBlink(); }

    @Override protected void onDetachedFromWindow() {
        if (blink != null) { blink.cancel(); blink = null; }
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0) return;
        float sw = w * 0.10f;
        p.setColor(color);
        p.setStrokeWidth(sw);
        p.setStrokeCap(Paint.Cap.ROUND);
        if (glow) p.setShadowLayer(sw * 1.3f, 0f, 0f, color); else p.clearShadowLayer();

        if (style >= 5) {
            c.save();
            float sc = 1f + 0.12f * phase;
            c.scale(sc, sc, w / 2f, h / 2f);
            fancy(c, Math.min(w, h));
            c.restore();
        } else if (style == 1 || style == 2) { // نقطة
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(w / 2f, h / 2f, Math.min(w, h) * 0.32f, p);
        } else if (style == 4) { // أعمدة
            p.setStyle(Paint.Style.FILL);
            float bw = w * 0.17f, gap = w * 0.07f;
            float x0 = (w - (4 * bw + 3 * gap)) / 2f;
            float[] hs = {0.28f, 0.48f, 0.72f, 0.95f};
            for (int i = 0; i < 4; i++) {
                float x = x0 + i * (bw + gap);
                rf.set(x, h * (1f - hs[i]), x + bw, h * 0.98f);
                c.drawRoundRect(rf, bw * 0.3f, bw * 0.3f, p);
            }
        } else { // واي فاي (٠ و٣)
            float cx = w / 2f, cy = h * 0.85f;
            p.setStyle(Paint.Style.STROKE);
            float[] rs = {0.24f, 0.44f, 0.64f};
            for (float r : rs) {
                float R = r * w;
                rf.set(cx - R, cy - R, cx + R, cy + R);
                c.drawArc(rf, 225f, 90f, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, sw * 0.8f, p);
        }
        if (slash) {
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            c.drawLine(w * 0.12f, h * 0.08f, w * 0.88f, h * 0.92f, p);
        }
    }

    private void fancy(Canvas c, float s) {
        float pa = 0.55f + 0.45f * phase;
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        switch (style) {
            case 5: { // قلب
                path.reset();
                path.moveTo(s * 0.50f, s * 0.90f);
                path.cubicTo(s * -0.10f, s * 0.50f, s * 0.12f, s * 0.04f, s * 0.50f, s * 0.30f);
                path.cubicTo(s * 0.88f, s * 0.04f, s * 1.10f, s * 0.50f, s * 0.50f, s * 0.90f);
                path.close();
                c.drawPath(path, p);
                break;
            }
            case 6: { // جمجمة بعيون منوّرة
                c.drawCircle(s * 0.5f, s * 0.42f, s * 0.34f, p);
                rf.set(s * 0.30f, s * 0.58f, s * 0.70f, s * 0.90f);
                c.drawRoundRect(rf, s * 0.07f, s * 0.07f, p);
                Paint dk = new Paint(Paint.ANTI_ALIAS_FLAG);
                dk.setColor(0xFF0B0F1A);
                c.drawCircle(s * 0.37f, s * 0.46f, s * 0.095f, dk);
                c.drawCircle(s * 0.63f, s * 0.46f, s * 0.095f, dk);
                path.reset();
                path.moveTo(s * 0.50f, s * 0.54f);
                path.lineTo(s * 0.45f, s * 0.64f);
                path.lineTo(s * 0.55f, s * 0.64f);
                path.close();
                c.drawPath(path, dk);
                dk.setStyle(Paint.Style.STROKE);
                dk.setStrokeWidth(s * 0.018f);
                for (int i = 1; i < 4; i++) c.drawLine(s * (0.30f + i * 0.10f), s * 0.74f, s * (0.30f + i * 0.10f), s * 0.88f, dk);
                Paint eye = new Paint(Paint.ANTI_ALIAS_FLAG);
                eye.setColor(eyeColor);
                eye.setAlpha((int) (255 * pa));
                eye.setShadowLayer(s * 0.09f, 0f, 0f, eyeColor);
                c.drawCircle(s * 0.37f, s * 0.46f, s * 0.05f, eye);
                c.drawCircle(s * 0.63f, s * 0.46f, s * 0.05f, eye);
                break;
            }
            case 7: { // عين
                path.reset();
                path.moveTo(s * 0.04f, s * 0.5f);
                path.quadTo(s * 0.5f, s * 0.02f, s * 0.96f, s * 0.5f);
                path.quadTo(s * 0.5f, s * 0.98f, s * 0.04f, s * 0.5f);
                path.close();
                c.drawPath(path, p);
                Paint ir = new Paint(Paint.ANTI_ALIAS_FLAG);
                ir.setColor(eyeColor);
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.19f, ir);
                ir.setColor(0xFF0B0F1A);
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.09f, ir);
                ir.setColor(0xCCFFFFFF);
                c.drawCircle(s * 0.55f, s * 0.44f, s * 0.035f, ir);
                break;
            }
            case 8: { // صاعقة
                path.reset();
                path.moveTo(s * 0.58f, s * 0.04f);
                path.lineTo(s * 0.22f, s * 0.54f);
                path.lineTo(s * 0.47f, s * 0.54f);
                path.lineTo(s * 0.36f, s * 0.96f);
                path.lineTo(s * 0.80f, s * 0.40f);
                path.lineTo(s * 0.54f, s * 0.40f);
                path.close();
                c.drawPath(path, p);
                break;
            }
            case 9: { // شعلة
                path.reset();
                path.moveTo(s * 0.50f, s * 0.04f);
                path.cubicTo(s * 0.62f, s * 0.26f, s * 0.86f, s * 0.38f, s * 0.80f, s * 0.64f);
                path.cubicTo(s * 0.77f, s * 0.86f, s * 0.60f, s * 0.96f, s * 0.50f, s * 0.96f);
                path.cubicTo(s * 0.38f, s * 0.96f, s * 0.20f, s * 0.84f, s * 0.20f, s * 0.64f);
                path.cubicTo(s * 0.20f, s * 0.46f, s * 0.34f, s * 0.38f, s * 0.38f, s * 0.24f);
                path.cubicTo(s * 0.44f, s * 0.30f, s * 0.46f, s * 0.36f, s * 0.46f, s * 0.40f);
                path.cubicTo(s * 0.50f, s * 0.28f, s * 0.50f, s * 0.14f, s * 0.50f, s * 0.04f);
                path.close();
                c.drawPath(path, p);
                Paint in = new Paint(Paint.ANTI_ALIAS_FLAG);
                in.setColor(eyeColor);
                in.setAlpha((int) (255 * pa));
                path.reset();
                path.moveTo(s * 0.50f, s * 0.50f);
                path.cubicTo(s * 0.62f, s * 0.64f, s * 0.68f, s * 0.74f, s * 0.60f, s * 0.84f);
                path.cubicTo(s * 0.55f, s * 0.90f, s * 0.45f, s * 0.90f, s * 0.40f, s * 0.84f);
                path.cubicTo(s * 0.32f, s * 0.74f, s * 0.44f, s * 0.62f, s * 0.50f, s * 0.50f);
                path.close();
                c.drawPath(path, in);
                break;
            }
            case 10: { // صاروخ
                path.reset();
                path.moveTo(s * 0.50f, s * 0.02f);
                path.cubicTo(s * 0.74f, s * 0.20f, s * 0.72f, s * 0.52f, s * 0.66f, s * 0.70f);
                path.lineTo(s * 0.34f, s * 0.70f);
                path.cubicTo(s * 0.28f, s * 0.52f, s * 0.26f, s * 0.20f, s * 0.50f, s * 0.02f);
                path.close();
                c.drawPath(path, p);
                path.reset();
                path.moveTo(s * 0.34f, s * 0.52f);
                path.lineTo(s * 0.16f, s * 0.78f);
                path.lineTo(s * 0.34f, s * 0.70f);
                path.close();
                path.moveTo(s * 0.66f, s * 0.52f);
                path.lineTo(s * 0.84f, s * 0.78f);
                path.lineTo(s * 0.66f, s * 0.70f);
                path.close();
                c.drawPath(path, p);
                Paint wn = new Paint(Paint.ANTI_ALIAS_FLAG);
                wn.setColor(0xFF0B0F1A);
                c.drawCircle(s * 0.5f, s * 0.34f, s * 0.085f, wn);
                wn.setColor(eyeColor);
                wn.setAlpha((int) (255 * pa));
                path.reset();
                path.moveTo(s * 0.40f, s * 0.74f);
                path.lineTo(s * 0.60f, s * 0.74f);
                path.lineTo(s * 0.50f, s * (0.84f + 0.14f * phase));
                path.close();
                c.drawPath(path, wn);
                break;
            }
            default: { // درع
                path.reset();
                path.moveTo(s * 0.50f, s * 0.04f);
                path.lineTo(s * 0.88f, s * 0.18f);
                path.cubicTo(s * 0.88f, s * 0.60f, s * 0.78f, s * 0.82f, s * 0.50f, s * 0.97f);
                path.cubicTo(s * 0.22f, s * 0.82f, s * 0.12f, s * 0.60f, s * 0.12f, s * 0.18f);
                path.close();
                c.drawPath(path, p);
                Paint ck = new Paint(Paint.ANTI_ALIAS_FLAG);
                ck.setStyle(Paint.Style.STROKE);
                ck.setStrokeCap(Paint.Cap.ROUND);
                ck.setStrokeJoin(Paint.Join.ROUND);
                ck.setStrokeWidth(s * 0.075f);
                ck.setColor(eyeColor);
                ck.setAlpha((int) (255 * pa));
                path.reset();
                path.moveTo(s * 0.32f, s * 0.50f);
                path.lineTo(s * 0.46f, s * 0.64f);
                path.lineTo(s * 0.70f, s * 0.34f);
                c.drawPath(path, ck);
            }
        }
    }
}
