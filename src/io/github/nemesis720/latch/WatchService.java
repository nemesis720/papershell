package io.github.nemesis720.latch;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import java.util.HashSet;
import java.util.Set;

/** Android tells this service when a window opens. It uses only the app's name and the screen's class name. */
public final class WatchService extends AccessibilityService {
    private Store store;
    /** Only what was found is remembered, so a new app or keyboard is noticed at once. */
    private final Set<String> screens = new HashSet<>(), apps = new HashSet<>();

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                Store.GATE.lockAll();
                screens.clear();
                apps.clear();
                LockActivity.inFront = false;   // it may be closing after a last-moment unlock
            }
            String pkg = Store.GATE.frontToLock(guarded());
            if (pkg != null && !LockActivity.inFront) show(pkg);
        }
    };

    @Override protected void onServiceConnected() {
        store = new Store(this);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        try { unregisterReceiver(screen); } catch (IllegalArgumentException first) { /* not registered yet */ }
        registerReceiver(screen, f);            // all are system broadcasts
    }

    @Override public void onDestroy() {
        try { unregisterReceiver(screen); } catch (IllegalArgumentException never) { /* was not registered */ }
        super.onDestroy();
    }

    @Override public void onInterrupt() { }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (store == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString(), cls = e.getClassName() == null ? "" : e.getClassName().toString();

        if (pkg.equals(getPackageName())) {     // PaperShell's own list counts as leaving an app, its lock does not
            if (cls.endsWith(".MainActivity")) Store.GATE.appeared(pkg, true, guarded(), 0, SystemClock.elapsedRealtime());
            return;
        }
        // The phone's own "confirm your PIN" page belongs to Settings. Locking it would never end.
        if (pkg.equals(Store.SETTINGS) && cls.contains("Confirm")) return;

        Set<String> guarded = guarded();
        boolean isScreen = (guarded.contains(pkg) || isApp(pkg)) && isScreen(pkg, cls);
        if (!isScreen && guarded.contains(pkg) && isKeyboard(pkg)) return;  // typing with a locked keyboard, not opening its app
        if (Store.GATE.appeared(pkg, isScreen, guarded, store.grace(), SystemClock.elapsedRealtime())) show(pkg);
    }

    /** The chosen apps. If Settings is locked, the uninstall window is too, or PaperShell could be removed from there. */
    private Set<String> guarded() {
        Set<String> s = store.locked();
        if (!store.canLock()) s.clear();
        if (s.contains(Store.SETTINGS) && Build.VERSION.SDK_INT >= 29) {
            s.add("com.google.android.packageinstaller");
            s.add("com.android.packageinstaller");
            s.add("com.samsung.android.packageinstaller");
            s.add("com.miui.packageinstaller");
        }
        return s;
    }

    private void show(String pkg) {
        startActivity(new Intent(this, LockActivity.class).putExtra("pkg", pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    /** Has an icon or is a home screen, so not the notification shade or a system prompt. */
    private boolean isApp(String pkg) {
        if (apps.contains(pkg)) return true;
        for (String category : new String[]{Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_HOME})
            if (!getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(pkg), 0).isEmpty()) {
                apps.add(pkg);
                return true;
            }
        return false;
    }

    private boolean isKeyboard(String pkg) {
        for (InputMethodInfo m : getSystemService(InputMethodManager.class).getEnabledInputMethodList())
            if (pkg.equals(m.getPackageName())) return true;
        return false;
    }

    private boolean isScreen(String pkg, String cls) {
        String key = pkg + "/" + cls;
        if (screens.contains(key)) return true;
        try { getPackageManager().getActivityInfo(new ComponentName(pkg, cls), 0); }
        catch (PackageManager.NameNotFoundException no) { return false; }
        screens.add(key);
        return true;
    }
}
