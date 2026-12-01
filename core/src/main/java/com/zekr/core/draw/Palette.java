package com.zekr.core.draw;

/** لوحة الألوان الواحدة (أسماؤها في strings: l_palette_0..19). نفس ترتيب الإصدار القديم */
public final class Palette {
    private Palette() {}

    public static final int[] COLORS = {0xFFFFFFFF, 0xFF000000, 0xFF148A5B, 0xFF39FF14, 0xFF00F0FF, 0xFF1565C0,
            0xFF7C4DFF, 0xFFFF2DAA, 0xFFE53935, 0xFFFF9100, 0xFFFFEB3B, 0xFFFFC107, 0xFF607D8B, 0xFF1B6E8C,
            0xFF4A148C, 0xFF0D1B3E, 0xFFFFD700, 0xFF004D40, 0xFFCFD8DC, 0xFFD500F9};

    /** لون من اللوحة بفهرس آمن (برّه الحدود يتقص) */
    public static int at(int i) {
        return COLORS[Math.max(0, Math.min(COLORS.length - 1, i))];
    }
}
