package com.powerpoint45.lucidbrowser;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import com.powerpoint45.lucidbrowserpro.R;

public class SettingsActivity extends AppCompatActivity
        implements PreferenceFragmentCompat.OnPreferenceStartScreenCallback,
                   SettingsHomeFragment.OnSectionSelectedListener {

    boolean killBrowser = false;
    boolean initWebViewsOnFinish = false;

    private Toolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (prefs.getBoolean("holodark", false))
            setTheme(R.style.SettingsActivityDark);
        else
            setTheme(R.style.SettingsActivityLight);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        toolbar = findViewById(R.id.settings_toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.menu_settings);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new SettingsHomeFragment(), "home")
                    .commit();
        }
    }

    // ── Card tap from home screen ────────────────────────────────────────────

    @Override
    public void onSectionSelected(String prefRootKey, String title) {
        SettingsFragment fragment = new SettingsFragment();
        Bundle args = new Bundle();
        args.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, prefRootKey);
        fragment.setArguments(args);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings_container, fragment)
                .addToBackStack(title)
                .commit();

        getSupportActionBar().setTitle(title);
    }

    // ── Nested PreferenceScreen navigation (e.g. "Remove Browsing Traces") ──

    @Override
    public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen pref) {
        SettingsFragment fragment = new SettingsFragment();
        Bundle args = new Bundle();
        args.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, pref.getKey());
        fragment.setArguments(args);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings_container, fragment)
                .addToBackStack(pref.getTitle() != null ? pref.getTitle().toString() : pref.getKey())
                .commit();

        getSupportActionBar().setTitle(pref.getTitle());
        return true;
    }

    // ── Back navigation ───────────────────────────────────────────────────────

    @Override
    public void onBackPressed() {
        int count = getSupportFragmentManager().getBackStackEntryCount();
        if (count > 0) {
            getSupportFragmentManager().popBackStack();
            if (count == 1) {
                getSupportActionBar().setTitle(R.string.menu_settings);
            } else {
                String name = getSupportFragmentManager()
                        .getBackStackEntryAt(count - 2).getName();
                getSupportActionBar().setTitle(name != null ? name : getString(R.string.menu_settings));
            }
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void finish() {
        Intent i = new Intent();
        i.putExtra("restart", killBrowser);
        i.putExtra("initBrowser", initWebViewsOnFinish && !killBrowser);
        setResult(RESULT_OK, i);
        super.finish();
    }
}
