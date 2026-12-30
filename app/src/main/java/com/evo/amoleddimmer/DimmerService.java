package com.evo.amoleddimmer;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

public class DimmerService extends Service {
    private WindowManager wm;
    private View shade;
    private LinearLayout panel;
    private WindowManager.LayoutParams shadeParams, panelParams;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    @Override public void onCreate() {
        super.onCreate(); wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        shade=new View(this); shade.setBackgroundColor(Color.BLACK);
        int type=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        shadeParams=new WindowManager.LayoutParams(-1,-1,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        shadeParams.gravity=Gravity.TOP|Gravity.START; shadeParams.alpha=0.35f; wm.addView(shade,shadeParams);
        panel=new LinearLayout(this); panel.setOrientation(1); panel.setPadding(dp(12),dp(8),dp(12),dp(8)); panel.setBackgroundColor(0xee17171d);
        TextView label=new TextView(this); label.setText("EVO DIMMER  •  DRAG TO MOVE"); label.setTextColor(0xffff626c); label.setTextSize(11); panel.addView(label);
        SeekBar seek=new SeekBar(this); seek.setMax(85); seek.setProgress(35); panel.addView(seek);
        TextView actions=new TextView(this); actions.setText("HIDE PANEL       TURN OFF"); actions.setTextColor(Color.WHITE); actions.setGravity(Gravity.CENTER); actions.setPadding(0,dp(8),0,dp(4)); panel.addView(actions);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){ public void onProgressChanged(SeekBar b,int p,boolean u){shadeParams.alpha=Math.max(0,Math.min(0.85f,p/100f)); wm.updateViewLayout(shade,shadeParams);} public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){} });
        actions.setOnClickListener(v->{ if(actions.getText().toString().startsWith("HIDE")) { panel.setVisibility(View.GONE); Toast.makeText(this,"Dimmer running. Reopen app to manage.",Toast.LENGTH_SHORT).show(); } else stopSelf(); });
        panelParams=new WindowManager.LayoutParams(dp(220),-2,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        panelParams.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL; panelParams.y=dp(70);
        panel.setOnTouchListener(new View.OnTouchListener(){float sy,ty; public boolean onTouch(View v,android.view.MotionEvent e){ if(e.getAction()==0){sy=e.getRawY();ty=panelParams.y;return true;} if(e.getAction()==2){panelParams.y=(int)(ty+e.getRawY()-sy);wm.updateViewLayout(panel,panelParams);return true;} return true;}});
        wm.addView(panel,panelParams);
    }
    @Override public int onStartCommand(Intent i,int flags,int id){return START_STICKY;}
    @Override public void onDestroy(){super.onDestroy(); if(wm!=null){if(panel!=null&&panel.isAttachedToWindow())wm.removeView(panel);if(shade!=null&&shade.isAttachedToWindow())wm.removeView(shade);}}
    @Override public IBinder onBind(Intent i){return null;}
}
