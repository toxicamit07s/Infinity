package top.niunaijun.blackboxamod.settings;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

/** Free-placement home grid: each clone remembers its own position and zoom size. */
public class ModHomeLayoutManager extends RecyclerView.LayoutManager {

    private final Context context;
    private int totalHeight = 0;
    private int scrollY = 0;

    private ModHomeLayoutManager(Context context) {
        this.context = context;
    }

    public static RecyclerView.LayoutManager create(Context context) {
        return new ModHomeLayoutManager(context.getApplicationContext());
    }

    @Override
    public RecyclerView.LayoutParams generateDefaultLayoutParams() {
        return new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    @Override
    public void onLayoutChildren(RecyclerView.Recycler recycler, RecyclerView.State state) {
        detachAndScrapAttachedViews(recycler);
        int width = getWidth();
        if (width <= 0 || getItemCount() <= 0) {
            return;
        }
        int pad = dp(10);
        int gap = dp(8);
        int columns = Math.max(2, ModAppCustomizer.gridColumns(context));
        int columnWidth = Math.max(dp(48), (width - pad * 2 - gap * (columns - 1)) / columns);

        int cursorX = pad;
        int cursorY = pad;
        int rowHeight = 0;
        totalHeight = pad;

        for (int i = 0; i < getItemCount(); i++) {
            View child;
            try {
                child = recycler.getViewForPosition(i);
            } catch (Throwable t) {
                continue;
            }
            addView(child);
            Object tag = child.getTag();
            String pkg = tag instanceof String ? (String) tag : null;

            int size = ModHomeLayout.size(context, pkg == null ? ("#" + i) : pkg, columnWidth);
            size = Math.min(size, width - pad * 2);
            ViewGroup.LayoutParams lp = child.getLayoutParams();
            lp.width = size;
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            child.setLayoutParams(lp);
            measureChildWithMargins(child, 0, 0);

            int height = getDecoratedMeasuredHeight(child);
            int[] stored = pkg == null ? null : ModHomeLayout.storedPos(context, pkg);
            int x;
            int y;
            if (stored != null) {
                x = stored[0];
                y = stored[1];
            } else {
                if (cursorX + size > width - pad) {
                    cursorX = pad;
                    cursorY += rowHeight + gap;
                    rowHeight = 0;
                }
                x = cursorX;
                y = cursorY;
                cursorX += size + gap;
                rowHeight = Math.max(rowHeight, height);
            }
            x = Math.max(0, Math.min(x, Math.max(0, width - size)));
            layoutDecorated(child, x, y - scrollY, x + size, y - scrollY + height);
            totalHeight = Math.max(totalHeight, y + height + pad);
        }
    }

    @Override
    public boolean canScrollVertically() {
        return totalHeight > getHeight();
    }

    @Override
    public int scrollVerticallyBy(int dy, RecyclerView.Recycler recycler, RecyclerView.State state) {
        int max = Math.max(0, totalHeight - getHeight());
        int clamped = Math.max(-scrollY, Math.min(dy, max - scrollY));
        if (clamped != 0) {
            scrollY += clamped;
            offsetChildrenVertical(-clamped);
        }
        return clamped;
    }

    @Override
    public int computeVerticalScrollRange(RecyclerView.State state) {
        return Math.max(totalHeight, getHeight());
    }

    @Override
    public int computeVerticalScrollOffset(RecyclerView.State state) {
        return scrollY;
    }

    @Override
    public int computeVerticalScrollExtent(RecyclerView.State state) {
        return getHeight();
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
