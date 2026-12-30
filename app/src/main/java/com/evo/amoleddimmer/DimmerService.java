package com.evo.amoleddimmer;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

public class DimmerService extends Service {
    private WindowManager wm;
    private MeshView mesh;
    private LinearLayout panel;
    private WindowManager.LayoutParams meshParams, panelParams;
    private Handler handler = new Handler(Looper.getMainLooper());
    private int density = 50;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    private final Runnable pixelShift = new Runnable() {
        @Override public void run() {
            if (mesh != null) {
                mesh.toggleShift();
                handler.postDelayed(this, 60000);
            }
        }
    };

    private class MeshView extends View {
        private final Paint paint = new Paint();
        private final float cell;
        private boolean shifted = false;
        MeshView() {
            super(DimmerService.this);
            cell = dp(5);
            paint.setColor(Color.BLACK);
            paint.setStyle(Paint.Style.FILL);
            paint.setAntiAlias(false);
        }
        void setDensity(int value) { density = Math.max(0, Math.min(90, value)); invalidate(); }
        void toggleShift() { shifted = !shifted; invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (density <= 0) return;
            float block = cell * (float)Math.sqrt(density / 100.0);
            float offset = shifted ? cell / 2f : 0f;
            for (float y = -cell; y < getHeight() + cell; y += cell) {
                for (float x = -cell; x < getWidth() + cell; x += cell) {
                    canvas.drawRect(x + offset, y + offset, x + offset + block, y + offset + block, paint);
                }
            }
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        int type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        mesh = new MeshView();
        mesh.setDensity(density);
        meshParams = new WindowManager.LayoutParams(-1, -1, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        meshParams.gravity = Gravity.TOP | Gravity.START;
        meshParams.alpha = 1.0f;
        wm.addView(mesh, meshParams);
        handler.postDelayed(pixelShift, 60000);

        panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(12), dp(8), dp(12), dp(8));
        panel.setBackgroundColor(0xee17171d);
        TextView label = new TextView(this);
        label.setText("EVO PIXEL MESH  •  DRAG TO MOVE");
        label.setTextColor(0xffff626c);
        label.setTextSize(11);
        panel.addView(label);
        TextView value = new TextView(this);
        value.setText("BLACK PIXEL COVERAGE  •  " + density + "%");
        value.setTextColor(Color.WHITE);
        value.setTextSize(12);
        value.setPadding(0, dp(8), 0, 0);
        panel.addView(value);
        SeekBar seek = new SeekBar(this);
        seek.setMax(90);
        seek.setProgress(density);
        panel.addView(seek);
        TextView actions = new TextView(this);
        actions.setText("HIDE PANEL");
        actions.setTextColor(Color.WHITE);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, dp(8), 0, dp(4));
        panel.addView(actions);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int p, boolean user) {
                mesh.setDensity(p);
                value.setText("BLACK PIXEL COVERAGE  •  " + p + "%");
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        actions.setOnClickListener(v -> {
            panel.setVisibility(View.GONE);
            Toast.makeText(this, "Pixel mesh is active. Reopen the app to turn it off.", Toast.LENGTH_SHORT).show();
        });
        panelParams = new WindowManager.LayoutParams(dp(250), -2, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        panelParams.y = dp(70);
        label.setOnTouchListener(new View.OnTouchListener() {
            float startY, panelY;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { startY = e.getRawY(); panelY = panelParams.y; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { panelParams.y = (int)(panelY + e.getRawY() - startY); wm.updateViewLayout(panel, panelParams); return true; }
                return true;
            }
        });
        wm.addView(panel, panelParams);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }
    @Override public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(pixelShift);
        if (wm != null) {
            if (panel != null && panel.isAttachedToWindow()) wm.removeView(panel);
            if (mesh != null && mesh.isAttachedToWindow()) wm.removeView(mesh);
        }
    }
    @Override public IBinder onBind(Intent i) { return null; }
}