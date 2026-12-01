package com.zekr.clock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextUtils;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;

/**
 * الجزيرة العائمة: كبسولة سودا بتتمدد لعرض إشعار وبتنكمش. الرسم بـ Canvas بس (من غير blur ولا RenderEffect).
 * الأنيميشن بـ ValueAnimator على «التمدد» (العرض) و«الشفافية». الكائنات (Paint/Path/RectF) متعملة مرة واحدة.
 * stopAnims() بتوقف كل الحركة (للـ onPause/إزالة النافذة).
 */
final class IslandView extends View {
    static final int ICON_MSG = 0, ICON_MOSQUE = 1, ICON_BEADS = 2;

    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path moon = new Path(), tmp = new Path();
    /** ٠ = كبسولة/نقطة مطوية، ١ = متمددة بالكامل (ممكن يعدّي ١ شوية بالـ overshoot) */
    private float open = 0f, alpha = 1f, pulse = 0f;
    private boolean dot = false, expanded = false;
    private float scale = 1f, wMul = 1f, hMul = 1f;
    private int frameC = 0xFF4FC3F7, bgC = 0xE60A0C10;
    private String shown = "";
    private int icon = ICON_MSG;
    private float textW = 0f;
    private ValueAnimator openAnim, alphaAnim, pulseAnim;
    private Runnable endAction;

