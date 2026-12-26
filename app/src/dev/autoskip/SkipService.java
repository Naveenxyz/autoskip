package dev.autoskip;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayDeque;
import java.util.EnumMap;

/** Watches supported apps for a skip button and presses it. */
public class SkipService extends AccessibilityService {
    static final String TAG = "AutoSkip";
    private static final int MAX_NODES = 1500, MAX_ATTEMPTS = 3;
    private static final long POLL_MS = 1000, DEBOUNCE_MS = 150, RETRY_MS = 2000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scan = this::scan;
    private final EnumMap<Rules.Kind, Integer> attempts = new EnumMap<>(Rules.Kind.class);
    private final EnumMap<Rules.Kind, Long> lastTry = new EnumMap<>(Rules.Kind.class);
    private SharedPreferences prefs;
    private long nextScan = Long.MAX_VALUE;

    @Override protected void onServiceConnected() {
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        Log.i(TAG, "service connected");
        schedule(0);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { schedule(DEBOUNCE_MS); }
    @Override public void onInterrupt() {}
    @Override public void onDestroy() { handler.removeCallbacks(scan); super.onDestroy(); }

    /** Keeps only the earliest pending scan, so a stream of events cannot postpone it. */
    private void schedule(long delay) {
        long at = SystemClock.uptimeMillis() + delay;
        if (at >= nextScan) return;
        handler.removeCallbacks(scan);
        nextScan = at;
        handler.postAtTime(scan, at);
    }

    private void scan() {
        nextScan = Long.MAX_VALUE;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        Rules.App app = root == null ? null : Rules.app(root.getPackageName());
        // Not in a supported app: stop polling. The next event from one starts it again.
        if (app == null) { attempts.clear(); lastTry.clear(); return; }
        if (prefs.getBoolean(app.enabledKey(), app.on)) {
            EnumMap<Rules.Kind, AccessibilityNodeInfo> found = find(root);
            attempts.keySet().retainAll(found.keySet());
            for (Rules.Kind k : found.keySet())
                if (prefs.getBoolean(app.key(k), k.on)) press(app, k, found.get(k));
        }
        schedule(POLL_MS);
    }

    private static EnumMap<Rules.Kind, AccessibilityNodeInfo> find(AccessibilityNodeInfo root) {
        EnumMap<Rules.Kind, AccessibilityNodeInfo> found = new EnumMap<>(Rules.Kind.class);
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        for (int seen = 0; !queue.isEmpty() && seen < MAX_NODES; seen++) {
            AccessibilityNodeInfo n = queue.poll();
            Rules.Kind k = Rules.match(n.getText());
            if (k == null) k = Rules.match(n.getContentDescription());
            // Checkable means a settings toggle with a similar name, not a player button.
            if (k != null && !found.containsKey(k) && n.isVisibleToUser() && !n.isCheckable()) found.put(k, n);
            for (int i = 0; i < n.getChildCount(); i++) {
                AccessibilityNodeInfo c = n.getChild(i);
                if (c != null) queue.add(c);
            }
        }
        return found;
    }

    private void press(Rules.App app, Rules.Kind k, AccessibilityNodeInfo node) {
        int n = attempts.getOrDefault(k, 0);
        long now = SystemClock.uptimeMillis();
        if (n >= MAX_ATTEMPTS || now - lastTry.getOrDefault(k, -RETRY_MS) < RETRY_MS) return;
        attempts.put(k, n + 1);
        lastTry.put(k, now);

        AccessibilityNodeInfo target = node;
        for (int up = 0; target != null && !target.isClickable() && up < 4; up++) target = target.getParent();
        boolean clickable = target != null && target.isClickable();
        String how;
        boolean ok;
        // If a click did not make the button go away, tap where it is on screen instead.
        if (clickable && n < MAX_ATTEMPTS - 1) {
            how = "click";
            ok = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        } else {
            how = "tap";
            ok = tap(node);
        }
        Log.i(TAG, app.name + ": " + k.key + " " + how + " attempt=" + (n + 1) + " ok=" + ok);
    }

    private boolean tap(AccessibilityNodeInfo node) {
        Rect r = new Rect();
        node.getBoundsInScreen(r);
        if (r.isEmpty() || r.left < 0 || r.top < 0) return false;
        Path p = new Path();
        p.moveTo(r.exactCenterX(), r.exactCenterY());
        return dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(p, 0, 50)).build(), null, null);
    }
}
