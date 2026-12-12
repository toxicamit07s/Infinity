package top.niunaijun.blackboxamod.spoof;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * A small in-app gallery that lets the user browse the phone gallery and send
 * photos/videos directly into a cloned app (BlackBox Gallery style).
 */
public class GalleryActivity extends Activity {

    private int userId;
    private GridView grid;
    private TextView status;
    private final List<MediaItem> items = new ArrayList<>();
    private final LruCache<String, Bitmap> cache = new LruCache<>(80);

    private static final int REQ_PERMISSION = 41;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);
        setTitle("BlackBox Gallery");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        status = new TextView(this);
        status.setPadding(dp(16), dp(12), dp(16), dp(8));
        status.setText("Loading gallery...");
        root.addView(status);

        grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(dp(2));
        grid.setVerticalSpacing(dp(2));
        grid.setPadding(dp(2), 0, dp(2), dp(2));
        grid.setAdapter(new GridAdapter());
        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openItem(items.get(position));
            }
        });

        setContentView(root);

        if (hasPermission()) {
            reload();
        } else {
            requestPermissions(permissions(), REQ_PERMISSION);
        }
    }

    private String[] permissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            return new String[]{Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO};
        }
        return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    private boolean hasPermission() {
        for (String p : permissions()) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSION) {
            if (hasPermission()) {
                reload();
            } else {
                status.setText("Gallery permission is required to browse media.");
            }
        }
    }

    private void reload() {
        items.clear();
        cache.evictAll();
        try {
            query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true);
            query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, false);
        } catch (Throwable t) {
            status.setText("Unable to read gallery: " + t.getMessage());
            return;
        }
        status.setText(items.isEmpty() ? "No photos or videos found." : items.size() + " items - tap one to send it to a cloned app");
        ((BaseAdapter) grid.getAdapter()).notifyDataSetChanged();
    }

    private void query(Uri collection, boolean image) {
        String[] projection = new String[]{
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.DATE_ADDED
        };
        Cursor c = getContentResolver().query(collection, projection, null, null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC");
        if (c == null) {
            return;
        }
        try {
            while (c.moveToNext() && items.size() < 600) {
                long id = c.getLong(0);
                String name = c.getString(1);
                String mime = c.getString(2);
                Uri uri = Uri.withAppendedPath(collection, String.valueOf(id));
                if (mime == null) {
                    mime = image ? "image/*" : "video/*";
                }
                items.add(new MediaItem(uri, mime, name == null ? "Media" : name, image));
            }
        } finally {
            c.close();
        }
    }

    private Bitmap thumbnail(MediaItem item) {
        Bitmap cached = cache.get(item.uri.toString());
        if (cached != null) {
            return cached;
        }
        Bitmap bmp = null;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                bmp = getContentResolver().loadThumbnail(item.uri, new Size(dp(120), dp(120)), null);
            }
            if (bmp == null) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 8;
                bmp = BitmapFactory.decodeStream(getContentResolver().openInputStream(item.uri), null, o);
            }
        } catch (Throwable ignored) {
        }
        if (bmp != null) {
            cache.put(item.uri.toString(), bmp);
        }
        return bmp;
    }

    private void openItem(final MediaItem item) {
        final List<CloneApp> clones = clones();
        final List<String> labels = new ArrayList<>();
        labels.add("Preview on this device");
        for (CloneApp app : clones) {
            labels.add("Send to " + app.label);
        }
        new AlertDialog.Builder(this)
                .setTitle(item.name)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) {
                        preview(item);
                    } else {
                        sendToClone(item, clones.get(which - 1));
                    }
                })
                .show();
    }

    private void preview(MediaItem item) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(item.uri, item.mime);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "No app can preview this file", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendToClone(MediaItem item, CloneApp app) {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(item.mime);
            intent.putExtra(Intent.EXTRA_STREAM, item.uri);
            intent.setPackage(app.pkg);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Object core = core();
            Object ok = core.getClass().getMethod("startActivity", Intent.class, int.class)
                    .invoke(core, intent, userId);
            if (Boolean.FALSE.equals(ok)) {
                throw new IllegalStateException("not handled");
            }
            Toast.makeText(this, "Sent to " + app.label, Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            try {
                Object core = core();
                Object ok = core.getClass().getMethod("launchApk", String.class, int.class)
                        .invoke(core, app.pkg, userId);
                if (Boolean.FALSE.equals(ok)) {
                    throw new IllegalStateException("launch failed");
                }
                Toast.makeText(this, "Opening " + app.label, Toast.LENGTH_SHORT).show();
            } catch (Throwable t2) {
                Toast.makeText(this, "Unable to open " + app.label + ": " + t2.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private Object core() throws Exception {
        Class<?> cls = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
        return cls.getMethod("get").invoke(null);
    }

    @SuppressWarnings("unchecked")
    private List<CloneApp> clones() {
        List<CloneApp> result = new ArrayList<>();
        try {
            Object core = core();
            List<Object> list = (List<Object>) core.getClass()
                    .getMethod("getInstalledPackages", int.class, int.class)
                    .invoke(core, 0, userId);
            if (list == null) {
                return result;
            }
            HashMap<String, Boolean> seen = new HashMap<>();
            for (Object obj : list) {
                if (!(obj instanceof PackageInfo)) {
                    continue;
                }
                PackageInfo info = (PackageInfo) obj;
                if (info.packageName == null || seen.containsKey(info.packageName)) {
                    continue;
                }
                seen.put(info.packageName, Boolean.TRUE);
                CharSequence label = null;
                if (info.applicationInfo != null) {
                    try {
                        label = info.applicationInfo.loadLabel(getPackageManager());
                    } catch (Throwable ignored) {
                    }
                }
                result.add(new CloneApp(info.packageName,
                        label == null || label.length() == 0 ? info.packageName : label.toString()));
            }
        } catch (Throwable ignored) {
        }
        return result;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class MediaItem {
        final Uri uri;
        final String mime;
        final String name;
        final boolean image;

        MediaItem(Uri uri, String mime, String name, boolean image) {
            this.uri = uri;
            this.mime = mime;
            this.name = name;
            this.image = image;
        }
    }

    private static final class CloneApp {
        final String pkg;
        final String label;

        CloneApp(String pkg, String label) {
            this.pkg = pkg;
            this.label = label;
        }
    }

    private final class GridAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ImageView image;
            if (convertView instanceof ImageView) {
                image = (ImageView) convertView;
            } else {
                image = new ImageView(GalleryActivity.this);
                image.setLayoutParams(new GridView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(120)));
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                image.setBackgroundColor(0xFF202020);
            }
            Bitmap bmp = thumbnail(items.get(position));
            if (bmp != null) {
                image.setImageBitmap(bmp);
            } else {
                image.setImageBitmap(null);
            }
            return image;
        }
    }
}
