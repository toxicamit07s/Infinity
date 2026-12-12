package top.niunaijun.blackboxamod.spoof;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Applies a per-user device profile to android.os.Build inside the guest process.
 *
 * The profile is written by the host UI and read by the cloned app process. Cloned
 * apps get a virtualized data directory, so the profile is stored in the real host
 * data directory and accessed through its absolute path (same uid / same package).
 */
public final class SpoofApply {

    public static final String PREFS = "DeviceSpoofProfiles";
    private static final String TAG = "SpoofApply";

    private static final String HOST_FILES = "/data/data/top.niunaijun.blackboxa/files/device_spoof";

    private static final String[] KEYS = new String[]{"manufacturer", "brand", "model", "device",
            "product", "fingerprint", "serial", "android_id"};

    private static volatile Context sGuestContext;

    private SpoofApply() {
    }

    public static SharedPreferences prefs(Context context) {
        Context c = context;
        if (c == null) {
            c = sGuestContext;
        }
        if (c == null) {
            c = hostContext();
        }
        if (c == null) {
            return null;
        }
        //noinspection deprecation
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE | Context.MODE_MULTI_PROCESS);
    }

    private static File profileFile(String key, int userId) {
        return new File(HOST_FILES, key + "_" + userId);
    }

    public static String get(Context context, String key, int userId) {
        File file = profileFile(key, userId);
        try {
            if (file.isFile()) {
                byte[] data = readAll(file);
                String value = new String(data, "UTF-8").trim();
                if (value.length() > 0) {
                    return value;
                }
            }
        } catch (Throwable ignored) {
        }
        SharedPreferences p = prefs(context);
        if (p == null) {
            return null;
        }
        return p.getString(key + "_" + userId, null);
    }

    public static void put(Context context, String key, int userId, String value) {
        try {
            File file = profileFile(key, userId);
            if (value == null || value.length() == 0) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            } else {
                File dir = file.getParentFile();
                if (dir != null && !dir.isDirectory()) {
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                }
                FileOutputStream out = new FileOutputStream(file);
                try {
                    out.write(value.getBytes("UTF-8"));
                } finally {
                    out.close();
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "Unable to write profile file for " + key + ": " + t);
        }
        SharedPreferences p = prefs(context);
        if (p == null) {
            return;
        }
        SharedPreferences.Editor e = p.edit();
        if (value == null || value.length() == 0) {
            e.remove(key + "_" + userId);
        } else {
            e.putString(key + "_" + userId, value);
        }
        e.commit();
    }

    public static void clear(Context context, int userId) {
        for (String k : KEYS) {
            //noinspection ResultOfMethodCallIgnored
            profileFile(k, userId).delete();
        }
        SharedPreferences p = prefs(context);
        if (p == null) {
            return;
        }
        SharedPreferences.Editor e = p.edit();
        for (String k : KEYS) {
            e.remove(k + "_" + userId);
        }
        e.commit();
    }

    /** Called from BActivityThread.onBeforeCreateApplication in every guest process. */
    public static void apply(Context context, int userId) {
        if (context != null) {
            sGuestContext = context;
        }
        try {
            String manufacturer = get(context, "manufacturer", userId);
            String brand = get(context, "brand", userId);
            String model = get(context, "model", userId);
            String device = get(context, "device", userId);
            String product = get(context, "product", userId);
            String fingerprint = get(context, "fingerprint", userId);
            String serial = get(context, "serial", userId);
            if (TextUtils.isEmpty(manufacturer) && TextUtils.isEmpty(brand)
                    && TextUtils.isEmpty(model) && TextUtils.isEmpty(device)
                    && TextUtils.isEmpty(product) && TextUtils.isEmpty(fingerprint)
                    && TextUtils.isEmpty(serial)) {
                // Default container profile: Pixel 1 (sailfish).
                manufacturer = "Google";
                brand = "google";
                model = "Pixel";
                device = "sailfish";
                product = "sailfish";
                fingerprint = "google/sailfish/sailfish:10/QP1A.191005.007.A3/5972272:user/release-keys";
                serial = "1A2B3C4D5E6F";
            }
            setField("MANUFACTURER", manufacturer);
            setField("BRAND", brand);
            setField("MODEL", model);
            setField("DEVICE", device);
            setField("PRODUCT", product);
            setField("FINGERPRINT", fingerprint);
            setField("SERIAL", serial);
            Log.e(TAG, "Applied device profile for user " + userId + ": "
                    + Build.MANUFACTURER + "/" + Build.MODEL + " androidId=" + androidId(userId));
        } catch (Throwable t) {
            Log.e(TAG, "Unable to apply device profile: " + t);
        }
    }

    /** Stable spoofed Android ID for the given virtual user. */
    public static String androidId(int userId) {
        String stored = get(null, "android_id", userId);
        if (!TextUtils.isEmpty(stored) && stored.matches("(?i)[0-9a-f]{16}")) {
            return stored.toLowerCase(Locale.US);
        }
        return deterministicId(userId);
    }

    public static Long androidIdLong(int userId) {
        try {
            return new BigInteger(androidId(userId), 16).longValue();
        } catch (Throwable t) {
            return 0L;
        }
    }

    private static String deterministicId(int userId) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(("blackbox-android-id-" + userId).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, "%02x", hash[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return String.format(Locale.US, "%016x", 0x4242424200000000L + userId);
        }
    }

    private static byte[] readAll(File file) throws Exception {
        FileInputStream in = new FileInputStream(file);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[512];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private static void setField(String name, String value) {
        if (TextUtils.isEmpty(value)) {
            return;
        }
        try {
            Field field = Build.class.getDeclaredField(name);
            field.setAccessible(true);
            try {
                field.set(null, value);
                return;
            } catch (Throwable ignored) {
                // final fields cannot be updated with plain reflection on newer Android
            }
            Object unsafe = unsafe();
            if (unsafe == null) {
                return;
            }
            Method staticFieldBase = unsafe.getClass().getMethod("staticFieldBase", Field.class);
            Method staticFieldOffset = unsafe.getClass().getMethod("staticFieldOffset", Field.class);
            Method putObject = unsafe.getClass().getMethod("putObject", Object.class, long.class, Object.class);
            Object base = staticFieldBase.invoke(unsafe, field);
            long offset = ((Number) staticFieldOffset.invoke(unsafe, field)).longValue();
            putObject.invoke(unsafe, base, offset, value);
        } catch (Throwable t) {
            Log.e(TAG, "Unable to spoof Build." + name + ": " + t);
        }
    }

    private static Object unsafe() {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field field = unsafeClass.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return field.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Context hostContext() {
        try {
            Class<?> core = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object instance = core.getMethod("get").invoke(null);
            Object ctx = core.getMethod("getContext").invoke(instance);
            if (ctx instanceof Context) {
                return (Context) ctx;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
