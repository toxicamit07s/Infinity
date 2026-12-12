package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DIY Home: free placement, drag, resize, folders and per-app icon/name customization.
 */
public class ModHomeActivity extends Activity {

    private static final String PREFS = "HomeLayout";
    private static final String FOLDER_PREFIX = "F:";
    private static final int REQ_ICON = 4001;
    private static final int REQ_EDIT = 4002;

    private int userId;
    private SharedPreferences layoutPrefs;
    private HomeLayout board;
    private TextView editButton;
    private boolean editMode = false;
    private final List<AppEntry> apps = new ArrayList<>();
    private String pendingIconPackage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);
        layoutPrefs = getSharedPreferences(PREFS + "_" + userId, MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        try {
            root.setBackground(ModBackground.blurred(this, "bg_home.jpg", 0x66000000, 1));
        } catch (Throwable t) {
            root.setBackgroundColor(Color.parseColor("#0B1220"));
        }
        setContentView(root);

        buildHeader(root);

        board = new HomeLayout(this);
        root.addView(board, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (board != null && board.getChildCount() > 0) {
            loadApps();
        }
    }

    private void buildHeader(LinearLayout root) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(16), dp(6), dp(8));

        TextView title = new TextView(this);
        title.setText("Home");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(10), 0, 0, 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        editButton = headerButton("Edit");
        editButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editMode = !editMode;
                editButton.setText(editMode ? "Done" : "Edit");
                Toast.makeText(ModHomeActivity.this,
                        editMode ? "Drag apps to move · long-press for options" : "Layout saved",
                        Toast.LENGTH_SHORT).show();
            }
        });
        bar.addView(editButton);

        TextView add = headerButton("+ App");
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ModHomeActivity.this, SystemAppsActivity.class);
                intent.putExtra("userID", userId);
                startActivity(intent);
            }
        });
        bar.addView(add);

        TextView settings = headerButton("Settings");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ModHomeActivity.this, ModSettingsActivity.class);
                intent.putExtra("userID", userId);
                startActivity(intent);
            }
        });
        bar.addView(settings);

        root.addView(bar);
    }

    private TextView headerButton(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(Color.WHITE);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(dp(10), dp(6), dp(10), dp(6));
        view.setShadowLayer(5f, 0f, 1f, 0xCC000000);
        return view;
    }

    private void loadApps() {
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
                            ApplicationInfo info = (ApplicationInfo) item;
                            AppEntry entry = new AppEntry();
                            entry.packageName = info.packageName;
                            entry.info = info;
                            try {
                                entry.label = String.valueOf(info.loadLabel(getPackageManager()));
                                entry.icon = info.loadIcon(getPackageManager());
                            } catch (Throwable t) {
                                entry.label = info.packageName;
                            }
                            loaded.add(entry);
                        }
                    }
                } catch (Throwable ignored) {
                }
                Collections.sort(loaded, new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        return String.CASE_INSENSITIVE_ORDER.compare(a.label, b.label);
                    }
                });
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        apps.clear();
                        apps.addAll(loaded);
                        rebuildBoard();
                    }
                });
            }
        }, "HomeApps").start();
    }

    private void rebuildBoard() {
        board.removeAllViews();

        Map<String, List<AppEntry>> folders = new LinkedHashMap<>();
        List<AppEntry> loose = new ArrayList<>();
        for (AppEntry entry : apps) {
            String folder = layoutPrefs.getString("folder_" + entry.packageName, null);
            if (folder == null || folder.length() == 0) {
                loose.add(entry);
            } else {
                List<AppEntry> members = folders.get(folder);
                if (members == null) {
                    members = new ArrayList<>();
                    folders.put(folder, members);
                }
                members.add(entry);
            }
        }

        int index = 0;
        for (AppEntry entry : loose) {
            addAppTile(entry, entry.packageName, index++);
        }
        for (Map.Entry<String, List<AppEntry>> folder : folders.entrySet()) {
            addFolderTile(folder.getKey(), folder.getValue(), index++);
        }
    }

    private void addAppTile(AppEntry entry, String key, int index) {
        LinearLayout tile = createTileBase();
        ImageView icon = new ImageView(this);
        int iconSize = dp(56);
        icon.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER_HORIZONTAL));
        Drawable custom = customIcon(entry.packageName);
        icon.setImageDrawable(custom != null ? custom : entry.icon);
        tile.addView(icon);

        TextView label = new TextView(this);
        String customLabel = ModAppCustomizer.label(this, userId, entry.packageName);
        label.setText(customLabel != null ? customLabel : entry.label);
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setShadowLayer(5f, 0f, 1f, 0xCC000000);
        tile.addView(label);

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (editMode) {
                    return;
                }
                launch(entry.packageName);
            }
        });
        tile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showAppMenu(entry);
                return true;
            }
        });
        attachDrag(tile, key);
        placeTile(tile, key, index, 96);
    }

    private void addFolderTile(final String folderName, final List<AppEntry> members, int index) {
        LinearLayout tile = createTileBase();
        ImageView icon = new ImageView(this);
        int iconSize = dp(56);
        icon.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER_HORIZONTAL));
        icon.setImageDrawable(folderIcon());
        tile.addView(icon);

        TextView label = new TextView(this);
        label.setText(folderName);
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        label.setGravity(Gravity.CENTER);
        label.setShadowLayer(5f, 0f, 1f, 0xCC000000);
        tile.addView(label);

        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (editMode) {
                    return;
                }
                openFolder(folderName, members);
            }
        });
        tile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showFolderMenu(folderName, members);
                return true;
            }
        });
        attachDrag(tile, FOLDER_PREFIX + folderName);
        placeTile(tile, FOLDER_PREFIX + folderName, index, 96);
    }

    private LinearLayout createTileBase() {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        return tile;
    }

    private void placeTile(View tile, String key, int index, int defaultDp) {
        int size = layoutPrefs.getInt("s_" + key, dp(defaultDp));
        int x;
        int y;
        String pos = layoutPrefs.getString("p_" + key, null);
        if (pos != null) {
            String[] parts = pos.split(",");
            try {
                x = Integer.parseInt(parts[0]);
                y = Integer.parseInt(parts[1]);
            } catch (Throwable t) {
                x = defaultX(index, size);
                y = defaultY(index, size);
            }
        } else {
            x = defaultX(index, size);
            y = defaultY(index, size);
        }
        HomeLayout.LayoutParams params = new HomeLayout.LayoutParams(
                x, y, size, size + dp(26));
        board.addView(tile, params);
    }

    private int defaultX(int index, int size) {
        int screen = getResources().getDisplayMetrics().widthPixels;
        int columns = Math.max(1, screen / (size + dp(10)));
        int column = index % columns;
        int x = dp(10) + column * (size + dp(10));
        return Math.max(0, Math.min(x, screen - size - dp(6)));
    }

    private int defaultY(int index, int size) {
        int columns = Math.max(1, getResources().getDisplayMetrics().widthPixels / (size + dp(10)));
        int row = index / columns;
        return dp(84) + row * (size + dp(34));
    }

    private void attachDrag(final View tile, final String key) {
        tile.setOnTouchListener(new View.OnTouchListener() {
            private float startRawX;
            private float startRawY;
            private int startX;
            private int startY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!editMode) {
                    return false;
                }
                HomeLayout.LayoutParams params = (HomeLayout.LayoutParams) v.getLayoutParams();
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = event.getRawX();
                        startRawY = event.getRawY();
                        startX = params.x;
                        startY = params.y;
                        v.setAlpha(0.75f);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = startX + (int) (event.getRawX() - startRawX);
                        params.y = startY + (int) (event.getRawY() - startRawY);
                        params.x = Math.max(0, Math.min(board.getWidth() - params.width, params.x));
                        params.y = Math.max(0, Math.min(board.getHeight() - params.height, params.y));
                        v.setLayoutParams(params);
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(1f);
                        layoutPrefs.edit().putString("p_" + key, params.x + "," + params.y).apply();
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private void showAppMenu(final AppEntry entry) {
        final boolean customized = ModAppCustomizer.label(this, userId, entry.packageName) != null
                || ModAppCustomizer.iconPath(this, userId, entry.packageName) != null;
        List<String> items = new ArrayList<>();
        items.add("Rename");
        items.add("Change icon (crop / zoom / tilt)");
        items.add("Resize icon");
        items.add("Add to folder");
        if (customized) {
            items.add("Reset name & icon");
        }
        items.add("Uninstall");
        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(items.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String choice = items.get(which);
                        if (choice.startsWith("Rename")) {
                            rename(entry);
                        } else if (choice.startsWith("Change icon")) {
                            pickIcon(entry);
                        } else if (choice.startsWith("Resize")) {
                            resize(entry.packageName);
                        } else if (choice.startsWith("Add to folder")) {
                            addToFolder(entry);
                        } else if (choice.startsWith("Reset")) {
                            ModAppCustomizer.reset(ModHomeActivity.this, userId, entry.packageName);
                            rebuildBoard();
                        } else {
                            uninstall(entry);
                        }
                    }
                })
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
                rebuildBoard();
            }
        }
    }

    private void rename(final AppEntry entry) {
        final EditText input = new EditText(this);
        String current = ModAppCustomizer.label(this, userId, entry.packageName);
        input.setText(current != null ? current : entry.label);
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        ModAppCustomizer.setLabel(ModHomeActivity.this, userId, entry.packageName,
                                input.getText().toString());
                        rebuildBoard();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void resize(final String key) {
        final SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        int current = layoutPrefs.getInt("s_" + key, dp(96));
        bar.setProgress(Math.max(0, Math.min(100, (current - dp(56)) * 100 / (dp(160) - dp(56)))));
        bar.setPadding(dp(20), dp(20), dp(20), dp(20));
        new AlertDialog.Builder(this)
                .setTitle("Icon size")
                .setView(bar)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        int size = dp(56) + (dp(160) - dp(56)) * bar.getProgress() / 100;
                        layoutPrefs.edit().putInt("s_" + key, size).apply();
                        rebuildBoard();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addToFolder(final AppEntry entry) {
        final Map<String, Integer> folderNames = new LinkedHashMap<>();
        for (AppEntry app : apps) {
            String folder = layoutPrefs.getString("folder_" + app.packageName, null);
            if (folder != null && folder.length() > 0 && !folderNames.containsKey(folder)) {
                folderNames.put(folder, folderNames.size());
            }
        }
        final List<String> options = new ArrayList<>(folderNames.keySet());
        options.add("➕ New folder…");
        String current = layoutPrefs.getString("folder_" + entry.packageName, null);
        if (current != null) {
            options.add("Remove from folder");
        }
        new AlertDialog.Builder(this)
                .setTitle("Add to folder")
                .setItems(options.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String choice = options.get(which);
                        if (choice.startsWith("➕")) {
                            newFolder(entry);
                        } else if (choice.startsWith("Remove")) {
                            layoutPrefs.edit().remove("folder_" + entry.packageName).apply();
                            rebuildBoard();
                        } else {
                            layoutPrefs.edit().putString("folder_" + entry.packageName, choice).apply();
                            rebuildBoard();
                        }
                    }
                })
                .show();
    }

    private void newFolder(final AppEntry entry) {
        final EditText input = new EditText(this);
        input.setHint("Folder name");
        new AlertDialog.Builder(this)
                .setTitle("New folder")
                .setView(input)
                .setPositiveButton("Create", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0) {
                            name = "Folder";
                        }
                        layoutPrefs.edit()
                                .putString("folder_" + entry.packageName, name)
                                .apply();
                        rebuildBoard();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openFolder(String folderName, final List<AppEntry> members) {
        final String[] names = new String[members.size()];
        for (int i = 0; i < members.size(); i++) {
            AppEntry entry = members.get(i);
            String custom = ModAppCustomizer.label(this, userId, entry.packageName);
            names[i] = custom != null ? custom : entry.label;
        }
        new AlertDialog.Builder(this)
                .setTitle(folderName)
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        launch(members.get(which).packageName);
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showFolderMenu(final String folderName, List<AppEntry> members) {
        String[] items = new String[]{"Rename folder", "Remove folder"};
        new AlertDialog.Builder(this)
                .setTitle(folderName)
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) {
                            renameFolder(folderName);
                        } else {
                            removeFolder(folderName);
                        }
                    }
                })
                .show();
    }

    private void renameFolder(final String folderName) {
        final EditText input = new EditText(this);
        input.setText(folderName);
        new AlertDialog.Builder(this)
                .setTitle("Rename folder")
                .setView(input)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0) {
                            return;
                        }
                        SharedPreferences.Editor editor = layoutPrefs.edit();
                        for (AppEntry app : apps) {
                            String folder = layoutPrefs.getString("folder_" + app.packageName, null);
                            if (folderName.equals(folder)) {
                                editor.putString("folder_" + app.packageName, name);
                            }
                        }
                        editor.apply();
                        rebuildBoard();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void removeFolder(String folderName) {
        SharedPreferences.Editor editor = layoutPrefs.edit();
        for (AppEntry app : apps) {
            String folder = layoutPrefs.getString("folder_" + app.packageName, null);
            if (folderName.equals(folder)) {
                editor.remove("folder_" + app.packageName);
            }
        }
        editor.apply();
        rebuildBoard();
    }

    private void uninstall(final AppEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle("Uninstall")
                .setMessage("Remove " + entry.label + " from BlackBox?")
                .setPositiveButton("Uninstall", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        try {
                            Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
                            Object core = coreClass.getMethod("get").invoke(null);
                            Method method = coreClass.getMethod("uninstallPackageAsUser", String.class, int.class);
                            method.invoke(core, entry.packageName, userId);
                            ModAppCustomizer.reset(ModHomeActivity.this, userId, entry.packageName);
                            Toast.makeText(ModHomeActivity.this, "Uninstalling…", Toast.LENGTH_SHORT).show();
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    loadApps();
                                }
                            }, 1200L);
                        } catch (Throwable t) {
                            Toast.makeText(ModHomeActivity.this,
                                    "Uninstall failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void launch(String packageName) {
        try {
            Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object core = coreClass.getMethod("get").invoke(null);
            Object result = coreClass.getMethod("launchApk", String.class, int.class)
                    .invoke(core, packageName, userId);
            if (result instanceof Boolean && !((Boolean) result)) {
                Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Open failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private Drawable customIcon(String pkg) {
        String path = ModAppCustomizer.iconPath(this, userId, pkg);
        if (path != null) {
            Drawable drawable = Drawable.createFromPath(path);
            if (drawable != null) {
                return drawable;
            }
        }
        return null;
    }

    private Drawable folderIcon() {
        int size = dp(56);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFF22D3EE);
        float pad = size * 0.12f;
        RectF body = new RectF(pad, size * 0.34f, size - pad, size * 0.86f);
        canvas.drawRoundRect(body, size * 0.12f, size * 0.12f, paint);
        paint.setColor(0xFF0891B2);
        RectF tab = new RectF(pad, size * 0.22f, size * 0.55f, size * 0.40f);
        canvas.drawRoundRect(tab, size * 0.08f, size * 0.08f, paint);
        return new BitmapDrawable(getResources(), bitmap);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class AppEntry {
        String packageName;
        String label;
        Drawable icon;
        ApplicationInfo info;
    }

    /** Absolute-position board. */
    public static final class HomeLayout extends ViewGroup {
        public HomeLayout(Activity activity) {
            super(activity);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);
            setMeasuredDimension(width, height);
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                LayoutParams params = (LayoutParams) child.getLayoutParams();
                child.measure(MeasureSpec.makeMeasureSpec(params.width, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(params.height, MeasureSpec.EXACTLY));
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                LayoutParams params = (LayoutParams) child.getLayoutParams();
                child.layout(params.x, params.y, params.x + params.width, params.y + params.height);
            }
        }

        @Override
        protected LayoutParams generateDefaultLayoutParams() {
            return new LayoutParams(0, 0, 100, 100);
        }

        public static final class LayoutParams extends ViewGroup.LayoutParams {
            public int x;
            public int y;

            public LayoutParams(int x, int y, int width, int height) {
                super(width, height);
                this.x = x;
                this.y = y;
            }
        }
    }
}