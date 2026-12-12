package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;

/** Long-press menu + drag-to-move for the real home grid (works per user). */
public final class ModHomeTouch {

    private static boolean editMode = false;

    private ModHomeTouch() {
    }

    public static void toggleEdit(Activity activity) {
        editMode = !editMode;
        Toast.makeText(activity, editMode
                ? "Edit mode ON — drag any app anywhere, long-press for more"
                : "Edit mode OFF — layout saved", Toast.LENGTH_SHORT).show();
    }

    public static void attach(final View row, final String pkg) {
        try {
            row.setTag(pkg);
        } catch (Throwable ignored) {
        }
        row.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showMenu(row, pkg);
                return true;
            }
        });
        row.setOnTouchListener(new View.OnTouchListener() {
            private float startRawX;
            private float startRawY;
            private int startX;
            private int startY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!editMode) {
                    return false;
                }
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = event.getRawX();
                        startRawY = event.getRawY();
                        startX = v.getLeft();
                        startY = v.getTop();
                        v.setAlpha(0.75f);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        int x = startX + (int) (event.getRawX() - startRawX);
                        int y = startY + (int) (event.getRawY() - startRawY);
                        ModHomeLayout.savePos(v.getContext(), pkg, Math.max(0, x), Math.max(0, y));
                        View parent = (View) v.getParent();
                        if (parent != null) {
                            parent.requestLayout();
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(1f);
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private static void showMenu(final View row, final String pkg) {
        final Activity activity = activityOf(row.getContext());
        if (activity == null) {
            return;
        }
        final boolean customized = ModAppCustomizer.label(activity, pkg) != null
                || ModAppCustomizer.iconPath(activity, pkg) != null;
        final java.util.List<String> items = new java.util.ArrayList<>();
        items.add("Rename");
        items.add("Change icon");
        int size = ModAppCustomizer.iconSize(activity, pkg);
        items.add("Icon size: " + (size == 1 ? "Small" : size == 2 ? "Large" : "Default"));
        items.add("Reset position & style");
        items.add("Uninstall");
        new AlertDialog.Builder(activity)
                .setTitle(pkg)
                .setItems(items.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String choice = items.get(which);
                        if (choice.startsWith("Rename")) {
                            rename(activity, row, pkg);
                        } else if (choice.startsWith("Change icon")) {
                            Intent intent = new Intent(activity, CustomizeActivity.class);
                            intent.putExtra("userID", ModAppCustomizer.currentUserId());
                            activity.startActivity(intent);
                        } else if (choice.startsWith("Icon size")) {
                            int current = ModAppCustomizer.iconSize(activity, pkg);
                            int next = current == 0 ? 1 : (current == 1 ? 2 : 0);
                            ModAppCustomizer.setIconSize(activity, ModAppCustomizer.currentUserId(), pkg, next);
                            applyIconSize(row, next);
                        } else if (choice.startsWith("Reset")) {
                            ModHomeLayout.reset(activity, pkg);
                            ModAppCustomizer.reset(activity, ModAppCustomizer.currentUserId(), pkg);
                            Toast.makeText(activity, "Reset — reopen home", Toast.LENGTH_SHORT).show();
                        } else {
                            uninstall(activity, pkg);
                        }
                    }
                })
                .show();
    }

    private static void rename(final Activity activity, final View row, final String pkg) {
        final EditText input = new EditText(activity);
        String current = ModAppCustomizer.label(activity, pkg);
        input.setText(current != null ? current : "");
        input.setHint("App name");
        new AlertDialog.Builder(activity)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ModAppCustomizer.setLabel(activity, ModAppCustomizer.currentUserId(),
                                pkg, input.getText().toString());
                        View nameView = findTextView(row);
                        if (nameView instanceof TextView) {
                            ((TextView) nameView).setText(input.getText().toString());
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void applyIconSize(View row, int size) {
        ImageView icon = findImageView(row);
        if (icon == null) {
            return;
        }
        float density = row.getResources().getDisplayMetrics().density;
        int dp = size == 1 ? 40 : (size == 2 ? 76 : 48);
        ViewGroup.LayoutParams lp = icon.getLayoutParams();
        if (lp != null) {
            lp.width = Math.round(dp * density);
            lp.height = Math.round(dp * density);
            icon.setLayoutParams(lp);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }
    }

    private static TextView findTextView(View row) {
        if (row instanceof TextView) {
            return (TextView) row;
        }
        if (row instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) row;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findTextView(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static ImageView findImageView(View row) {
        if (row instanceof ImageView) {
            return (ImageView) row;
        }
        if (row instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) row;
            for (int i = 0; i < group.getChildCount(); i++) {
                ImageView found = findImageView(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void uninstall(final Activity activity, final String pkg) {
        new AlertDialog.Builder(activity)
                .setTitle("Uninstall")
                .setMessage("Remove " + pkg + " from BlackBox?")
                .setPositiveButton("Uninstall", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
                            Object core = coreClass.getMethod("get").invoke(null);
                            Method method = coreClass.getMethod("uninstallPackageAsUser", String.class, int.class);
                            method.invoke(core, pkg, ModAppCustomizer.currentUserId());
                            Toast.makeText(activity, "Uninstalling…", Toast.LENGTH_SHORT).show();
                        } catch (Throwable t) {
                            Toast.makeText(activity, "Uninstall failed: " + t.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static Activity activityOf(Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }
        return current instanceof Activity ? (Activity) current : null;
    }
}
