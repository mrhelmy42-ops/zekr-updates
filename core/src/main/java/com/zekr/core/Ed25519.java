package com.zekr.core;

import java.math.BigInteger;
import java.security.MessageDigest;

/** تحقق توقيع Ed25519 (RFC 8032) بجافا صافية من غير مكتبات (أندرويد 5 لحد 15). تحقق بس، مفيش توقيع جوه التطبيق */
public final class Ed25519 {
    private Ed25519() {}

    private static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
    private static final BigInteger L = BigInteger.ONE.shiftLeft(252).add(new BigInteger("27742317777372353535851937790883648493"));
    private static final BigInteger D = BigInteger.valueOf(-121665).multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P);
    private static final BigInteger SQRT_M1 = BigInteger.valueOf(2).modPow(P.subtract(BigInteger.ONE).shiftRight(2), P);
    private static final BigInteger[] B;

    static {
        BigInteger by = BigInteger.valueOf(4).multiply(BigInteger.valueOf(5).modInverse(P)).mod(P);
        BigInteger bx = recoverX(by, 0);
        B = new BigInteger[]{bx, by};
    }

    private static BigInteger recoverX(BigInteger y, int sign) {
        BigInteger y2 = y.multiply(y).mod(P);
        BigInteger xx = y2.subtract(BigInteger.ONE).multiply(D.multiply(y2).add(BigInteger.ONE).modInverse(P)).mod(P);
        BigInteger x = xx.modPow(P.add(BigInteger.valueOf(3)).shiftRight(3), P);
        if (x.multiply(x).subtract(xx).mod(P).signum() != 0) x = x.multiply(SQRT_M1).mod(P);
        if (x.multiply(x).subtract(xx).mod(P).signum() != 0) return null;
        if (x.testBit(0) != (sign == 1)) x = P.subtract(x).mod(P);
        return x;
    }

    private static BigInteger[] add(BigInteger[] a, BigInteger[] b) {
        BigInteger t = D.multiply(a[0]).multiply(b[0]).multiply(a[1]).multiply(b[1]).mod(P);
        BigInteger x = a[0].multiply(b[1]).add(b[0].multiply(a[1])).mod(P)
                .multiply(BigInteger.ONE.add(t).modInverse(P)).mod(P);
        BigInteger y = a[1].multiply(b[1]).add(a[0].multiply(b[0])).mod(P)
                .multiply(BigInteger.ONE.subtract(t).mod(P).modInverse(P)).mod(P);
        return new BigInteger[]{x, y};
    }

    private static BigInteger[] mul(BigInteger[] pt, BigInteger e) {
        BigInteger[] r = {BigInteger.ZERO, BigInteger.ONE};
        for (int i = e.bitLength() - 1; i >= 0; i--) {
            r = add(r, r);
            if (e.testBit(i)) r = add(r, pt);
        }
        return r;
    }

    private static BigInteger le(byte[] b, int off, int len) {
        byte[] r = new byte[len];
        for (int i = 0; i < len; i++) r[len - 1 - i] = b[off + i];
        return new BigInteger(1, r);
    }

    private static BigInteger[] decode(byte[] b, int off) {
        byte[] c = new byte[32];
        System.arraycopy(b, off, c, 0, 32);
        int sign = (c[31] >> 7) & 1;
        c[31] &= 0x7F;
        BigInteger y = le(c, 0, 32);
        if (y.compareTo(P) >= 0) return null;
        BigInteger x = recoverX(y, sign);
        return x == null ? null : new BigInteger[]{x, y};
    }

    private static boolean same(BigInteger[] a, BigInteger[] b) { return a[0].equals(b[0]) && a[1].equals(b[1]); }

    /** true لو sig (64 بايت) توقيع صحيح لـ msg بالمفتاح العام pub (32 بايت) */
    public static boolean verify(byte[] pub, byte[] msg, byte[] sig) {
        try {
            if (pub == null || sig == null || pub.length != 32 || sig.length != 64) return false;
            BigInteger s = le(sig, 32, 32);
            if (s.compareTo(L) >= 0) return false;
            BigInteger[] a = decode(pub, 0), r = decode(sig, 0);
            if (a == null || r == null) return false;
            MessageDigest md = MessageDigest.getInstance("SHA-512");
            md.update(sig, 0, 32);
            md.update(pub);
            md.update(msg);
            BigInteger h = le(md.digest(), 0, 64).mod(L);
            return same(mul(B, s), add(r, mul(a, h)));
        } catch (Exception e) {
            return false;
        }
    }
}
