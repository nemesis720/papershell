package io.github.nemesis720.latch;

import java.util.*;

public class GateTest {
    static int n;
    static void is(boolean want, boolean got, String what) { n++; if (want != got) throw new AssertionError(what); }
    public static void main(String[] x) {
        Set<String> L = new HashSet<>(Arrays.asList("bank", "chat"));
        Gate g = new Gate();
        is(false, g.appeared("home", true, L, 0, 0), "home stays open");
        is(true, g.appeared("bank", true, L, 0, 1), "locked app locks");
        is(true, g.appeared("bank", true, L, 0, 2), "a second screen doesn't get past the lock");
        is(true, g.appeared("bank", false, L, 0, 2), "a dialog doesn't get past the lock");
        g.redeem(g.start("bank"), 3);
        is(false, g.appeared("bank", true, L, 0, 4), "open after unlock");
        is(false, g.appeared("systemui", false, L, 0, 5), "notification shade ignored");
        is(false, g.appeared("bank", true, L, 0, 999999), "still open while in front");
        is(false, g.appeared("home", true, L, 0, 1000000), "home");
        is(true, g.appeared("bank", true, L, 0, 1000001), "locks as soon as it is left");
        g.redeem(g.start("bank"), 10); g.appeared("home", true, L, 0, 20);
        is(true, g.appeared("bank", false, L, 0, 30), "returning to an app with a dialog on top locks");
        g = new Gate(); g.redeem(g.start("bank"), 0); g.appeared("camera", true, L, 60000, 1000);
        is(false, g.appeared("bank", true, L, 60000, 30000), "back within a minute");
        g.appeared("home", true, L, 60000, 200000);
        is(true, g.appeared("bank", true, L, 60000, 260000), "back after a minute");
        g = new Gate(); g.redeem(g.start("bank"), 0); g.appeared("home", true, L, Gate.FOREVER, 5);
        is(false, g.appeared("bank", true, L, Gate.FOREVER, 1L << 50), "until screen off");
        is(true, g.frontToLock(L) == null, "front is open");
        is(true, g.appeared("chat", true, L, Gate.FOREVER, 1L << 50), "one unlock doesn't open the others");
        g.redeem(g.start("chat"), 7); g.lockAll();
        is(true, "chat".equals(g.frontToLock(L)), "screen off locks the app in front");
        is(true, g.appeared("chat", true, L, Gate.FOREVER, 8), "locked after screen off");
        g.appeared("home", true, L, 0, 9);
        is(true, g.frontToLock(L) == null, "nothing to lock at home");
        String h = Pin.hash("4821");
        is(true, Pin.matches("4821", h), "right PIN"); is(false, Pin.matches("4822", h), "wrong PIN");
        is(false, Pin.matches("", h), "empty PIN"); is(false, Pin.matches("4821", ""), "nothing stored");
        is(false, h.contains("4821") && h.equals(Pin.hash("4821")), "salted");
        is(true, Pin.waitAfter(4) == 0 && Pin.waitAfter(5) == 30000 && Pin.waitAfter(6) == 60000 && Pin.waitAfter(99) == 960000, "waits");
        g = new Gate(); g.appeared("bank", true, L, 0, 1);
        Gate.Ticket t = g.start("bank"); g.lockAll();
        is(false, g.redeem(t, 2), "an unlock finishing after screen off is refused");
        is(true, g.appeared("bank", true, L, 0, 3), "and the app stays locked");
        t = g.start("bank"); Gate.Ticket u = g.start("chat");
        is(false, g.redeem(t, 4), "an older answer is refused");
        is(true, g.appeared("chat", true, L, 0, 5), "and doesn't open the newer app");
        is(true, g.redeem(u, 6) && !g.redeem(u, 7), "a ticket works once");
        is(true, g.appeared("bank", true, L, 0, 8), "only the ticket's own app opens");
        is(false, g.redeem(null, 9), "no ticket, no unlock");
        t = g.start("bank"); g.forget("bank");
        is(false, g.redeem(t, 10), "changing the list cancels the attempt");
        long day = 86400000L;
        is(true, Pin.waitLeft(30000, 10000, 5) == 20000 && Pin.waitLeft(30000, 40000, 5) == 0, "the wait runs out");
        is(true, Pin.waitLeft(10 * day, 5, 4) == 0, "no wait before 5 wrong tries");
        System.out.println(n + " checks passed");
    }
}
