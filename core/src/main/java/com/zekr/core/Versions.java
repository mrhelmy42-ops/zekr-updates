package com.zekr.core;

/** مقارنة أرقام الإصدارات (هتتستعمل في التحديث الأونلاين). مثال: "7.0.0" أكبر من "6.7.0" */
public final class Versions {
    private Versions() {}

    /** بيرجّع سالب لو a أقدم من b، و٠ لو متساويين، وموجب لو a أحدث. بيتجاهل أي لاحقة بعد "-" (زي 7.0.0-dev1) */
    public static int compare(String a, String b) {
        int[] x = parse(a), y = parse(b);
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int p = i < x.length ? x[i] : 0, q = i < y.length ? y[i] : 0;
            if (p != q) return p < q ? -1 : 1;
        }
        return 0;
    }

    static int[] parse(String v) {
        if (v == null) return new int[0];
        int dash = v.indexOf('-');
        if (dash >= 0) v = v.substring(0, dash);
        v = v.trim();
        if (v.isEmpty()) return new int[0];
        String[] parts = v.split("\\.");
        int[] r = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { r[i] = Integer.parseInt(parts[i].trim()); } catch (NumberFormatException e) { r[i] = 0; }
        }
        return r;
    }
}
