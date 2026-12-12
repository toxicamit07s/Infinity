package top.niunaijun.blackboxamod.spoof;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import java.io.File;

/**
 * Tiny exported helper used to install/launch clones during development.
 * It is intentionally invisible in the UI.
 */
public class AutomationActivity extends Activity {

    private static final String TAG = "BBModAutomation";
    private static final String TOKEN = "bbmod-7f3a91c2";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Intent intent = getIntent();
        if (!TOKEN.equals(intent.getStringExtra("token"))) {
            Log.w(TAG, "unauthorized automation request");
            finish();
            return;
        }
        final int userId = intent.getIntExtra("user_id", 0);
        final String pkg = intent.getStringExtra("package_name");
        final String apk = intent.getStringExtra("apk_path");
        final boolean install = intent.getBooleanExtra("install", false);
        final boolean uninstall = intent.getBooleanExtra("uninstall", false);
        final boolean launch = intent.getBooleanExtra("launch", false);
        final boolean spoof = intent.getBooleanExtra("set_spoof", false);
        final boolean clearSpoof = intent.getBooleanExtra("clear_spoof", false);
        final boolean stop = intent.getBooleanExtra("stop", false);
        final boolean testLocation = intent.getBooleanExtra("test_location", false);

        if (clearSpoof) {
            SpoofApply.clear(this, userId);
        }
        if (spoof) {
            String m = intent.getStringExtra("manufacturer");
            String b = intent.getStringExtra("brand");
            String mo = intent.getStringExtra("model");
            String d = intent.getStringExtra("device");
            String p = intent.getStringExtra("product");
            String f = intent.getStringExtra("fingerprint");
            String s = intent.getStringExtra("serial");
            SpoofApply.put(this, "manufacturer", userId, m);
            SpoofApply.put(this, "brand", userId, b);
            SpoofApply.put(this, "model", userId, mo);
            SpoofApply.put(this, "device", userId, d);
            SpoofApply.put(this, "product", userId, p);
            SpoofApply.put(this, "fingerprint", userId, f);
            SpoofApply.put(this, "serial", userId, s);
            SpoofApply.put(this, "android_id", userId, intent.getStringExtra("android_id"));
            Log.i(TAG, "spoof saved user=" + userId + " model=" + SpoofApply.get(this, "model", userId)
                    + " androidId=" + SpoofApply.get(this, "android_id", userId));
        }
        if (testLocation && pkg != null) {
            try {
                double lat = intent.getDoubleExtra("lat", 28.6139);
                double lon = intent.getDoubleExtra("lon", 77.2090);
                Class<?> blCls = Class.forName("top.niunaijun.blackbox.entity.location.BLocation");
                Object bl = blCls.getConstructor(double.class, double.class).newInstance(lat, lon);
                Class<?> mgrCls = Class.forName("top.niunaijun.blackbox.fake.frameworks.BLocationManager");
                Object mgr = mgrCls.getMethod("get").invoke(null);
                mgrCls.getMethod("setPattern", int.class, String.class, int.class).invoke(mgr, userId, pkg, 2);
                mgrCls.getMethod("setLocation", int.class, String.class, blCls).invoke(mgr, userId, pkg, bl);
                Object got = mgrCls.getMethod("getLocation", int.class, String.class).invoke(mgr, userId, pkg);
                Object sysObj = got.getClass().getMethod("convert2SystemLocation").invoke(got);
                android.location.Location sys = (android.location.Location) sysObj;
                Log.i(TAG, "loc complete=" + sys.isComplete() + " provider=" + sys.getProvider()
                        + " lat=" + sys.getLatitude() + " lon=" + sys.getLongitude()
                        + " elapsed=" + sys.getElapsedRealtimeNanos());
                Object core = core();
                java.util.List<?> pkgs = (java.util.List<?>) core.getClass()
                        .getMethod("getInstalledPackages", int.class, int.class).invoke(core, 0, userId);
                Log.i(TAG, "clones=" + (pkgs == null ? 0 : pkgs.size()));
                if (pkgs != null) {
                    int shown = 0;
                    for (Object pki : pkgs) {
                        android.content.pm.PackageInfo info = (android.content.pm.PackageInfo) pki;
                        Log.i(TAG, "clone[" + shown + "]=" + info.packageName);
                        if (++shown >= 8) {
                            break;
                        }
                    }
                }
            } catch (Throwable t) {
                Log.e(TAG, "testLocation failed", t);
            }
        }

        if (stop && pkg != null) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Object core = core();
                        core.getClass().getMethod("stopPackage", String.class, int.class).invoke(core, pkg, userId);
                        Log.i(TAG, "stop " + pkg);
                        Thread.sleep(1200);
                    } catch (Throwable t) {
                        Log.e(TAG, "stop failed", t);
                    }
                    if (launch) {
                        launch(pkg, userId);
                    }
                    finishOnUi();
                }
            }).start();
            return;
        }

        if (uninstall && pkg != null) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Object core = core();
                        core.getClass().getMethod("uninstallPackageAsUser", String.class, int.class)
                                .invoke(core, pkg, userId);
                        Log.i(TAG, "uninstall " + pkg);
                    } catch (Throwable t) {
                        Log.e(TAG, "uninstall failed", t);
                    }
                    finishOnUi();
                }
            }).start();
            return;
        }

        if (install && apk != null) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Object core = core();
                        Object result = core.getClass()
                                .getMethod("installPackageAsUser", File.class, int.class)
                                .invoke(core, new File(apk), userId);
                        Log.i(TAG, "install result: " + result);
                    } catch (Throwable t) {
                        Log.e(TAG, "install failed", t);
                    }
                    if (launch && pkg != null) {
                        launch(pkg, userId);
                    }
                    finishOnUi();
                }
            }).start();
            return;
        }

        if (launch && pkg != null) {
            launch(pkg, userId);
        }
        finish();
    }

    private void finishOnUi() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(AutomationActivity.this, "Automation done", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void launch(String pkg, int userId) {
        try {
            Object core = core();
            Object ok = core.getClass().getMethod("launchApk", String.class, int.class)
                    .invoke(core, pkg, userId);
            Log.i(TAG, "launch " + pkg + " -> " + ok);
        } catch (Throwable t) {
            Log.e(TAG, "launch failed", t);
        }
    }

    private Object core() throws Exception {
        Class<?> cls = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
        return cls.getMethod("get").invoke(null);
    }
}
