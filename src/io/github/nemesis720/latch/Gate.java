package io.github.nemesis720.latch;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Decides when an app must be locked. No Android code, so test/GateTest.java can run it on a PC. */
final class Gate {
    static final long ACTIVE = -1, FOREVER = Long.MAX_VALUE;

    /** Unlocked apps, with the time each was left, or ACTIVE while it is in front. */
    private final Map<String, Long> open = new HashMap<>();
    private String front = "";

    /** One unlock attempt, for one app. A newer attempt or the screen going off makes it worthless. */
    static final class Ticket {
        final String pkg;
        private Ticket(String pkg) { this.pkg = pkg; }
    }
    private Ticket current;

    /**
     * A window of pkg appeared.
     * @param screen true for a real app screen, false for a dialog, a keyboard or another floating window
     * @param grace  how long an app stays unlocked after it is left, in milliseconds
     * @return true if the lock must be shown over pkg
     */
    synchronized boolean appeared(String pkg, boolean screen, Set<String> locked, long grace, long now) {
        if (!locked.contains(pkg)) {
            open.remove(pkg);
            if (screen) moveTo(pkg, now);
            return false;
        }
        boolean ok = isOpen(pkg, grace, now);
        if (ok || screen) moveTo(pkg, now);
        if (ok) open.put(pkg, ACTIVE); else open.remove(pkg);
        return !ok;
    }

    private boolean isOpen(String pkg, long grace, long now) {
        Long left = open.get(pkg);
        if (left == null) return false;
        return left == ACTIVE || grace == FOREVER || now - left < grace;
    }

    private void moveTo(String pkg, long now) {
        if (pkg.equals(front)) return;
        if (open.containsKey(front)) open.put(front, now);
        front = pkg;
    }

    /** Call when the PIN check or the phone's prompt starts. */
    synchronized Ticket start(String pkg) { return current = new Ticket(pkg); }

    /** The person proved who they are. Opens only the app the attempt was for, and only if it still counts. */
    synchronized boolean redeem(Ticket t, long now) {
        if (t == null || t != current) return false;
        current = null;
        moveTo(t.pkg, now);
        open.put(t.pkg, ACTIVE);
        return true;
    }

    /** An app was added to or removed from the list, so an earlier unlock no longer counts. */
    synchronized void forget(String pkg) {
        open.remove(pkg);
        if (current != null && current.pkg.equals(pkg)) current = null;
    }

    /** Unlocked, and the screen has stayed on since. */
    synchronized boolean isUnlocked(String pkg) { return open.containsKey(pkg); }

    /** Screen off: everything locks again, whatever the grace time, and an unlock still being checked is refused. */
    synchronized void lockAll() { open.clear(); current = null; }

    /** The app in front if it is locked and not open, else null. */
    synchronized String frontToLock(Set<String> locked) {
        return locked.contains(front) && !open.containsKey(front) ? front : null;
    }
}
