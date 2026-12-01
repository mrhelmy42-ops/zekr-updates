package com.zekr.core.draw;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** أشكال إسلامية ومناسبات مرسومة بالكود (بدون صور): مأذنة، مسجد، هلال، فانوس، كعبة، نجمة، قلب، بالون، هدية */
public class ShapeView extends View {
    public static final int NONE = 0, MINARET = 1, MOSQUE = 2, CRESCENT = 3, LANTERN = 4, KAABA = 5,
            STAR = 6, HEART = 7, BALLOON = 8, GIFT = 9, MUEZZIN = 10, STAND = 11, SAJID = 12;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private int kind = NONE, color = 0xFFFFD700, accent = 0xFFFFFFFF;
    private boolean glowOn = false;

    public ShapeView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        fill.setStyle(Paint.Style.FILL);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        glow.setStyle(Paint.Style.FILL);
    }

    public void set(int kind, int color, int accent, boolean glowOn) {
        this.kind = kind;
        this.color = color;
        this.accent = accent;
        this.glowOn = glowOn;
        invalidate();
    }

    /** مجموعة الأشكال: يرسم الشكل جوّه مربع 0..s */
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h);
        if (s <= 0 || kind == NONE) return;
        c.save();
        c.translate((w - s) / 2f, (h - s) / 2f);
        line.setStrokeWidth(Math.max(1.5f, s * 0.035f));
        fill.setColor(color);
        line.setColor(accent);
        if (glowOn) {
            fill.setShadowLayer(s * 0.10f, 0f, 0f, color);
        } else {
            fill.clearShadowLayer();
        }
        switch (kind) {
            case MINARET: minaret(c, s); break;
            case MOSQUE: mosque(c, s); break;
            case CRESCENT: crescent(c, s); break;
            case LANTERN: lantern(c, s); break;
            case KAABA: kaaba(c, s); break;
            case STAR: star(c, s / 2f, s / 2f, s * 0.46f, 8, 0.62f); break;
            case HEART: heart(c, s); break;
            case BALLOON: balloon(c, s); break;
            case GIFT: gift(c, s); break;
            case MUEZZIN: muezzin(c, s); break;
            case STAND: stand(c, s); break;
            case SAJID: sajid(c, s); break;
            default: break;
        }
        c.restore();
    }

    // ---------- أشكال مساعدة ----------

    /** نجمة بعدد أطراف n، نسبة نصف القطر الداخلي ratio */
    static void starPath(Path p, float cx, float cy, float r, int n, float ratio) {
        p.reset();
        for (int i = 0; i < n * 2; i++) {
            double a = -Math.PI / 2 + i * Math.PI / n;
            float rr = (i % 2 == 0) ? r : r * ratio;
            float x = cx + (float) Math.cos(a) * rr;
            float y = cy + (float) Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
    }

    private void star(Canvas c, float cx, float cy, float r, int n, float ratio) {
        starPath(path, cx, cy, r, n, ratio);
        c.drawPath(path, fill);
        c.drawPath(path, line);
        // مركز النجمة
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(accent);
        c.drawCircle(cx, cy, r * 0.16f, dot);
    }

    /** قبة بصيلة: من (cx-r) إلى (cx+r) قاعدتها عند y=base وقمتها عند y=top */
    private void dome(Path p, float cx, float base, float r, float top) {
        p.moveTo(cx - r, base);
        p.cubicTo(cx - r * 1.25f, base - (base - top) * 0.55f, cx - r * 0.25f, base - (base - top) * 0.75f, cx, top);
        p.cubicTo(cx + r * 0.25f, base - (base - top) * 0.75f, cx + r * 1.25f, base - (base - top) * 0.55f, cx + r, base);
        p.close();
    }

    private void minaret(Canvas c, float s) {
        // سنّ المئذنة
        path.reset();
        path.moveTo(s * 0.50f, s * 0.02f);              // قمة
        path.lineTo(s * 0.57f, s * 0.20f);
        path.lineTo(s * 0.43f, s * 0.20f);
        path.close();
        c.drawPath(path, fill);
        // الهلال الصغير أعلى المئذنة
        Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        p2.setColor(accent);
        c.drawCircle(s * 0.50f, s * 0.03f, s * 0.025f, p2);
        // الكابينة العلوية (الشرفة الصغيرة)
        rf.set(s * 0.40f, s * 0.20f, s * 0.60f, s * 0.30f);
        c.drawRoundRect(rf, s * 0.03f, s * 0.03f, fill);
        // الجذع العلوي
        rf.set(s * 0.43f, s * 0.30f, s * 0.57f, s * 0.55f);
        c.drawRect(rf, fill);
        // الشرفة الكبيرة
        rf.set(s * 0.32f, s * 0.55f, s * 0.68f, s * 0.61f);
        c.drawRoundRect(rf, s * 0.02f, s * 0.02f, fill);
        // الجذع السفلي
        rf.set(s * 0.37f, s * 0.61f, s * 0.63f, s * 0.92f);
        c.drawRect(rf, fill);
        // شبابيك
        Paint w = new Paint(Paint.ANTI_ALIAS_FLAG);
        w.setColor(accent);
        for (int i = 0; i < 2; i++) {
            float y = s * (0.68f + i * 0.12f);
            rf.set(s * 0.46f, y, s * 0.54f, y + s * 0.08f);
            c.drawRoundRect(rf, s * 0.04f, s * 0.04f, w);
        }
        // القاعدة
        rf.set(s * 0.30f, s * 0.92f, s * 0.70f, s * 0.97f);
        c.drawRoundRect(rf, s * 0.02f, s * 0.02f, fill);
    }

    private void mosque(Canvas c, float s) {
        // مئذنتين
        for (int side = 0; side < 2; side++) {
            float cx = side == 0 ? s * 0.12f : s * 0.88f;
            rf.set(cx - s * 0.05f, s * 0.30f, cx + s * 0.05f, s * 0.92f);
            c.drawRect(rf, fill);
            rf.set(cx - s * 0.08f, s * 0.46f, cx + s * 0.08f, s * 0.51f);
            c.drawRect(rf, fill);
            path.reset();
            path.moveTo(cx, s * 0.12f);
            path.lineTo(cx + s * 0.065f, s * 0.30f);
            path.lineTo(cx - s * 0.065f, s * 0.30f);
            path.close();
            c.drawPath(path, fill);
        }
        // القبة الصغيرتين
        for (int side = 0; side < 2; side++) {
            float cx = side == 0 ? s * 0.30f : s * 0.70f;
            path.reset();
            dome(path, cx, s * 0.62f, s * 0.11f, s * 0.44f);
            c.drawPath(path, fill);
        }
        // القبة الكبيرة
        path.reset();
        dome(path, s * 0.50f, s * 0.62f, s * 0.20f, s * 0.20f);
        c.drawPath(path, fill);
        // الهلال على القبة
        Paint cr = new Paint(Paint.ANTI_ALIAS_FLAG);
        cr.setColor(accent);
        c.drawCircle(s * 0.50f, s * 0.13f, s * 0.03f, cr);
        c.drawRect(s * 0.495f, s * 0.14f, s * 0.505f, s * 0.21f, cr);
        // المبنى
        rf.set(s * 0.20f, s * 0.62f, s * 0.80f, s * 0.92f);
        c.drawRect(rf, fill);
        // الباب (قوس)
        Paint door = new Paint(Paint.ANTI_ALIAS_FLAG);
        door.setColor(accent);
        path.reset();
        path.moveTo(s * 0.43f, s * 0.92f);
        path.lineTo(s * 0.43f, s * 0.74f);
        path.quadTo(s * 0.50f, s * 0.60f, s * 0.57f, s * 0.74f);
        path.lineTo(s * 0.57f, s * 0.92f);
        path.close();
        c.drawPath(path, door);
        // شبابيك صغيرة
        for (int i = 0; i < 2; i++) {
            float cx = i == 0 ? s * 0.30f : s * 0.70f;
            rf.set(cx - s * 0.035f, s * 0.70f, cx + s * 0.035f, s * 0.80f);
            c.drawRoundRect(rf, s * 0.035f, s * 0.035f, door);
        }
        // الأرضية
        rf.set(s * 0.04f, s * 0.92f, s * 0.96f, s * 0.97f);
        c.drawRoundRect(rf, s * 0.02f, s * 0.02f, fill);
    }

    private void crescent(Canvas c, float s) {
        // هلال: دايرة كبيرة ناقص دايرة مزاحة
        Path a = new Path();
        a.addCircle(s * 0.46f, s * 0.52f, s * 0.38f, Path.Direction.CW);
        Path b = new Path();
        b.addCircle(s * 0.60f, s * 0.46f, s * 0.31f, Path.Direction.CW);
        path.reset();
        if (android.os.Build.VERSION.SDK_INT >= 19) {
            path.op(a, b, Path.Op.DIFFERENCE);
            c.drawPath(path, fill);
        } else {
            c.drawPath(a, fill);
        }
        // نجمة صغيرة
        starPath(path, s * 0.74f, s * 0.36f, s * 0.12f, 5, 0.45f);
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setColor(accent);
        c.drawPath(path, sp);
    }

    private void lantern(Canvas c, float s) {
        // الحلقة
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(accent);
        ring.setStrokeWidth(Math.max(1.5f, s * 0.03f));
        rf.set(s * 0.43f, s * 0.00f, s * 0.57f, s * 0.12f);
        c.drawOval(rf, ring);
        // غطاء علوي
        path.reset();
        path.moveTo(s * 0.50f, s * 0.10f);
        path.lineTo(s * 0.72f, s * 0.26f);
        path.lineTo(s * 0.28f, s * 0.26f);
        path.close();
        c.drawPath(path, fill);
        // الجسم (سداسي ممتلئ)
        path.reset();
        path.moveTo(s * 0.28f, s * 0.26f);
        path.lineTo(s * 0.72f, s * 0.26f);
        path.lineTo(s * 0.80f, s * 0.50f);
        path.lineTo(s * 0.72f, s * 0.74f);
        path.lineTo(s * 0.28f, s * 0.74f);
        path.lineTo(s * 0.20f, s * 0.50f);
        path.close();
        c.drawPath(path, fill);
        // زجاج مضيء (القلب)
        Paint gl = new Paint(Paint.ANTI_ALIAS_FLAG);
        gl.setColor(accent);
        gl.setAlpha(190);
        rf.set(s * 0.36f, s * 0.31f, s * 0.64f, s * 0.69f);
        c.drawRoundRect(rf, s * 0.12f, s * 0.12f, gl);
        c.drawLine(s * 0.50f, s * 0.31f, s * 0.50f, s * 0.69f, line);
        c.drawLine(s * 0.36f, s * 0.50f, s * 0.64f, s * 0.50f, line);
        // القاعدة
        path.reset();
        path.moveTo(s * 0.30f, s * 0.74f);
        path.lineTo(s * 0.70f, s * 0.74f);
        path.lineTo(s * 0.62f, s * 0.88f);
        path.lineTo(s * 0.38f, s * 0.88f);
        path.close();
        c.drawPath(path, fill);
        rf.set(s * 0.34f, s * 0.88f, s * 0.66f, s * 0.94f);
        c.drawRoundRect(rf, s * 0.02f, s * 0.02f, fill);
    }

    private void kaaba(Canvas c, float s) {
        // مجسم بسيط: واجهة + جانب
        Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG);
        dark.setColor(0xFF15151A);
        Paint dark2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        dark2.setColor(0xFF24242C);
        path.reset();
        path.moveTo(s * 0.12f, s * 0.30f);
        path.lineTo(s * 0.62f, s * 0.30f);
        path.lineTo(s * 0.62f, s * 0.90f);
        path.lineTo(s * 0.12f, s * 0.90f);
        path.close();
        c.drawPath(path, dark);
        path.reset();
        path.moveTo(s * 0.62f, s * 0.30f);
        path.lineTo(s * 0.90f, s * 0.20f);
        path.lineTo(s * 0.90f, s * 0.80f);
        path.lineTo(s * 0.62f, s * 0.90f);
        path.close();
        c.drawPath(path, dark2);
        path.reset();
        path.moveTo(s * 0.12f, s * 0.30f);
        path.lineTo(s * 0.40f, s * 0.20f);
        path.lineTo(s * 0.90f, s * 0.20f);
        path.lineTo(s * 0.62f, s * 0.30f);
        path.close();
        c.drawPath(path, dark2);
        // الحزام الذهبي
        Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
        gold.setColor(color);
        if (glowOn) gold.setShadowLayer(s * 0.08f, 0f, 0f, color);
        path.reset();
        path.moveTo(s * 0.12f, s * 0.42f);
        path.lineTo(s * 0.62f, s * 0.42f);
        path.lineTo(s * 0.62f, s * 0.50f);
        path.lineTo(s * 0.12f, s * 0.50f);
        path.close();
        c.drawPath(path, gold);
        path.reset();
        path.moveTo(s * 0.62f, s * 0.42f);
        path.lineTo(s * 0.90f, s * 0.33f);
        path.lineTo(s * 0.90f, s * 0.41f);
        path.lineTo(s * 0.62f, s * 0.50f);
        path.close();
        c.drawPath(path, gold);
        // باب ذهبي
        rf.set(s * 0.22f, s * 0.60f, s * 0.36f, s * 0.90f);
        c.drawRoundRect(rf, s * 0.01f, s * 0.01f, gold);
    }

    private void heart(Canvas c, float s) {
        path.reset();
        path.moveTo(s * 0.50f, s * 0.88f);
        path.cubicTo(s * -0.10f, s * 0.50f, s * 0.12f, s * 0.04f, s * 0.50f, s * 0.30f);
        path.cubicTo(s * 0.88f, s * 0.04f, s * 1.10f, s * 0.50f, s * 0.50f, s * 0.88f);
        path.close();
        c.drawPath(path, fill);
        // لمعة
        Paint hl = new Paint(Paint.ANTI_ALIAS_FLAG);
        hl.setColor(accent);
        hl.setAlpha(150);
        rf.set(s * 0.20f, s * 0.22f, s * 0.34f, s * 0.36f);
        c.drawOval(rf, hl);
    }

    private void balloon(Canvas c, float s) {
        rf.set(s * 0.22f, s * 0.04f, s * 0.78f, s * 0.70f);
        c.drawOval(rf, fill);
        // عقدة
        path.reset();
        path.moveTo(s * 0.50f, s * 0.70f);
        path.lineTo(s * 0.44f, s * 0.78f);
        path.lineTo(s * 0.56f, s * 0.78f);
        path.close();
        c.drawPath(path, fill);
        // خيط
        Paint th = new Paint(Paint.ANTI_ALIAS_FLAG);
        th.setStyle(Paint.Style.STROKE);
        th.setColor(accent);
        th.setStrokeWidth(Math.max(1.5f, s * 0.025f));
        path.reset();
        path.moveTo(s * 0.50f, s * 0.78f);
        path.cubicTo(s * 0.38f, s * 0.84f, s * 0.62f, s * 0.90f, s * 0.50f, s * 0.98f);
        c.drawPath(path, th);
        // لمعة
        Paint hl = new Paint(Paint.ANTI_ALIAS_FLAG);
        hl.setColor(accent);
        hl.setAlpha(140);
        rf.set(s * 0.32f, s * 0.14f, s * 0.42f, s * 0.30f);
        c.drawOval(rf, hl);
    }

    private void gift(Canvas c, float s) {
        // علبة
        rf.set(s * 0.12f, s * 0.38f, s * 0.88f, s * 0.92f);
        c.drawRoundRect(rf, s * 0.04f, s * 0.04f, fill);
        // الغطاء
        rf.set(s * 0.08f, s * 0.28f, s * 0.92f, s * 0.42f);
        c.drawRoundRect(rf, s * 0.03f, s * 0.03f, fill);
        // الشريط
        Paint rb = new Paint(Paint.ANTI_ALIAS_FLAG);
        rb.setColor(accent);
        c.drawRect(s * 0.455f, s * 0.28f, s * 0.545f, s * 0.92f, rb);
        // الفيونكة
        path.reset();
        path.moveTo(s * 0.50f, s * 0.28f);
        path.cubicTo(s * 0.20f, s * 0.00f, s * 0.14f, s * 0.26f, s * 0.50f, s * 0.28f);
        c.drawPath(path, rb);
        path.reset();
        path.moveTo(s * 0.50f, s * 0.28f);
        path.cubicTo(s * 0.80f, s * 0.00f, s * 0.86f, s * 0.26f, s * 0.50f, s * 0.28f);
        c.drawPath(path, rb);
    }

    // ---------- أشكال بشرية بسيطة (ظلال بدون ملامح) ----------
    private Paint limb(float s, int col) {
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setStyle(Paint.Style.STROKE);
        q.setStrokeCap(Paint.Cap.ROUND);
        q.setStrokeJoin(Paint.Join.ROUND);
        q.setStrokeWidth(s * 0.075f);
        q.setColor(col);
        if (glowOn) q.setShadowLayer(s * 0.06f, 0f, 0f, col);
        return q;
    }

    private void robe(Canvas c, float s, float top, float bottom, float topHalf, float botHalf) {
        path.reset();
        path.moveTo(s * (0.5f - topHalf), top);
        path.lineTo(s * (0.5f + topHalf), top);
        path.lineTo(s * (0.5f + botHalf), bottom);
        path.lineTo(s * (0.5f - botHalf), bottom);
        path.close();
        c.drawPath(path, fill);
    }

    /** مؤذن: إيدين مرفوعين عند الودنين + عمامة */
    private void muezzin(Canvas c, float s) {
        Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
        d.setColor(accent);
        c.drawCircle(s * 0.5f, s * 0.22f, s * 0.085f, fill);
        rf.set(s * 0.40f, s * 0.08f, s * 0.60f, s * 0.20f);
        c.drawOval(rf, fill);
        c.drawRect(s * 0.41f, s * 0.17f, s * 0.59f, s * 0.19f, d);
        robe(c, s, s * 0.32f, s * 0.95f, 0.13f, 0.27f);
        Paint a = limb(s, color);
        path.reset();
        path.moveTo(s * 0.38f, s * 0.38f);
        path.lineTo(s * 0.26f, s * 0.32f);
        path.lineTo(s * 0.36f, s * 0.19f);
        c.drawPath(path, a);
        path.reset();
        path.moveTo(s * 0.62f, s * 0.38f);
        path.lineTo(s * 0.74f, s * 0.32f);
        path.lineTo(s * 0.64f, s * 0.19f);
        c.drawPath(path, a);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setStyle(Paint.Style.STROKE);
        g.setStrokeWidth(s * 0.03f);
        g.setColor(accent);
        c.drawLine(s * 0.5f, s * 0.44f, s * 0.5f, s * 0.9f, g);
    }

    /** مصلٍّ واقف (قيام): إيدين على الصدر + طاقية */
    private void stand(Canvas c, float s) {
        Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
        d.setColor(accent);
        c.drawCircle(s * 0.5f, s * 0.20f, s * 0.085f, fill);
        path.reset();
        path.moveTo(s * 0.415f, s * 0.19f);
        path.quadTo(s * 0.5f, s * 0.05f, s * 0.585f, s * 0.19f);
        path.close();
        c.drawPath(path, d);
        robe(c, s, s * 0.30f, s * 0.95f, 0.14f, 0.26f);
        Paint a = limb(s, color);
        path.reset();
        path.moveTo(s * 0.37f, s * 0.36f);
        path.lineTo(s * 0.42f, s * 0.52f);
        path.lineTo(s * 0.58f, s * 0.47f);
        c.drawPath(path, a);
        path.reset();
        path.moveTo(s * 0.63f, s * 0.36f);
        path.lineTo(s * 0.60f, s * 0.50f);
        c.drawPath(path, a);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setColor(accent);
        g.setAlpha(150);
        rf.set(s * 0.10f, s * 0.94f, s * 0.90f, s * 0.985f);
        c.drawRoundRect(rf, s * 0.02f, s * 0.02f, g);
    }

    /** مصلٍّ ساجد */
    private void sajid(Canvas c, float s) {
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setColor(accent);
        g.setAlpha(150);
        rf.set(s * 0.04f, s * 0.90f, s * 0.96f, s * 0.95f);
        c.drawRoundRect(rf, s * 0.02f, s * 0.02f, g);
        c.drawCircle(s * 0.20f, s * 0.78f, s * 0.085f, fill);
        Paint a = limb(s, color);
        a.setStrokeWidth(s * 0.14f);
        path.reset();
        path.moveTo(s * 0.30f, s * 0.70f);
        path.cubicTo(s * 0.42f, s * 0.30f, s * 0.60f, s * 0.28f, s * 0.70f, s * 0.52f);
        path.lineTo(s * 0.78f, s * 0.80f);
        c.drawPath(path, a);
        a.setStrokeWidth(s * 0.075f);
        c.drawLine(s * 0.78f, s * 0.82f, s * 0.92f, s * 0.84f, a);
        c.drawLine(s * 0.31f, s * 0.72f, s * 0.24f, s * 0.88f, a);
    }
}
