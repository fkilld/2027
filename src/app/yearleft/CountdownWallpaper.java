package app.yearleft;

import android.app.KeyguardManager;
import android.app.WallpaperColors;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

/**
 * The live wallpaper. It draws once a minute and only while it is on screen.
 * The system keeps this service running while it is the wallpaper, so it also
 * keeps the optional lock screen picture and notification up to date.
 */
public class CountdownWallpaper extends WallpaperService {

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // The minute tick only matters while the lock screen is showing.
            if (Intent.ACTION_TIME_TICK.equals(intent.getAction())
                    && !context.getSystemService(KeyguardManager.class).isKeyguardLocked()) {
                return;
            }
            LockScreen.refresh(context);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(screen, filter);
        LockScreen.refresh(this);
    }

    @Override
    public void onDestroy() {
        unregisterReceiver(screen);
        super.onDestroy();
    }

    @Override
    public Engine onCreateEngine() {
        return new CountdownEngine();
    }

    private class CountdownEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Painter painter = new Painter();
        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                drawFrame();
            }
        };

        @Override
        public void onVisibilityChanged(boolean visible) {
            handler.removeCallbacks(tick);
            if (visible) {
                drawFrame();
            }
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            drawFrame();
        }

        @Override
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            drawFrame();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            handler.removeCallbacks(tick);
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onDestroy() {
            handler.removeCallbacks(tick);
            super.onDestroy();
        }

        @Override
        public WallpaperColors onComputeColors() {
            return new WallpaperColors(Color.valueOf(Color.BLACK), Color.valueOf(Painter.ACCENT), null,
                    WallpaperColors.HINT_SUPPORTS_DARK_THEME);
        }

        private void drawFrame() {
            handler.removeCallbacks(tick);
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    painter.draw(canvas, canvas.getWidth(), canvas.getHeight(),
                            Painter.statusBarHeight(getResources()), Countdown.now());
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
            if (isVisible()) {
                // Wake again just after the next minute starts.
                handler.postDelayed(tick, 60000 - System.currentTimeMillis() % 60000 + 50);
            }
        }
    }
}
