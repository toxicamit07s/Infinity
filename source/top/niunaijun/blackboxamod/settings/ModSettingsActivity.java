package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ModSettingsActivity extends Activity {

    public static final String PREF_APP = "AppSharedPreferenceDelegate";
    public static final String KEY_HIDE_ROOT = "mHideRoot";
    public static final String KEY_HIDE_XPOSED = "mHideXposed";
    public static final String KEY_DAEMON = "mDaemonEnable";
    public static final String KEY_VPN = "mUseVpnNetwork";
    public static final String KEY_FLAG_SECURE = "mDisableFlagSecure";
    public static final String KEY_DARK_MODE = "dark_mode";
    public static final String KEY_HOST_SIGNING = "host_signing_fallback";
    public static final String KEY_INSTANT_FREEZE = "instant_freeze_button_enabled";
    public static final String PREF_FREEZE = "AppFreezeRules";

    private int userId;
    private SharedPreferences appPrefs;
    private SharedPreferences defaultPrefs;
    private SharedPreferences freezePrefs;
    private LinearLayout root;
    private boolean suppressSigningToggle = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);
        appPrefs = getSharedPreferences(PREF_APP, MODE_PRIVATE);
        defaultPrefs = getSharedPreferences(getPackageName() + "_preferences", MODE_PRIVATE);
        freezePrefs = getSharedPreferences(PREF_FREEZE, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        ModBackground.applySettings(this, scroll);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, dp(24), pad, dp(36));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        buildHeader();
        buildProfileCard();
        buildSection("INSTALL & APPS");
        buildAction("Install App", "Pick an APK from Downloads or any folder and install it into this sandbox", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ModSettingsActivity.this, InstallApkActivity.class);
                intent.putExtra("userID", userId);
                startActivity(intent);
            }
        });
        buildAction("System App", "Pick any app already installed on this phone (user or system) and add it to the sandbox", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ModSettingsActivity.this, SystemAppsActivity.class);
                intent.putExtra("userID", userId);
                startActivity(intent);
            }
        });
        buildSection("HOME SCREEN");
        buildAction("Customize Home", "Rename apps, change icons, hide labels, grid columns and uninstall clones", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ModSettingsActivity.this, CustomizeActivity.class);
                intent.putExtra("userID", userId);
                startActivity(intent);
            }
        });

        buildSection("SPOOFING & TOOLS");
        buildAction("Device Spoofing", "Pixel 1 / Pixel XL presets and custom device identity", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch("top.niunaijun.blackboxamod.spoof.SpoofActivity", userId);
            }
        });
        buildAction("Fake Location", "Send a live fake GPS position to cloned apps (default Delhi)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch("top.niunaijun.blackboxa.view.fake.FakeManagerActivity", userId);
            }
        });
        buildAction("BlackBox Gallery", "Pick images for cloned apps to see in the gallery", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch("top.niunaijun.blackboxamod.spoof.GalleryActivity", userId);
            }
        });

        buildSection("SANDBOX");
        buildSwitch("Hide root", "Hide root access from cloned apps",
                appPrefs.getBoolean(KEY_HIDE_ROOT, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        appPrefs.edit().putBoolean(KEY_HIDE_ROOT, isChecked).apply();
                        toastRestart();
                    }
                });
        buildSwitch("Hide Xposed", "Hide the Xposed framework from cloned apps",
                appPrefs.getBoolean(KEY_HIDE_XPOSED, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        appPrefs.edit().putBoolean(KEY_HIDE_XPOSED, isChecked).apply();
                        toastRestart();
                    }
                });
        buildSwitch("Enable daemon service", "Keep BlackBox services alive in the background",
                appPrefs.getBoolean(KEY_DAEMON, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        appPrefs.edit().putBoolean(KEY_DAEMON, isChecked).apply();
                        toastRestart();
                    }
                });

        buildSection("NETWORK & DISPLAY");
        buildSwitch("Use VPN network", "Route sandbox traffic through the built-in VPN service (restart required)",
                appPrefs.getBoolean(KEY_VPN, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        appPrefs.edit().putBoolean(KEY_VPN, isChecked).apply();
                        toastRestart();
                    }
                });
        buildSwitch("Disable FLAG_SECURE", "Allow screenshots and screen recording of cloned apps",
                appPrefs.getBoolean(KEY_FLAG_SECURE, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        appPrefs.edit().putBoolean(KEY_FLAG_SECURE, isChecked).apply();
                        toastRestart();
                    }
                });
        buildSwitch("Instant freeze button", "Enable quick freeze controls for sandboxed apps",
                freezePrefs.getBoolean(KEY_INSTANT_FREEZE, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        freezePrefs.edit().putBoolean(KEY_INSTANT_FREEZE, isChecked).apply();
                        toast("Instant freeze preference saved");
                    }
                });
        buildAction("Freeze all clones now", "Stop every running sandboxed app for the current user", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                freezeAllClones();
            }
        });

        buildSection("APPEARANCE");
        buildSwitch("Dark mode", "Use the dark theme across BlackBox",
                defaultPrefs.getBoolean(KEY_DARK_MODE, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        defaultPrefs.edit().putBoolean(KEY_DARK_MODE, isChecked).apply();
                        applyDarkMode(isChecked);
                    }
                });

        buildSection("XPOSED");
        buildSwitch("Enable Xposed", "Enable Xposed modules inside the sandbox",
                readXposedEnabled(), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        writeXposedEnabled(isChecked);
                    }
                });
        buildAction("Module manager", "Install and manage Xposed modules", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch("top.niunaijun.blackboxa.view.xp.XpActivity", userId);
            }
        });

        buildSection("GOOGLE PLAY SERVICES");
        buildAction("GMS manager", "Install Google Play services components into the sandbox", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch("top.niunaijun.blackboxa.view.gms.GmsManagerActivity", userId);
            }
        });

        buildSection("ADVANCED");
        buildSwitch("Host signing fallback", "Attach host APK signatures when an app asks for Play Store signing info",
                defaultPrefs.getBoolean(KEY_HOST_SIGNING, false), new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(final CompoundButton buttonView, boolean isChecked) {
                        if (suppressSigningToggle) {
                            return;
                        }
                        if (!isChecked) {
                            defaultPrefs.edit().putBoolean(KEY_HOST_SIGNING, false).apply();
                            toastRestart();
                            return;
                        }
                        suppressSigningToggle = true;
                        buttonView.setChecked(false);
                        suppressSigningToggle = false;
                        new AlertDialog.Builder(ModSettingsActivity.this)
                                .setTitle("Host signing fallback")
                                .setMessage("Some apps verify that Google Play Store returned the same signature as the host app. Enable this only if those apps fail signature checks. BlackBox must be restarted afterwards.")
                                .setPositiveButton("Enable", new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface dialog, int which) {
                                        defaultPrefs.edit().putBoolean(KEY_HOST_SIGNING, true).apply();
                                        suppressSigningToggle = true;
                                        buttonView.setChecked(true);
                                        suppressSigningToggle = false;
                                        toastRestart();
                                    }
                                })
                                .setNegativeButton("Cancel", null)
                                .show();
                    }
                });
        buildAction("Send logs", "Share the current BlackBox log and device information", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendLogs();
            }
        });
    }

    private void buildHeader() {
        TextView title = new TextView(this);
        title.setText("BlackBox Settings");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(18);
        title.setLayoutParams(lp);
        root.addView(title);
    }

    private void buildProfileCard() {
        try {
            View card = CardViewBuilder.buildCard(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            root.addView(card, lp);
        } catch (Throwable t) {
            android.util.Log.e("BlackBoxMod", "Profile card failed", t);
            Toast.makeText(this, "Card failed to load: " + t, Toast.LENGTH_LONG).show();
            buildFallbackCard();
        }
    }

    private void buildFallbackCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#0F172A"));
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(2), Color.parseColor("#00E5FF"));
        card.setBackground(bg);

        TextView name = new TextView(this);
        name.setText("𝘛𝘖𝘟𝘐𝘊𝘈𝘔𝘐𝘛07");
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(name);

        TextView sub = new TextView(this);
        sub.setText("TRIOARMY7S");
        sub.setTextColor(Color.parseColor("#6AEA68"));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        card.addView(sub);

        TextView bio = new TextView(this);
        bio.setText("Bio 🌼\nRoot Access to My Own Destiny...\nRadhe Radhe 🦚🌸");
        bio.setTextColor(Color.parseColor("#E2E8F0"));
        bio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        bio.setPadding(0, dp(10), 0, dp(10));
        card.addView(bio);

        String[][] links = new String[][]{
                {"YouTube", "https://youtube.com/@toxicamit07ss?si=Nnft06zdR65SjatC"},
                {"Telegram", "https://t.me/toxicamit07s"},
                {"GitHub", "https://github.com/toxicamit07s"},
                {"Instagram", "https://www.instagram.com/_trio__army__7s_?dlrf=NzE1bWV2c3A1d3hs"},
                {"WEB", "https://toxicamit07s.github.io/toxichub/"}
        };
        for (String[] link : links) {
            TextView button = new TextView(this);
            button.setText(link[0]);
            button.setTextColor(Color.parseColor("#00E5FF"));
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            button.setTypeface(Typeface.DEFAULT_BOLD);
            button.setPadding(0, dp(6), 0, dp(6));
            final String url = link[1];
            button.setOnClickListener(new CardLinkClickListener(this, url));
            card.addView(button);
        }
        root.addView(card);
    }

    private void buildSection(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(Color.parseColor("#00E5FF"));
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setLetterSpacing(0.14f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(22);
        lp.bottomMargin = dp(8);
        label.setLayoutParams(lp);
        root.addView(label);
    }

    private void buildAction(String title, String summary, View.OnClickListener listener) {
        LinearLayout row = rowContainer();
        LinearLayout texts = textColumn();
        texts.addView(rowTitle(title));
        texts.addView(rowSummary(summary));
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("›");
        chevron.setTextColor(Color.parseColor("#00E5FF"));
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        chevron.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = dp(10);
        row.addView(chevron, clp);

        row.setOnClickListener(listener);
        root.addView(row);
    }

    private void buildSwitch(String title, String summary, boolean checked, CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = rowContainer();
        LinearLayout texts = textColumn();
        texts.addView(rowTitle(title));
        texts.addView(rowSummary(summary));
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        row.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Switch sw = (Switch) v.findViewById(android.R.id.toggle);
                if (sw != null) {
                    sw.toggle();
                }
            }
        });
        row.setId(android.R.id.widget_frame);
        toggle.setId(android.R.id.toggle);
        root.addView(row);
    }

    private LinearLayout rowContainer() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#121B2E"));
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), Color.parseColor("#1E2B45"));
        row.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);
        return row;
    }

    private LinearLayout textColumn() {
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        return texts;
    }

    private TextView rowTitle(String text) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextColor(Color.WHITE);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private TextView rowSummary(String text) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextColor(Color.parseColor("#8FA3BF"));
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        v.setPadding(0, dp(3), 0, 0);
        return v;
    }

    private void buildFooter() {
        TextView footer = new TextView(this);
        footer.setText("BlackBox 2.0-r1beta mod\nVShell features without the About section\nNo update checks, no developer tracking");
        footer.setTextColor(Color.parseColor("#4F6482"));
        footer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(26);
        footer.setLayoutParams(lp);
        root.addView(footer);
    }

    private void launch(String className, int user) {
        try {
            Intent intent = new Intent();
            intent.setClassName(this, className);
            intent.putExtra("userID", user);
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot open screen: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void applyDarkMode(boolean dark) {
        try {
            Class<?> cls = Class.forName("androidx.appcompat.app.AppCompatDelegate");
            cls.getMethod("setDefaultNightMode", int.class).invoke(null, dark ? 2 : 1);
            Toast.makeText(this, "Theme saved. Restart BlackBox to apply.", Toast.LENGTH_LONG).show();
            recreate();
        } catch (Throwable t) {
            Toast.makeText(this, "Theme saved. Restart BlackBox to apply.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean readXposedEnabled() {
        try {
            Class<?> cls = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object core = cls.getMethod("get").invoke(null);
            Object value = cls.getMethod("isXPEnable").invoke(core);
            return value instanceof Boolean && (Boolean) value;
        } catch (Throwable t) {
            return false;
        }
    }

    private void writeXposedEnabled(boolean enabled) {
        try {
            Class<?> cls = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object core = cls.getMethod("get").invoke(null);
            cls.getMethod("setXPEnable", boolean.class).invoke(core, enabled);
            toastRestart();
        } catch (Throwable t) {
            Toast.makeText(this, "Xposed toggle failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void freezeAllClones() {
        try {
            Class<?> coreClass = Class.forName("top.niunaijun.blackbox.BlackBoxCore");
            Object core = coreClass.getMethod("get").invoke(null);
            java.util.List<?> apps = (java.util.List<?>) coreClass
                    .getMethod("getInstalledApplications", int.class, int.class)
                    .invoke(core, 0, userId);
            java.lang.reflect.Method stop = coreClass.getMethod("stopPackage", String.class, int.class);
            int count = 0;
            if (apps != null) {
                for (Object app : apps) {
                    try {
                        String pkg = (String) app.getClass().getField("packageName").get(app);
                        stop.invoke(core, pkg, userId);
                        count++;
                    } catch (Throwable ignored) {
                    }
                }
            }
            Toast.makeText(this, "Freeze requested for " + count + " clone(s)", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Freeze failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void sendLogs() {
        StringBuilder sb = new StringBuilder();
        sb.append("BlackBox mod diagnostics\n");
        sb.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("App: ").append(getPackageName()).append('\n');
        sb.append("\nSettings:\n");
        sb.append("hide_root=").append(appPrefs.getBoolean(KEY_HIDE_ROOT, false)).append('\n');
        sb.append("hide_xposed=").append(appPrefs.getBoolean(KEY_HIDE_XPOSED, false)).append('\n');
        sb.append("daemon=").append(appPrefs.getBoolean(KEY_DAEMON, false)).append('\n');
        sb.append("vpn=").append(appPrefs.getBoolean(KEY_VPN, false)).append('\n');
        sb.append("disable_flag_secure=").append(appPrefs.getBoolean(KEY_FLAG_SECURE, false)).append('\n');
        sb.append("dark_mode=").append(defaultPrefs.getBoolean(KEY_DARK_MODE, false)).append('\n');
        sb.append("host_signing_fallback=").append(defaultPrefs.getBoolean(KEY_HOST_SIGNING, false)).append('\n');
        sb.append("instant_freeze=").append(freezePrefs.getBoolean(KEY_INSTANT_FREEZE, false)).append('\n');
        sb.append("\nLogcat (last 400 lines):\n");
        sb.append(readLogcat());

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "BlackBox diagnostics");
        intent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        try {
            startActivity(Intent.createChooser(intent, "Send logs"));
        } catch (Throwable t) {
            Toast.makeText(this, "No app available to share logs", Toast.LENGTH_SHORT).show();
        }
    }

    private String readLogcat() {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(new String[]{"logcat", "-d", "-t", "400"});
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                out.append(line).append('\n');
            }
            reader.close();
            return out.toString();
        } catch (Throwable t) {
            return "(logcat unavailable: " + t.getMessage() + ")\n";
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    private void toastRestart() {
        Toast.makeText(this, "Saved. Restart BlackBox (or force stop) to apply.", Toast.LENGTH_SHORT).show();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }
}
