package com.tgwgroup.MiRearScreenSwitcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * Brings the charging monitor up without the user having to keep the Flutter UI open.
 *
 * <p>HyperOS's recents swipe performs a package force-stop, which cancels alarms and puts the
 * package into the stopped state; no app-side callback can recover from that. MainActivity
 * removes its own recents task when the UI is left, so the normal way of "closing" the app
 * does not expose that swipe target. This receiver then keeps the monitor available across
 * reboots, package updates and charger connections.</p>
 */
public class ChargingAutoStartReceiver extends BroadcastReceiver {
    private static final String TAG = "ChargingAutoStart";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) return;

        boolean shouldStart;
        switch (action) {
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
            case Intent.ACTION_POWER_CONNECTED:
            case "android.intent.action.QUICKBOOT_POWERON":
                shouldStart = true;
                break;
            default:
                return;
        }
        if (!shouldStart || !isChargingPageEnabled(context)) {
            Log.d(TAG, "Skipping auto-start for " + action);
            return;
        }

        Intent service = new Intent(context, ChargingService.class);
        if (Intent.ACTION_POWER_CONNECTED.equals(action)) service.putExtra("retryDisplay", true);
        try {
            androidx.core.content.ContextCompat.startForegroundService(context, service);
            Log.i(TAG, "Requested charging monitor start for " + action);
        } catch (RuntimeException error) {
            // Background FGS starts can be restricted; the service's sticky restart and the
            // next boot/charger event are the fallbacks. Do not crash the receiver.
            Log.w(TAG, "Unable to start charging monitor for " + action, error);
        }
    }

    private static boolean isChargingPageEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("mrss_settings", Context.MODE_PRIVATE);
        boolean legacy = context.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
                .getBoolean("flutter.charging_animation_enabled", true);
        return prefs.getBoolean("charging_animation_enabled", legacy);
    }
}
