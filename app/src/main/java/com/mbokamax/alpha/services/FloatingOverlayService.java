package com.mbokamax.alpha.services;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import androidx.annotation.Nullable;
import com.mbokamax.alpha.MainActivity;
import com.mbokamax.alpha.R;

public class FloatingOverlayService extends Service {

    private WindowManager wm;
    private View bubbleView;
    private boolean isViewAdded = false;

    @Override
    @SuppressWarnings("deprecation")
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        bubbleView = LayoutInflater.from(this).inflate(R.layout.overlay_bubble, null);
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 40;
        params.y = 220;

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (wm != null) {
            try {
                wm.addView(bubbleView, params);
                isViewAdded = true;
            } catch (Exception e) {
                stopSelf();
                return;
            }
        }
        bubbleView.setOnTouchListener(new View.OnTouchListener() {
            private int ix, iy;
            private float tx, ty;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        ix = params.x;
                        iy = params.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (Math.abs(e.getRawX() - tx) < 10 && Math.abs(e.getRawY() - ty) < 10) {
                            Intent i = new Intent(FloatingOverlayService.this, MainActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(i);
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (isViewAdded && wm != null) {
                            params.x = ix + (int) (e.getRawX() - tx);
                            params.y = iy + (int) (e.getRawY() - ty);
                            wm.updateViewLayout(bubbleView, params);
                        }
                        return true;
                }
                return false;
            }
        });
    }
    @Override
    public void onDestroy() {
        super.onDestroy();
        if (isViewAdded && bubbleView != null && wm != null) {
            try {
                wm.removeView(bubbleView);
            } catch (Exception ignored) {}
            isViewAdded = false;
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
