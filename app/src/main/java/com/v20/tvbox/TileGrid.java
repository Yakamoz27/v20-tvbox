package com.v20.tvbox;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 真正的焦点网格：每个磁贴都是可聚焦控件，D-pad 走焦点而不是列表选中，
 * 焦点态放大与描边才能生效。按可用宽度自动决定列数。
 */
public class TileGrid extends LinearLayout {

    public interface OnAppActionListener {
        void onOpen(AppEntry entry);

        void onMenu(AppEntry entry, View tile);
    }

    private final int gapPx = dp(14);
    private final int tileHeightPx = dp(148);
    private final int minTileWidthPx = dp(148);

    private List<AppEntry> data = new ArrayList<>();
    private int columns = 4;
    private AppEntry focusedEntry;
    private OnAppActionListener listener;

    public TileGrid(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
    }

    public void setActionListener(OnAppActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<AppEntry> items) {
        data = items == null ? new ArrayList<AppEntry>() : items;
        rebuild();
    }

    public int getAppCount() {
        return data.size();
    }

    public AppEntry getFocusedEntry() {
        return focusedEntry;
    }

    public boolean focusFirst() {
        if (getChildCount() == 0) {
            return false;
        }
        View firstRow = getChildAt(0);
        if (!(firstRow instanceof ViewGroup)) {
            return false;
        }
        ViewGroup row = (ViewGroup) firstRow;
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child.isFocusable()) {
                return child.requestFocus();
            }
        }
        return false;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0) {
            int cols = Math.max(3, (w + gapPx) / (minTileWidthPx + gapPx));
            if (cols != columns) {
                columns = cols;
                rebuild();
            }
        }
    }

    private void rebuild() {
        removeAllViews();
        focusedEntry = null;
        if (data.isEmpty()) {
            return;
        }

        LinearLayout row = null;
        for (int i = 0; i < data.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(getContext());
                row.setOrientation(HORIZONTAL);
                LayoutParams rowParams = new LayoutParams(
                        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rowParams.bottomMargin = gapPx;
                row.setLayoutParams(rowParams);
                addView(row);
            }

            View tile = createTile(data.get(i));
            LayoutParams params = new LayoutParams(0, tileHeightPx, 1f);
            if (i % columns != 0) {
                params.setMarginStart(gapPx);
            }
            tile.setLayoutParams(params);
            row.addView(tile);
        }

        int lastRowCount = data.size() % columns;
        if (lastRowCount != 0 && row != null) {
            for (int i = lastRowCount; i < columns; i++) {
                View spacer = new View(getContext());
                LayoutParams params = new LayoutParams(0, 1, 1f);
                params.setMarginStart(gapPx);
                spacer.setLayoutParams(params);
                spacer.setFocusable(false);
                row.addView(spacer);
            }
        }
    }

    private View createTile(final AppEntry entry) {
        View tile = LayoutInflater.from(getContext()).inflate(R.layout.item_app, this, false);

        ImageView icon = tile.findViewById(R.id.icon);
        TextView label = tile.findViewById(R.id.label);
        TextView badge = tile.findViewById(R.id.badge);

        label.setText(entry.label);
        badge.setVisibility(entry.favorite ? VISIBLE : GONE);
        if (entry.icon != null) {
            icon.setImageDrawable(entry.icon);
        } else {
            icon.setImageResource(R.drawable.ic_launcher);
        }

        tile.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onOpen(entry);
                }
            }
        });

        tile.setOnLongClickListener(new OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (listener != null) {
                    listener.onMenu(entry, v);
                }
                return true;
            }
        });

        tile.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    focusedEntry = entry;
                }
                float scale = hasFocus ? 1.06f : 1f;
                v.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
            }
        });

        return tile;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
