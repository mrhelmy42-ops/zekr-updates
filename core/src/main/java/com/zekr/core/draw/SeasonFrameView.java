package com.zekr.core.draw;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import com.zekr.core.time.Season;

/**
 * إطارات المناسبات حوالين الساعة (رسم Canvas بس، من غير صور). كل الـ Paint والـ Path بتتعمل مرة في onSizeChanged،
 * ومفيش أي new جوه onDraw. الحركة بتشتغل بمعدل ~٣٠ إطار/ثانية وبتقف لما النافذة تختفي أو الشفافية تبقى صفر.
 * المربع بيتحدد من TvPreview: الساعة في النص، والزينة في الهوامش (فوق وعلى الجنب).
 */
public class SeasonFrameView extends View {
    private final int kind;
    /** لون موحّد للإطار (٠ = ألوان المناسبة الافتراضية) */
    public int tint = 0;
    private int tc(int def) { return tint == 0 ? def : tint; }
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path star = new Path(), lantern = new Path(), moon = new Path(), tmp = new Path(), sheepBody = new Path();
    private final RectF rf = new RectF();
    private Shader lanternGlow, halo, halo2;
    private boolean running = false;
    private final float[] sx = new float[10], sy = new float[10], sp = new float[10];
    private static final int[] CONF = {0xFFFF5252, 0xFFFFD740, 0xFF40C4FF, 0xFF69F0AE, 0xFFE040FB, 0xFFFFAB40};
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!running) return;
            View pv = (View) getParent();
            if (pv == null || pv.getAlpha() > 0.02f) invalidate();
            postDelayed(this, 33);
        }
    };

    public SeasonFrameView(Context c, int kind) {
        super(c);
        this.kind = kind;
        d = c.getResources().getDisplayMetrics().density;
        // خطوط النجمة ٤ رؤوس (وحدة)
        star.moveTo(0, -1f); star.quadTo(0.12f, -0.12f, 1f, 0); star.quadTo(0.12f, 0.12f, 0, 1f);
        star.quadTo(-0.12f, 0.12f, -1f, 0); star.quadTo(-0.12f, -0.12f, 0, -1f); star.close();
        java.util.Random r = new java.util.Random(7 + kind);
        for (int i = 0; i < sx.length; i++) { sx[i] = r.nextFloat(); sy[i] = r.nextFloat(); sp[i] = r.nextFloat() * 6.28f; }
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        // فانوس (إحداثيات محلية: نقطة التعليق (0,0)، ينزل لتحت)
        float L = 22 * d, bw = 9 * d;
        lantern.reset();
        lantern.moveTo(-bw * 0.35f, L * 0.18f); lantern.lineTo(bw * 0.35f, L * 0.18f);
        lantern.lineTo(bw, L * 0.42f); lantern.lineTo(bw * 0.8f, L * 0.9f); lantern.lineTo(bw * 0.3f, L); lantern.lineTo(-bw * 0.3f, L);
        lantern.lineTo(-bw * 0.8f, L * 0.9f); lantern.lineTo(-bw, L * 0.42f); lantern.close();
        lanternGlow = new RadialGradient(0, L * 0.6f, bw * 1.3f, 0xFFFFF3B0, 0x00FFB300, Shader.TileMode.CLAMP);
        // هلال
        float r = 11 * d;
        moon.reset();
        moon.addCircle(0, 0, r, Path.Direction.CW);
        tmp.reset();
        tmp.addCircle(r * 0.45f, -r * 0.1f, r * 0.82f, Path.Direction.CW);
        moon.op(tmp, Path.Op.DIFFERENCE);
        // هالة الجمعة
        int g1 = tint == 0 ? 0xFFD54F : (tint & 0xFFFFFF), g2 = tint == 0 ? 0x00E676 : (tint & 0xFFFFFF);
        halo = new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.62f, new int[]{g1, 0x66000000 | g1, 0x55000000 | g2, g2},
                new float[]{0.35f, 0.62f, 0.85f, 1f}, Shader.TileMode.CLAMP);
        // هالة بيضاء ذهبية (القيامة) وهالة زرقاء هادية (الأحد)
        int h1 = tint == 0 ? 0xFFF3C4 : (tint & 0xFFFFFF), h2 = tint == 0 ? 0x90CAF9 : (tint & 0xFFFFFF);
        halo2 = new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.62f, new int[]{h1, 0x66000000 | h1, 0x55000000 | h2, h2},
                new float[]{0.35f, 0.62f, 0.85f, 1f}, Shader.TileMode.CLAMP);
        // جسم الخروف: دوائر صوف متداخلة
        sheepBody.reset();
        float u = 3.2f * d;
        for (int i = 0; i < 5; i++) sheepBody.addCircle((i - 2) * u * 0.9f, (i % 2 == 0 ? 0 : -0.5f) * u, u * 1.25f, Path.Direction.CW);
    }

    private void star(Canvas c, float x, float y, float s, int color, int alpha) {
        c.save();
        c.translate(x, y);
        c.scale(s, s);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(alpha);
        c.drawPath(star, p);
        c.restore();
    }

    private void twinkle(Canvas c, float t, int color, boolean multi) {
        int w = getWidth(), h = getHeight();
        for (int i = 0; i < sx.length; i++) {
            float a = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * 2.2f + sp[i]));
            // النجوم في الهوامش بس (فوق وعلى الجانبين)
            float x = sx[i] * w, y = (i % 2 == 0) ? sy[i] * h * 0.22f : sy[i] * h;
            if (i % 2 == 1) x = (i % 4 == 1) ? sx[i] * w * 0.06f : w - sx[i] * w * 0.06f;
            star(c, x, y, (2.5f + 2.5f * a) * d, multi ? CONF[i % CONF.length] : color, (int) (255 * a));
        }
    }

    private void hangLantern(Canvas c, float x, float scale, float t, float ph) {
        float sway = (float) Math.sin(t * 1.6f + ph) * 7f;
        c.save();
        c.translate(x, 0);
        c.rotate(sway);
        c.scale(scale, scale);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f * d);
        p.setColor(0xFFC9A227);
        c.drawLine(0, 0, 0, 22 * d * 0.18f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF7A4B12);
        c.drawPath(lantern, p);
        p.setShader(lanternGlow);
        c.drawPath(lantern, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFFFFD54F);
        p.setStrokeWidth(1.2f * d);
        c.drawPath(lantern, p);
        c.restore();
    }

    private void ramadan(Canvas c, float t) {
        int w = getWidth();
        p.setStyle(Paint.Style.FILL);
        p.setColor(tc(0xFFFFD54F));
        c.save();
        c.translate(w * 0.5f, 15 * d);
        c.rotate(-20);
        c.drawPath(moon, p);
        c.restore();
        p.clearShadowLayer();
        hangLantern(c, w * 0.10f, 1f, t, 0f);
        hangLantern(c, w * 0.90f, 1f, t, 2.1f);
        hangLantern(c, w * 0.26f, 0.75f, t, 1.0f);
        hangLantern(c, w * 0.74f, 0.75f, t, 3.3f);
        twinkle(c, t, 0xFFFFF59D, false);
    }

    private void fitr(Canvas c, float t) {
        int w = getWidth();
        // حبل زينة عليه رايات ملوّنة
        float y0 = 4 * d, sag = 16 * d;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f * d);
        p.setColor(tc(0xCCFFFFFF));
        tmp.reset();
        tmp.moveTo(0, y0);
        tmp.quadTo(w / 2f, y0 + sag * 2f, w, y0);
        c.drawPath(tmp, p);
        int n = 14;
        for (int i = 0; i < n; i++) {
            float f = (i + 0.5f) / n;
            float x = f * w, y = y0 + 2f * sag * f * (1f - f) * 2f;
            float sw = (float) Math.sin(t * 2f + i) * 1.2f * d;
            p.setStyle(Paint.Style.FILL);
            p.setColor(CONF[i % CONF.length]);
            tmp.reset();
            tmp.moveTo(x - 5 * d, y);
            tmp.lineTo(x + 5 * d, y);
            tmp.lineTo(x + sw, y + 11 * d);
            tmp.close();
            c.drawPath(tmp, p);
        }
        twinkle(c, t, 0xFFFFFFFF, true);
    }

    private void adha(Canvas c, float t) {
        int w = getWidth(), h = getHeight();
        // إطار ذهبي بزوايا مزخرفة
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * d);
        p.setColor(tc(0xFFD4AF37));
        rf.set(2 * d, 8 * d, w - 2 * d, h - 2 * d);
        c.drawRoundRect(rf, 14 * d, 14 * d, p);
        float[][] cr = {{rf.left, rf.top}, {rf.right, rf.top}, {rf.left, rf.bottom}, {rf.right, rf.bottom}};
        for (int i = 0; i < 4; i++) star(c, cr[i][0], cr[i][1], 5 * d, 0xFFFFD54F, 255);
        // زينة حج: معيّنات ذهبية متلألئة على الحافة العلوية
        for (int i = 1; i < 8; i++) {
            float a = 0.5f + 0.5f * (float) Math.sin(t * 2f + i);
            star(c, w * i / 8f, 8 * d, 2.6f * d, 0xFFFFE082, (int) (120 + 135 * a));
        }
        // خروف العيد (مجسّم بدوائر صوف) بيتنطّط بخفة
        float bob = (float) Math.abs(Math.sin(t * 2.4f)) * 2.5f * d;
        c.save();
        c.translate(w * 0.5f, 8 * d - bob);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF4E342E); // رجول
        for (int i = 0; i < 4; i++) c.drawRect((i - 2) * 3.6f * d + 0.8f * d, 2.2f * d, (i - 2) * 3.6f * d + 2.4f * d, 5.5f * d, p);
        p.setColor(0xFFF5F0E6);
        c.drawPath(sheepBody, p);
        p.setColor(0xFF4E342E); // الرأس
        rf.set(7.6f * d, -3.2f * d, 12.4f * d, 1.6f * d);
        c.drawOval(rf, p);
        c.restore();
    }

    private void mawlid(Canvas c, float t) {
        int w = getWidth(), h = getHeight();
        float br = 0.5f + 0.5f * (float) Math.sin(t * 1.5f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f * d);
        p.setColor(tc(0xFF00E676));
        p.setAlpha((int) (140 + 115 * br));
        rf.set(3 * d, 9 * d, w - 3 * d, h - 3 * d);
        c.drawRoundRect(rf, 16 * d, 16 * d, p);
        p.setStrokeWidth(1f * d);
        p.setColor(tc(0xFFFFD54F));
        rf.inset(5 * d, 5 * d);
        c.drawRoundRect(rf, 12 * d, 12 * d, p);
        // نجوم ثمانية في الأركان ومنتصف الأعلى بتدور ببطء
        float[][] pos = {{3 * d, 9 * d}, {w - 3 * d, 9 * d}, {3 * d, h - 3 * d}, {w - 3 * d, h - 3 * d}, {w / 2f, 9 * d}};
        for (int i = 0; i < pos.length; i++) {
            c.save();
            c.translate(pos[i][0], pos[i][1]);
            c.rotate(t * 20f);
            star(c, 0, 0, 6 * d, 0xFFFFD54F, 255);
            c.rotate(45);
            star(c, 0, 0, 6 * d, 0xFF00E676, 255);
            c.restore();
        }
    }

    private void jumua(Canvas c, float t) {
        float br = 0.55f + 0.45f * (float) Math.sin(t * 1.2f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(halo);
        p.setAlpha((int) (255 * br));
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        p.setShader(null);
        p.setAlpha(255);
    }

    /** ميلاد: ثلج بيتساقط ونجوم ملونة */
    private void xmas(Canvas c, float t) {
        twinkle(c, t, 0xFFFFFFFF, true);
        int w = getWidth(), h = getHeight();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < sx.length; i++) {
            float speed = 14f + 18f * (sp[i] / 6.28f);
            float y = (sy[i] * h + t * speed * d) % Math.max(1, h);
            float x = sx[i] * w + (float) Math.sin(t + sp[i]) * 6 * d;
            p.setAlpha(210);
            c.drawCircle(x, y, (1.6f + 1.4f * (sp[i] / 6.28f)) * d, p);
        }
        p.setAlpha(255);
    }

    /** قيامة: هالة ذهبية فاتحة ونجوم ذهبية */
    private void easter(Canvas c, float t) {
        float br = 0.55f + 0.45f * (float) Math.sin(t * 1.1f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(halo2);
        p.setAlpha((int) (255 * br));
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        p.setShader(null);
        p.setAlpha(255);
        twinkle(c, t, 0xFFFFD54F, false);
    }

    /** الأحد: هالة هادية */
    private void sunday(Canvas c, float t) {
        float br = 0.35f + 0.25f * (float) Math.sin(t * 0.9f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(halo2);
        p.setAlpha((int) (255 * br));
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        p.setShader(null);
        p.setAlpha(255);
    }

    @Override protected void onDraw(Canvas c) {
        float t = (SystemClock.uptimeMillis() % 600000L) / 1000f;
        p.setShader(null);
        p.setAlpha(255);
        switch (kind) {
            case Season.RAMADAN: ramadan(c, t); break;
            case Season.FITR: fitr(c, t); break;
            case Season.ADHA: adha(c, t); break;
            case Season.MAWLID: mawlid(c, t); break;
            case Season.JUMUA: jumua(c, t); break;
            case Season.XMAS: xmas(c, t); break;
            case Season.EASTER: easter(c, t); break;
            case Season.SUN: sunday(c, t); break;
            default: break;
        }
    }

    private void go(boolean on) {
        if (on == running) return;
        running = on;
        removeCallbacks(loop);
        if (on) post(loop);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); go(getWindowVisibility() == VISIBLE); }

    @Override protected void onDetachedFromWindow() { go(false); super.onDetachedFromWindow(); }

    /** onPause/onStop للأكتيفتي: النافذة بتبقى مش ظاهرة فنقفل الأنيميشن */
    @Override protected void onWindowVisibilityChanged(int v) { super.onWindowVisibilityChanged(v); go(v == VISIBLE && isAttachedToWindow()); }
}
