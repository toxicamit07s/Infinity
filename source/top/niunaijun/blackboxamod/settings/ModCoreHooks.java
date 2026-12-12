package top.niunaijun.blackboxamod.settings;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.lang.reflect.Method;

/**
 * Small core-side helpers called from patched smali. Everything here is reflective so this
 * class can be compiled against the plain Android SDK and dexed separately.
 */
public final class ModCoreHooks {

    public static final String APP_PREFS = "AppSharedPreferenceDelegate";
    public static final String KEY_VPN = "mUseVpnNetwork";
    public static final String KEY_FLAG_SECURE = "mDisableFlagSecure";

    private ModCoreHooks() {
    }

    /** Applied from the host Application; only touches the real BlackBox UI process. */
    public static void applyDarkMode(Context context) {
        try {
            if (context == null || !isMainProcess(context)) {
                return;
            }
            SharedPreferences sp = context.getSharedPreferences(
                    context.getPackageName() + "_preferences", Context.MODE_PRIVATE);
            boolean dark = sp.getBoolean(ModSettingsActivity.KEY_DARK_MODE, false);
            Class<?> delegate = Class.forName("androidx.appcompat.app.AppCompatDelegate");
            Method setter = delegate.getMethod("setDefaultNightMode", int.class);
            setter.invoke(null, dark ? 2 : 1);
        } catch (Throwable ignored) {
        }
    }

    /** Applied at the end of BlackBoxCore.doAttachBaseContext. */
    public static void startVpnIfEnabled() {
        try {
            Context context = blackBoxContext();
            if (context == null) {
                return;
            }
            boolean enabled = context.getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_VPN, false);
            Intent intent = new Intent();
            intent.setClassName(context.getPackageName(),
                    "top.niunaijun.blackbox.proxy.ProxyVpnService");
            intent.setAction("android.net.VpnService");

            if (!enabled || Build.VERSION.SDK_INT >= 34) {
                // Android 14+ does not allow the stub VPN to take over the network.
                context.stopService(intent);
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Context blackBoxContext() {
        try {
            Class<?> core = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            return (Context) core.getMethod("getContext").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean isMainProcess(Context context) {
        try {
            String process;
            if (Build.VERSION.SDK_INT >= 28) {
                process = Application.getProcessName();
            } else {
                Class<?> activityThread = Class.forName("android.app.ActivityThread");
                Method currentProcessName = activityThread.getDeclaredMethod("currentProcessName");
                currentProcessName.setAccessible(true);
                process = (String) currentProcessName.invoke(null);
            }
            return process == null || process.equals(context.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }
}
