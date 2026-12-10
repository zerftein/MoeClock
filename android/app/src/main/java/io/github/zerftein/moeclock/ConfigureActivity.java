package io.github.zerftein.moeclock;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Opens from the widget's setup button and from the launcher icon.
 *
 * <p>Starting the animation from a visible activity is important on Android 12+
 * where a foreground service cannot be started from the background. This is
 * the reliable way for the user to turn the animation on.
 */
public class ConfigureActivity extends Activity {

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private Prefs prefs;
    private CheckBox seconds;
    private CheckBox blink;
    private CheckBox backdrop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            appWidgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetId = firstWidgetId();
        }

        // Configure flow normally returns RESULT_CANCELED unless the user
        // confirms, so that a dismissed dialog leaves the widget unconfigured.
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                && getIntent().hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)) {
            setResult(RESULT_CANCELED);
        }

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            Toast.makeText(this, R.string.install_hint, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        prefs = new Prefs(this, appWidgetId);
        buildUi();
        requestNotificationPermission();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[] { android.Manifest.permission.POST_NOTIFICATIONS }, 1);
            }
        }
    }

    private int firstWidgetId() {
        int[] ids = AppWidgetManager.getInstance(this)
                .getAppWidgetIds(new ComponentName(this, MoeClockWidget.class));
        return ids.length > 0 ? ids[0] : AppWidgetManager.INVALID_APPWIDGET_ID;
    }

    private void buildUi() {
        int pad = (int) (getResources().getDisplayMetrics().density * 24);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextSize(24);
        root.addView(title);

        seconds = new CheckBox(this);
        seconds.setText(R.string.show_seconds);
        seconds.setChecked(prefs.showSeconds());
        root.addView(seconds);

        blink = new CheckBox(this);
        blink.setText(R.string.blink_colon);
        blink.setChecked(prefs.blinkColon());
        root.addView(blink);

        backdrop = new CheckBox(this);
        backdrop.setText(R.string.show_backdrop);
        backdrop.setChecked(prefs.showBackdrop());
        root.addView(backdrop);

        Button save = new Button(this);
        save.setText(android.R.string.ok);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAndFinish();
            }
        });
        root.addView(save);

        setContentView(root);
    }

    private void saveAndFinish() {
        prefs.setShowSeconds(seconds.isChecked());
        prefs.setBlinkColon(blink.isChecked());
        prefs.setShowBackdrop(backdrop.isChecked());

        // Re-render immediately so the change is visible without waiting.
        MoeClockWidget.paintStatic(this,
                AppWidgetManager.getInstance(this), appWidgetId);

        // We are in the foreground here, so starting the foreground service is
        // allowed even on Android 12+.
        startForegroundServiceCompat();
        sendBroadcast(new Intent(MoeClockWidget.ACTION_SETTINGS_CHANGED)
                .setPackage(getPackageName()));

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            Intent result = new Intent();
            result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            setResult(RESULT_OK, result);
        }
        finish();
    }

    private void startForegroundServiceCompat() {
        Intent intent = new Intent(this, AnimationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }
}
