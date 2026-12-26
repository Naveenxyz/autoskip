package dev.autoskip;

import static dev.autoskip.Ui.dp;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.LinkedHashMap;
import java.util.Map;

/** Apps on the left, what to skip in the chosen one on the right. The service reads the same preferences live. */
public class SettingsActivity extends Activity {
    private final Map<Rules.App, Ui.Row> apps = new LinkedHashMap<>();
    private final Ui.ToggleRow[] kinds = new Ui.ToggleRow[Rules.Kind.values().length];
    private SharedPreferences prefs;
    private Rules.App current;
    private Ui.Row status;
    private Ui.ToggleRow master;
    private Ui.Timeline timeline;
    private TextView heading;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        LinearLayout page = new LinearLayout(this);
        page.setPadding(dp(this, 40), dp(this, 30), dp(this, 48), dp(this, 28));
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.addView(left(), new LinearLayout.LayoutParams(dp(this, 270), -1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.leftMargin = dp(this, 44);
        page.addView(right(), p);
        setContentView(page);
        if (apps.isEmpty()) {
            heading.setText("No supported apps installed");
            master.setVisibility(View.GONE);
            timeline.setVisibility(View.GONE);
            for (View v : kinds) v.setVisibility(View.GONE);
            return;
        }
        show(apps.keySet().iterator().next());
        apps.get(current).requestFocus();
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setClipChildren(false);
        return l;
    }

    private void add(LinearLayout to, View v, int height, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, height < 0 ? height : dp(this, height));
        p.topMargin = dp(this, top);
        to.addView(v, p);
    }

    private View left() {
        LinearLayout col = column();
        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setPadding(dp(this, 16), 0, 0, 0);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.mark);
        brand.addView(mark);
        TextView name = Ui.text(this, getString(R.string.app_name), 22, Ui.TEXT, "sans-serif-black");
        name.setPadding(dp(this, 12), 0, 0, 0);
        brand.addView(name);
        add(col, brand, 40, 0);

        int top = 24;
        for (Rules.App app : Rules.APPS) {
            if (app.pkg.equals(Rules.TEST_PKG)) continue;
            ImageView icon = new ImageView(this);
            try {
                icon.setImageDrawable(getPackageManager().getApplicationIcon(app.pkg));
            } catch (PackageManager.NameNotFoundException e) {
                continue;
            }
            Ui.Row row = new Ui.Row(this, icon, app.name, "", null);
            row.setId(View.generateViewId());
            row.setOnFocusChangeListener((v, f) -> { if (f) show(app); });
            row.setOnClickListener(v -> master.requestFocus());
            apps.put(app, row);
            add(col, row, 60, top);
            top = 6;
        }
        col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));
        status = new Ui.Row(this, null, "", "", null);
        status.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Open the TV's Settings and look for Accessibility", Toast.LENGTH_LONG).show();
            }
        });
        add(col, status, 60, 0);
        return col;
    }

    private View right() {
        LinearLayout col = column();
        heading = Ui.text(this, "", 30, Ui.TEXT, "sans-serif-black");
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(this, 16), 0, 0, 0);
        add(col, heading, 40, 0);
        timeline = new Ui.Timeline(this);
        add(col, timeline, 54, 20);
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) timeline.getLayoutParams();
        p.leftMargin = p.rightMargin = dp(this, 16);

        master = new Ui.ToggleRow(this, "Auto-skip", "", new Ui.Knob(this));
        master.setOnClickListener(v -> flip(current.enabledKey(), current.on));
        add(col, master, 62, 14);
        for (Rules.Kind k : Rules.Kind.values()) {
            Ui.ToggleRow row = new Ui.ToggleRow(this, k.title, k.about, new Ui.Knob(this));
            row.setOnClickListener(v -> flip(current.key(k), k.on));
            kinds[k.ordinal()] = row;
            add(col, row, 58, k.ordinal() == 0 ? 10 : 2);
        }
        return col;
    }

    private void flip(String key, boolean fallback) {
        prefs.edit().putBoolean(key, !prefs.getBoolean(key, fallback)).apply();
        refresh(true);
    }

    private void show(Rules.App app) {
        if (app == current) return;
        current = app;
        refresh(false);
    }

    private void refresh(boolean animate) {
        if (current == null) return;
        boolean on = prefs.getBoolean(current.enabledKey(), current.on);
        heading.setText(current.name);
        master.setOn(on, animate);
        master.setDetail(current.note != null ? current.note : "Press skip buttons for me");
        boolean[] cut = new boolean[kinds.length];
        for (Rules.Kind k : Rules.Kind.values()) {
            int i = k.ordinal();
            boolean skip = prefs.getBoolean(current.key(k), k.on);
            cut[i] = on && skip;
            kinds[i].setOn(skip, animate);
            kinds[i].setFocusable(on);
            kinds[i].setAlpha(on ? 1 : .35f);
        }
        timeline.set(cut);
        int back = apps.get(current).getId();
        master.setNextFocusLeftId(back);
        for (View v : kinds) v.setNextFocusLeftId(back);
        for (Map.Entry<Rules.App, Ui.Row> e : apps.entrySet()) {
            e.getValue().setCurrent(e.getKey() == current);
            e.getValue().setDetail(prefs.getBoolean(e.getKey().enabledKey(), e.getKey().on) ? "On" : "Off");
        }
        // From the app list, right always lands on the main switch.
        if (master.getId() == View.NO_ID) master.setId(View.generateViewId());
        for (View v : apps.values()) v.setNextFocusRightId(master.getId());
    }

    @Override protected void onResume() {
        super.onResume();
        String on = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean running = false;
        if (on != null) for (String s : on.split(":"))
            running |= new ComponentName(this, SkipService.class).equals(ComponentName.unflattenFromString(s));
        status.title.setText(running ? "Ready to skip" : "AutoSkip can't run yet");
        status.setDetail(running ? "Running in the background" : "Turn it on in Accessibility");
    }
}
