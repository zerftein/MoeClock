package io.github.zerftein.moeclock;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.Map;

/**
 * The home screen widget. Per-frame rendering is done by
 * {@link AnimationService}; this receiver paints the current time whenever the
 * system asks for an update and (re)starts the animation service.
 */
public class MoeClockWidget extends AppWidgetProvider {

    static final String ACTION_REFRESH = "io.github.zerftein.moeclock.ACTION_REFRESH";
    static final String ACTION_SETTINGS_CHANGED = "io.github.zerftein.moeclock.ACTION_SETTINGS_CHANGED";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        super.onUpdate(context, manager, appWidgetIds);
        for (int id : appWidgetIds) {
            paintStatic(context, manager, id);
        }
        AnimationService.ensureRunning(context);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        super.onDeleted(context, appWidgetIds);
        if (AppWidgetManager.getInstance(context).getAppWidgetIds(
                new ComponentName(context, MoeClockWidget.class)).length == 0) {
            context.stopService(new Intent(context, AnimationService.class));
        }
    }

    @Override
    public void onDisabled(Context context) {
        super.onDisabled(context);
        context.stopService(new Intent(context, AnimationService.class));
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_REFRESH.equals(action) || ACTION_SETTINGS_CHANGED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, MoeClockWidget.class));
            for (int id : ids) {
                paintStatic(context, manager, id);
            }
            if (ACTION_SETTINGS_CHANGED.equals(action)) {
                // Restart the service so it picks up the new options.
                context.stopService(new Intent(context, AnimationService.class));
            }
            AnimationService.ensureRunning(context);
        }
    }

    /** Draws the current time without animating (used on update / boot). */
    static void paintStatic(Context context, AppWidgetManager manager, int appWidgetId) {
        Prefs prefs = new Prefs(context, appWidgetId);
        try {
            Map<String, DigitAssets.Digit> assets = DigitAssets.get(context);
            ClockSnapshot now = ClockSnapshot.now(prefs.showSeconds());

            ClockFrame frame = new ClockFrame();
            frame.values[ClockFrame.H1] = now.h1;
            frame.values[ClockFrame.H2] = now.h2;
            frame.values[ClockFrame.M1] = now.m1;
            frame.values[ClockFrame.M2] = now.m2;
            frame.values[ClockFrame.S1] = now.s1;
            frame.values[ClockFrame.S2] = now.s2;

            RemoteViews views = buildViews(prefs);
            WidgetRenderer.render(views, frame, assets, prefs);
            manager.updateAppWidget(appWidgetId, views);
        } catch (Exception e) {
            // A missing asset must not crash the launcher's update broadcast.
            RemoteViews views = buildViews(prefs);
            manager.updateAppWidget(appWidgetId, views);
        }
    }

    static RemoteViews buildViews(Prefs prefs) {
        RemoteViews views = new RemoteViews("io.github.zerftein.moeclock", R.layout.widget_clock);
        int visibility = prefs.showSeconds() ? android.view.View.VISIBLE : android.view.View.GONE;
        views.setViewVisibility(R.id.colon2, visibility);
        views.setViewVisibility(R.id.digit_s1, visibility);
        views.setViewVisibility(R.id.digit_s2, visibility);
        if (!prefs.showBackdrop()) {
            // The layout ships with the rounded backdrop; a transparent colour
            // removes it without needing a second layout.
            views.setInt(R.id.widget_row, "setBackgroundColor", android.graphics.Color.TRANSPARENT);
        }
        return views;
    }
}
