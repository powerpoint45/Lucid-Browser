package com.powerpoint45.lucidbrowser;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.PorterDuff.Mode;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.powerpoint45.lucidbrowser.R;

import java.net.URL;

import views.CustomWebView;

public class BrowserImageAdapter extends BaseAdapter{

	MainActivity activity;
	private int cachedCount;

	public BrowserImageAdapter(MainActivity c) {
		activity = c;
		cachedCount = (c.webWindows != null ? c.webWindows.size() : 0) + 1;
    }

	@Override
	public int getCount() {
		return cachedCount;
	}

	@Override
	public Object getItem(int arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public long getItemId(int arg0) {
		// TODO Auto-generated method stub
		return 0;
	}

	
	static class ViewHolder {
		  TextView tabStatus;
		  ImageView tabIcon;
		  ImageView  closeButton;
		}

	@Override
	public void notifyDataSetChanged() {
		cachedCount = activity.webWindows.size() + 1;
		super.notifyDataSetChanged();
		activity.refreshTabs();
		SetupLayouts.updateSidebarTabCount(activity);
	}

	@Override
	public View getView(int pos, View convertView, ViewGroup arg2) {
		ViewHolder viewHolder;


		if (convertView == null){
			
        	convertView = MainActivity.inflater.inflate(R.layout.browser_item, null);
        	
        	viewHolder = new ViewHolder();
            viewHolder.tabStatus = (TextView)convertView.findViewById(R.id.tab_text);
            viewHolder.tabIcon = (ImageView)convertView.findViewById(R.id.tab_icon);
            viewHolder.closeButton = (ImageView)convertView.findViewById(R.id.close_tab_button);
            convertView.setTag(viewHolder);
        }
		else
            viewHolder = (ViewHolder) convertView.getTag();

		if (Properties.sidebarProp.theme.compareTo("w")==0){
			viewHolder.tabIcon.setImageResource(R.drawable.ic_new_window_holo_light);
			viewHolder.tabStatus.setTextColor(Color.BLACK);
			viewHolder.closeButton.setColorFilter(Color.BLACK, Mode.MULTIPLY);
		}else if (Properties.sidebarProp.theme.compareTo("b")==0){
			viewHolder.tabIcon.setImageResource(R.drawable.ic_new_window_holo_dark);
			viewHolder.tabStatus.setTextColor(Color.WHITE);
			viewHolder.closeButton.setColorFilter(Color.WHITE, Mode.MULTIPLY);
		}else if (Properties.sidebarProp.theme.compareTo("c")==0){
			int sidetextcolor = Properties.sidebarProp.sideBarTextColor;
			viewHolder.tabStatus.setTextColor(sidetextcolor);
			viewHolder.closeButton.setColorFilter(sidetextcolor, Mode.MULTIPLY);
			Drawable newTab = viewHolder.tabIcon.getResources().getDrawable(R.drawable.ic_new_window_holo_dark);
			viewHolder.tabIcon.setImageDrawable(newTab);
			viewHolder.tabIcon.setColorFilter(sidetextcolor, Mode.MULTIPLY);
		}


		viewHolder.closeButton.setTag(pos);
		if (pos >= activity.webWindows.size()){
			viewHolder.tabIcon.setVisibility(View.VISIBLE);
			viewHolder.tabStatus.setText(R.string.new_window);
			viewHolder.closeButton.setVisibility(View.GONE);

			// Circle container around the + icon
			int sizePx = Math.round(36 * activity.getResources().getDisplayMetrics().density);
			ViewGroup.LayoutParams lp = viewHolder.tabIcon.getLayoutParams();
			lp.width = sizePx;
			lp.height = sizePx;
			viewHolder.tabIcon.setLayoutParams(lp);
			viewHolder.tabIcon.setBackgroundResource(R.drawable.new_tab_btn_bg);
			GradientDrawable circleBg = (GradientDrawable) viewHolder.tabIcon.getBackground().mutate();
			int ntTextColor, ntBgColor;
			if ("w".equals(Properties.sidebarProp.theme)) {
				ntTextColor = Color.BLACK;
				ntBgColor   = Color.argb(254, 255, 255, 255);
			} else if ("c".equals(Properties.sidebarProp.theme)) {
				ntTextColor = Properties.sidebarProp.sideBarTextColor;
				ntBgColor   = Properties.sidebarProp.sideBarColor;
			} else {
				ntTextColor = Color.WHITE;
				ntBgColor   = Color.argb(254, 17, 17, 17);
			}
			circleBg.setColor(ntBgColor);
			int strokePx = Math.round(1.5f * activity.getResources().getDisplayMetrics().density);
			circleBg.setStroke(strokePx, ntTextColor);
			int pad = Math.round(12 * activity.getResources().getDisplayMetrics().density);
			viewHolder.tabIcon.setPadding(pad, pad, pad, pad);
			viewHolder.tabIcon.setColorFilter(ntTextColor, Mode.SRC_IN);
		}
		else{
			// Restore to normal tab row dimensions
			int sizePx = Math.round(20 * activity.getResources().getDisplayMetrics().density);
			ViewGroup.LayoutParams lp = viewHolder.tabIcon.getLayoutParams();
			lp.width = sizePx;
			lp.height = sizePx;
			viewHolder.tabIcon.setLayoutParams(lp);
			viewHolder.tabIcon.setBackground(null);
			viewHolder.tabIcon.setPadding(0, 0, 0, 0);
			viewHolder.tabIcon.clearColorFilter();
			CustomWebView WV = activity.webWindows.get(pos);
			if (activity.isPrivateMode) {
				viewHolder.tabIcon.setVisibility(View.VISIBLE);
				viewHolder.tabIcon.setImageResource(R.drawable.ic_private_tab);
				viewHolder.tabIcon.setColorFilter(android.graphics.Color.argb(255, 150, 100, 210), Mode.SRC_IN);
			} else {
				// Show favicon for normal sidebar tabs
				Bitmap favicon = WV.getFavicon();
				String url = WV.getUrl();
				if (favicon == null && url != null) {
					try {
						favicon = BitmapFactory.decodeFile(activity.getApplicationInfo().dataDir + "/icons/" + new URL(url).getHost());
					} catch (Exception ignored) {}
				}
				if (favicon != null && !favicon.isRecycled()) {
					viewHolder.tabIcon.setImageBitmap(favicon);
					viewHolder.tabIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
				} else {
					viewHolder.tabIcon.setImageResource(R.drawable.ic_browser);
					viewHolder.tabIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
				}
				viewHolder.tabIcon.setVisibility(View.VISIBLE);
			}
			viewHolder.closeButton.setVisibility(View.VISIBLE);

			if (WV.getUrl()!=null && WV.getUrl().startsWith("file:///android_asset/"))
				viewHolder.tabStatus.setText(activity.getResources().getString(R.string.home));
			else if ((WV.getTitle()!=null && (WV.getTitle().equals("ehome.html")
					|| WV.getTitle().equals("home.html")))
					&&(WV.getUrl()!=null && !WV.getUrl().startsWith("file:///android_asset/")))
				//title points to asset home but url is something else
				viewHolder.tabStatus.setText(WV.getUrl());
			else if (WV.getUrl()!=null && WV.getTitle()!=null)
				viewHolder.tabStatus.setText(WV.getTitle());
			else if (WV.getUrl()!=null && WV.getProgress()!=100)
				viewHolder.tabStatus.setText(WV.getUrl());
			else
				viewHolder.tabStatus.setText("...");

			if (viewHolder.tabStatus.getText().toString().isEmpty())
				viewHolder.tabStatus.setText("...");
			
			viewHolder.closeButton.setVisibility(View.VISIBLE);
			
			if (pos == activity.getTabNumber())
				viewHolder.tabStatus.setTypeface(null, Typeface.BOLD);
			else
				viewHolder.tabStatus.setTypeface(null, Typeface.NORMAL);
		}
		
		//convertView.findViewById(R.id.browser_div).setAlpha(.8f);
		
		return convertView;
	}
	
	

}
