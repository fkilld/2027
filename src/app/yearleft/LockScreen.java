package app.yearleft;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import android.view.Display;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Two fallbacks for phones that keep live wallpapers off the lock screen:
 * a still picture of the countdown, and a notification whose timer the system
 * itself counts down. All work runs on one background thread.
 */
final class LockScreen {
    static final String PICTURE = "picture";
    static final String NOTICE = "notice";

    private static final String TAG = "YearLeft";
    private static final int NOTICE_ID = 1;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();

    // Only touched on the worker thread.
    private static long drawnMinutes = -1;
    private static int noticeDays = -1;

    static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static boolean isOn(Context context, String key) {
        return settings(context).getBoolean(key, false);
    }

    /** Saves a switch and applies it straight away. */
    static void set(Context context, final String key, final boolean on) {
        final Context app = context.getApplicationContext();
        settings(app).edit().putBoolean(key, on).apply();
        worker.execute(new Runnable() {
            @Override
            public void run() {
                if (PICTURE.equals(key)) {
                    drawnMinutes = -1;
                    if (on) {
                        drawPicture(app);
                    } else {
                        clearPicture(app);
                    }
                } else {
                    noticeDays = -1;
                    if (on) {
                        postNotice(app);
                    } else {
                        app.getSystemService(NotificationManager.class).cancel(NOTICE_ID);
                    }
                }
            }
        });
    }

    /** Brings whatever is switched on up to date. */
    static void refresh(Context context) {
        final Context app = context.getApplicationContext();
        worker.execute(new Runnable() {
            @Override
            public void run() {
                if (isOn(app, PICTURE)) {
                    drawPicture(app);
                }
                if (isOn(app, NOTICE)) {
                    postNotice(app);
                }
            }
        });
    }

    private static void drawPicture(Context context) {
        Countdown left = Countdown.now();
        if (left.totalMinutes == drawnMinutes) {
            return;
        }
        Point size = new Point();
        context.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY).getRealSize(size);
        int width = Math.min(size.x, size.y);
        int height = Math.max(size.x, size.y);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(bitmap);
            // Android shows a still lock screen picture about 10% enlarged, so draw it that much smaller.
            canvas.scale(1 / 1.1f, 1 / 1.1f, width / 2f, height / 2f);
            new Painter().draw(canvas, width, height,
                    Painter.statusBarHeight(context.getResources()), left);
            WallpaperManager.getInstance(context).setBitmap(bitmap, null, false, WallpaperManager.FLAG_LOCK);
            drawnMinutes = left.totalMinutes;
        } catch (Exception e) {
            Log.w(TAG, "Could not set the lock screen picture", e);
        } finally {
            bitmap.recycle();
        }
    }

    private static void clearPicture(Context context) {
        try {
            WallpaperManager.getInstance(context).clear(WallpaperManager.FLAG_LOCK);
        } catch (Exception e) {
            Log.w(TAG, "Could not clear the lock screen picture", e);
        }
    }

    private static void postNotice(Context context) {
        Countdown left = Countdown.now();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (left.days == noticeDays) {
            for (StatusBarNotification shown : manager.getActiveNotifications()) {
                if (shown.getId() == NOTICE_ID) {
                    return;
                }
            }
        }
        NotificationChannel channel = new NotificationChannel("countdown", "Countdown",
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);

        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        manager.notify(NOTICE_ID, new Notification.Builder(context, "countdown")
                .setSmallIcon(R.drawable.ic_notice)
                .setContentTitle(left.days + (left.days == 1 ? " day" : " days") + " left in " + left.year)
                .setContentText("The timer above is the time left")
                .setWhen(left.endMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_STATUS)
                .setContentIntent(open)
                .build());
        noticeDays = left.days;
    }
}
