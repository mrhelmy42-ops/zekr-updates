package com.zekr.core.draw;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * إطار الهلال النيون: قوسين (خارجي بلون الهلال + داخلي بلون تاني) بينتهوا عند نفس الطرفين، وحواليهم توهّج.
 * المربع كله = نصف قطر الهلال × 2 × 1.15 (الهامش للتوهّج). الساعة والتاريخ بيتحطوا في تجويف الهلال فوقه.
 */
public class CrescentView extends View {
    public static final float MARGIN = 1.15f;
    public int outer = 0xFF00F0FF, inner = 0xFFFFD700, glow = 0xFF00F0FF;
    public float thickPx = 6f;
    /** تمدد أفقي/رأسي (١ = أصلي) وزاوية تدوير بالدرجات. المربع بيتحسب على أكبر تمدد علشان التدوير ما يقصّش */
    public float scaleW = 1f, scaleH = 1f, rot = 0f;
    /** قوة التوهّج (٠ = حاد من غير هالة). من غير blur ولا shadow: خط أعرض شفّاف بس */
    public float glowK = 0.6f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public CrescentView(Context c) {
        super(c);
    }

    /** مسار قوس لدايرة (cx,cy,r) بين نقطتين على الدايرة الكبيرة بزاويتين a1 (الطرف العلوي) و a2 (الطرف السفلي) */
    private void arc(float cx, float cy, float r, float tx, float ty, float bx, float by, float ox, float oy) {
        float sT = (float) Math.toDegrees(Math.atan2(ty - cy, tx - cx));
        float sB = (float) Math.toDegrees(Math.atan2(by - cy, bx - cx));
        float delta = ((sT - sB) % 360f + 360f) % 360f;
        float sweep = -delta; // عكس عقارب الساعة (من فوق للشمال)
        float mx = (tx + bx) / 2f, my = (ty + by) / 2f;
        double mid = Math.toRadians(sT + sweep / 2f);
        float px = cx + (float) Math.cos(mid) * r, py = cy + (float) Math.sin(mid) * r;
        // لازم منتصف القوس يبقى ناحية مركز الدايرة الكبيرة من الوتر (الجهة الكبيرة)
        if ((px - mx) * (ox - mx) + (py - my) * (oy - my) < 0) sweep = 360f + sweep;
        path.reset();
        path.addArc(new RectF(cx - r, cy - r, cx + r, cy + r), sT, sweep);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private void stroke(Canvas cv, int color, float w) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        if (glowK > 0.01f) { // هالة خفيفة: خط أعرض شفاف بلون التوهّج (من غير تغبيش)
            p.setStrokeWidth(w * (1.8f + 1.2f * glowK));
            p.setColor((glow & 0x00FFFFFF) | (Math.round(60f * Math.min(1.5f, glowK)) << 24));
            cv.drawPath(path, p);
        }
        p.setStrokeWidth(w);
        p.setColor(color);
        cv.drawPath(path, p);
        p.setStrokeWidth(w * 0.35f);
        p.setColor(mix(color, 0xFFFFFFFF, 0.65f)); // قلب أبيض خفيف زي النيون الحقيقي
        cv.drawPath(path, p);
    }

    @Override protected void onDraw(Canvas cv) {
        float R = Math.min(getWidth(), getHeight()) / 2f / MARGIN / Math.max(1f, Math.max(scaleW, scaleH));
        if (R < 6f) return;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        cv.save();
        cv.rotate(rot, cx, cy);
        cv.scale(scaleW, scaleH, cx, cy);
        float a1 = (float) Math.toRadians(-84), a2 = (float) Math.toRadians(22); // طرفي الهلال (فوق ويمين تحت)
        float tx = cx + (float) Math.cos(a1) * R, ty = cy + (float) Math.sin(a1) * R;
        float bx = cx + (float) Math.cos(a2) * R, by = cy + (float) Math.sin(a2) * R;
        float w = Math.max(2f, Math.min(thickPx, R * 0.16f));
        // الخارجي: دايرة المركز
        arc(cx, cy, R, tx, ty, bx, by, cx, cy);
        stroke(cv, outer, w);
        // الداخلي: دايرة أصغر بتعدّي من نفس الطرفين (مركزها أقرب للوتر)
        float mx = (tx + bx) / 2f, my = (ty + by) / 2f;
        float dx = cx - mx, dy = cy - my, dl = (float) Math.sqrt(dx * dx + dy * dy);
        float h = (float) Math.hypot(tx - bx, ty - by) / 2f, r2 = R * 0.93f;
        if (r2 > h && dl > 0f) {
            float s = (float) Math.sqrt(r2 * r2 - h * h);
            float c2x = mx + dx / dl * s, c2y = my + dy / dl * s;
            arc(c2x, c2y, r2, tx, ty, bx, by, cx, cy);
            stroke(cv, inner, w * 0.8f);
        }
        cv.restore();
    }
}
