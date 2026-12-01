package com.zekr.core.time;

import java.util.Calendar;

/** مناسبة/تهنئة: اسم + تاريخ (ميلادي/هجري) + نص + صورة اختيارية */
public final class Occasion {
    public long id;
    public String name = "", msg = "", photo = "";
    /** 0 ميلادي، 1 هجري */
    public int type = 0, month = 0, day = 1, hour = 9, minute = 0;
    /** إطار التهنئة: 0 = حسب الإعداد العام */
    public int frame = 0;
    public boolean on = true;

    /** هل المناسبة دي النهارده؟ (greg = التاريخ الميلادي، hij = {سنة، شهر، يوم} هجري) */
    public boolean matches(Calendar greg, int[] hij) {
        if (type == 0) return greg.get(Calendar.MONTH) == month && greg.get(Calendar.DAY_OF_MONTH) == day;
        return hij[1] == month && hij[2] == day;
    }
}
