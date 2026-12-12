package top.niunaijun.blackboxamod.settings;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;

final class CardLinkClickListener implements View.OnClickListener {
    private final Context context;
    private final String url;

    CardLinkClickListener(Context context, String url) {
        this.context = context;
        this.url = url;
    }

    @Override
    public void onClick(View view) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show();
        }
    }
}
