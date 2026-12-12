package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import java.io.InputStream;
import java.lang.reflect.Method;

/**
 * Blurred/photo backgrounds plus a clean edge-to-edge toolbar for the BlackBox home screen.
 * Uses only plain Android SDK APIs so it can be dexed separately.
 */
public final class ModBackground {

    // Light scrims keep text readable while still showing the photo.
    public static final int HOME_SCRIM = 0x2E000000;
    public static final int SETTINGS_SCRIM = 0xBF0B1220;

    private static final int HOME_DOWNSCALE = 1;   // 1 = keep the photo crisp
    private static final int SETTINGS_DOWNSCALE = 20;

    private ModBackground() {
    }

    public static void applyHome(Activity activity) {
        try {
            if (activity == null) {
                return;
            }
            // Draw the photo behind the status/navigation bars too.
            Window window = activity.getWindow();
            window.setStatusBarColor(0x00000000);
            window.setNavigationBarColor(0x00000000);
            View decor = window.getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } catch (Throwable ignored) {
        }
        try {
            View content = activity.findViewById(android.R.id.content);
            if (content != null) {
                content.setBackground(blurred(activity, "bg_home.jpg", HOME_SCRIM, HOME_DOWNSCALE));
            }
        } catch (Throwable ignored) {
        }
    }

    public static void applySettings(Context context, View target) {
        try {
            target.setBackground(blurred(context, "bg_settings.jpg", SETTINGS_SCRIM, SETTINGS_DOWNSCALE));
        } catch (Throwable ignored) {
        }
    }

    /** Modern home toolbar: transparent, below the status bar, with a clear shadowed title. */
    public static void styleToolbar(Activity activity) {
        try {
            if (activity == null) {
                return;
            }
            View toolbar = findToolbar(activity.getWindow().getDecorView());
            if (toolbar == null) {
                return;
            }
            try {
                float line = Math.max(1.0f, activity.getResources().getDisplayMetrics().density);
                toolbar.setBackground(new HeaderDrawable(0x00000000, 0x66FFFFFF, line));
                int top = statusBarHeight(activity);
                toolbar.setPadding(toolbar.getPaddingLeft(), toolbar.getPaddingTop() + top,
                        toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            } catch (Throwable ignored) {
            }
            // Slight text shadow keeps the name readable on any wallpaper.
            try {
                if (toolbar instanceof ViewGroup) {
                    ViewGroup group = (ViewGroup) toolbar;
                    for (int i = 0; i < group.getChildCount(); i++) {
                        View child = group.getChildAt(i);
                        if (child instanceof TextView) {
                            ((TextView) child).setShadowLayer(6.0f, 0.0f, 1.5f, 0xB3000000);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            // Translucent FloatingActionButton to match the overflow menu.
            View fab = findByClassSuffix(activity.getWindow().getDecorView(), "FloatingActionButton");
            if (fab != null) {
                try {
                    Method setter = fab.getClass().getMethod("setBackgroundTintList", ColorStateList.class);
                    setter.invoke(fab, ColorStateList.valueOf(0xCCFFFFFF));
                } catch (Throwable ignored) {
                }
                try {
                    Method tint = fab.getClass().getMethod("setImageTintList", ColorStateList.class);
                    tint.invoke(fab, ColorStateList.valueOf(0xDD0B1220));
                } catch (Throwable ignored) {
                }
                try {
                    fab.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override
                        public boolean onLongClick(View v) {
                            ModHomeTouch.toggleEdit(activity);
                            return true;
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static int statusBarHeight(Context context) {
        try {
            int id = context.getResources().getIdentifier("status_bar_height", "dimen", "android");
            if (id > 0) {
                return context.getResources().getDimensionPixelSize(id);
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static View findToolbar(View view) {
        return findByClassSuffix(view, "Toolbar");
    }

    private static View findByClassSuffix(View view, String suffix) {
        try {
            if (view == null) {
                return null;
            }
            if (view.getClass().getName().endsWith(suffix) && view instanceof ViewGroup) {
                return view;
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    View found = findByClassSuffix(group.getChildAt(i), suffix);
                    if (found != null) {
                        return found;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static Drawable blurred(Context context, String assetName, int scrimColor) {
        return blurred(context, assetName, scrimColor, SETTINGS_DOWNSCALE);
    }

    public static Drawable blurred(Context context, String assetName, int scrimColor, int downscale) {
        try {
            Bitmap source = decode(context, assetName);
            if (source == null) {
                return new ColorDrawable(scrimColor);
            }
            int targetW = Math.max(1, context.getResources().getDisplayMetrics().widthPixels);
            int targetH = Math.max(1, context.getResources().getDisplayMetrics().heightPixels);
            Bitmap cropped = centerCrop(source, targetW, targetH);

            int divisor = Math.max(1, downscale);
            Bitmap prepared;
            if (divisor <= 1) {
                prepared = cropped;
            } else {
                int smallW = Math.max(1, targetW / divisor);
                int smallH = Math.max(1, targetH / divisor);
                prepared = Bitmap.createScaledBitmap(cropped, smallW, smallH, true);
            }

            BitmapDrawable photo = new BitmapDrawable(context.getResources(), prepared);
            photo.setFilterBitmap(true);
            photo.setGravity(android.view.Gravity.FILL);
            return new LayerDrawable(new Drawable[]{photo, new ColorDrawable(scrimColor)});
        } catch (Throwable t) {
            return new ColorDrawable(scrimColor);
        }
    }

    private static Bitmap decode(Context context, String assetName) {
        InputStream stream = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            stream = context.getAssets().open(assetName);
            BitmapFactory.decodeStream(stream, null, bounds);
            stream.close();

            int sample = 1;
            int max = Math.max(bounds.outWidth, bounds.outHeight);
            while (max / (sample * 2) >= 1440) {
                sample *= 2;
            }

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            stream = context.getAssets().open(assetName);
            Bitmap bitmap = BitmapFactory.decodeStream(stream, null, options);
            stream.close();
            return bitmap;
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                if (stream != null) {
                    stream.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static Bitmap centerCrop(Bitmap source, int targetW, int targetH) {
        int w = source.getWidth();
        int h = source.getHeight();
        if (w <= 0 || h <= 0) {
            return source;
        }
        float targetRatio = (float) targetW / (float) targetH;
        float sourceRatio = (float) w / (float) h;
        int cropW = w;
        int cropH = h;
        if (sourceRatio > targetRatio) {
            cropW = Math.round(h * targetRatio);
        } else {
            cropH = Math.round(w / targetRatio);
        }
        int x = Math.max(0, (w - cropW) / 2);
        int y = Math.max(0, (h - cropH) / 2);
        try {
            return Bitmap.createBitmap(source, x, y, cropW, cropH);
        } catch (Throwable t) {
            return source;
        }
    }

    /** Flat translucent header background with a hairline divider at the bottom. */
    private static final class HeaderDrawable extends Drawable {
        private final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint divider = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float dividerHeight;

        HeaderDrawable(int fillColor, int dividerColor, float dividerHeight) {
            fill.setColor(fillColor);
            divider.setColor(dividerColor);
            this.dividerHeight = dividerHeight;
        }

        @Override
        public void draw(android.graphics.Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            canvas.drawRect(bounds, fill);
            canvas.drawRect(bounds.left, bounds.bottom - dividerHeight, bounds.right, bounds.bottom, divider);
        }

        @Override
        public void setAlpha(int alpha) {
            fill.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            fill.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }
}
