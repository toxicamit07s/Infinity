package top.niunaijun.blackboxamod.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Per-user home-screen overrides (label, icon file, icon size) + global grid options.
 * Keys are namespaced by BlackBox user id so every user has its own customization.
 */
public final class ModAppCustomizer {

    public static final String PREFS = "AppCustomize";

    private ModAppCustomizer() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Current BlackBox user id (0 when unavailable). */
    public static int currentUserId() {
        try {
            Class<?> core = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object value = core.getMethod("getUserId").invoke(null);
            if (value instanceof Integer) {
                return (Integer) value;
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static String key(String prefix, int userId, String pkg) {
        return prefix + userId + "_" + pkg;
    }

    public static String label(Context context, String pkg) {
        return label(context, currentUserId(), pkg);
    }

    public static String label(Context context, int userId, String pkg) {
        try {
            String value = prefs(context).getString(key("label_", userId, pkg), null);
            return value == null || value.length() == 0 ? null : value;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String iconPath(Context context, String pkg) {
        return iconPath(context, currentUserId(), pkg);
    }

    public static String iconPath(Context context, int userId, String pkg) {
        try {
            return prefs(context).getString(key("icon_", userId, pkg), null);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int iconSize(Context context, String pkg) {
        return iconSize(context, currentUserId(), pkg);
    }

    public static int iconSize(Context context, int userId, String pkg) {
        try {
            return prefs(context).getInt(key("iconsize_", userId, pkg), 0);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean hideLabels(Context context) {
        try {
            return prefs(context).getBoolean("hide_labels", false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static int gridColumns(Context context) {
        try {
            int value = prefs(context).getInt("grid_columns", 4);
            if (value < 2) {
                value = 2;
            }
            if (value > 6) {
                value = 6;
            }
            return value;
        } catch (Throwable t) {
            return 4;
        }
    }

    /** Called from the patched AppsAdapter before it finishes binding a row. */
    public static void apply(TextView nameView, ImageView iconView, String pkg) {
        try {
            if (nameView == null || pkg == null) {
                return;
            }
            Context context = nameView.getContext();
            int userId = currentUserId();

            try {
                View row = (View) iconView.getParent();
                if (row != null) {
                    row.setTag(pkg);
                    ModHomeTouch.attach(row, pkg);
                }
            } catch (Throwable ignored) {
            }

            if (hideLabels(context)) {
                nameView.setVisibility(View.GONE);
            } else {
                nameView.setVisibility(View.VISIBLE);
                String custom = label(context, userId, pkg);
                if (custom != null) {
                    nameView.setText(custom);
                }
            }
            if (iconView != null) {
                String path = iconPath(context, userId, pkg);
                if (path != null) {
                    Drawable drawable = Drawable.createFromPath(path);
                    if (drawable != null) {
                        iconView.setImageDrawable(drawable);
                    }
                }
                int size = iconSize(context, userId, pkg);
                float density = context.getResources().getDisplayMetrics().density;
                int dp = size == 1 ? 40 : (size == 2 ? 76 : 0);
                ViewGroup.LayoutParams lp = iconView.getLayoutParams();
                if (lp != null && dp > 0) {
                    lp.width = Math.round(dp * density);
                    lp.height = Math.round(dp * density);
                    iconView.setLayoutParams(lp);
                    iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void setLabel(Context context, int userId, String pkg, String label) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (label == null || label.trim().length() == 0) {
            editor.remove(key("label_", userId, pkg));
        } else {
            editor.putString(key("label_", userId, pkg), label.trim());
        }
        editor.apply();
    }

    public static void setIconPath(Context context, int userId, String pkg, String path) {
        if (path == null) {
            prefs(context).edit().remove(key("icon_", userId, pkg)).apply();
        } else {
            prefs(context).edit().putString(key("icon_", userId, pkg), path).apply();
        }
    }

    public static void setIconSize(Context context, int userId, String pkg, int size) {
        prefs(context).edit().putInt(key("iconsize_", userId, pkg), size).apply();
    }

    public static void reset(Context context, int userId, String pkg) {
        prefs(context).edit()
                .remove(key("label_", userId, pkg))
                .remove(key("icon_", userId, pkg))
                .remove(key("iconsize_", userId, pkg))
                .apply();
    }
}