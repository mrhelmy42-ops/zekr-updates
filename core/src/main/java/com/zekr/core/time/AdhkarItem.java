package com.zekr.core.time;

/** ذكر واحد. النوع k: 0 عام، 1 صباح، 2 مساء، 3 جمعة */
public final class AdhkarItem {
    public static final int GENERAL = 0, MORNING = 1, EVENING = 2, FRIDAY = 3;

    public String t;
    public boolean on;
    public int k;

    public AdhkarItem(String t, boolean on, int k) { this.t = t; this.on = on; this.k = k; }
}
