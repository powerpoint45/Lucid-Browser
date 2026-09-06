package com.powerpoint45.lucidbrowser;

import android.graphics.PorterDuff;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.ImageView;
import android.widget.TextView;

import com.powerpoint45.lucidbrowserpro.R;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Vector;

import bookmarkModel.Bookmark;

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
		if (getItem(position).url != null
				|| (getItem(position).title.contains(".") && !getItem(position).title.contains(" ")))
			views.icon.setImageResource(R.drawable.ic_sidebar_bookmark);
		else
			views.icon.setImageResource(R.drawable.ic_sidebar_search_engine);

		views.icon.setColorFilter(0xFFE2F0F5, PorterDuff.Mode.SRC_IN);

		//set item title
		views.title.setText(getItem(position).title);
		views.title.setTextColor(0xFFE2F0F5);

		return convertView;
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
						if (BookmarksActivity.bookmarksMgr != null) {
							for (Bookmark b : BookmarksActivity.bookmarksMgr.root.getAllBookMarks()) {
								String dispName = b.getDisplayName();
								String bmUrl = b.getUrl();
								if ((dispName != null && dispName.toLowerCase().contains(constraint.toString().toLowerCase()))
										|| (bmUrl != null && bmUrl.replace("www", "").replace("http://", "").replace("https://", "")
										.contains(constraint.toString().toLowerCase()))) {
									suggestions.add(new Suggestion(b.getDisplayName(), b.getUrl()));
								}
							}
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

	@Override
	public String toString() {
		if (url!=null)
			return url;
		else
			return title;
	}

	String title;
	String url;
}