    IslandView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        tp.setColor(0xFFFFFFFF);
        tp.setFakeBoldText(true);
        tp.setTextAlign(Paint.Align.CENTER);
    }

    void setScale(float s) { scale = s; requestLayout(); invalidate(); }

    /** عرض/ارتفاع الجزيرة كمعامل (١ = أصلي)، ولون الإطار النيون، ولون الخلفية (ARGB) */
    void setLook(float w, float h, int frame, int bg) {
        wMul = w; hMul = h; frameC = frame; bgC = bg;
        invalidate();
    }

    /** حجم النافذة المطلوب (أقصى امتداد للكبسولة) */
    int maxW() { return Math.min(getResources().getDisplayMetrics().widthPixels * 9 / 10, Math.round(620 * d * scale * wMul)); }

    int maxH() { return Math.round(52 * d * scale * hMul); }

    void setDot(boolean dotStyle) {
        dot = dotStyle;
        if (!expanded) { open = 0f; alpha = dotStyle ? 0f : 1f; }
        invalidate();
    }

    void setContent(int icon, String text) {
        this.icon = icon;
        tp.setTextSize(15f * d * scale);
        float avail = maxW() - 66f * d * scale;
        String t = text == null ? "" : text.replace('\n', ' ');
        shown = TextUtils.ellipsize(t, new android.text.TextPaint(tp), avail, TextUtils.TruncateAt.END).toString();
        textW = tp.measureText(shown);
        // الأيقونة ١ = هلال+نجمة، ٢ = سبحة/نجمة
        moon.reset();
        float rr = 8f * d * scale;
        moon.addCircle(0, 0, rr, Path.Direction.CW);
        tmp.reset();
        tmp.addCircle(rr * 0.5f, -rr * 0.1f, rr * 0.8f, Path.Direction.CW);
        moon.op(tmp, Path.Op.DIFFERENCE);
    }

    private float capW() { return (dot ? 11f : 70f * wMul) * d * scale; }

    private float capH() { return (dot ? 11f : 22f * hMul) * d * scale; }

    private float fullW() { return Math.min(maxW(), Math.max(190f * d * scale * wMul, textW + 70f * d * scale)); }

    private float fullH() { return 40f * d * scale * hMul; }

    /** تمدّد: overshoot خفيف، وبعده نبض نيون خفيف طول فترة العرض */
    void expand() {
        expanded = true;
        cancel();
        if (dot) animAlpha(1f, 180);
        openAnim = ValueAnimator.ofFloat(open, 1f);
        openAnim.setDuration(380);
        openAnim.setInterpolator(new OvershootInterpolator(1.1f));
        openAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { open = (Float) a.getAnimatedValue(); invalidate(); }
        });
        openAnim.start();
        pulseAnim = ValueAnimator.ofFloat(0f, 1f);
        pulseAnim.setDuration(1100);
        pulseAnim.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { pulse = (Float) a.getAnimatedValue(); invalidate(); }
        });
        pulseAnim.start();
    }

    /** انكماش: FastOutSlowIn، وفي وضع النقطة بتختفي بعدها بنعومة */
    void collapse(final Runnable done) {
        expanded = false;
        cancel();
        endAction = done;
        openAnim = ValueAnimator.ofFloat(open, 0f);
        openAnim.setDuration(320);
        openAnim.setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        openAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                open = (Float) a.getAnimatedValue();
                invalidate();
                if (open <= 0.001f) {
                    if (dot) animAlpha(0f, 260);
                    Runnable e = endAction;
                    endAction = null;
                    if (e != null) e.run();
                }
            }
        });
        openAnim.start();
    }

    private void animAlpha(float to, long ms) {
        if (alphaAnim != null) alphaAnim.cancel();
        alphaAnim = ValueAnimator.ofFloat(alpha, to);
        alphaAnim.setDuration(ms);
        alphaAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { alpha = (Float) a.getAnimatedValue(); invalidate(); }
        });
        alphaAnim.start();
    }

    private void cancel() {
        if (openAnim != null) openAnim.cancel();
        if (pulseAnim != null) pulseAnim.cancel();
        pulse = 0f;
    }

    void stopAnims() {
        cancel();
        if (alphaAnim != null) alphaAnim.cancel();
        endAction = null;
    }

    @Override protected void onDetachedFromWindow() { stopAnims(); super.onDetachedFromWindow(); }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v != VISIBLE && pulseAnim != null) pulseAnim.cancel();
    }

    private void drawIcon(Canvas c, float cx, float cy) {
        float u = 8f * d * scale;
        int glow = icon == ICON_MSG ? 0xFF4FC3F7 : 0xFFFFD54F;
        p.setStyle(Paint.Style.FILL);
        p.setColor(glow);
        if (icon == ICON_MSG) { // ظرف رسالة
            r.set(cx - u, cy - u * 0.7f, cx + u, cy + u * 0.7f);
            c.drawRoundRect(r, u * 0.25f, u * 0.25f, p);
            p.setColor(0xFF0A0C10);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, u * 0.14f));
            tmp.reset();
            tmp.moveTo(cx - u * 0.9f, cy - u * 0.55f);
            tmp.lineTo(cx, cy + u * 0.15f);
            tmp.lineTo(cx + u * 0.9f, cy - u * 0.55f);
            c.drawPath(tmp, p);
        } else if (icon == ICON_MOSQUE) { // هلال متوهج + نجمة
            c.save();
            c.translate(cx, cy);
            c.rotate(-25f);
            c.drawPath(moon, p);
            c.restore();
            c.drawCircle(cx + u * 0.55f, cy - u * 0.2f, u * 0.2f, p);
        } else { // سبحة: حبّات في قوس
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(200 + i * 35);
                c.drawCircle(cx + (float) Math.cos(a) * u, cy + (float) Math.sin(a) * u * 0.9f + u * 0.5f, u * 0.2f, p);
            }
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (alpha <= 0.01f) return;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float w = capW() + (fullW() - capW()) * open, h = capH() + (fullH() - capH()) * Math.min(1f, open);
        r.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
        int a255 = Math.round(255 * Math.min(1f, alpha));
        p.setStyle(Paint.Style.FILL);
        p.setColor(bgC);
        p.setAlpha(Math.round(Color.alpha(bgC) * a255 / 255f));
        c.drawRoundRect(r, h / 2f, h / 2f, p);
        // حافة نيون خفيفة جدًا (بتنبض وقت العرض)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.2f * d * scale));
        p.setColor(frameC);
        p.setAlpha(Math.round((expanded ? 70 + 110 * pulse : 45) * a255 / 255f));
        c.drawRoundRect(r, h / 2f, h / 2f, p);
        if (open > 0.55f && !shown.isEmpty()) {
            float k = Math.min(1f, (open - 0.55f) / 0.45f);
            tp.setAlpha(Math.round(255 * k * a255 / 255f));
            c.save();
            c.clipRect(r);
            drawIcon(c, r.right - 24f * d * scale, cy);
            c.drawText(shown, cx - 12f * d * scale, cy + tp.getTextSize() * 0.35f, tp);
            c.restore();
        }
    }
}
