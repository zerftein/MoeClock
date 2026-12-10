package io.github.zerftein.moeclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Restarts the animation after a reboot. BOOT_COMPLETED is one of the
 * documented exemptions from the Android 12+ background foreground-service
 * start restriction.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            AnimationService.ensureRunning(context);
        }
    }
}
