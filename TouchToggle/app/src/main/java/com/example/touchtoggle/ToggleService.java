package com.example.touchtoggle;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import java.util.HashSet;
import java.util.Set;

public class ToggleService extends AccessibilityService {
    static final long HOLD_MS = 800;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<Integer> down = new HashSet<>();
    private View overlay;
    private boolean registered;

    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { unlock(false); } // safety escape
    };

    private final Runnable check = new Runnable() {
        @Override public void run() {
            Set<Integer> t = MainActivity.loadKeys(ToggleService.this);
            if (!t.isEmpty() && down.containsAll(t)) toggle();
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        if (!registered) {
            registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
            registered = true;
        }
    }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        Set<Integer> t = MainActivity.loadKeys(this);
        int k = e.getKeyCode();
        if (!t.contains(k)) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (e.getRepeatCount() == 0) {
                down.add(k);
                handler.removeCallbacks(check);
                if (down.containsAll(t)) handler.postDelayed(check, HOLD_MS);
            }
        } else if (e.getAction() == KeyEvent.ACTION_UP) {
            down.remove(k);
            handler.removeCallbacks(check);
        }
        return true; // swallow the key so it doesn't also change volume etc.
    }

    private void toggle() {
        if (overlay == null) lock(); else unlock(true);
    }

    private void lock() {
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        overlay = new View(this);
        overlay.setOnTouchListener((v, ev) -> true); // eat every touch
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        wm.addView(overlay, lp);
        beep(ToneGenerator.TONE_PROP_BEEP, 200);   // one beep = touch OFF
    }

    private void unlock(boolean sound) {
        if (overlay == null) return;
        try {
            ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(overlay);
        } catch (Exception ignored) { }
        overlay = null;
        if (sound) beep(ToneGenerator.TONE_PROP_BEEP2, 400); // double beep = touch ON
    }

    private void beep(int tone, int ms) {
        try {
            final ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
            tg.startTone(tone, ms);
            handler.postDelayed(tg::release, ms + 300);
        } catch (Exception ignored) { }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    @Override public boolean onUnbind(Intent intent) {
        unlock(false);
        if (registered) { unregisterReceiver(screenOff); registered = false; }
        return super.onUnbind(intent);
    }
}
