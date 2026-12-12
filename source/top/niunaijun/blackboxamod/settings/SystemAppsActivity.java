package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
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
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * MT-Manager style "Installed Apps" screen with USER APP / SYSTEM APP tabs.
 * Light, translucent UI and fast lazy icon loading.
 */
public class SystemAppsActivity extends Activity {

    private int userId;
    private PackageManager pm;
    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<AppEntry> shownApps = new ArrayList<>();
    private final HashMap<String, Drawable> iconCache = new HashMap<>();
    private AppAdapter adapter;
    private boolean showSystem = false;
    private String query = "";

    private TextView userTab;
    private TextView systemTab;
    private View userLine;
    private View systemLine;
    private TextView loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);
        pm = getPackageManager();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        try {
            root.setBackground(ModBackground.blurred(this, "bg_settings.jpg", 0xC2F5F8FF, 20));
        } catch (Throwable t) {
            root.setBackgroundColor(Color.parseColor("#EDF2F8"));
        }
        setContentView(root);

        buildHeader(root);
        buildTabs(root);
        buildSearch(root);

        FrameLayout content = new FrameLayout(this);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(content, contentParams);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(8));
        list.setPadding(dp(12), dp(8), dp(12), dp(28));
        list.setClipToPadding(false);
        list.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                install(shownApps.get(position));
            }
        });
        adapter = new AppAdapter();
        list.setAdapter(adapter);
        content.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        loading = new TextView(this);
        loading.setText("Loading apps…");
        loading.setTextColor(Color.parseColor("#5B6B80"));
        loading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        FrameLayout.LayoutParams loadingParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        content.addView(loading, loadingParams);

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
        title.setText("Installed Apps");
        title.setTextColor(Color.parseColor("#0B1220"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(bar);

        View divider = new View(this);
        divider.setBackgroundColor(0x260B1220);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        root.addView(divider, dividerParams);
    }

    private void buildTabs(LinearLayout root) {
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);

        userTab = makeTab("USER APP");
        userLine = makeTabLine();
        LinearLayout userBox = tabBox(userTab, userLine);
        userBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (showSystem) {
                    showSystem = false;
                    applyTabs();
                    filter();
                }
            }
        });

        systemTab = makeTab("SYSTEM APP");
        systemLine = makeTabLine();
        LinearLayout systemBox = tabBox(systemTab, systemLine);
        systemBox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!showSystem) {
                    showSystem = true;
                    applyTabs();
                    filter();
                }
            }
        });

        tabs.addView(userBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tabs.addView(systemBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(tabs);
        applyTabs();
    }

    private LinearLayout tabBox(TextView label, View line) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, dp(12), 0, dp(10));
        box.addView(label, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(2))));
        return box;
    }

    private TextView makeTab(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setLetterSpacing(0.08f);
        return view;
    }

    private View makeTabLine() {
        View line = new View(this);
        line.setBackgroundColor(Color.TRANSPARENT);
        return line;
    }

    private void applyTabs() {
        int active = Color.parseColor("#0891B2");
        int idle = Color.parseColor("#6B7A90");
        userTab.setTextColor(showSystem ? idle : active);
        systemTab.setTextColor(showSystem ? active : idle);
        userLine.setBackgroundColor(showSystem ? Color.TRANSPARENT : active);
        systemLine.setBackgroundColor(showSystem ? active : Color.TRANSPARENT);
    }

    private void buildSearch(LinearLayout root) {
        EditText search = new EditText(this);
        search.setHint("Search name or package");
        search.setHintTextColor(Color.parseColor("#7A8AA0"));
        search.setTextColor(Color.parseColor("#0B1220"));
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        search.setSingleLine(true);
        search.setBackground(rounded(0xE6FFFFFF, dp(14), 1, 0x33FFFFFF));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(12);
        lp.rightMargin = dp(12);
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(4);
        search.setLayoutParams(lp);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s == null ? "" : s.toString().trim().toLowerCase();
                filter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        root.addView(search);
    }

    private void loadApps() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<AppEntry> loaded = new ArrayList<>();
                try {
                    List<ApplicationInfo> apps = pm.getInstalledApplications(0);
                    for (ApplicationInfo ai : apps) {
                        if (ai == null || ai.packageName == null) {
                            continue;
                        }
                        AppEntry entry = new AppEntry();
                        try {
                            entry.label = String.valueOf(ai.loadLabel(pm));
                        } catch (Throwable t) {
                            entry.label = ai.packageName;
                        }
                        entry.packageName = ai.packageName;
                        entry.system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                        entry.sourceDir = ai.sourceDir;
                        entry.info = ai;
                        try {
                            File apk = new File(ai.sourceDir);
                            entry.size = apk.length();
                        } catch (Throwable ignored) {
                        }
                        loaded.add(entry);
                    }
                } catch (Throwable ignored) {
                }
                Collections.sort(loaded, new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        return String.CASE_INSENSITIVE_ORDER.compare(a.label, b.label);
                    }
                });
                final List<AppEntry> result = loaded;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        allApps.clear();
                        allApps.addAll(result);
                        if (loading != null) {
                            loading.setVisibility(View.GONE);
                        }
                        filter();
                    }
                });
            }
        }, "LoadApps").start();
    }

    private void filter() {
        shownApps.clear();
        for (AppEntry entry : allApps) {
            if (entry.system != showSystem) {
                continue;
            }
            if (query.length() > 0
                    && !entry.label.toLowerCase().contains(query)
                    && !entry.packageName.toLowerCase().contains(query)) {
                continue;
            }
            shownApps.add(entry);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        if (loading != null && !allApps.isEmpty()) {
            loading.setVisibility(View.GONE);
        }
        if (loading != null && allApps.isEmpty()) {
            loading.setVisibility(View.VISIBLE);
        }
    }

    private Drawable iconFor(AppEntry entry) {
        Drawable cached = iconCache.get(entry.packageName);
        if (cached != null) {
            return cached;
        }
        try {
            Drawable icon = entry.info.loadIcon(pm);
            iconCache.put(entry.packageName, icon);
            return icon;
        } catch (Throwable t) {
            return null;
        }
    }

    private void install(AppEntry entry) {
        if (entry.sourceDir == null) {
            Toast.makeText(this, "Cannot read this app", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(this, InstallApkActivity.class);
            intent.putExtra("userID", userId);
            intent.putExtra("apkPath", entry.sourceDir);
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot install: " + t.getMessage(), Toast.LENGTH_LONG).show();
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
        String label;
        String packageName;
        String sourceDir;
        long size;
        boolean system;
        ApplicationInfo info;
    }

    private final class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shownApps.size();
        }

        @Override
        public Object getItem(int position) {
            return shownApps.get(position);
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
                row = new LinearLayout(SystemAppsActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                row.setBackground(rounded(0xE6FFFFFF, dp(16), 1, 0x33FFFFFF));

                ImageView icon = new ImageView(SystemAppsActivity.this);
                int size = dp(46);
                icon.setLayoutParams(new LinearLayout.LayoutParams(size, size));
                row.addView(icon);

                LinearLayout texts = new LinearLayout(SystemAppsActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tlp.leftMargin = dp(12);
                row.addView(texts, tlp);

                TextView name = new TextView(SystemAppsActivity.this);
                name.setTextColor(Color.parseColor("#0B1220"));
                name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                name.setTypeface(Typeface.DEFAULT_BOLD);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                texts.addView(name);

                TextView pkg = new TextView(SystemAppsActivity.this);
                pkg.setTextColor(Color.parseColor("#5B6B80"));
                pkg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                pkg.setSingleLine(true);
                pkg.setEllipsize(TextUtils.TruncateAt.END);
                texts.addView(pkg);

                TextView meta = new TextView(SystemAppsActivity.this);
                meta.setTextColor(Color.parseColor("#7A8AA0"));
                meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
                meta.setSingleLine(true);
                texts.addView(meta);

                row.setTag(new Object[]{icon, name, pkg, meta});
            }

            AppEntry entry = shownApps.get(position);
            Object[] views = (Object[]) row.getTag();
            ImageView icon = (ImageView) views[0];
            TextView name = (TextView) views[1];
            TextView pkg = (TextView) views[2];
            TextView meta = (TextView) views[3];

            icon.setImageDrawable(iconFor(entry));
            name.setText(entry.label);
            pkg.setText(entry.packageName);
            if (entry.size > 0) {
                meta.setText(String.format(java.util.Locale.US, "%.2f MB", entry.size / (1024f * 1024f)));
            } else {
                meta.setText("");
            }
            return row;
        }
    }
}