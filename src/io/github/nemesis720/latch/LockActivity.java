package io.github.nemesis720.latch;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Covers a locked app until the phone's own lock or the separate PIN is passed. */
public class LockActivity extends Activity {
    static boolean inFront;

    private final Handler ui = new Handler();
    private Store store;
    private String pkg;
    private boolean asked, checking;
    private Gate.Ticket ticket;     // the attempt in progress
    private int request;            // and the number of its phone prompt
    private final StringBuilder pin = new StringBuilder();
    private TextView dots, note;

    private final Runnable ask = new Runnable() { @Override public void run() { asked = true; askPhone(); } };
    private final Runnable tick = new Runnable() { @Override public void run() { showWait(); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        begin(getIntent());
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        String next = i.getStringExtra("pkg");
        setIntent(i);
        if (next == null || !next.equals(pkg)) begin(i);
        else if (asked) { asked = false; askSoon(); }   // the phone's prompt was closed by coming back here
    }

    private void begin(Intent i) {
        pkg = i.getStringExtra("pkg");
        if (pkg == null) pkg = getPackageName();
        asked = checking = false;
        ticket = null;
        request++;                      // an answer meant for the previous app no longer counts
        pin.setLength(0);
        ui.removeCallbacks(tick);
        build();
        askSoon();
    }

    @Override protected void onResume() { super.onResume(); if (!isSelf()) inFront = true; askSoon(); }
    @Override protected void onPause() { if (!isSelf()) inFront = false; ui.removeCallbacks(ask); super.onPause(); }
    @Override protected void onDestroy() { ui.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override public void onWindowFocusChanged(boolean focus) { super.onWindowFocusChanged(focus); if (focus) askSoon(); }

    private boolean isSelf() { return this instanceof SelfLockActivity; }

    /** Opens the phone's prompt once, after a moment, so an app that is still starting doesn't interrupt it. */
    private void askSoon() {
        ui.removeCallbacks(ask);
        if (!asked && !store.usesPin() && hasWindowFocus()) ui.postDelayed(ask, 350);
    }

    @SuppressWarnings("deprecation") // the replacement needs a permission
    private void askPhone() {
        KeyguardManager k = getSystemService(KeyguardManager.class);
        if (k.isKeyguardLocked()) { asked = false; return; }
        Intent i = k.createConfirmDeviceCredentialIntent(isSelf() ? "Open PaperShell" : "Unlock " + label(), null);
        ticket = Store.GATE.start(pkg);
        request++;
        if (i == null) done(ticket);    // the phone's lock was removed, which itself needs the phone's PIN
        else startActivityForResult(i, request);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request == this.request && result == RESULT_OK && !done(ticket)) {
            asked = false;                      // the screen went off meanwhile: ask again
            askSoon();
        }
    }

    /** Opens the app if this attempt still counts. */
    private boolean done(Gate.Ticket t) {
        if (!getSystemService(PowerManager.class).isInteractive()
                || !Store.GATE.redeem(t, SystemClock.elapsedRealtime())) return false;
        if (isSelf()) setResult(RESULT_OK);
        finish();
        overridePendingTransition(0, 0);
        return true;
    }

    @Override public void onBackPressed() {
        if (isSelf()) { setResult(RESULT_CANCELED); finish(); return; }
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private String label() {
        PackageManager pm = getPackageManager();
        try { return pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString(); }
        catch (PackageManager.NameNotFoundException e) { return "this app"; }
    }

    private void build() {
        if (store.usesPin()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);  // no screenshots or recording of the PIN
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        int pad = Ui.dp(this, 24);
        col.setPadding(pad, pad, pad, pad);

        ImageView icon = new ImageView(this);
        try {
            ApplicationInfo a = getPackageManager().getApplicationInfo(pkg, 0);
            icon.setImageDrawable(a.loadIcon(getPackageManager()));
        } catch (PackageManager.NameNotFoundException e) { icon.setImageResource(R.mipmap.icon); }
        col.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 64)));

        TextView title = Ui.text(this, label() + " is locked", 22, Ui.TEXT);
        title.setGravity(Gravity.CENTER);
        col.addView(title, Ui.wide(this, 16));

        note = Ui.text(this, "", 15, Ui.DIM);
        note.setGravity(Gravity.CENTER);
        if (store.usesPin()) {
            dots = Ui.text(this, "", 28, Ui.ACCENT);
            dots.setGravity(Gravity.CENTER);
            dots.setMinHeight(Ui.dp(this, 44));
            col.addView(dots, Ui.wide(this, 12));
            col.addView(note, Ui.wide(this, 0));
            keypad(col);
            draw();
            showWait();
        } else {
            note.setText("Use your phone's fingerprint, face, PIN or pattern.");
            col.addView(note, Ui.wide(this, 8));
            TextView b = Ui.button(this, "Unlock", true);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ask.run(); } });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.topMargin = Ui.dp(this, 28);
            col.addView(b, p);
        }
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.setFitsSystemWindows(true);
        s.addView(col);
        setContentView(s);
    }

    private void keypad(LinearLayout col) {
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"⌫", "0", "OK"}};
        for (String[] r : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER);
            for (final String k : r) {
                boolean digit = Character.isDigit(k.charAt(0));
                TextView t = Ui.text(this, k, digit ? 26 : 18, digit ? Ui.TEXT : Ui.ACCENT);
                t.setGravity(Gravity.CENTER);
                t.setBackground(Ui.tappable(this, Ui.CARD, 36));
                if (k.equals("⌫")) t.setContentDescription("Delete");
                t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    key(k);
                } });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 72));
                int m = Ui.dp(this, 7);
                p.setMargins(m, m, m, m);
                line.addView(t, p);
            }
            col.addView(line, Ui.wide(this, 0));
        }
    }

    private void key(String k) {
        if (checking || store.pinWait() > 0) return;
        if (k.equals("OK")) { if (pin.length() > 0) check(); return; }
        note.setText("");
        if (k.equals("⌫")) { if (pin.length() > 0) pin.setLength(pin.length() - 1); }
        else if (pin.length() < 12) pin.append(k);
        draw();
    }

    private void draw() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < pin.length(); i++) s.append(i == 0 ? "•" : " •");
        dots.setText(s);
    }

    private void check() {
        checking = true;
        note.setText("Checking…");
        final String tried = pin.toString();
        final Gate.Ticket mine = ticket = Store.GATE.start(pkg);
        new Thread() { @Override public void run() {
            final boolean right = store.tryPin(tried);
            ui.post(new Runnable() { @Override public void run() {
                if (isFinishing() || mine != ticket) return;   // the lock has moved on to another app
                checking = false;
                pin.setLength(0);
                draw();
                if (right) { if (!done(mine)) note.setText("The screen went off. Enter the PIN again."); return; }
                note.setText("Wrong PIN");
                if (store.pinWait() > 0) showWait();
            } });
        } }.start();
    }

    private void showWait() {
        long ms = store.pinWait();
        if (ms > 0) {
            note.setText("Too many tries. Wait " + (ms + 999) / 1000 + " s.");
            ui.removeCallbacks(tick);
            ui.postDelayed(tick, 1000);
        } else if (note.getText().toString().startsWith("Too many")) note.setText("");
    }
}
