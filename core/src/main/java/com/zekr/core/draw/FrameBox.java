package com.zekr.core.draw;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.FrameLayout;

/** حاوية بخلفية وإطار مزخرف (رمضان، عيد، محراب، هندسي، أفراح، ملكي، نيون، ليلي). الـ padding لازم يشمل الهامش */
public class FrameBox extends FrameLayout {
    private static final int[] CONF = {0xFFFF5C8A, 0xFFFFC83D, 0xFF4DD0E1, 0xFF9CFF57, 0xFFB388FF};

    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orn = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path bp = new Path();
    private final Path pa = new Path();
    private final Path pb = new Path();
    private final RectF r = new RectF();
    private final RectF tmp = new RectF();

    private int preset = Frames.NONE, fillColor = 0xCC000000, accent = 0xFFFFD700, accent2 = 0xFFFFF0B0;
    private float radius = 40f, margin = 20f, u = 1f;
    private boolean glowOn = true;
    private final LedRing led = new LedRing();
    private int fxLevel = 0, twi = 0;
    private boolean perf = false;
    private float tm = 0f;
    public LedRing led() { return led; }

    /** حركة الإطار: ٠ ثابت، ١ لمعان خفيف، ٢ كامل (نجوم/كونفيتي نازلة). perf = وضع الأداء */
    public void setFx(int level, boolean perf) { this.fxLevel = level; this.perf = perf; invalidate(); }

    private int plainStroke = 0;
    private float plainStrokeW = 0f;

    public FrameBox(Context c) {
        super(c);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        fillP.setStyle(Paint.Style.FILL);
        gloss.setStyle(Paint.Style.FILL);
        lineP.setStyle(Paint.Style.STROKE);
        lineP.setStrokeJoin(Paint.Join.ROUND);
        glowP.setStyle(Paint.Style.STROKE);
        orn.setStyle(Paint.Style.FILL);
    }

    /** إطار بسيط (بدون زخرفة) بلون وسمك معينين: بيستخدم مع الإطار 0 لو النيون شغّال */
    public void setPlainStroke(int color, float widthPx) {
        plainStroke = color;
        plainStrokeW = widthPx;
    }

    /** u = كثافة الشاشة (density)، margin و radius بالبكسل */
    public void style(int preset, int fillColor, float radius, int accent, boolean glowOn, float margin, float density) {
        this.preset = preset;
        this.fillColor = fillColor;
        this.radius = radius;
        this.accent = accent;
        this.accent2 = preset == Frames.NEON2 ? Frames.complement(accent) : Frames.lighter(accent);
        this.glowOn = glowOn;
        this.margin = margin;
        this.u = density;
        glowP.setMaskFilter(new BlurMaskFilter(Math.max(2f, 5f * density), BlurMaskFilter.Blur.NORMAL));
        invalidate();
    }

