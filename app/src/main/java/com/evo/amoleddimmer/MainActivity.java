package com.evo.amoleddimmer;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(8,8,10));
        getWindow().setNavigationBarColor(Color.rgb(8,8,10));
        root = new LinearLayout(this); root.setOrientation(1); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24),dp(40),dp(24),dp(24)); root.setBackgroundColor(Color.rgb(8,8,10));
        TextView brand = new TextView(this); brand.setText("EVO  /  DISPLAY TOOLS"); brand.setTextColor(Color.rgb(255,65,75)); brand.setTextSize(12); brand.setLetterSpacing(.12f);
        root.addView(brand);
        TextView title = new TextView(this); title.setText("AMOLED\nPIXEL DIMMER"); title.setTextColor(Color.WHITE); title.setTextSize(32); title.setTypeface(null,1); title.setGravity(Gravity.CENTER); title.setPadding(0,dp(28),0,dp(12)); root.addView(title);
        TextView desc = new TextView(this); desc.setText("Reduce light output using a black pixel-mesh overlay."); desc.setTextColor(0xffa5a5ad); desc.setTextSize(14); desc.setGravity(Gravity.CENTER); root.addView(desc);
        status = new TextView(this); status.setText("Overlay permission required"); status.setTextColor(0xffff737b); status.setTextSize(13); status.setGravity(Gravity.CENTER); status.setPadding(0,dp(32),0,dp(16)); root.addView(status);
        Button permission = button("GRANT OVERLAY PERMISSION"); permission.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName())); startActivity(i);
        }); root.addView(permission, params());
        Button start = button("ACTIVATE DIMMER"); start.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) { status.setText("Grant overlay permission first."); return; }
            startService(new Intent(this, DimmerService.class).setAction("START")); status.setText("Dimmer active • adjust using floating panel");
        }); root.addView(start, params());
        Button stop = button("TURN OFF"); stop.setOnClickListener(v -> { stopService(new Intent(this, DimmerService.class)); status.setText("Dimmer is off"); }); root.addView(stop, params());
        TextView note = new TextView(this); note.setText("\nOLED NOTE\nThe mesh draws tiny fully black areas with transparent gaps. On OLED, black areas emit no light. This is a software mask, not direct electrical control of individual panel pixels."); note.setTextColor(0xff777780); note.setTextSize(12); note.setGravity(Gravity.CENTER); note.setPadding(dp(4),dp(28),dp(4),0); root.addView(note);
        setContentView(root);
    }
    private Button button(String s) { Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(12); b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff202027)); return b; }
    private LinearLayout.LayoutParams params() { LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54)); p.topMargin=dp(10); return p; }
    @Override protected void onResume() { super.onResume(); if(status!=null && Settings.canDrawOverlays(this)) status.setText("Overlay permission granted"); }
}
