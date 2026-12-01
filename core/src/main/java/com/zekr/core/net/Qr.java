package com.zekr.core.net;

import java.io.UnsupportedEncodingException;

/** مولّد QR (وضع البايت، تصحيح أخطاء L، نسخ 1..10) من غير مكتبات. دالة صافية */
public final class Qr {
    private Qr() {}

    private static final int[] EC_PER_BLOCK = {7, 10, 15, 20, 26, 18, 20, 24, 30, 18};
    private static final int[] BLOCKS = {1, 1, 1, 1, 1, 2, 2, 2, 2, 4};

    public static final int MAX_VERSION = 10;

    private static int rawModules(int ver) {
        int r = (16 * ver + 128) * ver + 64;
        if (ver >= 2) {
            int na = ver / 7 + 2;
            r -= (25 * na - 10) * na - 55;
            if (ver >= 7) r -= 36;
        }
        return r;
    }

    private static int dataCodewords(int ver) {
        return rawModules(ver) / 8 - EC_PER_BLOCK[ver - 1] * BLOCKS[ver - 1];
    }

    /** بيرجّع مصفوفة الوحدات (true = غامق) أو null لو النص أكبر من المسموح */
    public static boolean[][] encode(String text) { return encode(text, -1); }

    /** mask = -1 تلقائي، أو 0..7 للاختبار */
    public static boolean[][] encode(String text, int forceMask) {
        byte[] data;
        try { data = text.getBytes("UTF-8"); } catch (UnsupportedEncodingException e) { return null; }
        int ver = 0;
        for (int v = 1; v <= MAX_VERSION; v++) {
            int cc = v <= 9 ? 8 : 16;
            if (4 + cc + data.length * 8 <= dataCodewords(v) * 8) { ver = v; break; }
        }
        if (ver == 0) return null;
        int cap = dataCodewords(ver);
        // ---- البتات
        boolean[] bits = new boolean[cap * 8];
        int[] pos = {0};
        put(bits, pos, 4, 4); // وضع البايت
        put(bits, pos, data.length, ver <= 9 ? 8 : 16);
        for (byte b : data) put(bits, pos, b & 255, 8);
        put(bits, pos, 0, Math.min(4, bits.length - pos[0]));
        while (pos[0] % 8 != 0) pos[0]++;
        for (int pad = 0xEC; pos[0] < bits.length; pad ^= 0xEC ^ 0x11) put(bits, pos, pad, 8);
        byte[] cw = new byte[cap];
        for (int i = 0; i < bits.length; i++) if (bits[i]) cw[i >> 3] |= 1 << (7 - (i & 7));
        byte[] all = addEcc(cw, ver);
        // ---- الرسم
        int size = ver * 4 + 17;
        boolean[][] m = new boolean[size][size];
        boolean[][] fn = new boolean[size][size];
        drawFunction(m, fn, ver);
        place(m, fn, all);
        int best = 0;
        long bestPen = Long.MAX_VALUE;
        for (int mk = 0; mk < 8; mk++) {
            if (forceMask >= 0 && mk != forceMask) continue;
            applyMask(m, fn, mk);
            drawFormat(m, fn, mk);
            long pen = penalty(m);
            if (pen < bestPen) { bestPen = pen; best = mk; }
            applyMask(m, fn, mk); // رجّع
        }
        applyMask(m, fn, best);
        drawFormat(m, fn, best);
        return m;
    }

    private static void put(boolean[] bits, int[] pos, int val, int n) {
        for (int i = n - 1; i >= 0; i--) bits[pos[0]++] = ((val >> i) & 1) != 0;
    }

    // ---- Reed-Solomon
    private static byte[] rsDivisor(int deg) {
        byte[] r = new byte[deg];
        r[deg - 1] = 1;
        int root = 1;
        for (int i = 0; i < deg; i++) {
            for (int j = 0; j < deg; j++) {
                r[j] = (byte) mul(r[j] & 255, root);
                if (j + 1 < deg) r[j] ^= r[j + 1];
            }
            root = mul(root, 2);
        }
        return r;
    }

