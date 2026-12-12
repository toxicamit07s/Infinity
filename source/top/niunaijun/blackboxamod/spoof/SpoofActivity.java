package top.niunaijun.blackboxamod.spoof;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SpoofActivity extends Activity {

    private int userId;
    private EditText manufacturer;
    private EditText brand;
    private EditText model;
    private EditText device;
    private EditText product;
    private EditText fingerprint;
    private EditText serial;
    private EditText androidId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra("userID", 0);
        setTitle("Device Spoofing");

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Device Spoofing");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText("Choose what cloned apps see as the device model. Changes apply when the cloned app is (re)started - force stop or freeze it first.");
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        note.setPadding(0, dp(8), 0, dp(12));
        root.addView(note);

        manufacturer = addField(root, "Manufacturer", "manufacturer", "Google");
        brand = addField(root, "Brand", "brand", "google");
        model = addField(root, "Model", "model", "Pixel");
        device = addField(root, "Device", "device", "sailfish");
        product = addField(root, "Product", "product", "sailfish");
        fingerprint = addField(root, "Fingerprint", "fingerprint",
                "google/sailfish/sailfish:10/QP1A.191005.007.A3/5972272:user/release-keys");
        serial = addField(root, "Serial", "serial", "1A2B3C4D5E6F");
        androidId = addField(root, "Android ID (16 hex characters)", "android_id", SpoofApply.androidId(userId));

        LinearLayout presetRow1 = new LinearLayout(this);
        presetRow1.setOrientation(LinearLayout.HORIZONTAL);
        presetRow1.setPadding(0, dp(8), 0, 0);
        root.addView(presetRow1);
        LinearLayout presetRow2 = new LinearLayout(this);
        presetRow2.setOrientation(LinearLayout.HORIZONTAL);
        presetRow2.setPadding(0, 0, 0, dp(8));
        root.addView(presetRow2);

        Button pixel1 = new Button(this);
        pixel1.setText("Pixel 1");
        pixel1.setAllCaps(false);
        presetRow1.addView(pixel1, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button pixelXl = new Button(this);
        pixelXl.setText("Pixel XL");
        pixelXl.setAllCaps(false);
        presetRow1.addView(pixelXl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button pixel6 = new Button(this);
        pixel6.setText("Pixel 6");
        pixel6.setAllCaps(false);
        presetRow2.addView(pixel6, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button samsung = new Button(this);
        samsung.setText("Galaxy S26+");
        samsung.setAllCaps(false);
        presetRow2.addView(samsung, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        pixel1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fill("Google", "google", "Pixel", "sailfish", "sailfish",
                        "google/sailfish/sailfish:10/QP1A.191005.007.A3/5972272:user/release-keys",
                        "1A2B3C4D5E6F");
            }
        });
        pixelXl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fill("Google", "google", "Pixel XL", "marlin", "marlin",
                        "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys",
                        "1A2B3C4D5E6F");
            }
        });
        pixel6.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fill("Google", "google", "Pixel 6", "oriole", "oriole",
                        "google/oriole/oriole:12/SP1A.210812.015/7679548:user/release-keys",
                        "1A2B3C4D5E6F");
            }
        });
        samsung.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fill("Samsung", "samsung", "Galaxy S26+", "s26plus", "s26plus",
                        "samsung/s26plus/s26plus:16/BBX1.260329.001/S26PLUS:user/release-keys",
                        "S26PBBX260329");
            }
        });

        Button save = new Button(this);
        save.setText("Save profile");
        save.setAllCaps(false);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveLp.topMargin = dp(12);
        root.addView(save, saveLp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAll();
            }
        });

        Button reset = new Button(this);
        reset.setText("Reset to default profile");
        reset.setAllCaps(false);
        root.addView(reset);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SpoofApply.clear(SpoofActivity.this, userId);
                Toast.makeText(SpoofActivity.this, "Reset to default. Restart the cloned app.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        Button close = new Button(this);
        close.setText("Close");
        close.setAllCaps(false);
        root.addView(close);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        setContentView(scroll);
    }

    private EditText addField(LinearLayout parent, String label, String key, String fallback) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setPadding(0, dp(10), 0, dp(2));
        tv.setTextColor(Color.GRAY);
        parent.addView(tv);

        EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        String stored = SpoofApply.get(this, key, userId);
        et.setText(stored != null ? stored : (fallback == null ? "" : fallback));
        parent.addView(et);
        return et;
    }

    private void fill(String m, String b, String mo, String d, String p, String f, String s) {
        manufacturer.setText(m);
        brand.setText(b);
        model.setText(mo);
        device.setText(d);
        product.setText(p);
        fingerprint.setText(f);
        serial.setText(s);
    }

    private void saveAll() {
        save("manufacturer", manufacturer);
        save("brand", brand);
        save("model", model);
        save("device", device);
        save("product", product);
        save("fingerprint", fingerprint);
        save("serial", serial);
        save("android_id", androidId);
        Toast.makeText(this, "Saved. Restart the cloned app to apply.", Toast.LENGTH_LONG).show();
        finish();
    }

    private void save(String key, EditText et) {
        SpoofApply.put(this, key, userId, et.getText().toString().trim());
    }


    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
