package com.minimal.mono;

import android.Manifest;
import android.app.AutomaticZenRule;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.service.notification.Condition;
import android.service.notification.ZenDeviceEffects;

import android.annotation.TargetApi;

/** Turns system-wide grayscale on and off. */
final class Mono {
    // Hidden Settings.Secure keys behind the system "Color correction" screen.
    private static final String DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled";
    private static final String DALTONIZER_MODE = "accessibility_display_daltonizer";
    private static final int GRAYSCALE = 0;

    private static final Uri CONDITION = Uri.parse("condition://com.minimal.mono/on");

    private Mono() {}

    /** Granted over adb. Works on every supported Android version. */
    private static boolean canWriteSecure(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Granted by the user in Settings. Grayscale modes exist from Android 15. */
    private static boolean canUseMode(Context c) {
        return supportsMode() && notifications(c).isNotificationPolicyAccessGranted();
    }

    static boolean supportsMode() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM;
    }

    static boolean isReady(Context c) {
        return canWriteSecure(c) || canUseMode(c);
    }

    static boolean isOn(Context c) {
        return (canWriteSecure(c) && isSecureOn(c)) || (canUseMode(c) && isModeOn(c));
    }

    static void set(Context c, boolean on) {
        if (on) {
            if (canWriteSecure(c)) setSecure(c, true);
            else if (canUseMode(c)) setMode(c, true);
        } else {
            // Clear both, in case it was turned on before the other permission was granted.
            if (canWriteSecure(c) && isSecureOn(c)) setSecure(c, false);
            if (canUseMode(c) && isModeOn(c)) setMode(c, false);
        }
    }

    // --- Color correction setting ---

    private static boolean isSecureOn(Context c) {
        ContentResolver r = c.getContentResolver();
        return Settings.Secure.getInt(r, DALTONIZER_ENABLED, 0) == 1
                && Settings.Secure.getInt(r, DALTONIZER_MODE, -1) == GRAYSCALE;
    }

    private static void setSecure(Context c, boolean on) {
        ContentResolver r = c.getContentResolver();
        SharedPreferences prefs = c.getSharedPreferences("previous", Context.MODE_PRIVATE);
        if (on) {
            if (isSecureOn(c)) return;
            // Remember any colour-blindness correction so turning off restores it.
            prefs.edit()
                    .putInt("enabled", Settings.Secure.getInt(r, DALTONIZER_ENABLED, 0))
                    .putString("mode", Settings.Secure.getString(r, DALTONIZER_MODE))
                    .apply();
            Settings.Secure.putInt(r, DALTONIZER_MODE, GRAYSCALE);
            Settings.Secure.putInt(r, DALTONIZER_ENABLED, 1);
        } else {
            Settings.Secure.putInt(r, DALTONIZER_ENABLED, prefs.getInt("enabled", 0));
            Settings.Secure.putString(r, DALTONIZER_MODE, prefs.getString("mode", null));
            prefs.edit().clear().apply();
        }
    }

    // --- Android 15+ mode ---

    private static NotificationManager notifications(Context c) {
        return c.getSystemService(NotificationManager.class);
    }

    @TargetApi(35)
    private static String findRule(Context c) {
        // Only returns rules owned by this app, and it only ever creates one.
        for (String id : notifications(c).getAutomaticZenRules().keySet()) return id;
        return null;
    }

    @TargetApi(35)
    private static boolean isModeOn(Context c) {
        String id = findRule(c);
        return id != null
                && notifications(c).getAutomaticZenRuleState(id) == Condition.STATE_TRUE;
    }

    @TargetApi(35)
    private static void setMode(Context c, boolean on) {
        NotificationManager nm = notifications(c);
        String name = c.getString(R.string.app_name);
        String id = findRule(c);
        if (id == null) {
            id = nm.addAutomaticZenRule(new AutomaticZenRule.Builder(name, CONDITION)
                    .setConfigurationActivity(new ComponentName(c, MainActivity.class))
                    // Let every notification through: this mode only changes the colours.
                    .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                    .setDeviceEffects(new ZenDeviceEffects.Builder()
                            .setShouldDisplayGrayscale(true)
                            .build())
                    .setManualInvocationAllowed(true)
                    .build());
        }
        nm.setAutomaticZenRuleState(id, new Condition(CONDITION, name,
                on ? Condition.STATE_TRUE : Condition.STATE_FALSE,
                Condition.SOURCE_USER_ACTION));
    }
}