    private static int mul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z & 255;
    }

    private static byte[] rsRemainder(byte[] data, int off, int len, byte[] div) {
        byte[] r = new byte[div.length];
        for (int k = 0; k < len; k++) {
            int f = (data[off + k] ^ r[0]) & 255;
            System.arraycopy(r, 1, r, 0, r.length - 1);
            r[r.length - 1] = 0;
            for (int i = 0; i < r.length; i++) r[i] ^= mul(div[i] & 255, f);
        }
        return r;
    }

    private static byte[] addEcc(byte[] data, int ver) {
        int nb = BLOCKS[ver - 1], ecl = EC_PER_BLOCK[ver - 1];
        int raw = rawModules(ver) / 8;
        int shortBlocks = nb - raw % nb, shortLen = raw / nb;
        byte[][] blocks = new byte[nb][];
        byte[] div = rsDivisor(ecl);
        int k = 0;
        for (int i = 0; i < nb; i++) {
            int dl = shortLen - ecl + (i < shortBlocks ? 0 : 1);
            byte[] blk = new byte[shortLen + 1];
            System.arraycopy(data, k, blk, 0, dl);
            byte[] ec = rsRemainder(data, k, dl, div);
            System.arraycopy(ec, 0, blk, shortLen + 1 - ecl, ecl);
            blocks[i] = blk;
            // ملاحظة: بلوكات القصيرة بتسيب خانة فاضية قبل الـ EC (بتتخطّى عند التجميع)
            k += dl;
        }
        byte[] res = new byte[raw];
        int o = 0;
        for (int i = 0; i < shortLen + 1; i++) {
            for (int j = 0; j < nb; j++) {
                if (i != shortLen - ecl || j >= shortBlocks) res[o++] = blocks[j][i];
            }
        }
        return res;
    }

    // ---- الرسم
    private static void set(boolean[][] m, boolean[][] fn, int x, int y, boolean v) {
        m[y][x] = v;
        fn[y][x] = true;
    }

    private static void drawFunction(boolean[][] m, boolean[][] fn, int ver) {
        int size = m.length;
        for (int i = 0; i < size; i++) {
            set(m, fn, 6, i, i % 2 == 0);
            set(m, fn, i, 6, i % 2 == 0);
        }
        finder(m, fn, 3, 3);
        finder(m, fn, size - 4, 3);
        finder(m, fn, 3, size - 4);
        if (ver > 1) {
            int na = ver / 7 + 2;
            int step = (ver * 4 + na * 2 + 1) / (na * 2 - 2) * 2;
            int[] ap = new int[na];
            ap[0] = 6;
            for (int i = na - 1, p = size - 7; i >= 1; i--, p -= step) ap[i] = p;
            for (int i = 0; i < na; i++) for (int j = 0; j < na; j++) {
                if ((i == 0 && j == 0) || (i == 0 && j == na - 1) || (i == na - 1 && j == 0)) continue;
                for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++)
                    set(m, fn, ap[i] + dx, ap[j] + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
            }
        }
        drawFormat(m, fn, 0);
        if (ver >= 7) {
            int rem = ver;
            for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
            int bits = ver << 12 | rem;
            for (int i = 0; i < 18; i++) {
                boolean b = ((bits >>> i) & 1) != 0;
                int a = size - 11 + i % 3, c = i / 3;
                set(m, fn, a, c, b);
                set(m, fn, c, a, b);
            }
        }
    }

    private static void finder(boolean[][] m, boolean[][] fn, int cx, int cy) {
        int size = m.length;
        for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
            int d = Math.max(Math.abs(dx), Math.abs(dy)), x = cx + dx, y = cy + dy;
            if (x >= 0 && x < size && y >= 0 && y < size) set(m, fn, x, y, d != 2 && d != 4);
        }
    }

    private static void drawFormat(boolean[][] m, boolean[][] fn, int mask) {
        int size = m.length;
        int data = 1 << 3 | mask; // مستوى L = 1
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(m, fn, 8, i, bit(bits, i));
        set(m, fn, 8, 7, bit(bits, 6));
        set(m, fn, 8, 8, bit(bits, 7));
        set(m, fn, 7, 8, bit(bits, 8));
        for (int i = 9; i < 15; i++) set(m, fn, 14 - i, 8, bit(bits, i));
        for (int i = 0; i < 8; i++) set(m, fn, size - 1 - i, 8, bit(bits, i));
        for (int i = 8; i < 15; i++) set(m, fn, 8, size - 15 + i, bit(bits, i));
        set(m, fn, 8, size - 8, true);
    }

    private static boolean bit(int x, int i) { return ((x >>> i) & 1) != 0; }

    private static void place(boolean[][] m, boolean[][] fn, byte[] data) {
        int size = m.length, i = 0;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean up = ((right + 1) & 2) == 0;
                    int y = up ? size - 1 - vert : vert;
                    if (!fn[y][x] && i < data.length * 8) {
                        m[y][x] = bit(data[i >>> 3] & 255, 7 - (i & 7));
                        i++;
                    }
                }
            }
        }
    }

    private static void applyMask(boolean[][] m, boolean[][] fn, int mask) {
        int size = m.length;
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            boolean inv;
            switch (mask) {
                case 0: inv = (x + y) % 2 == 0; break;
                case 1: inv = y % 2 == 0; break;
                case 2: inv = x % 3 == 0; break;
                case 3: inv = (x + y) % 3 == 0; break;
                case 4: inv = (x / 3 + y / 2) % 2 == 0; break;
                case 5: inv = x * y % 2 + x * y % 3 == 0; break;
                case 6: inv = (x * y % 2 + x * y % 3) % 2 == 0; break;
                default: inv = ((x + y) % 2 + x * y % 3) % 2 == 0;
            }
            if (!fn[y][x] && inv) m[y][x] = !m[y][x];
        }
    }

    /** عقوبة مبسّطة: تتابع نفس اللون (قاعدة 1) + توازن الغامق */
    private static long penalty(boolean[][] m) {
        int size = m.length;
        long p = 0;
        int dark = 0;
        for (int a = 0; a < size; a++) {
            int runR = 1, runC = 1;
            for (int b = 0; b < size; b++) {
                if (m[a][b]) dark++;
                if (b > 0) {
                    if (m[a][b] == m[a][b - 1]) { runR++; if (runR == 5) p += 3; else if (runR > 5) p++; } else runR = 1;
                    if (m[b][a] == m[b - 1][a]) { runC++; if (runC == 5) p += 3; else if (runC > 5) p++; } else runC = 1;
                }
            }
        }
        int total = size * size;
        p += Math.abs(dark * 20 - total * 10) / total * 10;
        return p;
    }
}
