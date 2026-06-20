package preferences;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.preference.PreferenceDialogFragmentCompat;

import com.powerpoint45.lucidbrowser.Tools;
import com.powerpoint45.lucidbrowserpro.R;

import java.util.ArrayList;

import views.ColorPanelView;
import views.ColorPickerView;

public class ColorPickerDialogFragmentCompat extends PreferenceDialogFragmentCompat
        implements ColorPickerView.OnColorChangedListener {

    private static final int MAX_PRESETS = 13;

    private ColorPickerView mColorPickerView;
    private ColorPanelView mNewColorView;
    private EditText mHexField;
    private ArrayList<Integer> savedPallet;
    private int[] presetColors;

    public static ColorPickerDialogFragmentCompat newInstance(String key) {
        ColorPickerDialogFragmentCompat f = new ColorPickerDialogFragmentCompat();
        Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        f.setArguments(b);
        return f;
    }

    private ColorPickerPreferenceCompat getColorPreference() {
        return (ColorPickerPreferenceCompat) getPreference();
    }

    @Override
    protected void onBindDialogView(View layout) {
        super.onBindDialogView(layout);

        presetColors = new int[]{
            layout.getContext().getResources().getColor(R.color.card_light),
            layout.getContext().getResources().getColor(R.color.card_light_text),
            layout.getContext().getResources().getColor(R.color.def_url_ab_bg),
            layout.getContext().getResources().getColor(R.color.def_url_txt)
        };

        int initialColor = getColorPreference().getColor();

        mColorPickerView = layout.findViewById(R.id.color_picker_view);
        ColorPanelView oldColorView = layout.findViewById(R.id.color_panel_old);
        mNewColorView = layout.findViewById(R.id.color_panel_new);
        mHexField = layout.findViewById(R.id.color_hex_field);

        LinearLayout landscapeLayout = layout.findViewById(R.id.dialog_color_picker_extra_layout_landscape);
        if (landscapeLayout == null) {
            ((LinearLayout) oldColorView.getParent()).setPadding(
                    Math.round(mColorPickerView.getDrawingOffset()), 0,
                    Math.round(mColorPickerView.getDrawingOffset()), 0);
        } else {
            landscapeLayout.setPadding(0, 0, Math.round(mColorPickerView.getDrawingOffset()), 0);
        }

        mColorPickerView.setAlphaSliderVisible(true);
        mColorPickerView.setOnColorChangedListener(this);

        mHexField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}

            @Override
            public void afterTextChanged(Editable s) {
                String input = mHexField.getText().toString();
                if (input.length() != 8) return;
                try {
                    int hexColor = Color.parseColor("#" + input);
                    mColorPickerView.setColor(hexColor);
                    mNewColorView.setColor(hexColor);
                } catch (IllegalArgumentException ignored) {}
            }
        });

        oldColorView.setColor(initialColor);
        mColorPickerView.setColor(initialColor, true);
        mNewColorView.setColor(initialColor);

        setupPresets(layout);
    }

    private void setupPresets(View layout) {
        savedPallet = Tools.readIntArrayPrefs("colors", layout.getContext());

        layout.findViewById(R.id.add_color).setOnClickListener(v -> {
            savedPallet.add(0, mNewColorView.getColor());
            if (savedPallet.size() > MAX_PRESETS)
                savedPallet.remove(savedPallet.size() - 1);
            Tools.saveIntListPrefs("colors", layout.getContext(), savedPallet);
            setupPresets(layout);
        });

        LinearLayout presets2 = layout.findViewById(R.id.presets2);
        int count = presets2.getChildCount();
        for (int i = 0; i < presetColors.length; i++) {
            ColorPanelView cpv = (ColorPanelView) presets2.getChildAt(count - i - 1);
            cpv.setColor(presetColors[i]);
            cpv.setOnClickListener(v -> onColorChanged(((ColorPanelView) v).getColor()));
        }

        LinearLayout presets = layout.findViewById(R.id.presets);
        for (int i = 0; i < savedPallet.size() && i <= MAX_PRESETS; i++) {
            ColorPanelView cpv;
            if (i < 8) {
                cpv = (ColorPanelView) presets.getChildAt(i + 1);
            } else {
                cpv = (ColorPanelView) presets2.getChildAt(i - 8);
            }
            cpv.setColor(savedPallet.get(i));
            cpv.setOnClickListener(v -> onColorChanged(((ColorPanelView) v).getColor()));
        }
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (positiveResult && mColorPickerView != null) {
            int newColor = mColorPickerView.getColor();
            ColorPickerPreferenceCompat pref = getColorPreference();
            if (pref.callChangeListener(newColor)) {
                pref.setColor(newColor);
            }
        }
    }

    @SuppressLint("DefaultLocale")
    @Override
    public void onColorChanged(int newColor) {
        if (mNewColorView != null) mNewColorView.setColor(newColor);
        if (mColorPickerView != null) mColorPickerView.setColor(newColor);
        if (mHexField != null) {
            String hex = Integer.toHexString(newColor);
            mHexField.setText(("00000000" + hex).substring(hex.length()).toUpperCase());
        }
    }
}
