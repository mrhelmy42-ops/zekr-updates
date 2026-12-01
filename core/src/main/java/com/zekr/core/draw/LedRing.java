package com.zekr.core.draw;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;

/**
 * شريط LED بيلف حوالين أي إطار (نقطة بذيل مضيء) + حلقة تقدّم (بتتملي لحد الصلاة الجاية).
 * mode: ٠ مقفول، ١ لون واحد، ٢ لونين (الذيل → الرأس)، ٣ ألوان متغيرة (قوس قزح)
 */
public class LedRing {
    public int mode = 0, c1 = 0xFF00F0FF, c2 = 0xFFFF2DAA;
    public float speed = 5f;      // ١..١٠
    public float thickPx = 4f;    // سُمك الشريط
    public float lenPct = 35f;    // طول الذيل كنسبة من المحيط
    public boolean perf = false;  // وضع الأداء: أجزاء أقل وإطارات أقل
    public float progress = -1f;  // ٠..١ ، سالب = حلقة التقدم مقفولة
    public int ringColor = 0xFFFFC107;
    public float ringThickPx = 4f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path seg = new Path();
    private final PathMeasure pm = new PathMeasure();
    private final RectF tmp = new RectF();

    public LedRing() {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    public boolean active() { return mode != 0 || progress >= 0f; }

    /** مسار مستطيل مستدير بيبدأ من منتصف الحافة العلوية ويلف مع عقارب الساعة */
    public static Path roundRectPath(RectF r, float rad, Path out) {
        float rd = Math.max(1f, Math.min(rad, Math.min(r.width(), r.height()) / 2f));
        float cx = r.centerX();
        out.reset();
        out.moveTo(cx, r.top);
        out.lineTo(r.right - rd, r.top);
        out.arcTo(new RectF(r.right - 2 * rd, r.top, r.right, r.top + 2 * rd), -90f, 90f);
        out.lineTo(r.right, r.bottom - rd);
        out.arcTo(new RectF(r.right - 2 * rd, r.bottom - 2 * rd, r.right, r.bottom), 0f, 90f);
        out.lineTo(r.left + rd, r.bottom);
        out.arcTo(new RectF(r.left, r.bottom - 2 * rd, r.left + 2 * rd, r.bottom), 90f, 90f);
        out.lineTo(r.left, r.top + rd);
        out.arcTo(new RectF(r.left, r.top, r.left + 2 * rd, r.top + 2 * rd), 180f, 90f);
        out.close();
        return out;
    }

    private void part(Canvas c, float a, float b, float total) {
        if (b <= a) return;
        seg.reset();
        pm.getSegment(Math.max(0f, a), Math.min(total, b), seg, true);
        c.drawPath(seg, p);
    }

    private static int mix(int a, int b, float t) {
        return Color.argb(255,
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    /** يرسم الحلقة والـ LED على المسار المعطى */
    public void draw(Canvas c, Path path) {
        if (!active()) return;
        pm.setPath(path, true);
        float total = pm.getLength();
        if (total < 10f) return;

        if (progress >= 0f) {
            p.clearShadowLayer();
            p.setStrokeWidth(ringThickPx);
            p.setColor(ringColor);
            p.setAlpha(55);
            c.drawPath(path, p);
            p.setColor(ringColor);
            p.setAlpha(255);
            part(c, 0f, total * Math.max(0.01f, Math.min(1f, progress)), total);
        }

        if (mode == 0) return;
        long now = System.currentTimeMillis();
        float lap = 12000f / Math.max(1f, speed);
        float pos = (now % (long) lap) / lap * total;
        float len = total * Math.max(8f, Math.min(95f, lenPct)) / 100f;
        int n = perf ? 9 : 26;
        float sl = len / n;
        p.setStrokeWidth(thickPx);
        for (int i = 0; i < n; i++) {
            float t = (i + 1) / (float) n;
            int col;
            if (mode == 1) col = c1;
            else if (mode == 2) col = mix(c1, c2, t);
            else col = Color.HSVToColor(new float[]{((pos / total) * 360f + t * 140f + now / 40f) % 360f, 0.85f, 1f});
            p.setColor(col);
            p.setAlpha((int) (255 * t * t));
            if (!perf && i == n - 1) p.setShadowLayer(thickPx * 1.8f, 0f, 0f, col); else p.clearShadowLayer();
            float s0 = pos - len + i * sl, s1 = s0 + sl + 0.6f;
            if (s0 < 0f) {
                part(c, total + s0, total, total);
                part(c, 0f, Math.max(0f, s1), total);
            } else if (s1 > total) {
                part(c, s0, total, total);
                part(c, 0f, s1 - total, total);
            } else {
                part(c, s0, s1, total);
            }
        }
        p.clearShadowLayer();
        p.setAlpha(255);
    }

    public void draw(Canvas c, RectF r, float rad) {
        draw(c, roundRectPath(r, rad, new Path()));
    }
}
