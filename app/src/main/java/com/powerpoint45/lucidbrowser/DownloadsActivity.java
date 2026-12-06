package com.powerpoint45.lucidbrowser;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.powerpoint45.lucidbrowser.R;

import java.util.ArrayList;
import java.util.List;

import database.AppDatabase;
import database.DownloadItem;

public class DownloadsActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    TextView emptyView;
    DownloadsAdapter adapter;
    List<DownloadItem> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(this);
        if (p.getBoolean("holodark", false))
            setTheme(R.style.BookmarksThemeDark);
        else
            setTheme(R.style.BookmarksThemeLight);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_downloads);

        int toolbarBg = Properties.appProp.actionBarColor;
        int textColor = Properties.appProp.primaryIntColor;

        findViewById(R.id.dl_status_pad).setBackgroundColor(toolbarBg);

        Toolbar toolbar = findViewById(R.id.dl_toolbar);
        toolbar.setBackgroundColor(toolbarBg);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            getWindow().setStatusBarColor(toolbarBg);
        }
        WindowInsetsControllerCompat insets =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insets.setAppearanceLightStatusBars(isLightColor(toolbarBg));

        toolbar.setTitleTextColor(textColor);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.downloads);
        }
        if (toolbar.getNavigationIcon() != null)
            toolbar.getNavigationIcon().setColorFilter(textColor, PorterDuff.Mode.SRC_IN);
        if (toolbar.getOverflowIcon() != null)
            toolbar.getOverflowIcon().setColorFilter(textColor, PorterDuff.Mode.SRC_IN);

        emptyView = findViewById(R.id.dl_empty);
        emptyView.setTextColor(ColorUtils.setAlphaComponent(textColor, 153));
        recyclerView = findViewById(R.id.dl_rv);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DownloadsAdapter();
        recyclerView.setAdapter(adapter);

        loadDownloads();
    }

    private static boolean isLightColor(int color) {
        double luminance = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color);
        return luminance > 140;
    }

    private void loadDownloads() {
        new Thread(() -> {
            List<DownloadItem> list = AppDatabase.getDb(getApplicationContext())
                    .downloadItemDao().getAll();
            runOnUiThread(() -> {
                items.clear();
                items.addAll(list);
                adapter.notifyDataSetChanged();
                emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
            });
        }).start();
    }

    private void openFile(DownloadItem item) {
        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) return;
        Uri uri = dm.getUriForDownloadedFile(item.downloadId);
        if (uri == null) {
            Toast.makeText(this, R.string.file_not_found, Toast.LENGTH_SHORT).show();
            return;
        }
        android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
        intent.setDataAndType(uri, item.mimeType.isEmpty() ? "*/*" : item.mimeType);
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(android.content.Intent.createChooser(intent, item.fileName));
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteItem(DownloadItem item, int position) {
        new Thread(() -> {
            AppDatabase.getDb(getApplicationContext()).downloadItemDao().delete(item);
            runOnUiThread(() -> {
                items.remove(position);
                adapter.notifyItemRemoved(position);
                adapter.notifyItemRangeChanged(position, items.size());
                if (items.isEmpty()) {
                    emptyView.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                }
            });
        }).start();
    }

    private void clearAll() {
         new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.clear_all_downloads_confirm)
                .setPositiveButton(android.R.string.yes, (d, w) -> new Thread(() -> {
                    AppDatabase.getDb(getApplicationContext()).downloadItemDao().deleteAll();
                    runOnUiThread(() -> {
                        items.clear();
                        adapter.notifyDataSetChanged();
                        emptyView.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    });
                }).start())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, R.string.clear_all).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        if (item.getItemId() == 1) { clearAll(); return true; }
        return super.onOptionsItemSelected(item);
    }

    // ── Adapter ──────────────────────────────────────────────────────────────

    class DownloadsAdapter extends RecyclerView.Adapter<DownloadsAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = getLayoutInflater().inflate(R.layout.item_download, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DownloadItem item = items.get(position);
            int textColor = Properties.appProp.primaryIntColor;
            h.name.setText(item.fileName);
            h.name.setTextColor(textColor);
            h.url.setText(extractDomain(item.url));
            h.url.setTextColor(ColorUtils.setAlphaComponent(textColor, 140));
            h.time.setText(item.time);
            h.time.setTextColor(ColorUtils.setAlphaComponent(textColor, 100));
            h.icon.setColorFilter(textColor, PorterDuff.Mode.SRC_IN);
            h.open.setColorFilter(textColor, PorterDuff.Mode.SRC_IN);
            h.delete.setColorFilter(ColorUtils.setAlphaComponent(textColor, 140), PorterDuff.Mode.SRC_IN);
            h.open.setOnClickListener(v -> openFile(item));
            h.delete.setOnClickListener(v -> deleteItem(item, h.getAdapterPosition()));
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView name, url, time;
            ImageView icon;
            ImageButton open, delete;
            VH(View v) {
                super(v);
                name   = v.findViewById(R.id.dl_item_name);
                url    = v.findViewById(R.id.dl_item_url);
                time   = v.findViewById(R.id.dl_item_time);
                icon   = v.findViewById(R.id.dl_item_icon);
                open   = v.findViewById(R.id.dl_item_open);
                delete = v.findViewById(R.id.dl_item_delete);
            }
        }
    }

    private static String extractDomain(String url) {
        try {
            Uri u = Uri.parse(url);
            String host = u.getHost();
            return host != null ? host : url;
        } catch (Exception e) {
            return url;
        }
    }
}
