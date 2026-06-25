package com.powerpoint45.lucidbrowser;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.powerpoint45.lucidbrowserpro.R;

public class SettingsHomeFragment extends Fragment {

    interface OnSectionSelectedListener {
        void onSectionSelected(String prefRootKey, String title);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        OnSectionSelectedListener listener = (OnSectionSelectedListener) requireActivity();

        view.findViewById(R.id.card_app).setOnClickListener(v ->
            listener.onSectionSelected("mainsettings", getString(R.string.mainsettingstitle)));

        view.findViewById(R.id.card_colortheme).setOnClickListener(v ->
            listener.onSectionSelected("colortheme_settings", getString(R.string.colortheme_settings_title)));

        view.findViewById(R.id.card_browser).setOnClickListener(v ->
            listener.onSectionSelected("websettingstitle", getString(R.string.websettingstitle)));

        view.findViewById(R.id.card_urlbar).setOnClickListener(v ->
            listener.onSectionSelected("searchbar_settings", getString(R.string.searchbar_settings)));

        view.findViewById(R.id.card_sidebar).setOnClickListener(v ->
            listener.onSectionSelected("sidebarsettings", getString(R.string.sidebarsettingstitle)));

        view.findViewById(R.id.card_adblock).setOnClickListener(v ->
            listener.onSectionSelected("adblock_settings", getString(R.string.adblock_settings)));

        view.findViewById(R.id.card_bookmarks).setOnClickListener(v ->
            listener.onSectionSelected("browsersettings_tools", getString(R.string.bookmark_settings)));

        view.findViewById(R.id.card_advanced).setOnClickListener(v ->
            listener.onSectionSelected("advancedsettings", getString(R.string.advancedsettingstitle)));
    }
}