    // ---------------- رسم ----------------
    @Override protected void dispatchDraw(Canvas c) {
        r.set(margin, margin, getWidth() - margin, getHeight() - margin);
        if (r.width() <= 10f || r.height() <= 10f) { super.dispatchDraw(c); return; }
        tm = (System.currentTimeMillis() % 600000L) / 1000f;
        twi = 0;
        shapePath(bp, r, radius);
        fillP.setColor(fillColor);
        c.drawPath(bp, fillP);
        gloss.setShader(new LinearGradient(0, r.top, 0, r.top + r.height() * 0.6f, 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(bp, gloss);

        switch (preset) {
            case Frames.RAMADAN: ramadan(c); break;
            case Frames.EID: eid(c); break;
            case Frames.JUMA: juma(c); break;
            case Frames.CLASSIC: classic(c); break;
            case Frames.JOY: joy(c); break;
            case Frames.ROYAL: royal(c); break;
            case Frames.NEON2: neon2(c); break;
            case Frames.NIGHT: night(c); break;
            default:
                if (plainStroke != 0) ring(c, 0f, plainStrokeW, plainStroke, false);
                break;
        }
        if (fxLevel > 0) shimmer(c);
        if (fxLevel > 1) falling(c);
        if (led.active()) led.draw(c, bp);
        if (fxLevel > 0 || led.active()) {
            if (perf || led.perf) postInvalidateDelayed(66); else postInvalidateOnAnimation();
        }
        super.dispatchDraw(c);
    }

    /** لمعة بتعدّي على الإطار كل كام ثانية */
    private void shimmer(Canvas c) {
        float ph = (tm % 5f) / 5f;
        float w = r.width();
        float x = r.left - w * 0.4f + ph * w * 1.8f;
        gloss.setShader(new LinearGradient(x, r.top, x + w * 0.35f, r.bottom,
                new int[]{0x00FFFFFF, 0x40FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(bp, gloss);
    }

    /** جسيمات نازلة جوه الإطار: شرارات ذهبية في رمضان والليل، كونفيتي في العيد والأفراح */
    private void falling(Canvas c) {
        int n = perf ? 6 : 12;
        boolean conf = preset == Frames.EID || preset == Frames.JOY;
        boolean spark = preset == Frames.RAMADAN || preset == Frames.NIGHT || preset == Frames.ROYAL
                || preset == Frames.CLASSIC || preset == Frames.JUMA;
        if (!conf && !spark) return;
        c.save();
        c.clipPath(bp);
        for (int i = 0; i < n; i++) {
            float sp = 0.05f + rand(i, 11) * 0.07f;
            float f = (tm * sp + rand(i, 12)) % 1f;
            float x = r.left + rand(i, 13) * r.width() + (float) Math.sin(tm + i) * 4f * u;
            float y = r.top + f * r.height();
            float s = (1.6f + rand(i, 14) * 2.2f) * u;
            int a = (int) (200 * Math.sin(Math.PI * f));
            if (conf) {
                orn.setColor(CONF[i % CONF.length]);
                orn.setAlpha(a);
                tmp.set(x - s, y - s * 0.5f, x + s, y + s * 0.5f);
                c.save();
                c.rotate(tm * 60f + i * 40f, x, y);
                c.drawRect(tmp, orn);
                c.restore();
            } else {
                ShapeView.starPath(path, x, y, s * 1.4f, 4, 0.4f);
                orn.setColor(i % 2 == 0 ? accent : accent2);
                orn.setAlpha(a);
                c.drawPath(path, orn);
            }
        }
        orn.setAlpha(255);
        c.restore();
    }

    // ---------------- أشكال أساسية ----------------
    private void shapePath(Path p, RectF rc, float rad) {
        if (preset == Frames.JUMA) {
            float l = rc.left, t = rc.top, rr = rc.right, b = rc.bottom, cx = rc.centerX(), w = rc.width();
            float ah = Math.min(rc.height() * 0.28f, w * 0.22f);
            rad = Math.max(2f, Math.min(rad, Math.min(w, rc.height()) / 2f));
            p.reset();
            p.moveTo(l, t + ah);
            p.cubicTo(l, t + ah * 0.30f, cx - w * 0.16f, t + ah * 0.10f, cx, t);
            p.cubicTo(cx + w * 0.16f, t + ah * 0.10f, rr, t + ah * 0.30f, rr, t + ah);
            p.lineTo(rr, b - rad);
            p.quadTo(rr, b, rr - rad, b);
            p.lineTo(l + rad, b);
            p.quadTo(l, b, l, b - rad);
            p.close();
        } else {
            float rd = Math.max(2f, Math.min(rad, Math.min(rc.width(), rc.height()) / 2f));
            p.reset();
            p.addRoundRect(rc, rd, rd, Path.Direction.CW);
        }
    }

    private void ring(Canvas c, float inset, float widthPx, int color, boolean glow) {
        tmp.set(r.left + inset, r.top + inset, r.right - inset, r.bottom - inset);
        if (tmp.width() <= 4f || tmp.height() <= 4f) return;
        shapePath(pa, tmp, Math.max(2f, radius - inset));
        if (glow && glowOn) {
            glowP.setColor(color);
            glowP.setStrokeWidth(widthPx * 2.2f);
            c.drawPath(pa, glowP);
        }
        lineP.setColor(color);
        lineP.setStrokeWidth(widthPx);
        c.drawPath(pa, lineP);
    }

    private void diamond(Canvas c, float x, float y, float s, int color) {
        orn.setColor(color);
        path.reset();
        path.moveTo(x, y - s);
        path.lineTo(x + s, y);
        path.lineTo(x, y + s);
        path.lineTo(x - s, y);
        path.close();
        c.drawPath(path, orn);
    }

    private void star(Canvas c, float x, float y, float rad, int n, float ratio, int color) {
        orn.setColor(color);
        if (fxLevel > 0) orn.setAlpha((int) (255 * twinkle()));
        ShapeView.starPath(path, x, y, rad, n, ratio);
        c.drawPath(path, orn);
    }

    private float twinkle() {
        if (fxLevel == 0) return 1f;
        twi++;
        return 0.55f + 0.45f * (float) Math.sin(tm * 2.4f + twi * 1.7f);
    }

    private void dot(Canvas c, float x, float y, float rad, int color) {
        orn.setColor(color);
        if (fxLevel > 0) orn.setAlpha((int) (255 * twinkle()));
        c.drawCircle(x, y, rad, orn);
    }

    private void crescent(Canvas c, float cx, float cy, float rad, int color) {
        pa.reset();
        pa.addCircle(cx, cy, rad, Path.Direction.CW);
        pb.reset();
        pb.addCircle(cx + rad * 0.40f, cy - rad * 0.08f, rad * 0.82f, Path.Direction.CW);
        path.reset();
        path.op(pa, pb, Path.Op.DIFFERENCE);
        orn.setColor(color);
        c.drawPath(path, orn);
    }

    private void lantern(Canvas c, float cx, float top, float s) {
        lineP.setColor(accent);
        lineP.setStrokeWidth(Math.max(1f, 1.2f * u));
        c.drawLine(cx, top, cx, top + s * 0.40f, lineP);
        orn.setColor(accent);
        path.reset();
        path.moveTo(cx, top + s * 0.30f);
        path.lineTo(cx + s * 0.42f, top + s * 0.62f);
        path.lineTo(cx - s * 0.42f, top + s * 0.62f);
        path.close();
        c.drawPath(path, orn);
        path.reset();
        path.moveTo(cx - s * 0.42f, top + s * 0.62f);
        path.lineTo(cx + s * 0.42f, top + s * 0.62f);
        path.lineTo(cx + s * 0.50f, top + s * 1.05f);
        path.lineTo(cx + s * 0.42f, top + s * 1.45f);
        path.lineTo(cx - s * 0.42f, top + s * 1.45f);
        path.lineTo(cx - s * 0.50f, top + s * 1.05f);
        path.close();
        c.drawPath(path, orn);
        orn.setColor(accent2);
        tmp.set(cx - s * 0.24f, top + s * 0.72f, cx + s * 0.24f, top + s * 1.35f);
        c.drawRoundRect(tmp, s * 0.2f, s * 0.2f, orn);
        orn.setColor(accent);
        tmp.set(cx - s * 0.30f, top + s * 1.45f, cx + s * 0.30f, top + s * 1.58f);
        c.drawRoundRect(tmp, s * 0.05f, s * 0.05f, orn);
    }

    private void heart(Canvas c, float cx, float cy, float s, int color) {
        orn.setColor(color);
        c.save();
        c.translate(cx - s / 2f, cy - s / 2f);
        path.reset();
        path.moveTo(s * 0.50f, s * 0.90f);
        path.cubicTo(s * -0.10f, s * 0.50f, s * 0.12f, s * 0.04f, s * 0.50f, s * 0.30f);
        path.cubicTo(s * 0.88f, s * 0.04f, s * 1.10f, s * 0.50f, s * 0.50f, s * 0.90f);
        path.close();
        c.drawPath(path, orn);
        c.restore();
    }

    private void balloon(Canvas c, float cx, float cy, float w, float h, int color, float stringLen) {
        orn.setColor(color);
        tmp.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
        c.drawOval(tmp, orn);
        path.reset();
        path.moveTo(cx, cy + h / 2f);
        path.lineTo(cx - w * 0.10f, cy + h / 2f + h * 0.12f);
        path.lineTo(cx + w * 0.10f, cy + h / 2f + h * 0.12f);
        path.close();
        c.drawPath(path, orn);
        lineP.setColor(0xCCFFFFFF);
        lineP.setStrokeWidth(Math.max(1f, u));
        c.drawLine(cx, cy + h / 2f + h * 0.12f, cx + w * 0.1f, cy + h / 2f + stringLen, lineP);
        orn.setColor(0x66FFFFFF);
        tmp.set(cx - w * 0.26f, cy - h * 0.34f, cx - w * 0.08f, cy - h * 0.10f);
        c.drawOval(tmp, orn);
    }

    private static float rand(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** نقط كونفيتي موزعة على أطراف الإطار */
    private void confetti(Canvas c, int count, float rangeOut) {
        for (int i = 0; i < count; i++) {
            int edge = i % 4;
            float f = rand(i, 1);
            float off = (rand(i, 2) * 1.4f - 0.2f) * rangeOut;
            float x, y;
            if (edge == 0) { x = r.left + f * r.width(); y = r.top - off; }
            else if (edge == 1) { x = r.left + f * r.width(); y = r.bottom + off; }
            else if (edge == 2) { x = r.left - off; y = r.top + f * r.height(); }
            else { x = r.right + off; y = r.top + f * r.height(); }
            float s = (1.6f + rand(i, 3) * 2.4f) * u;
            int col = CONF[i % CONF.length];
            if (i % 3 == 0) {
                orn.setColor(col);
                tmp.set(x - s, y - s * 0.5f, x + s, y + s * 0.5f);
                c.save();
                c.rotate(rand(i, 4) * 180f, x, y);
                c.drawRect(tmp, orn);
                c.restore();
            } else {
                dot(c, x, y, s * 0.8f, col);
            }
        }
    }

    // ---------------- الإطارات ----------------
    private void ramadan(Canvas c) {
        ring(c, 0f, 2.2f * u, accent, true);
        ring(c, 6f * u, 1f * u, accent2, false);
        float cx = r.centerX();
        crescent(c, cx, r.top - 3f * u, 13f * u, accent);
        star(c, cx + 27f * u, r.top - 2f * u, 4.5f * u, 4, 0.42f, accent2);
        star(c, cx - 27f * u, r.top - 2f * u, 4.5f * u, 4, 0.42f, accent2);
        lantern(c, r.left + 24f * u, r.top + 3f * u, 17f * u);
        lantern(c, r.right - 24f * u, r.top + 3f * u, 17f * u);
        star(c, r.left + 15f * u, r.bottom - 14f * u, 6f * u, 8, 0.55f, accent);
        star(c, r.right - 15f * u, r.bottom - 14f * u, 6f * u, 8, 0.55f, accent);
        dot(c, r.left + 30f * u, r.bottom - 10f * u, 1.8f * u, accent2);
        dot(c, r.right - 30f * u, r.bottom - 10f * u, 1.8f * u, accent2);
    }

    private void eid(Canvas c) {
        ring(c, 0f, 2.2f * u, accent, true);
        ring(c, 5f * u, 1f * u, accent2, false);
        // زينة (رايات) على الحافة العلوية
        float x0 = r.left + 18f * u, x2 = r.right - 18f * u, y0 = r.top - 4f * u, cy = r.top + 16f * u;
        float cx = (x0 + x2) / 2f;
        pa.reset();
        pa.moveTo(x0, y0);
        pa.quadTo(cx, cy, x2, y0);
        lineP.setColor(accent2);
        lineP.setStrokeWidth(Math.max(1f, 1.2f * u));
        c.drawPath(pa, lineP);
        int n = Math.max(6, (int) ((x2 - x0) / (30f * u)));
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n;
            float mt = 1f - t;
            float px = mt * mt * x0 + 2f * mt * t * cx + t * t * x2;
            float py = mt * mt * y0 + 2f * mt * t * cy + t * t * y0; // نقطة على منحنى الخيط
            orn.setColor(CONF[i % CONF.length]);
            path.reset();
            path.moveTo(px - 7f * u, py);
            path.lineTo(px + 7f * u, py);
            path.lineTo(px, py + 14f * u);
            path.close();
            c.drawPath(path, orn);
        }
        star(c, r.left + 14f * u, r.bottom - 14f * u, 7f * u, 5, 0.45f, accent);
        star(c, r.right - 14f * u, r.bottom - 14f * u, 7f * u, 5, 0.45f, accent);
        confetti(c, 16, margin * 0.9f);
    }

    private void juma(Canvas c) {
        ring(c, 0f, 2.4f * u, accent, true);
        ring(c, 6f * u, 1f * u, accent2, false);
        float cx = r.centerX();
        // تاج القوس
        dot(c, cx, r.top - 11f * u, 2.6f * u, accent);
        crescent(c, cx, r.top - 5f * u, 7f * u, accent);
        // زخارف أسفل
        lineP.setColor(accent2);
        lineP.setStrokeWidth(Math.max(1f, 1f * u));
        c.drawLine(r.left + 34f * u, r.bottom - 11f * u, cx - 12f * u, r.bottom - 11f * u, lineP);
        c.drawLine(cx + 12f * u, r.bottom - 11f * u, r.right - 34f * u, r.bottom - 11f * u, lineP);
        diamond(c, cx, r.bottom - 11f * u, 5f * u, accent);
        star(c, r.left + 20f * u, r.bottom - 11f * u, 5f * u, 8, 0.5f, accent);
        star(c, r.right - 20f * u, r.bottom - 11f * u, 5f * u, 8, 0.5f, accent);
        // نجمتين على كتف القوس
        float ah = Math.min(r.height() * 0.28f, r.width() * 0.22f);
        star(c, r.left + 20f * u, r.top + ah + 8f * u, 4.5f * u, 8, 0.5f, accent2);
        star(c, r.right - 20f * u, r.top + ah + 8f * u, 4.5f * u, 8, 0.5f, accent2);
    }

    private void classic(Canvas c) {
        ring(c, 0f, 2.4f * u, accent, true);
        ring(c, 7f * u, 1f * u, accent2, false);
        float inset = 3.5f * u;
        int nx = Math.max(2, (int) ((r.width() - 48f * u) / (30f * u)));
        int ny = Math.max(1, (int) ((r.height() - 48f * u) / (30f * u)));
        for (int i = 0; i <= nx; i++) {
            float x = r.left + 24f * u + (r.width() - 48f * u) * i / nx;
            star(c, x, r.top + inset, 3.6f * u, 8, 0.55f, accent2);
            star(c, x, r.bottom - inset, 3.6f * u, 8, 0.55f, accent2);
        }
        for (int j = 1; j < ny; j++) {
            float y = r.top + 24f * u + (r.height() - 48f * u) * j / ny;
            star(c, r.left + inset, y, 3.6f * u, 8, 0.55f, accent2);
            star(c, r.right - inset, y, 3.6f * u, 8, 0.55f, accent2);
        }
        float[] cx = {r.left, r.right, r.left, r.right};
        float[] cy = {r.top, r.top, r.bottom, r.bottom};
        for (int k = 0; k < 4; k++) {
            star(c, cx[k], cy[k], 11f * u, 8, 0.58f, accent);
            dot(c, cx[k], cy[k], 3.2f * u, fillColor | 0xFF000000);
        }
    }

    private void joy(Canvas c) {
        float bob = fxLevel > 0 ? (float) Math.sin(tm * 1.6f) * 2.5f * u : 0f;
        ring(c, 0f, 2.4f * u, accent, true);
        ring(c, 5f * u, 1f * u, accent2, false);
        balloon(c, r.left + 26f * u, r.top - 2f * u + bob, 15f * u, 19f * u, CONF[0], 20f * u);
        balloon(c, r.left + 44f * u, r.top - 6f * u + bob, 13f * u, 17f * u, CONF[2], 22f * u);
        balloon(c, r.right - 26f * u, r.top - 2f * u + bob, 15f * u, 19f * u, CONF[1], 20f * u);
        balloon(c, r.right - 44f * u, r.top - 6f * u + bob, 13f * u, 17f * u, CONF[4], 22f * u);
        heart(c, r.left + 16f * u, r.bottom - 12f * u, 15f * u, accent);
        heart(c, r.right - 16f * u, r.bottom - 12f * u, 15f * u, accent);
        heart(c, r.left + 34f * u, r.bottom - 8f * u, 9f * u, accent2);
        heart(c, r.right - 34f * u, r.bottom - 8f * u, 9f * u, accent2);
        confetti(c, 14, margin * 0.8f);
    }

    private void royal(Canvas c) {
        ring(c, 0f, 2.6f * u, accent, true);
        ring(c, 5f * u, 1f * u, accent2, false);
        float[] cx = {r.left, r.right, r.left, r.right};
        float[] cy = {r.top, r.top, r.bottom, r.bottom};
        for (int k = 0; k < 4; k++) {
            diamond(c, cx[k], cy[k], 7f * u, accent);
            diamond(c, cx[k], cy[k], 3f * u, fillColor | 0xFF000000);
        }
        float mx = r.centerX(), my = r.centerY();
        diamond(c, mx, r.top, 5f * u, accent);
        diamond(c, mx, r.bottom, 5f * u, accent);
        diamond(c, r.left, my, 4f * u, accent);
        diamond(c, r.right, my, 4f * u, accent);
        dot(c, mx - 14f * u, r.top, 1.8f * u, accent2);
        dot(c, mx + 14f * u, r.top, 1.8f * u, accent2);
        dot(c, mx - 14f * u, r.bottom, 1.8f * u, accent2);
        dot(c, mx + 14f * u, r.bottom, 1.8f * u, accent2);
    }

    private void neon2(Canvas c) {
        ring(c, 2f * u, 2.6f * u, accent, true);
        ring(c, 9f * u, 1.6f * u, accent2, true);
    }

    private void night(Canvas c) {
        ring(c, 0f, 1.8f * u, accent, true);
        crescent(c, r.right - 30f * u, r.top + 2f * u, 13f * u, accent);
        star(c, r.right - 8f * u, r.top - 3f * u, 4f * u, 4, 0.4f, accent2);
        for (int i = 0; i < 16; i++) {
            int edge = i % 4;
            float f = rand(i, 5);
            float off = (rand(i, 6) * 1.5f - 0.3f) * margin * 0.8f;
            float x, y;
            if (edge == 0) { x = r.left + f * r.width(); y = r.top - off; }
            else if (edge == 1) { x = r.left + f * r.width(); y = r.bottom + off; }
            else if (edge == 2) { x = r.left - off; y = r.top + f * r.height(); }
            else { x = r.right + off; y = r.top + f * r.height(); }
            float s = (1.6f + rand(i, 7) * 3.2f) * u;
            star(c, x, y, s, i % 2 == 0 ? 4 : 5, i % 2 == 0 ? 0.4f : 0.5f, i % 3 == 0 ? accent : accent2);
        }
    }
}
