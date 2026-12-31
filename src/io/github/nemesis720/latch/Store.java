package io.github.nemesis720.latch;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.HashSet;
import java.util.Set;

/** Everything Latch saves: the locked apps, two choices, and the PIN hash. */
final class Store {
    static final Gate GATE = new Gate();
    static final String SETTINGS = "com.android.settings";
    static final long[] GRACE = {0, 60000, Gate.FOREVER};
    static final String[] GRACE_NAMES = {"As soon as I leave the app", "1 minute after I leave", "When the screen turns off"};

    private final Context c;
    private final SharedPreferences p;

    Store(Context c) { this.c = c; p = c.getSharedPreferences("latch", Context.MODE_PRIVATE); }

    Set<String> locked() { return new HashSet<>(p.getStringSet("locked", new HashSet<String>())); }

    void setLocked(String pkg, boolean on) {
        Set<String> s = locked();
        if (on) s.add(pkg); else s.remove(pkg);
        p.edit().putStringSet("locked", s).apply();
    }

    int relock() { return Math.max(0, Math.min(p.getInt("relock", 0), GRACE.length - 1)); }
    void setRelock(int i) { p.edit().putInt("relock", i).apply(); }
    long grace() { return GRACE[relock()]; }

    boolean usesPin() { return p.contains("pin"); }
    void setPin(String hash) {
        SharedPreferences.Editor e = p.edit().remove("fails").remove("until");
        if (hash == null) e.remove("pin"); else e.putString("pin", hash);
        e.apply();
    }
    /** Slow on purpose: call it off the main thread. */
    boolean pinMatches(String pin) { return Pin.matches(pin, p.getString("pin", "")); }

    void pinResult(boolean right) {
        if (right) { p.edit().remove("fails").remove("until").commit(); return; }
        int fails = p.getInt("fails", 0) + 1;
        p.edit().putInt("fails", fails).putLong("until", SystemClock.elapsedRealtime() + Pin.waitAfter(fails)).commit();
    }

    /** Milliseconds until another PIN try is allowed. The clock restarts on reboot, so the wait is capped. */
    long pinWait() {
        long left = p.getLong("until", 0) - SystemClock.elapsedRealtime();
        return Math.max(0, Math.min(left, Pin.waitAfter(p.getInt("fails", 0))));
    }

    boolean phoneHasLock() { return c.getSystemService(KeyguardManager.class).isDeviceSecure(); }
    boolean canLock() { return usesPin() || phoneHasLock(); }
}
