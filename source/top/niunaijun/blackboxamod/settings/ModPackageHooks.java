package top.niunaijun.blackboxamod.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.lang.reflect.Method;

/**
 * Called from the patched IPackageManagerProxy GetPackageInfo hook. Returns a synthetic
 * Play Store PackageInfo (like VShell does) so sandboxed apps think Play Store is installed.
 * Signing information is always copied from the host package so apps that read
 * PackageInfo.signatures / signingInfo never hit a null pointer.
 */
public final class ModPackageHooks {

    private static final String VENDING_PKG = "com.android.vending";
    private static final int GET_SIGNING_BITS = 0x08000040;

    private ModPackageHooks() {
    }

    public static PackageInfo maybeFakeVending(Object who, Method method, Object[] args) {
        try {
            if (args == null || args.length < 2 || !(args[0] instanceof String)) {
                return null;
            }
            String packageName = (String) args[0];
            if (!VENDING_PKG.equals(packageName)) {
                return null;
            }
            PackageInfo fake = buildFakePlayStore();
            PackageInfo host = hostPackageInfo();
            if (host != null) {
                copySigningInfo(host, fake);
            }
            if (isHostSigningFallbackEnabled()) {
                PackageInfo real = tryRealPackageInfo(who, method, args);
                if (real != null) {
                    copySigningInfo(real, fake);
                }
            }
            return fake;
        } catch (Throwable t) {
            return null;
        }
    }

    private static PackageInfo buildFakePlayStore() {
        PackageInfo info = new PackageInfo();
        info.packageName = VENDING_PKG;
        info.versionName = "33.8.16-21";
        info.versionCode = 83381621;
        long now = System.currentTimeMillis();
        info.firstInstallTime = now;
        info.lastUpdateTime = now;
        ApplicationInfo applicationInfo = new ApplicationInfo();
        applicationInfo.packageName = VENDING_PKG;
        applicationInfo.name = "Google Play Store";
        applicationInfo.flags = ApplicationInfo.FLAG_INSTALLED | ApplicationInfo.FLAG_SYSTEM;
        applicationInfo.uid = 10001;
        applicationInfo.enabled = true;
        applicationInfo.targetSdkVersion = Build.VERSION.SDK_INT;
        info.applicationInfo = applicationInfo;
        return info;
    }

    /** The host app's own signing info is a safe, always-available signature source. */
    private static PackageInfo hostPackageInfo() {
        try {
            Context context = blackBoxContext();
            if (context == null) {
                return null;
            }
            return context.getPackageManager().getPackageInfo(context.getPackageName(), GET_SIGNING_BITS);
        } catch (Throwable t) {
            return null;
        }
    }

    private static PackageInfo tryRealPackageInfo(Object who, Method method, Object[] args) {
        try {
            Object[] copy = args.clone();
            Object value = method.invoke(who, copy);
            return value instanceof PackageInfo ? (PackageInfo) value : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void copySigningInfo(PackageInfo source, PackageInfo target) {
        try {
            if (source.signingInfo != null) {
                target.signingInfo = source.signingInfo;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (source.signatures != null && source.signatures.length > 0) {
                target.signatures = source.signatures;
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean isHostSigningFallbackEnabled() {
        try {
            Context context = blackBoxContext();
            if (context == null) {
                return false;
            }
            SharedPreferences sp = context.getSharedPreferences(
                    context.getPackageName() + "_preferences", Context.MODE_PRIVATE);
            return sp.getBoolean(ModSettingsActivity.KEY_HOST_SIGNING, false);
        } catch (Throwable t) {
            return false;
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
}
