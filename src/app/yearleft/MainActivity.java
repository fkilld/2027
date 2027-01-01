package app.yearleft;

import android.Manifest;
import android.app.Activity;
import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** One screen: a preview, a button to set the wallpaper and the two lock screen fallbacks. */
public class MainActivity extends Activity {
    private static final int ASK_NOTIFICATIONS = 1;

    private Switch notice;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(12), dp(20), dp(32));

        int previewHeight = (int) (getResources().getDisplayMetrics().heightPixels * 0.40f);
        page.addView(new Preview(this), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, previewHeight));

        Button set = new Button(this);
        set.setText("Set live wallpaper");
        set.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openWallpaperPreview();
            }
        });
        page.addView(set);
        page.addView(note("If the phone offers \"Home and lock screen\", choose that and you are done."));

        Switch picture = toggle("Lock screen picture", LockScreen.PICTURE);
        picture.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean on) {
                LockScreen.set(MainActivity.this, LockScreen.PICTURE, on);
                if (on && !isOurWallpaperSet()) {
                    Toast.makeText(MainActivity.this,
                            "Set the live wallpaper on the home screen too, so the picture stays current",
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        page.addView(picture);
        page.addView(note("For when the lock screen does not show the live wallpaper. Replaces your lock screen "
                + "picture and redraws it when the screen turns on or off. Needs the live wallpaper on the "
                + "home screen. If another picture still shows, turn off Glance or wallpaper carousel."));

        notice = toggle("Lock screen notification", LockScreen.NOTICE);
        notice.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean on) {
                if (on && needsNotificationPermission()) {
                    requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, ASK_NOTIFICATIONS);
                } else {
                    LockScreen.set(MainActivity.this, LockScreen.NOTICE, on);
                }
            }
        });
        page.addView(notice);
        page.addView(note("A silent notification with a timer that counts down by itself. Uses the least battery. "
                + "Allow lock screen notifications for this app in the phone settings."));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.setFitsSystemWindows(true);
        scroll.addView(page);
        setContentView(scroll);

        LockScreen.refresh(this);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (code != ASK_NOTIFICATIONS) {
            return;
        }
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            LockScreen.set(this, LockScreen.NOTICE, true);
        } else {
            notice.setChecked(false);
        }
    }

    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    private boolean isOurWallpaperSet() {
        WallpaperInfo info = WallpaperManager.getInstance(this).getWallpaperInfo();
        return info != null && getPackageName().equals(info.getPackageName());
    }

    private void openWallpaperPreview() {
        Intent preview = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        preview.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, CountdownWallpaper.class));
        try {
            startActivity(preview);
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (ActivityNotFoundException none) {
                Toast.makeText(this, "This phone has no live wallpaper screen", Toast.LENGTH_LONG).show();
            }
        }
    }

    private Switch toggle(String label, String key) {
        Switch view = new Switch(this);
        view.setText(label);
        view.setTextSize(17);
        view.setTextColor(Color.WHITE);
        view.setPadding(0, dp(20), 0, dp(4));
        view.setChecked(LockScreen.isOn(this, key));
        return view;
    }

    private TextView note(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(13);
        view.setTextColor(0xFF9A9A9A);
        view.setPadding(0, dp(4), 0, 0);
        return view;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    /** The same drawing as the wallpaper, redrawn each minute while the app is open. */
    private static final class Preview extends View {
        private final Painter painter = new Painter();

        Preview(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float unit = Math.min(getWidth(), getHeight() / 1.05f);
            Countdown left = Countdown.now();
            painter.draw(canvas, getWidth() / 2f, getHeight() * 0.53f, unit, left);
            painter.drawToday(canvas, 0, unit * 0.05f, unit, left);
            postInvalidateDelayed(60000 - System.currentTimeMillis() % 60000 + 50);
        }
    }
}
