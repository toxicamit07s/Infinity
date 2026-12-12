package top.niunaijun.blackboxamod.settings;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Square icon editor: pan, zoom and tilt the picked image, then save a cropped icon.
 */
public class IconEditorActivity extends Activity {

    private static final int OUTPUT = 512;

    private Bitmap source;
    private String packageName;
    private int userId;
    private SquareView preview;
    private SeekBar zoomBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        packageName = getIntent().getStringExtra("pkg");
        userId = getIntent().getIntExtra("userID", 0);
        String uriString = getIntent().getStringExtra("uri");
        if (uriString == null || packageName == null) {
            finish();
            return;
        }
        try {
            source = decode(Uri.parse(uriString));
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot load image", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (source == null) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0B1220"));
        int pad = dp(14);
        root.setPadding(pad, dp(18), pad, dp(18));
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView cancel = new TextView(this);
        cancel.setText("Cancel");
        cancel.setTextColor(Color.parseColor("#9BB0CC"));
        cancel.setTextSize(14f);
        cancel.setPadding(dp(6), dp(8), dp(6), dp(8));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setResult(RESULT_CANCELED);
                finish();
            }
        });
        header.addView(cancel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText("Edit icon");
        title.setTextColor(Color.WHITE);
        title.setTextSize(17f);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView save = new TextView(this);
        save.setText("Save");
        save.setTextColor(Color.parseColor("#22D3EE"));
        save.setTextSize(15f);
        save.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        save.setPadding(dp(6), dp(8), dp(6), dp(8));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveIcon();
            }
        });
        header.addView(save, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(header);

        preview = new SquareView(this);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewParams.topMargin = dp(12);
        root.addView(preview, previewParams);

        TextView hint = new TextView(this);
        hint.setText("Drag to move · pinch or slider to zoom · tilt with the button");
        hint.setTextColor(Color.parseColor("#8FA3BF"));
        hint.setTextSize(11f);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(10), 0, dp(4));
        root.addView(hint);

        zoomBar = new SeekBar(this);
        zoomBar.setMax(100);
        zoomBar.setProgress(18);
        zoomBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                preview.setZoom(0.7f + progress / 100f * 3.0f);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        root.addView(zoomBar);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(4), 0, 0);

        Button tilt = new Button(this);
        tilt.setText("Tilt +15°");
        tilt.setAllCaps(false);
        tilt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                preview.rotateBy(15f);
            }
        });
        buttons.addView(tilt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button reset = new Button(this);
        reset.setText("Center");
        reset.setAllCaps(false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                preview.reset();
                zoomBar.setProgress(18);
            }
        });
        buttons.addView(reset, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(buttons);
    }

    private Bitmap decode(Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        InputStream in = getContentResolver().openInputStream(uri);
        BitmapFactory.decodeStream(in, null, bounds);
        if (in != null) {
            in.close();
        }
        int sample = 1;
        int max = Math.max(bounds.outWidth, bounds.outHeight);
        while (max / (sample * 2) >= 1400) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        in = getContentResolver().openInputStream(uri);
        Bitmap bitmap = BitmapFactory.decodeStream(in, null, options);
        if (in != null) {
            in.close();
        }
        return bitmap;
    }

    private void saveIcon() {
        try {
            Bitmap output = Bitmap.createBitmap(OUTPUT, OUTPUT, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(output);
            preview.drawInto(canvas, OUTPUT, OUTPUT);
            File dir = new File(getFilesDir(), "custom_icons");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File target = new File(dir, packageName.replaceAll("[^a-zA-Z0-9._-]", "_") + ".png");
            FileOutputStream out = new FileOutputStream(target);
            output.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            ModAppCustomizer.setIconPath(this, userId, packageName, target.getAbsolutePath());
            setResult(RESULT_OK);
            finish();
        } catch (Throwable t) {
            Toast.makeText(this, "Save failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class SquareView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF frame = new RectF();
        private float scale = 1.25f;
        private float offsetX = 0f;
        private float offsetY = 0f;
        private float rotation = 0f;
        private float lastX;
        private float lastY;
        private float startDistance = 0f;
        private float startScale = 1f;

        SquareView(Activity activity) {
            super(activity);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(dp(2));
            border.setColor(0x6600E5FF);
            setBackgroundColor(0xFF050A12);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(width, width);
        }

        void setZoom(float value) {
            scale = value;
            invalidate();
        }

        void rotateBy(float degrees) {
            rotation += degrees;
            invalidate();
        }

        void reset() {
            scale = 1.25f;
            offsetX = 0f;
            offsetY = 0f;
            rotation = 0f;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            drawInto(canvas, getWidth(), getHeight());
            frame.set(dp(1), dp(1), getWidth() - dp(1), getHeight() - dp(1));
            canvas.drawRoundRect(frame, dp(18), dp(18), border);
        }

        void drawInto(Canvas canvas, int width, int height) {
            if (source == null) {
                return;
            }
            float cx = width / 2f + offsetX;
            float cy = height / 2f + offsetY;
            canvas.save();
            canvas.clipRect(0, 0, width, height);
            canvas.translate(cx, cy);
            canvas.rotate(rotation);
            canvas.scale(scale, scale);
            canvas.drawBitmap(source, -source.getWidth() / 2f, -source.getHeight() / 2f, paint);
            canvas.restore();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = event.getX();
                    lastY = event.getY();
                    startDistance = 0f;
                    startScale = scale;
                    return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                    if (event.getPointerCount() >= 2) {
                        startDistance = distance(event);
                        startScale = scale;
                    }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (event.getPointerCount() >= 2) {
                        if (startDistance > 0f) {
                            float ratio = distance(event) / startDistance;
                            scale = Math.max(0.4f, Math.min(5f, startScale * ratio));
                            invalidate();
                        }
                    } else {
                        offsetX += event.getX() - lastX;
                        offsetY += event.getY() - lastY;
                        lastX = event.getX();
                        lastY = event.getY();
                        invalidate();
                    }
                    return true;
                default:
                    return true;
            }
        }

        private float distance(MotionEvent event) {
            float dx = event.getX(0) - event.getX(1);
            float dy = event.getY(0) - event.getY(1);
            return (float) Math.sqrt(dx * dx + dy * dy);
        }
    }
}