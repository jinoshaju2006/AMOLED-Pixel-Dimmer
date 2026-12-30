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
    private TextView status, brightnessValue;
    private SeekBar brightnessSeek;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(8,8,10));
        getWindow().setNavigationBarColor(Color.rgb(8,8,10));
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24),dp(32),dp(24),dp(24));
        root.setBackgroundColor(Color.rgb(8,8,10));

        TextView brand = new TextView(this);
        brand.setText("EVO  /  DISPLAY TOOLS");
        brand.setTextColor(Color.rgb(255,65,75));
        brand.setTextSize(12);
        brand.setLetterSpacing(.12f);
        root.addView(brand);

        TextView title = new TextView(this);
        title.setText("AMOLED\nPIXEL DIMMER");
        title.setTextColor(Color.WHITE);
        title.setTextSize(32);
        title.setTypeface(null,1);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0,dp(20),0,dp(8));
        root.addView(title);

        TextView desc = new TextView(this);
        desc.setText("Choose how you want to reduce your display output.");
        desc.setTextColor(0xffa5a5ad);
        desc.setTextSize(14);
        desc.setGravity(Gravity.CENTER);
        root.addView(desc);

        status = new TextView(this);
        status.setText("Choose a dimming mode below.");
        status.setTextColor(0xffff737b);
        status.setTextSize(13);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0,dp(22),0,dp(12));
        root.addView(status);

        TextView mode1 = section("01  /  SYSTEM BRIGHTNESS");
        root.addView(mode1);
        TextView explanation1 = body("No overlay. Changes Android's system brightness for the whole phone.");
        root.addView(explanation1);

        brightnessValue = body("Brightness level");
        brightnessValue.setPadding(0,dp(12),0,0);
        root.addView(brightnessValue);
        brightnessSeek = new SeekBar(this);
        brightnessSeek.setMax(254);
        int current = 128;
        try { current = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS); } catch (Exception ignored) {}
        brightnessSeek.setProgress(Math.max(0,current-1));
        root.addView(brightnessSeek, params(42));
        brightnessSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean user) {
                brightnessValue.setText("BRIGHTNESS  •  " + (p+1) + " / 255");
                if (user && Settings.System.canWrite(MainActivity.this)) applyBrightness(p+1);
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });

        Button brightnessPermission = button("ALLOW SYSTEM BRIGHTNESS CONTROL");
        brightnessPermission.setOnClickListener(v -> {
            if (!Settings.System.canWrite(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:"+getPackageName()));
                startActivity(i);
            } else status.setText("System brightness permission is already granted.");
        });
        root.addView(brightnessPermission, params(50));

        TextView mode2 = section("02  /  OLED BLACK PIXEL MESH");
        mode2.setPadding(0,dp(24),0,dp(4));
        root.addView(mode2);
        root.addView(body("Draws a configurable black pixel pattern over apps. Requires Display over other apps permission."));

        Button meshPermission = button("ALLOW DISPLAY OVER OTHER APPS");
        meshPermission.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()));
                startActivity(i);
            } else status.setText("Overlay permission is already granted.");
        });
        root.addView(meshPermission, params(50));

        Button meshStart = button("ACTIVATE PIXEL MESH");
        meshStart.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                status.setText("Allow Display over other apps first.");
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()));
                startActivity(i);
                return;
            }
            startService(new Intent(this, DimmerService.class).setAction("START"));
            status.setText("Pixel mesh active. Adjust coverage in its control panel.");
        });
        root.addView(meshStart, params(50));

        Button stop = button("TURN OFF PIXEL MESH");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, DimmerService.class));
            status.setText("Pixel mesh is off. System brightness remains unchanged.");
        });
        root.addView(stop, params(50));

        TextView note = body("\nPERMISSIONS\nSystem brightness uses Android's Modify system settings permission. Pixel mesh uses Display over other apps. Accessibility permission is not required for either mode.");
        note.setPadding(dp(4),dp(20),dp(4),0);
        root.addView(note);
        setContentView(root);
        brightnessValue.setText("BRIGHTNESS  •  " + (brightnessSeek.getProgress()+1) + " / 255");
    }

    private void applyBrightness(int value) {
        try {
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, value);
        } catch (Exception e) {
            status.setText("Could not change brightness. Check permission.");
        }
    }
    private TextView section(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(0xffff626c); t.setTextSize(13); t.setTypeface(null,1); t.setPadding(0,dp(14),0,dp(4)); return t;
    }
    private TextView body(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(0xffa5a5ad); t.setTextSize(12); return t;
    }
    private Button button(String s) {
        Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(11); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff202027)); return b;
    }
    private LinearLayout.LayoutParams params(int h) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(h)); p.topMargin=dp(8); return p;
    }
    @Override protected void onResume() {
        super.onResume();
        if (status != null && Settings.System.canWrite(this)) status.setText("System brightness permission granted.");
    }
}
