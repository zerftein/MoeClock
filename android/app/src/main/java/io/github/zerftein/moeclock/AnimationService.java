package io.github.zerftein.moeclock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;
import android.widget.RemoteViews;

import java.util.HashMap;
import java.util.Map;

/**
 * Drives the GIF animation of every MoeClock widget.
 *
 * <p>The GNOME extension schedules one GLib timeout per digit, so each digit
 * advances its frames independently with the delays baked into its GIF. This
 * service does the same on Android: it keeps per-slot frame state and wakes
 * up exactly when the next frame (or the next whole second) is due, instead
 * of polling at a fixed rate.
 *
 * <p>It runs as a foreground service so the system does not kill it while the
 * home screen is visible, and it stops ticking while the screen is off to
 * save battery.
 */
public class AnimationService extends Service {

    private static final String TAG = "MoeClock";
    private static final String CHANNEL_ID = "moeclock_animation";
    private static final int NOTIFICATION_ID = 1001;

    private final Handler handler = new Handler();
    private final ClockFrame frame = new ClockFrame();
    private final AnimationTimeline timeline = new AnimationTimeline();
    private final Map<Integer, Prefs> prefsCache = new HashMap<>();

    private Map<String, DigitAssets.Digit> assets;
    private long[][] delaysTable;
    private AppWidgetManager widgetManager;
    private ComponentName widgetComponent;
    private boolean lastColonDim;
    private boolean started;
    private boolean ticking;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            tick();
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_ON.equals(action)) {
                startTicking();
            } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                stopTicking();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        widgetManager = AppWidgetManager.getInstance(this);
        widgetComponent = new ComponentName(this, MoeClockWidget.class);

        createChannel();
        startAsForeground();

        try {
            assets = DigitAssets.get(this);
        } catch (Exception e) {
            Log.e(TAG, "Cannot load digit assets", e);
            stopSelf();
            return;
        }

        delaysTable = new long[10][];
        for (int d = 0; d <= 9; d++) {
            DigitAssets.Digit digit = assets.get(String.valueOf(d));
            delaysTable[d] = digit != null ? digit.delaysMs : new long[] {100L};
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screenReceiver, filter);

        started = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!started) {
            return START_NOT_STICKY;
        }
        if (widgetManager.getAppWidgetIds(widgetComponent).length == 0) {
            // Nobody uses the widget anymore; stop rather than keep a
            // pointless foreground notification around.
            stopSelf();
            return START_NOT_STICKY;
        }
        startTicking();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopTicking();
        if (started) {
            try {
                unregisterReceiver(screenReceiver);
            } catch (Exception ignored) {
                // Already unregistered or never registered.
            }
        }
        prefsCache.clear();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ------------------------------------------------------------------
    // Foreground notification
    // ------------------------------------------------------------------

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.animation_running));
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, ConfigureActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0, open, pendingIntentFlags());

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        return builder
                .setSmallIcon(R.drawable.ic_stat_clock)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.animation_running))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(Notification.PRIORITY_LOW)
                .build();
    }

    private void startAsForeground() {
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private static int pendingIntentFlags() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return flags;
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    private void startTicking() {
        if (!started) {
            return;
        }
        if (!ticking) {
            ticking = true;
            handler.removeCallbacks(ticker);
            handler.post(ticker);
        }
    }

    private void stopTicking() {
        ticking = false;
        handler.removeCallbacks(ticker);
    }

    private void tick() {
        if (!ticking) {
            return;
        }

        long elapsed = SystemClock.elapsedRealtime();
        ClockSnapshot clock = ClockSnapshot.now(true);
        String[] target = {
                clock.h1, clock.h2, clock.m1, clock.m2, clock.s1, clock.s2,
        };

        boolean dirty = timeline.update(elapsed, target, delaysTable);
        for (int slot = 0; slot < ClockFrame.SLOTS; slot++) {
            frame.values[slot] = timeline.value(slot);
            frame.frames[slot] = timeline.frame(slot);
        }

        boolean colonDim = (System.currentTimeMillis() / 1000L) % 2L != 0L;
        if (colonDim != lastColonDim) {
            lastColonDim = colonDim;
            frame.colonDim = colonDim;
            dirty = true;
        }

        if (dirty) {
            pushToWidgets();
        }

        scheduleNext(elapsed);
    }

    private void pushToWidgets() {
        int[] ids = widgetManager.getAppWidgetIds(widgetComponent);
        if (ids.length == 0) {
            stopSelf();
            return;
        }
        for (int id : ids) {
            Prefs prefs = prefsCache.get(id);
            if (prefs == null) {
                prefs = new Prefs(this, id);
                prefsCache.put(id, prefs);
            }
            RemoteViews views = MoeClockWidget.buildViews(prefs);
            WidgetRenderer.render(views, frame, assets, prefs);
            widgetManager.updateAppWidget(id, views);
        }
    }

    private void scheduleNext(long elapsed) {
        // Wake at the earliest of: the next frame of any digit, or the next
        // whole second (for time changes and the colon blink).
        long next = timeline.nextDueElapsed();

        long millisToNextSecond = 1000L - (System.currentTimeMillis() % 1000L);
        if (millisToNextSecond <= 0L) {
            millisToNextSecond = 1000L;
        }
        next = Math.min(next, elapsed + millisToNextSecond);

        long delay = next - elapsed;
        if (delay < 16L) {
            delay = 16L;
        }
        handler.postDelayed(ticker, delay);
    }

    // ------------------------------------------------------------------
    // Control from the widget receiver
    // ------------------------------------------------------------------

    static void ensureRunning(Context context) {
        Intent intent = new Intent(context, AnimationService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception e) {
            // Android 12+ refuses to start a foreground service from the
            // background. The widget still shows a static frame; the service
            // will be started next time the user opens the settings screen.
            Log.w(TAG, "Cannot start animation service now: " + e);
        }
    }
}
