package com.halo.blossomdepth;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(12,13,16));
        getWindow().setNavigationBarColor(Color.rgb(12,13,16));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(26), dp(44), dp(26), dp(28));
        root.setBackgroundColor(Color.rgb(12,13,16));

        TextView eyebrow = new TextView(this);
        eyebrow.setText("BLOSSOM  /  DEPTH ENGINE");
        eyebrow.setTextColor(Color.rgb(206,91,119));
        eyebrow.setTextSize(11); eyebrow.setLetterSpacing(.18f);
        root.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("A little closer\nto another world.");
        title.setTextColor(Color.WHITE); title.setTextSize(30);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setGravity(Gravity.CENTER); title.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = dp(18); root.addView(title, tp);

        TextView desc = new TextView(this);
        desc.setText("Tilt your phone. The blossoms move in front,\nwhile the mist and mountains stay farther away.");
        desc.setTextColor(Color.rgb(158,161,169)); desc.setTextSize(14);
        desc.setGravity(Gravity.CENTER); desc.setLineSpacing(dp(5), 1f);
        LinearLayout.LayoutParams dpv = new LinearLayout.LayoutParams(-1, -2);
        dpv.topMargin = dp(16); root.addView(desc, dpv);

        TextView note = new TextView(this);
        note.setText("DEPTH-MAPPED  ·  MOTION-SMOOTHED  ·  BATTERY-AWARE");
        note.setTextColor(Color.rgb(120,124,133)); note.setTextSize(9);
        note.setGravity(Gravity.CENTER); note.setLetterSpacing(.08f);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(32); root.addView(note, np);

        Button apply = new Button(this);
        apply.setText("PREVIEW & SET WALLPAPER");
        apply.setTextColor(Color.WHITE); apply.setAllCaps(false);
        apply.setTextSize(14); apply.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(151,42,73)));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(56));
        bp.topMargin = dp(30); root.addView(apply, bp);
        apply.setOnClickListener(v -> {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, BlossomWallpaperService.class));
            try { startActivity(intent); }
            catch (Exception e) {
                Intent fallback = new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER);
                startActivity(fallback);
            }
        });

        TextView hint = new TextView(this);
        hint.setText("In the system preview, choose Home screen or both screens.");
        hint.setTextColor(Color.rgb(115,119,127)); hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(18); root.addView(hint, hp);
        setContentView(root);
    }
}
