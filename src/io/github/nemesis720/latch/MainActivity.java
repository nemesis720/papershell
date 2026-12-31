package io.github.nemesis720.latch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The list of apps, the on/off status and the two choices. */
public final class MainActivity extends Activity {
    private static final class App { String pkg, name; Drawable icon; }

    private Store store;
    private boolean allowed;
    private AlertDialog dialog;
    private ListView list;
    private LinearLayout status, choices;
    private List<App> apps = new ArrayList<>();
    private Set<String> locked = new HashSet<>();

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int i) { return apps.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup parent) {
            LinearLayout row = (LinearLayout) v;
            if (row == null) row = row();
            App a = apps.get(i);
            ((ImageView) row.getChildAt(0)).setImageDrawable(a.icon);
            ((TextView) row.getChildAt(1)).setText(a.name);
            ((Switch) row.getChildAt(2)).setChecked(locked.contains(a.pkg));
            return row;
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        list = new ListView(this);
        list.setDivider(null);
        list.setFitsSystemWindows(true);
        list.setVisibility(View.INVISIBLE);
        LinearLayout head = Ui.column(this);
        int pad = Ui.dp(this, 16);
        head.setPadding(pad, Ui.dp(this, 20), pad, 0);
        head.addView(Ui.text(this, "PaperShell", 30, Ui.TEXT));
        status = card(head);
        choices = card(head);
        head.addView(Ui.text(this, "Apps to lock", 15, Ui.ACCENT), Ui.wide(this, 24));
        list.addHeaderView(head, null, false);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> l, View v, int pos, long id) {
                int i = pos - list.getHeaderViewsCount();
                if (i >= 0 && i < apps.size()) toggle(apps.get(i));
            }
        });
        setContentView(list);
    }

    @Override protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (!allowed && !store.locked().isEmpty() && store.canLock()) {
            startActivityForResult(new Intent(this, SelfLockActivity.class), 1);
            overridePendingTransition(0, 0);
            return;
        }
        allowed = true;
        list.setVisibility(View.VISIBLE);
        refresh();
        load();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != 1) return;
        if (result != RESULT_OK) finish();
        else allowed = Store.GATE.isUnlocked(getPackageName());   // false if the screen went off since
    }

    @Override protected void onStop() {
        super.onStop();
        allowed = false;
        if (dialog != null) dialog.dismiss();   // nothing may stay usable above the lock
        list.setVisibility(View.INVISIBLE);
    }

    private void toggle(App a) {
        boolean on = !locked.contains(a.pkg);
        if (on && !store.canLock()) { needLock(); return; }
        store.setLocked(a.pkg, on);
        locked = store.locked();
        adapter.notifyDataSetChanged();
        refresh();
    }

    private void needLock() {
        dialog = new AlertDialog.Builder(this).setMessage("Your phone has no screen lock, so set a PIN for PaperShell first.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Set a PIN", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { newPin(); }
                }).show();
    }

    private void refresh() {
        locked = store.locked();
        final boolean on = isOn();
        status.removeAllViews();
        status.addView(Ui.text(this, on ? "On" : "Off", 20, on ? Ui.ACCENT : Ui.WARN));
        String s = !on ? "Nothing is locked yet. Turn on PaperShell in your phone's Accessibility settings, so Android tells it which app opens."
                : locked.isEmpty() ? "Choose the apps to lock below."
                : !locked.contains(Store.SETTINGS) ? "Lock Settings too, or someone could switch PaperShell off there."
                : isMissing("com.android.vending") ? "Lock Play Store too, or someone could uninstall PaperShell there."
                : "Settings is locked too, so PaperShell can't be switched off from there.";
        status.addView(Ui.text(this, s, 15, Ui.DIM), Ui.wide(this, 4));
        if (on && hasShortcut()) status.addView(Ui.text(this, "PaperShell has an accessibility shortcut, so anyone could switch it off with a button. Turn the shortcut off on PaperShell's page in Accessibility settings.",
                15, Ui.WARN), Ui.wide(this, 10));
        if (!on || hasShortcut()) button(status, "Open Accessibility settings", !on, new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        if (!on) {
            if (Build.VERSION.SDK_INT >= 33) {
                status.addView(Ui.text(this, "If Android calls it a restricted setting, close that message, open App info, tap ⋮ and choose Allow restricted settings. Then try again.",
                        14, Ui.DIM), Ui.wide(this, 16));
                button(status, "Open App info", false, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        }

        choices.removeAllViews();
        choice("Unlock with", store.usesPin() ? "A separate PIN" : "The phone's fingerprint, face, PIN or pattern", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseUnlock(); }
        });
        choice("Lock again", Store.GRACE_NAMES[store.relock()], new View.OnClickListener() {
            @Override public void onClick(View v) { chooseRelock(); }
        });
    }

    /** Installed, but not chosen. */
    private boolean isMissing(String pkg) {
        if (locked.contains(pkg)) return false;
        try { return getPackageManager().getApplicationInfo(pkg, 0).enabled; }
        catch (PackageManager.NameNotFoundException none) { return false; }
    }

    private boolean isOn() { return lists(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES); }

    /** The volume keys or the accessibility button can switch a service off, even with Settings locked. */
    private boolean hasShortcut() { return lists("accessibility_shortcut_target_service") || lists("accessibility_button_targets"); }

    private boolean lists(String setting) {
        String s;
        try { s = Settings.Secure.getString(getContentResolver(), setting); }
        catch (SecurityException hidden) { return false; }      // some versions don't let apps read it
        if (s == null) return false;
        ComponentName me = new ComponentName(this, WatchService.class);
        for (String one : s.split(":")) if (me.equals(ComponentName.unflattenFromString(one))) return true;
        return false;
    }

    private void chooseUnlock() {
        String[] names = {"The phone's fingerprint, face, PIN or pattern", store.usesPin() ? "A new separate PIN" : "A separate PIN"};
        dialog = new AlertDialog.Builder(this).setTitle("Unlock with").setItems(names, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                if (w == 1) newPin();
                else if (!store.phoneHasLock()) toast("Set a screen lock on your phone first.");
                else { store.setPin(null); refresh(); }
            }
        }).show();
    }

    private void chooseRelock() {
        dialog = new AlertDialog.Builder(this).setTitle("Lock again").setSingleChoiceItems(Store.GRACE_NAMES, store.relock(), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { store.setRelock(w); d.dismiss(); refresh(); }
        }).show();
    }

    private void newPin() {
        LinearLayout col = Ui.column(this);
        int pad = Ui.dp(this, 20);
        col.setPadding(pad, pad / 2, pad, 0);
        final EditText a = pinField("4 to 12 digits"), b = pinField("The same PIN again");
        col.addView(a, Ui.wide(this, 0));
        col.addView(b, Ui.wide(this, 8));
        final AlertDialog d = new AlertDialog.Builder(this).setTitle("Set a separate PIN")
                .setMessage("PaperShell can't recover a forgotten PIN.").setView(col)
                .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);     // no screenshots or recording of the PIN
        dialog = d;
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            final String p = a.getText().toString();
            if (!p.matches("[0-9]{4,12}")) { a.setError("Use 4 to 12 digits"); return; }
            if (!p.equals(b.getText().toString())) { b.setError("The PINs don't match"); return; }
            v.setEnabled(false);
            a.setEnabled(false);
            b.setEnabled(false);
            d.setMessage("Saving…");
            new Thread() { @Override public void run() {
                final String hash = Pin.hash(p);                            // slow on purpose
                runOnUiThread(new Runnable() { @Override public void run() {
                    if (!d.isShowing()) return;                             // cancelled, or PaperShell was left
                    store.setPin(hash);
                    d.dismiss();
                    refresh();
                } });
            } }.start();
        } });
    }

    private EditText pinField(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        return e;
    }

    /** Reads the app list off the main thread. Locked apps come first. */
    private void load() {
        final Set<String> first = store.locked();
        new Thread() { @Override public void run() {
            PackageManager pm = getPackageManager();
            Set<String> skip = new HashSet<>();     // locking the home screen would trap the phone
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0))
                skip.add(r.activityInfo.packageName);
            skip.remove(Store.SETTINGS);            // Settings holds a fallback home screen, but it isn't one
            skip.add(getPackageName());
            final List<App> found = new ArrayList<>();
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
                if (!skip.add(r.activityInfo.packageName)) continue;
                App a = new App();
                a.pkg = r.activityInfo.packageName;
                a.name = r.activityInfo.applicationInfo.loadLabel(pm).toString();
                a.icon = r.activityInfo.applicationInfo.loadIcon(pm);
                found.add(a);
            }
            final Collator order = Collator.getInstance();
            Collections.sort(found, new Comparator<App>() { @Override public int compare(App x, App y) {
                boolean lx = first.contains(x.pkg), ly = first.contains(y.pkg);
                return lx != ly ? (lx ? -1 : 1) : order.compare(x.name, y.name);
            } });
            runOnUiThread(new Runnable() { @Override public void run() { apps = found; adapter.notifyDataSetChanged(); } });
        } }.start();
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(this, 60));
        r.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0);
        r.addView(new ImageView(this), new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = p.rightMargin = Ui.dp(this, 16);
        r.addView(Ui.text(this, "", 17, Ui.TEXT), p);
        Switch s = new Switch(this);
        s.setClickable(false);                      // the whole row is the button
        s.setFocusable(false);
        r.addView(s);
        return r;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = Ui.column(this);
        int pad = Ui.dp(this, 16);
        c.setPadding(pad, pad, pad, pad);
        c.setBackground(Ui.box(this, Ui.CARD, 18));
        parent.addView(c, Ui.wide(this, 14));
        return c;
    }

    private void button(LinearLayout parent, String name, boolean strong, final Intent open) {
        TextView b = Ui.button(this, name, strong);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(open); } });
        parent.addView(b, Ui.wide(this, 14));
    }

    private void choice(String name, String value, View.OnClickListener tap) {
        LinearLayout c = Ui.column(this);
        c.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        c.addView(Ui.text(this, name, 17, Ui.TEXT));
        c.addView(Ui.text(this, value, 14, Ui.DIM));
        c.setBackground(Ui.tappable(this, Ui.CARD, 8));
        c.setOnClickListener(tap);
        choices.addView(c, Ui.wide(this, 0));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
