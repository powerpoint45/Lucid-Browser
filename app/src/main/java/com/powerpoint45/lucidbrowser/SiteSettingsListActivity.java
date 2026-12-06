package com.powerpoint45.lucidbrowser;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.powerpoint45.lucidbrowser.R;

import java.util.ArrayList;
import java.util.List;

public class SiteSettingsListActivity extends AppCompatActivity {

    private SiteSettingsManager siteManager;
    private List<String> hosts;
    private SiteSettingsAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        boolean darkMode = MainActivity.prefs != null && MainActivity.prefs.getBoolean("holodark", false);
        setTheme(darkMode ? R.style.BookmarksThemeDark : R.style.BookmarksThemeLight);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_site_settings_list);

        // Apply user-selected theme colors
        int toolbarBg = Properties.appProp.actionBarColor;
        int textColor = Properties.appProp.primaryIntColor;
        View statusBarPad = findViewById(R.id.ss_status_pad);

        // Toolbar and status bar pad match user action bar color
        Toolbar toolbar = findViewById(R.id.ss_toolbar);
        toolbar.setBackgroundColor(toolbarBg);
        statusBarPad.setBackgroundColor(toolbarBg);
        getWindow().setStatusBarColor(toolbarBg);

        // Ensure title and overflow icon contrast with toolbar background
        toolbar.setTitleTextColor(textColor);
        if (toolbar.getOverflowIcon() != null)
            toolbar.getOverflowIcon().setColorFilter(textColor, PorterDuff.Mode.SRC_IN);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        if (toolbar.getNavigationIcon() != null)
            toolbar.getNavigationIcon().setColorFilter(textColor, PorterDuff.Mode.SRC_IN);

        siteManager = new SiteSettingsManager(this);
        hosts = siteManager.getAllHostsWithOverrides();

        RecyclerView recyclerView = findViewById(R.id.ss_rv);
        TextView emptyView = findViewById(R.id.ss_empty);
        emptyView.setTextColor(textColor);

        if (hosts.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));
            adapter = new SiteSettingsAdapter(hosts);
            recyclerView.setAdapter(adapter);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            hosts = siteManager.getAllHostsWithOverrides();
            if (hosts.isEmpty()) {
                findViewById(R.id.ss_rv).setVisibility(View.GONE);
                findViewById(R.id.ss_empty).setVisibility(View.VISIBLE);
            } else {
                findViewById(R.id.ss_rv).setVisibility(View.VISIBLE);
                findViewById(R.id.ss_empty).setVisibility(View.GONE);
                adapter.updateHosts(hosts);
            }
        }
    }

    private class SiteSettingsAdapter extends RecyclerView.Adapter<SiteSettingsAdapter.ViewHolder> {

        private List<String> currentHosts;

        SiteSettingsAdapter(List<String> hosts) {
            this.currentHosts = hosts;
        }

        void updateHosts(List<String> hosts) {
            this.currentHosts = hosts;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_site_settings, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String host = currentHosts.get(position);
            holder.hostText.setText(host);

            SiteSettingsManager.SiteSettings settings = siteManager.getSettings(host);
            List<String> overrides = new ArrayList<>();

            if (settings.isOverridden(settings.blockCookies))
                overrides.add(getString(R.string.site_override_block_cookies));
            if (settings.isOverridden(settings.blockImages))
                overrides.add(getString(R.string.site_override_block_images));
            if (settings.isOverridden(settings.blockJavaScript))
                overrides.add(getString(R.string.site_override_block_js));
            if (settings.isOverridden(settings.desktopMode))
                overrides.add(getString(R.string.site_override_desktop_mode));
            if (settings.isOverridden(settings.adBlockOverride))
                overrides.add(getString(R.string.site_override_ad_block));
            if (settings.isOverridden(settings.trackerBlockOverride))
                overrides.add(getString(R.string.site_override_tracker_block));
            if (settings.isOverridden(settings.readerMode))
                overrides.add(getString(R.string.site_override_reader_mode));
            if (settings.isOverridden(settings.darkModeOverride))
                overrides.add(getString(R.string.site_override_dark_mode));

            holder.overridesText.setText(String.join(", ", overrides));
            holder.deleteBtn.setColorFilter(Properties.appProp.primaryIntColor, PorterDuff.Mode.SRC_IN);

            holder.itemView.setOnClickListener(v -> {
                Intent result = new Intent();
                result.putExtra("selected_host", host);
                setResult(RESULT_OK, result);
                finish();
            });

            holder.deleteBtn.setOnClickListener(v -> {
                showDeleteConfirm(host, position);
            });
        }

        @Override
        public int getItemCount() {
            return currentHosts.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView hostText;
            TextView overridesText;
            ImageView deleteBtn;

            ViewHolder(View itemView) {
                super(itemView);
                hostText = itemView.findViewById(R.id.ss_item_host);
                overridesText = itemView.findViewById(R.id.ss_item_overrides);
                deleteBtn = itemView.findViewById(R.id.ss_item_delete);
            }
        }

        private void showDeleteConfirm(String host, int position) {
             new MaterialAlertDialogBuilder(SiteSettingsListActivity.this)
                .setTitle(R.string.site_settings_list_delete)
                .setMessage(String.format(getString(R.string.site_settings_list_delete_confirm), host))
                .setPositiveButton(R.string.site_settings_list_delete, (d, w) -> {
                    siteManager.resetSettings(host);
                    currentHosts.remove(position);
                    notifyItemRemoved(position);
                    if (currentHosts.isEmpty()) {
                        findViewById(R.id.ss_rv).setVisibility(View.GONE);
                        findViewById(R.id.ss_empty).setVisibility(View.VISIBLE);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        }
    }
}
