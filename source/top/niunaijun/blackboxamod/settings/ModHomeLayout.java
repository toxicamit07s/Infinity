package top.niunaijun.blackboxamod.settings;

import android.content.Context;
import android.content.SharedPreferences;

/** Per-user free-placement grid storage (position + tile size, keyed by package). */
public final class ModHomeLayout {

    private ModHomeLayout() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("HomeGrid_" + ModAppCustomizer.currentUserId(), Context.MODE_PRIVATE);
    }

    public static int[] storedPos(Context context, String pkg) {
        try {
            String value = prefs(context).getString("p_" + pkg, null);
            if (value == null) {
                return null;
            }
            String[] parts = value.split(",");
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (Throwable t) {
            return null;
        }
    }

    public static void savePos(Context context, String pkg, int x, int y) {
        prefs(context).edit().putString("p_" + pkg, x + "," + y).apply();
    }

    public static int size(Context context, String pkg, int fallback) {
        try {
            int value = prefs(context).getInt("s_" + pkg, 0);
            return value > 0 ? value : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static void saveSize(Context context, String pkg, int size) {
        prefs(context).edit().putInt("s_" + pkg, size).apply();
    }

    public static void reset(Context context, String pkg) {
        prefs(context).edit().remove("p_" + pkg).remove("s_" + pkg).apply();
    }
}
