package com.powerpoint45.lucidbrowser;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.powerpoint45.lucidbrowserpro.R;

import java.util.List;
import java.util.Map;

import views.CustomWebView;

class TabGridAdapter extends RecyclerView.Adapter<TabGridAdapter.VH> {

    interface Listener {
        void onTabClicked(int position);
        void onTabClosed(int position);
    }

    private final List<CustomWebView> tabs;
    private final Map<CustomWebView, Bitmap> thumbnails;
    private int activeTab;
    private final Listener listener;
    private final boolean isPrivateGrid;

    TabGridAdapter(List<CustomWebView> tabs, Map<CustomWebView, Bitmap> thumbnails,
                   int activeTab, boolean isPrivateGrid, Listener listener) {
        this.tabs = tabs;
        this.thumbnails = thumbnails;
        this.activeTab = activeTab;
        this.isPrivateGrid = isPrivateGrid;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.tab_grid_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        CustomWebView wv = tabs.get(pos);

        // Title
        String title;
        if (wv.getUrl() != null && wv.getUrl().startsWith("file:///android_asset/"))
            title = h.itemView.getContext().getString(R.string.home);
        else if (wv.getTitle() != null && !wv.getTitle().isEmpty())
            title = wv.getTitle();
        else if (wv.getUrl() != null)
            title = wv.getUrl();
        else
            title = "...";
        h.title.setText(title);

        // Screenshot thumbnail
        Bitmap bmp = thumbnails.get(wv);
        if (bmp != null && !bmp.isRecycled()) {
            h.thumb.setImageBitmap(bmp);
        } else {
            h.thumb.setImageBitmap(null);
        }

        // Private badge
        if (h.privateIcon != null) {
            h.privateIcon.setVisibility(isPrivateGrid ? View.VISIBLE : View.GONE);
            if (isPrivateGrid) {
                h.privateIcon.setColorFilter(android.graphics.Color.argb(255, 150, 100, 210),
                    android.graphics.PorterDuff.Mode.SRC_IN);
            }
        }

        // Accent border for the active tab
        float dp = h.itemView.getContext().getResources().getDisplayMetrics().density;
        if (pos == activeTab) {
            int accentColor = isPrivateGrid
                ? android.graphics.Color.argb(255, 150, 100, 210)
                : h.itemView.getContext().getColor(R.color.accent_primary);
            h.card.setStrokeColor(accentColor);
            h.card.setStrokeWidth(Math.round(2 * dp));
        } else {
            h.card.setStrokeColor(h.itemView.getContext().getColor(R.color.url_bar_stroke));
            h.card.setStrokeWidth(Math.round(1 * dp));
        }

        h.itemView.setOnClickListener(v -> {
            int p = h.getAdapterPosition();
            if (p != RecyclerView.NO_ID) listener.onTabClicked(p);
        });
        h.close.setOnClickListener(v -> {
            int p = h.getAdapterPosition();
            if (p != RecyclerView.NO_ID) listener.onTabClosed(p);
        });
    }

    void removeAt(int position) {
        tabs.remove(position);
        notifyItemRemoved(position);
        // Adjust active tab index
        if (position < activeTab) {
            activeTab--;
        } else if (position == activeTab && activeTab >= tabs.size()) {
            activeTab = tabs.size() - 1;
        }
    }

    @Override
    public int getItemCount() { return tabs.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ImageView thumb, close, privateIcon;
        final TextView title;

        VH(View v) {
            super(v);
            card = (MaterialCardView) v;
            thumb = v.findViewById(R.id.tab_thumb);
            title = v.findViewById(R.id.tab_grid_title);
            close = v.findViewById(R.id.tab_grid_close);
            privateIcon = v.findViewById(R.id.tab_grid_private_icon);
        }
    }
}
