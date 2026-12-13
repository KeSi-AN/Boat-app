package com.example.touchtoggle;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String PREFS = "prefs", KEYS = "keys";
    private boolean learning;
    private TextView status, keysView, lastKey;

    static Set<Integer> loadKeys(Context c) {
        Set<Integer> out = new LinkedHashSet<>();
        String s = c.getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEYS, "");
        for (String p : s.split(",")) {
            if (!p.isEmpty()) out.add(Integer.parseInt(p));
        }
        return out;
    }

    private void saveKeys(Set<Integer> keys) {
        StringBuilder sb = new StringBuilder();
        for (int k : keys) { if (sb.length() > 0) sb.append(','); sb.append(k); }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEYS, sb.toString()).apply();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTheme(android.R.style.Theme_Material_Light);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad * 2, pad, pad);

        status = text(root, "", 16);
        text(root, "1. Turn on the service in Accessibility settings. On Android 13+ you may first need "
                + "App info > ⋮ > Allow restricted settings.", 14);
        button(root, "Open Accessibility settings", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        text(root, "\n2. Tap Learn, then press the two buttons on your rockers (one press each).", 14);
        keysView = text(root, "", 16);
        lastKey = text(root, "", 13);
        button(root, "Learn buttons", v -> {
            learning = true;
            saveKeys(new LinkedHashSet<>());
            refresh();
        });
        button(root, "Clear", v -> { learning = false; saveKeys(new LinkedHashSet<>()); refresh(); });

        text(root, "\n3. Hold the learned button(s) together for about a second. "
                + "One beep = touch off, two beeps = touch on. Turning the screen off also unlocks touch.", 14);
        setContentView(root);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private void refresh() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean on = enabled != null && enabled.contains(getPackageName());
        status.setText(on ? "Service: ON ✓" : "Service: OFF");
        Set<Integer> k = loadKeys(this);
        StringBuilder sb = new StringBuilder(learning ? "Learning… press buttons\n" : "");
        sb.append("Trigger buttons: ");
        if (k.isEmpty()) sb.append("none");
        for (int c : k) sb.append(KeyEvent.keyCodeToString(c)).append("  ");
        keysView.setText(sb);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            lastKey.setText("Last key seen: " + KeyEvent.keyCodeToString(e.getKeyCode())
                    + " (" + e.getKeyCode() + ")");
            if (learning) {
                Set<Integer> k = loadKeys(this);
                k.add(e.getKeyCode());
                saveKeys(k);
                if (k.size() >= 2) learning = false;
                refresh();
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    private TextView text(LinearLayout p, String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setPadding(0, 12, 0, 12);
        p.addView(t);
        return t;
    }

    private void button(LinearLayout p, String s, View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(s); bt.setOnClickListener(l);
        p.addView(bt);
    }
}
