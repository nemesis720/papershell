package io.github.nemesis720.latch;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.HashSet;
import java.util.Set;

/** Everything PaperShell saves: the locked apps, two choices, and the PIN hash. */
final class Store {
    static final Gate GATE = new Gate();
    private static final Object PIN_CHECK = new Object();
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
        GATE.forget(pkg);
    }

    int relock() { return Math.max(0, Math.min(p.getInt("relock", 0), GRACE.length - 1)); }
    void setRelock(int i) { p.edit().putInt("relock", i).apply(); }
    long grace() { return GRACE[relock()]; }

    boolean usesPin() { return p.contains("pin"); }
    void setPin(String hash) {
        SharedPreferences.Editor e = p.edit().remove("fails").remove("until").remove("boot");
        if (hash == null) e.remove("pin"); else e.putString("pin", hash);
        e.apply();
        GATE.lockAll();
    }
    /**
     * Slow on purpose: call it off the main thread. The try is counted before the PIN is checked, and only one
     * check runs at a time, so closing PaperShell halfway or trying from two locks at once gains nothing.
     */
    boolean tryPin(String pin) {
        synchronized (PIN_CHECK) {
            if (pinWait() > 0) return false;
            int fails = p.getInt("fails", 0) + 1;
            p.edit().putInt("fails", fails).putInt("boot", boot())
                    .putLong("until", SystemClock.elapsedRealtime() + Pin.waitAfter(fails)).commit();
            if (!Pin.matches(pin, p.getString("pin", ""))) return false;
            p.edit().remove("fails").remove("until").remove("boot").commit();
            return true;
        }
    }

    /** Milliseconds until another PIN try is allowed. */
    long pinWait() {
        int fails = p.getInt("fails", 0);
        long now = SystemClock.elapsedRealtime(), until = p.getLong("until", 0);
        if (Pin.waitAfter(fails) > 0 && p.getInt("boot", -1) != boot()) {  // that clock restarts with the phone: begin the wait again, once
            until = now + Pin.waitAfter(fails);
            p.edit().putLong("until", until).putInt("boot", boot()).commit();
        }
        return Pin.waitLeft(until, now, fails);
    }

    private int boot() { return Settings.Global.getInt(c.getContentResolver(), "boot_count", 0); }

    boolean phoneHasLock() { return c.getSystemService(KeyguardManager.class).isDeviceSecure(); }
    boolean canLock() { return usesPin() || phoneHasLock(); }
}
