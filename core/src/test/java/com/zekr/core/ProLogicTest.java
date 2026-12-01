package com.zekr.core;

import static org.junit.Assert.*;
import org.junit.Test;

public class ProLogicTest {
    private static final String PUB = "b28309cf67e17bf544955e34c4a6d0f027e34c776e4567907725a2533020006a", U = "AAAAAAAA-1111-2222-3333-444444444444";

    @Test public void rfc8032Vector1() {
        byte[] pk = ProLogic.hex("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a");
        byte[] sig = ProLogic.hex("e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b");
        assertTrue(Ed25519.verify(pk, new byte[0], sig));
        sig[7] ^= 1;
        assertFalse(Ed25519.verify(pk, new byte[0], sig));
    }

    @Test public void tokens() {
        assertEquals(ProLogic.OK, ProLogic.check(PUB, U, "00000000.ZSTE36NRtwx0iVpfF1PyDnhntFB5yutEnGZrWPCKvRW9LH8bGQBaiaAHHUZXQY-fRB0dl0GIrBigCs9r0FHVAg", 20260101));
        assertEquals(ProLogic.OK, ProLogic.check(PUB, U.toUpperCase(), "00000000.ZSTE36NRtwx0iVpfF1PyDnhntFB5yutEnGZrWPCKvRW9LH8bGQBaiaAHHUZXQY-fRB0dl0GIrBigCs9r0FHVAg", 20260101));
        assertEquals(ProLogic.EXPIRED, ProLogic.check(PUB, U, "20200101.bcytI22Q9YK6zHtvfWRJEBzCKWV1WBNFuerFfXUee6ma9py9GRfbPrQdisaXa-sAe5CeK7XYwAWoZlpA-Y1hCg", 20260101));
        assertEquals(ProLogic.OK, ProLogic.check(PUB, U, "20991231.H44WtbQlWqzthc9J9i7B65zvI_AC6NsQ78sOYvuJ3QQULafVc4wmeQ0VrJO3qO0LcxRn4fUPzGsqzaGwm5x3Bw", 20260101));
        assertEquals(ProLogic.BAD, ProLogic.check(PUB, "bbbbbbbb-1111-2222-3333-444444444444", "00000000.ZSTE36NRtwx0iVpfF1PyDnhntFB5yutEnGZrWPCKvRW9LH8bGQBaiaAHHUZXQY-fRB0dl0GIrBigCs9r0FHVAg", 20260101));
        assertEquals(ProLogic.BAD, ProLogic.check(PUB, U, "garbage", 20260101));
        assertEquals(ProLogic.BAD, ProLogic.check("", U, "00000000.ZSTE36NRtwx0iVpfF1PyDnhntFB5yutEnGZrWPCKvRW9LH8bGQBaiaAHHUZXQY-fRB0dl0GIrBigCs9r0FHVAg", 20260101));
    }

    @Test public void shippedKeyIsEmptyUntilPublisherSetsIt() {
        assertTrue(Pro.PUBKEY_HEX.isEmpty() || Pro.PUBKEY_HEX.length() == 64);
    }
}
