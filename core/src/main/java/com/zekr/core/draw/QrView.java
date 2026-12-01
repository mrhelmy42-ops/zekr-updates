package com.zekr.core.draw;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.zekr.core.net.Qr;

/** بيرسم QR أسود على أبيض (مع هامش أبيض) بحجم مربع */
public class QrView extends View {
    private boolean[][] m;
    private final Paint p = new Paint();

    public QrView(Context c) { super(c); }

    public void setText(String s) { m = Qr.encode(s); invalidate(); }

    @Override protected void onMeasure(int w, int h) {
        int s = Math.min(MeasureSpec.getSize(w), Math.round(240 * getResources().getDisplayMetrics().density));
        setMeasuredDimension(s, s);
    }

    @Override protected void onDraw(Canvas c) {
        p.setColor(0xFFFFFFFF);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        if (m == null) return;
        int n = m.length + 4; // هامش ٢ وحدة
        float cell = getWidth() / (float) n;
        p.setColor(0xFF000000);
        for (int y = 0; y < m.length; y++) for (int x = 0; x < m.length; x++)
            if (m[y][x]) c.drawRect((x + 2) * cell, (y + 2) * cell, (x + 3) * cell + 1, (y + 3) * cell + 1, p);
    }
}
