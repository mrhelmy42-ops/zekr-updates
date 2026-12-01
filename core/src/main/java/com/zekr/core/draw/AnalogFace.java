package com.zekr.core.draw;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.View;

import com.zekr.core.R;

import java.util.Calendar;

/**
 * ساعة عقارب هجينة (عقارب + ساعة رقمية تحتها) بثلاث تصاميم، والذكر ممكن يلف دائري حوالين الساعة.
 * style: 1 الهلال الذهبي (صورة مجسمة + رسم فوقها)، 2 كلاسيك فخم (إطار معدني + نيون)، 3 مودرن دائري (حلقة تقدم).
 * الرسم كله نسبةً لنصف القطر فبيتكبّر ويتصغّر مع المربع.
 */
public class AnalogFace extends View {
    public int style = 1;
    public int accent = 0xFFFFD700;
    public boolean secs = false, ringDhikr = false;
    public String digital = "", dhikr = null;
    public String n12 = "12", n3 = "3", n6 = "6", n9 = "9";
    public Typeface tf = Typeface.DEFAULT_BOLD;
    /** للاختبار: وقت ثابت بدل الحالي (-1 = الحالي) */
    public long fixedTime = -1;

    private static final int GOLD1 = 0xFFFBEB9A, GOLD2 = 0xFFE0AE3C, GOLD3 = 0xFF9A6A1C, GLOW = 0xCCFFC933;
    // هندسة التجويف جوه صورة الهلال (نسب من الصورة بعد القص): مركز الوش ونصف قطره
    private static final float IMG_ASPECT = 495f / 480f, HOLE_X = 0.5774f, HOLE_Y = 0.4607f, HOLE_R = 0.3597f;
    private static Bitmap crescentBmp;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public AnalogFace(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_SOFTWARE, null); // علشان التوهّج (setShadowLayer) يشتغل على كل الإصدارات
    }

    public void setNumerals(String a, String b, String c, String d) { n12 = a; n3 = b; n6 = c; n9 = d; }

    private void glow(int color, float r) { p.setShadowLayer(r, 0f, 0f, color); }

    private void noGlow() { p.clearShadowLayer(); }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    @Override protected void onDraw(Canvas cv) {
        float R = Math.min(getWidth(), getHeight()) / 2f * 0.98f;
        if (R <= 4) return;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        boolean ring = ringDhikr && dhikr != null && !dhikr.isEmpty();
        float Rc = ringDhikr ? R * 0.72f : R;
        Calendar cal = Calendar.getInstance();
        if (fixedTime >= 0) cal.setTimeInMillis(fixedTime);
        int h = cal.get(Calendar.HOUR), m = cal.get(Calendar.MINUTE), s = cal.get(Calendar.SECOND);
        float hAng = (h + m / 60f) * 30f, mAng = (m + s / 60f) * 6f, sAng = s * 6f;
        switch (style) {
            case 2: luxe(cv, cx, cy, Rc, hAng, mAng, sAng); break;
            case 3: modern(cv, cx, cy, Rc, hAng, mAng, sAng, s); break;
            default: crescent(cv, cx, cy, Rc, hAng, mAng, sAng);
        }
        if (ring) ringText(cv, cx, cy, R);
    }

    // ---------- أدوات الرسم ----------
    /** عقرب مدبّب بظل: قاعدة عريضة وطرف رفيع */
    private void kite(Canvas cv, float cx, float cy, float ang, float len, float tail, float w, int c1, int c2) {
        double a = Math.toRadians(ang - 90);
        float dx = (float) Math.cos(a), dy = (float) Math.sin(a), nx = -dy, ny = dx;
        path.reset();
        path.moveTo(cx - dx * tail, cy - dy * tail);
        path.lineTo(cx + nx * w, cy + ny * w);
        path.lineTo(cx + dx * len, cy + dy * len);
        path.lineTo(cx - nx * w, cy - ny * w);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx + nx * w, cy + ny * w, cx - nx * w, cy - ny * w, c1, c2, Shader.TileMode.CLAMP));
        p.setShadowLayer(w * 1.4f, w * 0.5f, w * 0.7f, 0xCC000000);
        cv.drawPath(path, p);
        p.setShader(null);
        noGlow();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, w * 0.18f));
        p.setColor(mix(c2, 0xFF000000, 0.45f));
        cv.drawPath(path, p);
    }

    private void thin(Canvas cv, float cx, float cy, float ang, float len, float tail, float w, int color, int glowC) {
        double a = Math.toRadians(ang - 90);
        float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w);
        p.setColor(color);
        if (glowC != 0) glow(glowC, w * 3f); else p.setShadowLayer(w * 1.5f, w * 0.4f, w * 0.6f, 0xAA000000);
        cv.drawLine(cx - dx * tail, cy - dy * tail, cx + dx * len, cy + dy * len, p);
        noGlow();
    }

    private void hub(Canvas cv, float cx, float cy, float r, int c1, int c2) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f, c1, c2, Shader.TileMode.CLAMP));
        p.setShadowLayer(r * 0.6f, 0f, r * 0.3f, 0xCC000000);
        cv.drawCircle(cx, cy, r, p);
        p.setShader(null);
        noGlow();
    }

    private void numerals(Canvas cv, float cx, float cy, float rad, float size, int c1, int c2, int glowC) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setShader(new LinearGradient(0, cy - rad - size, 0, cy + rad + size, c1, c2, Shader.TileMode.CLAMP));
        if (glowC != 0) glow(glowC, size * 0.4f);
        float off = size * 0.35f;
        cv.drawText(n12, cx, cy - rad + off, p);
        cv.drawText(n3, cx + rad, cy + off, p);
        cv.drawText(n6, cx, cy + rad + off, p);
        cv.drawText(n9, cx - rad, cy + off, p);
        p.setShader(null);
        noGlow();
    }

    /** الساعة الرقمية المدمجة (أو الذكر لو الدائري مقفول) داخل شاشة صغيرة */
    private void digitalBox(Canvas cv, float cx, float cy, float w, float h, int fill, int stroke, int text, int glowC) {
        String t = dhikr != null && !ringDhikr ? dhikr : digital;
        if (t == null || t.isEmpty()) return;
        RectF r = new RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        cv.drawRoundRect(r, h * 0.28f, h * 0.28f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, h * 0.04f));
        p.setColor(stroke);
        cv.drawRoundRect(r, h * 0.28f, h * 0.28f, p);
        p.setStyle(Paint.Style.FILL);
        boolean dk = dhikr != null && !ringDhikr;
        p.setTypeface(dk ? tf : Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        float sz = h * 0.66f;
        p.setTextSize(sz);
        while (p.measureText(t) > w * 0.9f && sz > 6) { sz -= 1; p.setTextSize(sz); }
        p.setColor(text);
        if (glowC != 0) glow(glowC, sz * 0.3f);
        cv.drawText(t, cx, cy + sz * 0.35f, p);
        noGlow();
    }

    // ---------- الذكر الدائري ----------
    private float measure(String t, float size) {
        p.setTextSize(size);
        return p.measureText(t);
    }

    private void arcText(Canvas cv, float cx, float cy, float rr, boolean top, String t, int col) {
        float circ = (float) (2 * Math.PI * rr);
        float w = p.measureText(t);
        path.reset();
        path.addCircle(cx, cy, rr, top ? Path.Direction.CW : Path.Direction.CCW);
        p.setColor(col);
        // المسار بيبدأ عند الساعة 3: مع العقارب ٧٥٪ = أعلى، عكس العقارب ٧٥٪ = أسفل
        cv.drawTextOnPath(t, path, circ * 0.75f - w / 2f, 0f, p);
    }

    private void ringText(Canvas cv, float cx, float cy, float R) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(tf);
        p.setTextAlign(Paint.Align.LEFT);
        float size = R * 0.14f, min = R * 0.085f;
        String t = dhikr.trim();
        float half = (float) (Math.PI * R * 0.80f * 0.90f); // طول نص يكفي نص الدايرة
        String a = t, b = null;
        if (measure(t, size) > half) {
            // نقسم الذكر سطرين (فوق وتحت) عند أقرب مسافة للنص
            int mid = t.length() / 2, best = -1;
            for (int i = 0; i < t.length(); i++) if (t.charAt(i) == ' ' && (best < 0 || Math.abs(i - mid) < Math.abs(best - mid))) best = i;
            if (best > 0) { a = t.substring(0, best).trim(); b = t.substring(best + 1).trim(); }
        }
        while (size > min && (measure(a, size) > half || (b != null && measure(b, size) > half))) size -= 1;
        p.setTextSize(size);
        while (measure(a, size) > half && a.length() > 3) a = a.substring(0, a.length() - 2);
        while (b != null && measure(b, size) > half && b.length() > 3) b = b.substring(0, b.length() - 2);
        int col = style == 1 ? GOLD1 : style == 2 ? 0xFFFFFFFF : accent;
        glow(style == 1 ? GLOW : accent, size * 0.45f);
        p.setTextSize(size);
        arcText(cv, cx, cy, R * 0.80f, true, a, col);
        if (b != null) arcText(cv, cx, cy, R * 0.93f, false, b, col);
        noGlow();
    }

    // ---------- 1: الهلال الذهبي (صورة مجسمة) ----------
    private void crescent(Canvas cv, float cx, float cy, float R, float hA, float mA, float sA) {
        if (crescentBmp == null) crescentBmp = BitmapFactory.decodeResource(getResources(), com.zekr.core.R.drawable.face_crescent);
        float imgH = R * 2f, imgW = imgH / IMG_ASPECT;
        float left = cx - imgW / 2f, top = cy - imgH / 2f;
        float hx = left + HOLE_X * imgW, hy = top + HOLE_Y * imgH, fr = HOLE_R * imgW;
        // الوش (تحت الهلال بحيث حافته الداخلية تغطي أي فراغ)
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(hx - fr * 0.2f, hy - fr * 0.25f, fr * 1.3f, 0xFF26210F, 0xFF060605, Shader.TileMode.CLAMP));
        cv.drawCircle(hx, hy, fr * 1.04f, p);
        p.setShader(null);
        if (crescentBmp != null) cv.drawBitmap(crescentBmp, null, new RectF(left, top, left + imgW, top + imgH), p);
        // علامات الساعات
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.5f, fr * 0.028f));
        p.setColor(GOLD2);
        glow(GLOW, fr * 0.05f);
        for (int i = 0; i < 12; i++) {
            if (i % 3 == 0) continue;
            double a = Math.toRadians(i * 30 - 90);
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            cv.drawLine(hx + c * fr * 0.78f, hy + s * fr * 0.78f, hx + c * fr * 0.88f, hy + s * fr * 0.88f, p);
        }
        noGlow();
        numerals(cv, hx, hy, fr * 0.66f, fr * 0.24f, GOLD1, GOLD3, GLOW);
        digitalBox(cv, hx, hy + fr * 0.40f, fr * 0.78f, fr * 0.26f, 0x66000000, GOLD3, GOLD1, GLOW);
        float w = Math.max(2f, fr * 0.05f);
        kite(cv, hx, hy, hA, fr * 0.46f, fr * 0.10f, w * 1.15f, GOLD1, GOLD3);
        kite(cv, hx, hy, mA, fr * 0.72f, fr * 0.12f, w * 0.9f, GOLD1, GOLD3);
        if (secs) thin(cv, hx, hy, sA, fr * 0.78f, fr * 0.14f, w * 0.32f, 0xFFFFE9A8, 0);
        hub(cv, hx, hy, w * 1.25f, GOLD1, GOLD3);
    }

    // ---------- 2: كلاسيك فخم ----------
    private void luxe(Canvas cv, float cx, float cy, float R, float hA, float mA, float sA) {
        float or = R * 0.97f;
        int light = mix(accent, 0xFFFFFFFF, 0.55f), dark = mix(accent, 0xFF000000, 0.65f);
        // إطار معدني بتدرج دائري
        p.setStyle(Paint.Style.FILL);
        p.setShader(new SweepGradient(cx, cy, new int[]{light, dark, accent, dark, light, dark, accent, light},
                new float[]{0f, 0.15f, 0.3f, 0.5f, 0.62f, 0.78f, 0.9f, 1f}));
        p.setShadowLayer(R * 0.06f, 0f, R * 0.03f, 0xCC000000);
        cv.drawCircle(cx, cy, or, p);
        p.setShader(null);
        noGlow();
        float fr = or * 0.90f;
        p.setColor(0xFF05070C);
        cv.drawCircle(cx, cy, fr * 1.02f, p);
        p.setShader(new RadialGradient(cx, cy - fr * 0.25f, fr * 1.2f, 0xFF1E2A4A, 0xFF070A14, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, fr, p);
        p.setShader(null);
        // علامات
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 60; i++) {
            boolean hr = i % 5 == 0;
            if (i % 15 == 0) continue;
            p.setStrokeWidth(Math.max(1f, fr * (hr ? 0.035f : 0.012f)));
            p.setColor(hr ? accent : 0x99FFFFFF);
            if (hr) glow(accent, fr * 0.05f);
            double a = Math.toRadians(i * 6 - 90);
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            float r1 = fr * (hr ? 0.80f : 0.88f), r2 = fr * 0.94f;
            cv.drawLine(cx + c * r1, cy + s * r1, cx + c * r2, cy + s * r2, p);
            noGlow();
        }
        numerals(cv, cx, cy, fr * 0.68f, fr * 0.23f, 0xFFFFFFFF, light, accent);
        digitalBox(cv, cx, cy + fr * 0.38f, fr * 0.80f, fr * 0.25f, 0x77000000, accent, 0xFFFFFFFF, accent);
        float w = Math.max(2f, fr * 0.05f);
        kite(cv, cx, cy, hA, fr * 0.46f, fr * 0.10f, w * 1.2f, 0xFFFFFFFF, light);
        kite(cv, cx, cy, mA, fr * 0.72f, fr * 0.12f, w * 0.95f, 0xFFFFFFFF, light);
        if (secs) thin(cv, cx, cy, sA, fr * 0.80f, fr * 0.16f, w * 0.32f, 0xFFFF4D4D, 0);
        hub(cv, cx, cy, w * 1.3f, light, dark);
    }

    // ---------- 3: مودرن دائري ----------
    private void modern(Canvas cv, float cx, float cy, float R, float hA, float mA, float sA, int sec) {
        float or = R * 0.97f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy - or * 0.3f, or * 1.3f, 0xFF223049, 0xFF0A101C, Shader.TileMode.CLAMP));
        p.setShadowLayer(R * 0.06f, 0f, R * 0.03f, 0xCC000000);
        cv.drawCircle(cx, cy, or, p);
        p.setShader(null);
        noGlow();
        // حلقة تقدم الدقيقة (الثواني)
        float tr = or * 0.90f, tw = or * 0.07f;
        RectF oval = new RectF(cx - tr, cy - tr, cx + tr, cy + tr);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(tw);
        p.setColor(0x33FFFFFF);
        cv.drawArc(oval, 0, 360, false, p);
        float sweep = secs ? Math.max(4f, sec * 6f) : (fixedTime >= 0 ? 0 : (Calendar.getInstance().get(Calendar.MINUTE) * 6f + 6f));
        if (sweep > 0) {
            p.setShader(new SweepGradient(cx, cy, new int[]{mix(accent, 0xFF000000, 0.3f), accent, mix(accent, 0xFFFFFFFF, 0.5f), mix(accent, 0xFF000000, 0.3f)},
                    new float[]{0f, 0.5f, 0.95f, 1f}));
            glow(accent, tw * 0.8f);
            cv.save();
            cv.rotate(-90, cx, cy);
            cv.drawArc(oval, 0, Math.min(359f, sweep), false, p);
            cv.restore();
            p.setShader(null);
            noGlow();
        }
        // نقاط الساعات
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30 - 90);
            p.setColor(i % 3 == 0 ? 0xFFFFFFFF : 0x99FFFFFF);
            cv.drawCircle(cx + (float) Math.cos(a) * or * 0.74f, cy + (float) Math.sin(a) * or * 0.74f, or * (i % 3 == 0 ? 0.03f : 0.018f), p);
        }
        digitalBox(cv, cx, cy + or * 0.34f, or * 0.82f, or * 0.24f, 0x55000000, 0x55FFFFFF, 0xFFFFFFFF, 0);
        float w = Math.max(2f, or * 0.045f);
        kite(cv, cx, cy, hA, or * 0.42f, or * 0.08f, w * 1.2f, 0xFFFFFFFF, 0xFFCFD8E8);
        kite(cv, cx, cy, mA, or * 0.64f, or * 0.10f, w * 0.9f, 0xFFFFFFFF, 0xFFCFD8E8);
        hub(cv, cx, cy, w * 1.3f, mix(accent, 0xFFFFFFFF, 0.4f), accent);
    }
}
