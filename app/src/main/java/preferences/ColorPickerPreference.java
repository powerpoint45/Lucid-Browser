package preferences;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.os.Parcel;
import android.os.Parcelable;
import android.preference.DialogPreference;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.powerpoint45.lucidbrowser.Tools;
import com.powerpoint45.lucidbrowserpro.R;

import java.util.ArrayList;

import views.ColorPanelView;
import views.ColorPickerView;


public class ColorPickerPreference extends DialogPreference implements ColorPickerView.OnColorChangedListener{


	private ColorPickerView mColorPickerView;
	private ColorPanelView mOldColorView;
	private ColorPanelView				mNewColorView;
	private EditText					mHexField;

	private int							mColor;

	private boolean						alphaChannelVisible = false;
	private String						alphaChannelText = null;
	private boolean						showDialogTitle = false;
	private boolean						showPreviewSelectedColorInList = true;
	private int							colorPickerSliderColor = -1;
	private int							colorPickerBorderColor = -1;

	private int[] PRESET_COLORS;
	final int MAX_PRESETS =13;
	private ArrayList<Integer> presets;


	public ColorPickerPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
		init(attrs);
	}

	public ColorPickerPreference(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		init(attrs);

	}


	private void init(AttributeSet attrs) {
		Resources res = getContext().getResources();
		PRESET_COLORS = new int[]{res.getColor(R.color.card_light),res.getColor(R.color.card_light_text),res.getColor(R.color.def_url_ab_bg),res.getColor(R.color.def_url_txt)};

		TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.ColorPickerPreference);

		showDialogTitle = a.getBoolean(R.styleable.ColorPickerPreference_showDialogTitle, false);
		showPreviewSelectedColorInList = a.getBoolean(R.styleable.ColorPickerPreference_showSelectedColorInList, true);

		a.recycle();
		a = getContext().obtainStyledAttributes(attrs, R.styleable.ColorPickerView);

		alphaChannelVisible = a.getBoolean(R.styleable.ColorPickerView_alphaChannelVisible, true);
		alphaChannelText = a.getString(R.styleable.ColorPickerView_alphaChannelText);
		colorPickerSliderColor = a.getColor(R.styleable.ColorPickerView_colorPickerSliderColor, -1);
		colorPickerBorderColor = a.getColor(R.styleable.ColorPickerView_colorPickerBorderColor, -1);

		a.recycle();

		if(showPreviewSelectedColorInList) {
			setWidgetLayoutResource(R.layout.color_preference_preview_layout);
		}

		if(!showDialogTitle) {
			setDialogTitle(null);
		}

		setDialogLayoutResource(R.layout.dialog_color_picker);


		setPositiveButtonText(android.R.string.ok);
		setNegativeButtonText(android.R.string.cancel);

		setPersistent(true);
	}

	@Override
	protected Parcelable onSaveInstanceState() {
		final Parcelable superState = super.onSaveInstanceState();

		// Create instance of custom BaseSavedState
		final SavedState myState = new SavedState(superState);
		// Set the state's value with the class member that holds current setting value


		if(getDialog() != null && mColorPickerView != null) {
			myState.currentColor = mColorPickerView.getColor();
		}
		else {
			myState.currentColor = 0;
		}

		return myState;
	}

	@Override
	protected void onRestoreInstanceState(Parcelable state) {
		// Check whether we saved the state in onSaveInstanceState
		if (state == null || !state.getClass().equals(SavedState.class)) {
			// Didn't save the state, so call superclass
			super.onRestoreInstanceState(state);
			return;
		}

		// Cast state to custom BaseSavedState and pass to superclass
		SavedState myState = (SavedState) state;
		super.onRestoreInstanceState(myState.getSuperState());


		// Set this Preference's widget to reflect the restored state
		if(getDialog() != null && mColorPickerView != null) {
			Log.d("mColorPicker", "Restoring color!");
			mColorPickerView.setColor(myState.currentColor, true);
		}



	}

	@Override
	protected void onBindView(View view) {
		super.onBindView(view);

		ColorPanelView preview = (ColorPanelView) view.findViewById(R.id.preference_preview_color_panel);

		if(preview != null) {
			preview.setColor(mColor);
		}

	}

	private ArrayList<Integer> savedPallet;
	public void setupPresets(View layout){
		savedPallet = Tools.readIntArrayPrefs("colors", getContext());

		layout.findViewById(R.id.add_color).setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View view) {
				savedPallet.add(0,mNewColorView.getColor());
				if (savedPallet.size()>MAX_PRESETS)
					savedPallet.remove(savedPallet.size()-1);
				Tools.saveIntListPrefs("colors", getContext(), savedPallet);
				setupPresets(layout);
			}
		});

		int index = 0;
		int count = (((LinearLayout) layout.findViewById(R.id.presets2))).getChildCount();
		for (int c:PRESET_COLORS) {
			((ColorPanelView)(((LinearLayout) layout.findViewById(R.id.presets2)).getChildAt(count- index-1))).setColor(c);
			((ColorPanelView)(((LinearLayout) layout.findViewById(R.id.presets2)).getChildAt(count - index-1))).setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View view) {
					ColorPickerPreference.this.onColorChanged(((ColorPanelView)view).getColor());
				}
			});

			index++;
		}

		int pIndex = 0;
		for (int c:savedPallet) {
			ColorPanelView colorPanelView = null;

			if (pIndex<8) {
				colorPanelView = ((ColorPanelView) (((LinearLayout) layout.findViewById(R.id.presets)).getChildAt(pIndex + 1)));
			}else {
				Log.d("LLL","ID"+(pIndex-7));
				colorPanelView = ((ColorPanelView) (((LinearLayout) layout.findViewById(R.id.presets2)).getChildAt(pIndex-8)));
			}


			colorPanelView.setColor(c);
			colorPanelView.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View view) {
					ColorPickerPreference.this.onColorChanged(((ColorPanelView)view).getColor());
				}
			});

			pIndex++;
			if (pIndex>MAX_PRESETS)
				break;
		}
	}

	@Override
	protected void onBindDialogView(View layout) {
		super.onBindDialogView(layout);
		setupPresets(layout);

		boolean isLandscapeLayout = false;
		mColorPickerView = (ColorPickerView) layout.findViewById(R.id.color_picker_view);
		LinearLayout landscapeLayout = (LinearLayout) layout.findViewById(R.id.dialog_color_picker_extra_layout_landscape);

		if(landscapeLayout != null) {
			isLandscapeLayout = true;
		}

		mColorPickerView = (ColorPickerView) layout.findViewById(R.id.color_picker_view);
		mOldColorView = (ColorPanelView) layout.findViewById(R.id.color_panel_old);
		mNewColorView = (ColorPanelView) layout.findViewById(R.id.color_panel_new);
		mHexField = (EditText) layout.findViewById(R.id.color_hex_field);

		if(!isLandscapeLayout) {
			((LinearLayout) mOldColorView.getParent()).setPadding(Math
					.round(mColorPickerView.getDrawingOffset()), 0, Math
					.round(mColorPickerView.getDrawingOffset()), 0);

		}
		else {
			landscapeLayout.setPadding(0, 0, Math.round(mColorPickerView.getDrawingOffset()), 0);
		}

		mColorPickerView.setAlphaSliderVisible(alphaChannelVisible);
		mColorPickerView.setAlphaSliderText(alphaChannelText);
		mColorPickerView.setSliderTrackerColor(colorPickerSliderColor);

		if(colorPickerSliderColor != -1) {
			mColorPickerView.setSliderTrackerColor(colorPickerSliderColor);
		}

		if(colorPickerBorderColor != -1) {
			mColorPickerView.setBorderColor(colorPickerBorderColor);
		}


		mColorPickerView.setOnColorChangedListener(this);
		mHexField.addTextChangedListener(new TextWatcher(){

			@Override
			public void afterTextChanged(Editable s) {
				String input = mHexField.getText().toString();

				// Ignore everything other than AARRGGBB
				if (input.length()!=8){
					return;
				}

				try{
					int hexColor = Color.parseColor("#"+input);
					mColorPickerView.setColor(hexColor);
					mNewColorView.setColor(hexColor);
				} catch (IllegalArgumentException ignored){
				}

			}

			@Override
			public void beforeTextChanged(CharSequence s, int start, int count,
										  int after) {
				// Ignore
			}

			@Override
			public void onTextChanged(CharSequence s, int start, int before,
									  int count) {
				// Ignore

			}


		});

		//Log.d("mColorPicker", "setting initial color!");
		mOldColorView.setColor(mColor);
		mColorPickerView.setColor(mColor, true);
	}


	@Override
	protected void onDialogClosed(boolean positiveResult) {
		if(positiveResult) {
			mColor = mColorPickerView.getColor();
			persistInt(mColor);

			notifyChanged();

		}
	}

	@Override
	protected void onSetInitialValue(boolean restorePersistedValue, Object defaultValue) {
		if(restorePersistedValue) {
			mColor = getPersistedInt(0xFF000000);
			//Log.d("mColorPicker", "Load saved color: " + mColor);
		}
		else {
			mColor = (Integer)defaultValue;
			persistInt(mColor);
		}
	}

	@Override
	protected Object onGetDefaultValue(TypedArray a, int index) {
		return a.getInteger(index, 0xFF000000);
	}


	@SuppressLint("DefaultLocale")
	@Override
	public void onColorChanged(int newColor) {
		mNewColorView.setColor(newColor);
		String hex = Integer.toHexString(newColor);
		mHexField.setText(("00000000" + hex).substring(hex.length()).toUpperCase());
	}



	private static class SavedState extends BaseSavedState {
		// Member that holds the setting's value
		int currentColor;

		public SavedState(Parcelable superState) {
			super(superState);
		}

		public SavedState(Parcel source) {
			super(source);
			// Get the current preference's value
			currentColor = source.readInt();
		}

		@Override
		public void writeToParcel(Parcel dest, int flags) {
			super.writeToParcel(dest, flags);
			// Write the preference's value
			dest.writeInt(currentColor);
		}
	}


}