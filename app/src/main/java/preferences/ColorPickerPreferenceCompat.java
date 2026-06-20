package preferences;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceViewHolder;

import com.powerpoint45.lucidbrowserpro.R;

import views.ColorPanelView;

public class ColorPickerPreferenceCompat extends DialogPreference {

    private int mColor = 0xFF000000;

    public ColorPickerPreferenceCompat(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ColorPickerPreferenceCompat(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public ColorPickerPreferenceCompat(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private void init() {
        setWidgetLayoutResource(R.layout.color_preference_preview_layout);
        setDialogLayoutResource(R.layout.dialog_color_picker);
        setPositiveButtonText(android.R.string.ok);
        setNegativeButtonText(android.R.string.cancel);
        setDialogTitle(null);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        ColorPanelView preview = (ColorPanelView) holder.itemView.findViewById(R.id.preference_preview_color_panel);
        if (preview != null) {
            preview.setColor(mColor);
        }
    }

    public int getColor() {
        return mColor;
    }

    public void setColor(int color) {
        mColor = color;
        persistInt(color);
        notifyChanged();
    }

    @Override
    protected Object onGetDefaultValue(TypedArray a, int index) {
        return a.getInteger(index, 0xFF000000);
    }

    @Override
    protected void onSetInitialValue(Object defaultValue) {
        mColor = getPersistedInt(defaultValue instanceof Integer ? (Integer) defaultValue : 0xFF000000);
    }
}
