package dev.autoskip.testplayer;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

/** Shows fake skip buttons, one after another, and logs which get pressed. */
public class PlayerActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        setContentView(box);
        String[] labels = {"SKIP INTRO", "SKIP RECAP", "SKIP CREDITS", "SKIP PREVIEW", "NEXT EPISODE"};
        for (int i = 0; i < labels.length; i++) {
            String label = labels[i];
            Button v = new Button(this);
            v.setText(label);
            v.setVisibility(View.GONE);
            v.setOnClickListener(x -> { Log.i("AutoSkipTest", "PRESSED " + label); v.setVisibility(View.GONE); });
            box.addView(v);
            box.postDelayed(() -> { Log.i("AutoSkipTest", "SHOWN " + label); v.setVisibility(View.VISIBLE); }, 1000 + 1500L * i);
        }
    }
}
