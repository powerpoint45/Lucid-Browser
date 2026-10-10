package com.powerpoint45.lucidbrowser;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;

import com.bumptech.glide.Glide;
import com.powerpoint45.lucidbrowser.R;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Vector;

import bookmarkModel.Bookmark;
import database.AppDatabase;
import database.HistoryItem;

public class BrowserBarAdapter extends ArrayAdapter<Suggestion> {
    private final List<Suggestion> suggestions;

    public BrowserBarAdapter(MainActivity context) {
        super(context, R.layout.browser_bar_suggestion_item, R.id.webTitle);
        this.suggestions =new Vector<>();
    }

    class ViewHolder {
		ImageView icon;
		TextView title;
	}

	@Override
	public View getView(int position, View convertView, ViewGroup parent) {
		// TODO Auto-generated method stub
		ViewHolder views;

		if (convertView== null) {
			views = new ViewHolder();
			LayoutInflater inflater = ((MainActivity) getContext()).getLayoutInflater();
			convertView = inflater.inflate(R.layout.browser_bar_suggestion_item, parent, false);
			views.title = (TextView) convertView.findViewById(R.id.webTitle);
			views.icon = ((ImageView) convertView.findViewById(R.id.webImage));
			convertView.setTag(views);
		}else {
			views = (ViewHolder)convertView.getTag();
		}

		convertView.setBackgroundColor(0xFF0F1830);

		//detect if item is a direct link or not
		if (getItem(position).url != null) {
			Suggestion suggestion = getItem(position);
			views.icon.setColorFilter(null);

			//show the actual site icon if we have one cached
			if (suggestion.favicon != null && !suggestion.favicon.isRecycled()) {
				Glide.with(getContext()).clear(views.icon);
				views.icon.setImageBitmap(suggestion.favicon);
			} else {
				//tinted bookmark glyph as placeholder, then fetch the site ico
				views.icon.setImageDrawable(tintedDrawable(R.drawable.ic_sidebar_bookmark));
				try {
					URL faviconSite = new URL(suggestion.url);
					String faviconUrl = faviconSite.getProtocol() + "://" + faviconSite.getHost() + "/favicon.ico";
					Glide.with(getContext()).asBitmap().load(faviconUrl).into(views.icon);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		} else {
			Glide.with(getContext()).clear(views.icon);
			views.icon.setImageResource(R.drawable.ic_sidebar_search_engine);
			views.icon.setColorFilter(0xFFE2F0F5, PorterDuff.Mode.SRC_IN);
		}

		//set item title
		views.title.setText(getItem(position).title);
		views.title.setTextColor(0xFFE2F0F5);

		return convertView;
	}

	private Drawable tintedDrawable(int res) {
		Drawable d = AppCompatResources.getDrawable(getContext(), res);
		if (d != null) {
			d = DrawableCompat.wrap(d).mutate();
			DrawableCompat.setTint(d, 0xFFE2F0F5);
		}
		return d;
	}

	private Bitmap cachedFavicon(String url) {
		try {
			URL site = new URL(url);
			String host = site.getHost();
			if (host == null || host.isEmpty()) return null;
			return BitmapFactory.decodeFile(getContext().getApplicationInfo().dataDir + "/icons/" + host);
		} catch (Exception e) {
			return null;
		}
	}


	@Override
	public Filter getFilter() {
		return nameFilter;
	}

	Filter nameFilter = new Filter() {

		@Override
		protected FilterResults performFiltering(CharSequence constraint) {
			if (constraint != null) {
				String responseString = null;
				suggestions.clear();
				if (!constraint.toString().equals(getContext().getResources().getString(R.string.urlbardefault))) {

					//add results from bookmarks_activity if constraint size is over 1
					if (constraint.length() > 1) {
						Set<String> seenURLs = new HashSet<>();
						if (BookmarksActivity.bookmarksMgr != null) {
							for (Bookmark b : BookmarksActivity.bookmarksMgr.root.getAllBookMarks()) {
								String dispName = b.getDisplayName();
								String bmUrl = b.getUrl();
								if (bmUrl != null) seenURLs.add(bmUrl);
								if ((dispName != null && dispName.toLowerCase().contains(constraint.toString().toLowerCase()))
										|| (bmUrl != null && bmUrl.replace("www", "").replace("http://", "").replace("https://", "")
										.contains(constraint.toString().toLowerCase()))) {
									suggestions.add(new Suggestion(b.getDisplayName(), b.getUrl(), b.getIconBitmap()));
								}
							}
						}

						//add matching urls from history (deduped, capped)
						try {
							String query = constraint.toString().toLowerCase();
							List<HistoryItem> allHistory = AppDatabase.getDb(getContext()).historyItemDao().getAll();
							int added = 0;
							for (HistoryItem h : allHistory) {
								if (h.url == null || h.url.isEmpty()) continue;
								if (!seenURLs.add(h.url)) continue;
								String hTitle = h.title == null ? "" : h.title;
								String hUrl = h.url.replace("www", "").replace("http://", "").replace("https://", "");
								if (hTitle.toLowerCase().contains(query) || hUrl.toLowerCase().contains(query)) {
									suggestions.add(new Suggestion(hTitle.isEmpty() ? h.url : hTitle, h.url,
											cachedFavicon(h.url)));
									if (++added >= 8) break;
								}
							}
						} catch (Exception e) {
							e.printStackTrace();
						}
					}


					URL obj = null;
					HttpURLConnection con = null;
					try {
						String url = String.format("https://www.google.com/complete/search?hl=%s&client=firefox&q=%s",
								Locale.getDefault().getCountry(),
								URLEncoder.encode(constraint.toString(), "UTF-8"));
						obj = new URL(url);
						con = (HttpURLConnection) obj.openConnection();


						int responseCode = con.getResponseCode();

						if (responseCode == HttpURLConnection.HTTP_OK) { //success
							BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8));
							String inputLine;
							StringBuilder response = new StringBuilder();

							while ((inputLine = in.readLine()) != null) {
								response.append(inputLine);
							}
							in.close();
							responseString = response.toString();
						}
					} catch (IOException e) {
						e.printStackTrace();
					}

					if (responseString != null) {
						try {
							JSONArray jArray = new JSONArray(responseString).getJSONArray(1);

							for (int i = 0; i < jArray.length(); i++) {
								suggestions.add(new Suggestion(jArray.getString(i), null));
							}

							FilterResults filterResults = new FilterResults();
							filterResults.values = suggestions;
							filterResults.count = suggestions.size();
							return filterResults;
						} catch (Exception e) {
							return null;
						}
					} else if (!suggestions.isEmpty()) {
						//offline / suggestions endpoint failed, still show bookmark & history matches
						FilterResults filterResults = new FilterResults();
						filterResults.values = suggestions;
						filterResults.count = suggestions.size();
						return filterResults;
					} else
						return null;
				} else {
					return null;
				}
			}
			return null;
		}

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
        	if (results!=null){
	            Vector<Suggestion> filteredList = (Vector<Suggestion>) ((Vector<Suggestion>) results.values).clone();
	            if(results != null && results.count > 0) {
	                clear();
	                for (Suggestion c : filteredList) {
						add(c);
	                }
	                notifyDataSetChanged();
	            }
        	}else{
        		clear();
        		notifyDataSetInvalidated();
        	}
        }
    };



}

class Suggestion{
	Suggestion(String title, String url){
		this.title = title;
		this.url =url;
	}

	Suggestion(String title, String url, Bitmap favicon){
		this.title = title;
		this.url = url;
		this.favicon = favicon;
	}

	@Override
	public String toString() {
		if (url!=null)
			return url;
		else
			return title;
	}

	String title;
	String url;
	Bitmap favicon;
}