package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Home-screen customizer for cloned apps: rename, icon, uninstall plus grid/hide-label options.
 */
public class CustomizeActivity extends Activity {

    private static final int REQ_ICON = 3001;
    private static final int REQ_EDIT = 3002;

    private int userId;
    private final List<AppEntry> apps = new ArrayList<>();
    private final List<AppEntry> shown = new ArrayList<>();
    private AppAdapter adapter;
    private TextView gridSummary;
    private String pendingIconPackage;
    private String pendingUninstall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        try {
            root.setBackground(ModBackground.blurred(this, "bg_settings.jpg", 0xC2F5F8FF, 20));
        } catch (Throwable t) {
            root.setBackgroundColor(Color.parseColor("#EDF2F8"));
        }
        setContentView(root);

        buildHeader(root);
        buildOptions(root);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(8));
        list.setPadding(dp(12), dp(8), dp(12), dp(28));
        list.setClipToPadding(false);
        list.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        list.setCacheColorHint(Color.TRANSPARENT);
        adapter = new AppAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                showOptions(shown.get(position));
            }
        });
        content.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        loadApps();
    }

    private void buildHeader(LinearLayout root) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(18), dp(8), dp(6));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(Color.parseColor("#0B1220"));
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f);
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(12), 0, dp(12), dp(4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText("Customize Home");
        title.setTextColor(Color.parseColor("#0B1220"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);

        View divider = new View(this);
        divider.setBackgroundColor(0x260B1220);
        root.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
    }

    private void buildOptions(LinearLayout root) {
        LinearLayout gridRow = optionRow();
        LinearLayout gridTexts = new LinearLayout(this);
        gridTexts.setOrientation(LinearLayout.VERTICAL);
        gridTexts.addView(optionTitle("Grid columns"));
        gridSummary = optionSummary("");
        gridTexts.addView(gridSummary);
        gridRow.addView(gridTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView gridArrow = optionChevron();
        gridRow.addView(gridArrow);
        gridRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = ModAppCustomizer.gridColumns(CustomizeActivity.this) + 1;
                if (next > 6) {
                    next = 3;
                }
                ModAppCustomizer.prefs(CustomizeActivity.this).edit().putInt("grid_columns", next).apply();
                updateGridSummary();
                Toast.makeText(CustomizeActivity.this, "Grid set to " + next + " columns", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(gridRow);

        LinearLayout hideRow = optionRow();
        LinearLayout hideTexts = new LinearLayout(this);
        hideTexts.setOrientation(LinearLayout.VERTICAL);
        hideTexts.addView(optionTitle("Hide app names"));
        hideTexts.addView(optionSummary("Show only icons on the home screen"));
        hideRow.addView(hideTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch hideSwitch = new Switch(this);
        hideSwitch.setChecked(ModAppCustomizer.hideLabels(CustomizeActivity.this));
        hideSwitch.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                ModAppCustomizer.prefs(CustomizeActivity.this).edit().putBoolean("hide_labels", isChecked).apply();
            }
        });
        hideRow.addView(hideSwitch);
        root.addView(hideRow);

        updateGridSummary();
    }

    private void updateGridSummary() {
        if (gridSummary != null) {
            gridSummary.setText(ModAppCustomizer.gridColumns(this) + " columns");
        }
    }

    private LinearLayout optionRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackground(rounded(0xE6FFFFFF, dp(16), 1, 0x33FFFFFF));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(12);
        lp.rightMargin = dp(12);
        lp.topMargin = dp(6);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView optionTitle(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(Color.parseColor("#0B1220"));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    private TextView optionSummary(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(Color.parseColor("#5B6B80"));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        return view;
    }

    private TextView optionChevron() {
        TextView view = new TextView(this);
        view.setText("›");
        view.setTextColor(Color.parseColor("#0891B2"));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        return view;
    }

    private void loadApps() {
        final Handler handler = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppEntry> loaded = new ArrayList<>();
                try {
                    Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
                    Object core = coreClass.getMethod("get").invoke(null);
                    List<?> list = (List<?>) coreClass
                            .getMethod("getInstalledApplications", int.class, int.class)
                            .invoke(core, 0, userId);
                    if (list != null) {
                        for (Object item : list) {
                            if (!(item instanceof ApplicationInfo)) {
                                continue;
                            }
                            ApplicationInfo ai = (ApplicationInfo) item;
                            AppEntry entry = new AppEntry();
                            entry.packageName = ai.packageName;
                            entry.info = ai;
                            try {
                                entry.originalLabel = String.valueOf(ai.loadLabel(getPackageManager()));
                            } catch (Throwable t) {
                                entry.originalLabel = ai.packageName;
                            }
                            String custom = ModAppCustomizer.label(CustomizeActivity.this, userId, ai.packageName);
                            entry.label = custom != null ? custom : entry.originalLabel;
                            loaded.add(entry);
                        }
                    }
                } catch (Throwable t) {
                    // ignore
                }
                Collections.sort(loaded, new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        return String.CASE_INSENSITIVE_ORDER.compare(a.label, b.label);
                    }
                });
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        apps.clear();
                        apps.addAll(loaded);
                        shown.clear();
                        shown.addAll(loaded);
                        adapter.notifyDataSetChanged();
                        if (pendingUninstall != null) {
                            boolean stillThere = false;
                            for (AppEntry app : loaded) {
                                if (app.packageName.equals(pendingUninstall)) {
                                    stillThere = true;
                                    break;
                                }
                            }
                            Toast.makeText(CustomizeActivity.this,
                                    stillThere ? "Uninstall failed for " + pendingUninstall
                                            : "Uninstalled successfully",
                                    Toast.LENGTH_LONG).show();
                            pendingUninstall = null;
                        }
                        if (loaded.isEmpty()) {
                            Toast.makeText(CustomizeActivity.this,
                                    "No apps inside BlackBox yet", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }, "LoadClones").start();
    }

    private void showOptions(final AppEntry entry) {
        final boolean customized = ModAppCustomizer.label(this, userId, entry.packageName) != null
                || ModAppCustomizer.iconPath(this, userId, entry.packageName) != null;
        final java.util.List<String> items = new java.util.ArrayList<>();
        items.add("Rename app");
        items.add("Change icon (crop, zoom, tilt)");
        int size = ModAppCustomizer.iconSize(this, userId, entry.packageName);
        items.add("Icon size: " + (size == 1 ? "Small" : size == 2 ? "Large" : "Default"));
        if (customized) {
            items.add("Reset name & icon");
        }
        items.add("Uninstall app");
        new AlertDialog.Builder(this)
                .setTitle(entry.label + "\n" + entry.packageName)
                .setItems(items.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String choice = items.get(which);
                        if (choice.startsWith("Rename")) {
                            rename(entry);
                        } else if (choice.startsWith("Change icon")) {
                            pickIcon(entry);
                        } else if (choice.startsWith("Icon size")) {
                            int current = ModAppCustomizer.iconSize(CustomizeActivity.this, userId, entry.packageName);
                            int next = current == 0 ? 1 : (current == 1 ? 2 : 0);
                            ModAppCustomizer.setIconSize(CustomizeActivity.this, userId, entry.packageName, next);
                            reload();
                        } else if (choice.startsWith("Reset")) {
                            ModAppCustomizer.reset(CustomizeActivity.this, userId, entry.packageName);
                            reload();
                        } else {
                            confirmUninstall(entry);
                        }
                    }
                })
                .show();
    }

    private void rename(final AppEntry entry) {
        final EditText input = new EditText(this);
        input.setText(entry.label);
        input.setSingleLine(true);
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Rename app")
                .setView(input)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        ModAppCustomizer.setLabel(CustomizeActivity.this, userId,
                                entry.packageName, input.getText().toString());
                        reload();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickIcon(final AppEntry entry) {
        pendingIconPackage = entry.packageName;
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQ_ICON);
        } catch (Throwable t) {
            Toast.makeText(this, "No image picker", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ICON) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null && pendingIconPackage != null) {
                Intent editor = new Intent(this, IconEditorActivity.class);
                editor.putExtra("pkg", pendingIconPackage);
                editor.putExtra("userID", userId);
                editor.putExtra("uri", data.getData().toString());
                startActivityForResult(editor, REQ_EDIT);
            } else {
                pendingIconPackage = null;
            }
            return;
        }
        if (requestCode == REQ_EDIT) {
            pendingIconPackage = null;
            if (resultCode == RESULT_OK) {
                reload();
            }
        }
    }

    private void confirmUninstall(final AppEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle("Uninstall")
                .setMessage("Remove " + entry.label + " from BlackBox?")
                .setPositiveButton("Uninstall", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        uninstall(entry);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void uninstall(final AppEntry entry) {
        try {
            Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object core = coreClass.getMethod("get").invoke(null);
            Method method = coreClass.getMethod("uninstallPackageAsUser", String.class, int.class);
            method.invoke(core, entry.packageName, userId);
            ModAppCustomizer.reset(this, userId, entry.packageName);
            pendingUninstall = entry.packageName;
            Toast.makeText(this, "Uninstalling…", Toast.LENGTH_SHORT).show();
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    reload();
                }
            }, 1200L);
        } catch (Throwable t) {
            Toast.makeText(this, "Uninstall failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void reload() {
        apps.clear();
        shown.clear();
        adapter.notifyDataSetChanged();
        loadApps();
    }

    private Drawable iconFor(AppEntry entry) {
        try {
            String path = ModAppCustomizer.iconPath(this, userId, entry.packageName);
            if (path != null) {
                Drawable custom = Drawable.createFromPath(path);
                if (custom != null) {
                    return custom;
                }
            }
            return entry.info.loadIcon(getPackageManager());
        } catch (Throwable t) {
            return null;
        }
    }

    private GradientDrawable rounded(int color, int radius, int strokeWidth, int strokeColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(radius);
        bg.setStroke(strokeWidth, strokeColor);
        return bg;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class AppEntry {
        String packageName;
        String originalLabel;
        String label;
        ApplicationInfo info;
    }

    private final class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public Object getItem(int position) {
            return shown.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            if (convertView instanceof LinearLayout) {
                row = (LinearLayout) convertView;
            } else {
                row = new LinearLayout(CustomizeActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                row.setBackground(rounded(0xE6FFFFFF, dp(16), 1, 0x33FFFFFF));

                ImageView icon = new ImageView(CustomizeActivity.this);
                int size = dp(46);
                icon.setLayoutParams(new LinearLayout.LayoutParams(size, size));
                row.addView(icon);

                LinearLayout texts = new LinearLayout(CustomizeActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tlp.leftMargin = dp(12);
                row.addView(texts, tlp);

                TextView name = new TextView(CustomizeActivity.this);
                name.setTextColor(Color.parseColor("#0B1220"));
                name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                name.setTypeface(Typeface.DEFAULT_BOLD);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                texts.addView(name);

                TextView pkg = new TextView(CustomizeActivity.this);
                pkg.setTextColor(Color.parseColor("#5B6B80"));
                pkg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                pkg.setSingleLine(true);
                pkg.setEllipsize(TextUtils.TruncateAt.END);
                texts.addView(pkg);

                TextView hint = new TextView(CustomizeActivity.this);
                hint.setTextColor(Color.parseColor("#0891B2"));
                hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
                hint.setText("Tap to rename / change icon / uninstall");
                texts.addView(hint);

                row.setTag(new Object[]{icon, name, pkg});
            }

            AppEntry entry = shown.get(position);
            Object[] views = (Object[]) row.getTag();
            ((ImageView) views[0]).setImageDrawable(iconFor(entry));
            ((TextView) views[1]).setText(entry.label);
            ((TextView) views[2]).setText(entry.packageName);
            return row;
        }
    }
}