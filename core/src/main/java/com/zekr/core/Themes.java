package com.zekr.core;

import android.content.Context;

/** ثيمات جاهزة (أسماؤها في strings: l_themes_N) – بتظبط الألوان والنيون والتدرج مرة واحدة */
public final class Themes {
    private Themes() {}

    public static final int COUNT = 9;

    // bgcolor, alpha, round, neonBox, neonTxt, neonColor, tcolor, grad, bgcolor2, pulse
    private static final int[][] T = {
            {},
            {15, 72, 14, 1, 1, 4, 0, 1, 1, 1},
            {1, 82, 10, 1, 1, 16, 16, 1, 15, 1},
            {17, 88, 8, 1, 0, 3, 0, 1, 2, 0},
            {14, 78, 50, 1, 1, 7, 0, 1, 15, 1},
            {14, 88, 14, 1, 0, 19, 0, 1, 15, 1},
            {1, 82, 6, 1, 1, 8, 0, 1, 8, 1},
            {0, 92, 12, 0, 0, 4, 1, 0, 1, 0},
            {1, 55, 10, 0, 0, 4, 0, 0, 1, 0}};
    private static final String[] K = {"bgcolor", "bgalpha", "round", "neonBox", "neonTxt", "neonColor", "tcolor", "grad", "bgcolor2", "pulse"};

    public static void apply(Context c, int i) {
        if (i <= 0 || i >= T.length) return;
        for (int j = 0; j < K.length; j++) Prefs.s(c, K[j], T[i][j]);
        Prefs.s(c, "theme", i);
    }

    /** الثيم التالي (١..٨ وبيلف) */
    public static int next(int cur) { return (Math.max(1, cur) % (COUNT - 1)) + 1; }
}
