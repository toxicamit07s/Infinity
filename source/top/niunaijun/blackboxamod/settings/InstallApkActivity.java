package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;

public class InstallApkActivity extends Activity {

    private static final int REQUEST_PICK_APK = 1001;

    private int userId;
    private ProgressDialog progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);
        if (savedInstanceState == null) {
            Uri incoming = extractIncomingUri(getIntent());
            String apkPath = getIntent().getStringExtra("apkPath");
            if (incoming != null) {
                install(incoming);
            } else if (apkPath != null && apkPath.length() > 0) {
                install(Uri.fromFile(new File(apkPath)));
            } else {
                pickApk();
            }
        }
    }

    /** Supports "Open with" (VIEW) and share (SEND) from any file manager. */
    private Uri extractIncomingUri(Intent intent) {
        if (intent == null) {
            return null;
        }
        String action = intent.getAction();
        if (Intent.ACTION_VIEW.equals(action)) {
            return intent.getData();
        }
        if (Intent.ACTION_SEND.equals(action)) {
            try {
                Object stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (stream instanceof Uri) {
                    return (Uri) stream;
                }
            } catch (Throwable ignored) {
            }
            if (intent.getData() != null) {
                return intent.getData();
            }
        }
        return null;
    }

    private void pickApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_PICK_APK);
        } catch (Throwable t) {
            Toast.makeText(this, "No file picker available", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_APK) {
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            finish();
            return;
        }
        final Uri uri = data.getData();
        install(uri);
    }

    private void install(final Uri uri) {
        progress = new ProgressDialog(this);
        progress.setMessage("Installing APK into sandbox…");
        progress.setCancelable(false);
        progress.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                String message;
                boolean success = false;
                try {
                    File dir = new File(getCacheDir(), "apk_install");
                    if (!dir.exists() && !dir.mkdirs()) {
                        throw new IllegalStateException("Cannot create cache folder");
                    }
                    File apk = new File(dir, "picked.apk");
                    if (apk.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        apk.delete();
                    }
                    InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) {
                        throw new IllegalStateException("Cannot read selected file");
                    }
                    FileOutputStream out = new FileOutputStream(apk);
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                    out.flush();
                    out.close();
                    in.close();

                    Object result = invokeInstall(apk, userId);
                    success = readBooleanField(result, "success");
                    String pkg = readStringField(result, "packageName");
                    String msg = readStringField(result, "msg");
                    if (success) {
                        message = "Installed" + (pkg != null ? ": " + pkg : "");
                    } else {
                        message = "Install failed" + (msg != null ? ": " + msg : "");
                    }
                } catch (Throwable t) {
                    message = "Install failed: " + t.getMessage();
                }
                final boolean finalSuccess = success;
                final String finalMessage = message;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        if (progress != null && progress.isShowing()) {
                            progress.dismiss();
                        }
                        Toast.makeText(InstallApkActivity.this, finalMessage, Toast.LENGTH_LONG).show();
                        if (!finalSuccess) {
                            new AlertDialog.Builder(InstallApkActivity.this)
                                    .setTitle("Install APK")
                                    .setMessage(finalMessage + "\n\nYou can pick another APK now.")
                                    .setPositiveButton("Pick again", new android.content.DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(android.content.DialogInterface dialog, int which) {
                                            pickApk();
                                        }
                                    })
                                    .setNegativeButton("Close", new android.content.DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(android.content.DialogInterface dialog, int which) {
                                            finish();
                                        }
                                    })
                                    .show();
                        } else {
                            finish();
                        }
                    }
                });
            }
        }, "InstallApk").start();
    }

    private Object invokeInstall(File apk, int user) throws Exception {
        Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
        Object core = coreClass.getMethod("get").invoke(null);
        Method method = coreClass.getMethod("installPackageAsUser", File.class, int.class);
        return method.invoke(core, apk, user);
    }

    private boolean readBooleanField(Object obj, String name) {
        if (obj == null) {
            return false;
        }
        try {
            java.lang.reflect.Field field = obj.getClass().getField(name);
            return field.getBoolean(obj);
        } catch (Throwable t) {
            return false;
        }
    }

    private String readStringField(Object obj, String name) {
        if (obj == null) {
            return null;
        }
        try {
            java.lang.reflect.Field field = obj.getClass().getField(name);
            Object value = field.get(obj);
            return value != null ? String.valueOf(value) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    protected void onDestroy() {
        if (progress != null && progress.isShowing()) {
            progress.dismiss();
        }
        super.onDestroy();
    }
}
