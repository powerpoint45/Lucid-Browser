package com.powerpoint45.lucidbrowser;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


import com.powerpoint45.lucidbrowserpro.R;

import java.util.List;

import database.AppDatabase;
import database.ReadingListItem;

public class ReadingListActivity extends AppCompatActivity {
    RecyclerView recyclerView;
    TextView emptyView;
    List<ReadingListItem> readingList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(this);
        if (p.getBoolean("holodark", false))
            setTheme(R.style.BookmarksThemeDark);
        else
            setTheme(R.style.BookmarksThemeLight);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reading_list);

        recyclerView = findViewById(R.id.reading_rv);
        emptyView = findViewById(R.id.reading_empty);

        Toolbar tb = findViewById(R.id.r_toolbar);
        setSupportActionBar(tb);
        tb.setTitleTextColor(Color.WHITE);
        if (tb.getOverflowIcon() != null)
            tb.getOverflowIcon().setColorFilter(Color.WHITE, PorterDuff.Mode.MULTIPLY);
        tb.setTitle(R.string.reading_list);

        new Thread(() -> {
            readingList = AppDatabase.getDb(getApplicationContext()).readingListItemDao().getAll();
            runOnUiThread(() -> {
                recyclerView.setLayoutManager(new LinearLayoutManager(this));
                if (readingList.isEmpty()) {
                    emptyView.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    emptyView.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    recyclerView.setAdapter(new ReadingListAdapter());
                }
            });
        }).start();
    }

    private class ReadingListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reading_list, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ViewHolder vh = (ViewHolder) holder;
            ReadingListItem item = readingList.get(position);
            vh.title.setText(item.title);
            vh.url.setText(item.url);
            vh.time.setText(item.savedTime);

            vh.openBtn.setOnClickListener(v -> {
                Intent intent = new Intent(ReadingListActivity.this, MainActivity.class);
                intent.setAction("android.intent.action.VIEW");
                intent.setData(android.net.Uri.parse(item.url));
                startActivity(intent);
            });

            vh.deleteBtn.setOnClickListener(v -> {
                deleteItem(item, position);
            });
        }

        @Override
        public int getItemCount() {
            return readingList.size();
        }

        private void deleteItem(ReadingListItem item, int position) {
             new MaterialAlertDialogBuilder(ReadingListActivity.this)
                .setMessage(R.string.reading_list_remove_confirm)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    new Thread(() ->
                        AppDatabase.getDb(getApplicationContext()).readingListItemDao().delete(item)
                    ).start();
                    readingList.remove(position);
                    notifyItemRemoved(position);
                    if (readingList.isEmpty()) {
                        runOnUiThread(() -> {
                            emptyView.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        });
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView title;
            TextView url;
            TextView time;
            ImageView openBtn;
            ImageView deleteBtn;

            ViewHolder(View v) {
                super(v);
                title = v.findViewById(R.id.reading_item_title);
                url = v.findViewById(R.id.reading_item_url);
                time = v.findViewById(R.id.reading_item_time);
                openBtn = v.findViewById(R.id.reading_item_open);
                deleteBtn = v.findViewById(R.id.reading_item_delete);
            }
        }
    }
}
