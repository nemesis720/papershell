package io.github.nemesis720.latch;

import android.view.accessibility.AccessibilityEvent;
import fake.Phone;
import java.util.*;

/** Runs the real WatchService and Store against the pretend phone in test/stubs. */
public class WatchTest {
    static WatchService s = new WatchService();
    static Store store = new Store(s);
    static int bad, n;
    static boolean locks(String pkg, String cls) {
        Phone.now += 1000; Phone.locks.clear();
        s.onAccessibilityEvent(new AccessibilityEvent(pkg, cls));
        return Phone.locks.contains(pkg);
    }
    static void is(boolean want, boolean got, String what) { n++; if (want != got) { bad++; System.out.println("FAILED: " + what); } }
    static void app(String p) { Phone.launcher.add(p); Phone.screens.add(p + "/Main"); }
    static void unlock(String p) { Store.GATE.redeem(Store.GATE.start(p), Phone.now); }
    public static void main(String[] a) {
        for (String p : new String[]{"bank", "kbd", "notes"}) app(p);
        Phone.home.add("home"); Phone.screens.add("home/Main"); Phone.keyboards.add("kbd");
        s.onServiceConnected();
        store.setLocked("bank", true);
        is(true, locks("bank", "Main"), "a locked app locks");
        is(false, locks("notes", "SoftWindow"), "another app doesn't");
        store.setLocked("kbd", true);
        is(true, locks("kbd", "Main"), "a keyboard app locks as soon as it is chosen");
        is(false, locks("kbd", "android.inputmethodservice.SoftInputWindow"), "typing with a locked keyboard doesn't lock");
        locks("bank", "Main"); unlock("bank");
        is(false, locks("bank", "Main"), "open after unlock");
        app("fresh"); locks("fresh", "Main");
        is(true, locks("bank", "Main"), "moving to a just installed app counts as leaving");
        unlock("bank");
        store.setLocked("bank", false); store.setLocked("bank", true);
        is(true, locks("bank", "Main"), "removed and added again starts locked");
        unlock("bank");
        is(false, locks("bank", "Main"), "open again");
        Phone.locks.clear(); LockActivity.inFront = true;       // still closing after the unlock
        try {
            java.lang.reflect.Field f = WatchService.class.getDeclaredField("screen"); f.setAccessible(true);
            ((android.content.BroadcastReceiver) f.get(s)).onReceive(s, new android.content.Intent(android.content.Intent.ACTION_SCREEN_OFF));
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        is(true, Phone.locks.contains("bank"), "screen off covers the app in front, even right after an unlock");
        if (bad > 0) { System.out.println(bad + " of " + n + " failed"); System.exit(1); }
        System.out.println(n + " service checks passed");
    }
}
