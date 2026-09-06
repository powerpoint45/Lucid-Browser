package com.powerpoint45.lucidbrowser;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.powerpoint45.lucidbrowserpro.R;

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

        Toolbar toolbar = findViewById(R.id.dl_toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.downloads);

        emptyView = findViewById(R.id.dl_empty);
        recyclerView = findViewById(R.id.dl_rv);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DownloadsAdapter();
        recyclerView.setAdapter(adapter);

        loadDownloads();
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
            h.name.setText(item.fileName);
            h.url.setText(extractDomain(item.url));
            h.time.setText(item.time);
            h.open.setOnClickListener(v -> openFile(item));
            h.delete.setOnClickListener(v -> deleteItem(item, h.getAdapterPosition()));
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView name, url, time;
            ImageButton open, delete;
            VH(View v) {
                super(v);
                name   = v.findViewById(R.id.dl_item_name);
                url    = v.findViewById(R.id.dl_item_url);
                time   = v.findViewById(R.id.dl_item_time);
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
