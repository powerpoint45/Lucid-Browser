package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;

import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewConfiguration;
import android.webkit.MimeTypeMap;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.app.ActivityOptionsCompat;

import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.StringTokenizer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import views.CustomWebView;

public abstract class Tools {

	public static String getTime(){
		SimpleDateFormat sdf = new SimpleDateFormat ("yyyyMMddHHmmss", Locale.US);
		Date today = Calendar.getInstance().getTime();
		return sdf.format(today);
	}

	public static ArrayList<Integer> readIntArrayPrefs(String name, Context activity)
	{
		SharedPreferences prefs = activity.getSharedPreferences("colors",Context.MODE_PRIVATE);
		String s = prefs.getString(name, "");
		StringTokenizer st = new StringTokenizer(s, ",");
		ArrayList<Integer> result = new ArrayList<Integer>();
		while (st.hasMoreTokens()) {
			result.add(Integer.parseInt(st.nextToken()));
		}
		return result;
	}

	public static void saveIntListPrefs(String name, Context activity, List<Integer> list)
	{
		String s = "";
		for (Integer i : list) {
			s += i + ",";
		}

		SharedPreferences.Editor editor = activity.getSharedPreferences("colors",Context.MODE_PRIVATE).edit();
		editor.putString(name, s);
		editor.commit();
	}

	public static long getDateLong(String date){
		SimpleDateFormat sdf = new SimpleDateFormat ("yyyyMMddHHmmss",Locale.US);
		//sdf.setTimeZone(TimeZone.getTimeZone(Properties.SERVER_ZONE));
		Date theDate = null;

		try {
			theDate = sdf.parse(date);
			return theDate.getTime();
		} catch (ParseException e) {
			e.printStackTrace();
		}
		return 0;
	}


	public static String fixURL(String q){
		if (q == null) return Properties.webpageProp.assetHomePage;
		while (q.endsWith(" "))
			q= q.substring(0, q.length()-1);
		if (q.contains(".") && !q.contains(" ")){
			if (q.startsWith("http://")||q.startsWith("https://"))
				return q;
			else if (q.startsWith("www."))
				return "http://"+q;
			else if (q.startsWith("file:"))
				return q;
			else
				return "http://"+q;
		}
		else if (q.startsWith("about:home"))
			return Properties.webpageProp.assetHomePage;
		else if (q.startsWith("about:")||q.startsWith("file:"))
			return q;
		else
			return Properties.webpageProp.engine+q.replace(" ", "%20").replace("+", "%2B").replace("&","%26");
	}

	public static String extractHost(String url) {
		if (url == null) return null;
		try {
			url = url.split("#")[0].split("\\?")[0];
			String withoutScheme = url;
			if (url.startsWith("http://")) withoutScheme = url.substring(7);
			else if (url.startsWith("https://")) withoutScheme = url.substring(8);
			else return null;
			int slashIdx = withoutScheme.indexOf('/');
			if (slashIdx > 0) withoutScheme = withoutScheme.substring(0, slashIdx);
			int colonIdx = withoutScheme.indexOf(':');
			if (colonIdx > 0) withoutScheme = withoutScheme.substring(0, colonIdx);
			if (withoutScheme.startsWith("www.")) withoutScheme = withoutScheme.substring(4);
			return withoutScheme;
		} catch (Exception e) {
			return null;
		}
	}
	
	public static String getFileNameFromHeader(String header){
		int pos = 0;
		
		String fileName = null;
		
        if ((pos = header.toLowerCase().lastIndexOf("filename=")) >= 0) {
            fileName = header.substring(pos + 9);
            pos = fileName.lastIndexOf(";");
 
            if (pos > 0) {
                fileName = fileName.substring(0, pos - 1);
            } 
        } 
        if (fileName!=null)
        	fileName=fileName.replaceAll("\"", "");
        
        return fileName;
	}
	
public static class DownloadAsyncTask {
	    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

	    private String urlToDownload;
	    private String fileName;
	    String header;
	    String mimetype;
	    String userAgent;
		final MainActivity activity;

	    public DownloadAsyncTask(String url, MainActivity activity) {
			this.activity = activity;
	    	urlToDownload = url;
	    	userAgent = activity.webWindows.get(activity.getTabNumber()).getSettings().getUserAgentString();
	    }

		public void execute(String... params) {
			executor.execute(() -> {
				boolean result = doInBackground();
				onPostExecute(result);
			});
		}

		private boolean doInBackground() {
			mimetype = Tools.getMimeType(urlToDownload);
			Log.d("browser", "mime:"+mimetype);
			URL actualURL = null;

			try {
				Log.d("browser", "url:"+urlToDownload);
				actualURL = new URL(urlToDownload);
			} catch (MalformedURLException e1) {
				e1.printStackTrace();
			}
			if (actualURL!=null)
				fileName = Tools.getFileName(actualURL);
			Log.d("browser", "fileName:"+fileName);
	        if (actualURL!=null){

				HttpURLConnection con;
				try {
					con = (HttpURLConnection) actualURL.openConnection();
					header = con.getHeaderField("Content-Disposition");
					if (mimetype != null){
						mimetype = con.getContentType();
					}
					Log.d("browser", "contype"+mimetype);
					Log.d("browser", "head:"+header);
				} catch (Exception e) {
					e.printStackTrace();
				}

				if (fileName == null || fileName.equals("")){
					if (header!=null && header.contains("filename=")){
						fileName = header.split("=")[1];
						fileName= fileName.replace("\"", "");
						Log.d("browser", "base:"+fileName);
					}else{
						if (mimetype!=null){
							int slashPos = mimetype.indexOf("/");
							if (slashPos >= 0 && slashPos < mimetype.length() - 1) {
								String extention = mimetype.substring(slashPos + 1);
								fileName = "untitled."+extention;
								Log.d("browser", "newfname:"+fileName);
							} else {
								fileName = "untitled.png";
							}
						} else {
							fileName = "untitled.png";
						}
					}
				}

				if (mimetype == null){
					if(fileName.lastIndexOf(".") != -1) {
					    String ext = fileName.substring(fileName.lastIndexOf(".")+1);
					    MimeTypeMap mime = MimeTypeMap.getSingleton();
					    mimetype = mime.getMimeTypeFromExtension(ext);
					}
				}
				Log.d("browser", "mime:"+mimetype);
				return true;

	        }
			return false;
		}

		private void onPostExecute(boolean download) {
			if (download)
				CustomWebView.onDownloadStartNoStream(activity, urlToDownload, userAgent, header, mimetype, fileName, false);
		}
	}
	
	public static String getFileName(URL extUrl) {
		//URL: "http://photosaaaaa.net/photos-ak-snc1/v315/224/13/659629384/s659629384_752969_4472.jpg" 
		String filename = "";
		//PATH: /photos-ak-snc1/v315/224/13/659629384/s659629384_752969_4472.jpg 
		String path = extUrl.getPath();
		//Checks for both forward and/or backslash  
		//NOTE:**While backslashes are not supported in URL's  
		//most browsers will autoreplace them with forward slashes 
		//So technically if you're parsing an html page you could run into  
		//a backslash , so i'm accounting for them here; 
		String[] pathContents = path.split("[\\\\/]");
		if(pathContents != null){
			int pathContentsLength = pathContents.length;
			System.out.println("Path Contents Length: " + pathContentsLength);
			for (int i = 0; i < pathContents.length; i++) {
				System.out.println("Path " + i + ": " + pathContents[i]);
			} 
			//lastPart: s659629384_752969_4472.jpg 
			String lastPart = pathContents[pathContentsLength-1];
			String[] lastPartContents = lastPart.split("\\.");
			if(lastPartContents != null && lastPartContents.length > 1){
				int lastPartContentLength = lastPartContents.length;
				System.out.println("Last Part Length: " + lastPartContentLength);
				//filenames can contain . , so we assume everything before 
				//the last . is the name, everything after the last . is the  
				//extension 
				String name = "";
				for (int i = 0; i < lastPartContentLength; i++) {
					System.out.println("Last Part " + i + ": "+ lastPartContents[i]);
					if(i < (lastPartContents.length -1)){
						name += lastPartContents[i] ;
						if(i < (lastPartContentLength -2)){
							name += ".";
						} 
					} 
				} 
				String extension = lastPartContents[lastPartContentLength -1];
				filename = name + "." +extension;
				System.out.println("Name: " + name);
				System.out.println("Extension: " + extension);
				System.out.println("Filename: " + filename);
			} 
		} 
		return filename;
	} 
	
	public static void toastString(String s, Context c){
		Toast.makeText(c, s, Toast.LENGTH_LONG).show();
	}
	
	public static void toastString(int rid, Context c){
		String s = c.getResources().getString(rid);
		Toast.makeText(c,s, Toast.LENGTH_LONG).show();
	}
	
	public static boolean isDownloadManagerAvailable(Context context) {
	    try {
	        Intent intent = new Intent(Intent.ACTION_MAIN);
	        intent.addCategory(Intent.CATEGORY_LAUNCHER);
	        intent.setClassName("com.android.providers.downloads.ui", "com.android.providers.downloads.ui.DownloadList");
	        List<ResolveInfo> list = context.getPackageManager().queryIntentActivities(intent,
	                PackageManager.MATCH_DEFAULT_ONLY);
	        return list.size() > 0;
	    } catch (Exception e) {
	        return false;
	    }
	}
	

	public static String getMimeType(String url) {
	    String type = null;
	    String extension = MimeTypeMap.getFileExtensionFromUrl(url);
	    if (extension != null) {
	        type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
	    } 
	    return type;
	}


	@SuppressLint("NewApi")
	   public static boolean hasSoftNavigation(Context context)
	   {
		   if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH){
		        return !ViewConfiguration.get(context).hasPermanentMenuKey();
		    }
		    return true;
	   }
	public static int getStatusBarHeight(Resources res) {
        int result = 0;
        int resourceId = res.getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            result = res.getDimensionPixelSize(resourceId);
        } 
        return result;
  } 
  public static int getNavBarHeight(Resources res){
	   int resourceId = res.getIdentifier("navigation_bar_height", "dimen", "android");
	   if (resourceId > 0) {
	       return res.getDimensionPixelSize(resourceId);
	   }
	   return 0;
  }
  
  public static float pxToDp(Context context, float px) {
      if (context == null) {
          return -1;
      }
      return px / context.getResources().getDisplayMetrics().density;
  }
  
  public static int getStatusMargine(Context context){
	  int margine =0;
		int id = context.getResources().getIdentifier("config_enableTranslucentDecor", "bool", "android");
		if (Properties.appProp.transparentNav || Properties.appProp.TransparentStatus){
			if (id != 0) {
		        if (Properties.appProp.fullscreen && Properties.appProp.transparentNav){
		        	//do nothing
		        }else if (Properties.appProp.fullscreen){
		        	margine=((MainActivity)context).toolbar.getHeight();
		        }else if (Properties.appProp.transparentNav){
		        	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
		        		margine=((MainActivity)context).toolbar.getHeight();
		        	else
		        		margine=((MainActivity)context).toolbar.getHeight()+Tools.getStatusBarHeight(context.getResources());
		        }else{
		        	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
		        		margine=((MainActivity)context).toolbar.getHeight();
		        	else
		        		margine=((MainActivity)context).toolbar.getHeight()+Tools.getStatusBarHeight(context.getResources());
		        }

		        if (Properties.appProp.fullscreen){
		        	margine=((MainActivity)context).toolbar.getHeight();;
		        }
		    }else
		    	margine = ((MainActivity)context).toolbar.getHeight();;
		}else
			margine = ((MainActivity)context).toolbar.getHeight();;
		
		return margine;
	}

	public static int getStatusSize(Activity activity) {
		int result = 0;

		// Check if the app has properties for transparency and fullscreen
		boolean isTransparentNav = Properties.appProp.transparentNav;
		boolean isTransparentStatus = Properties.appProp.TransparentStatus;
		boolean isFullscreen = Properties.appProp.fullscreen;

		// Check API level and apply different logic accordingly
		if (Build.VERSION.SDK_INT > Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			//Log.d("LL", "getStatusSize new");
			// Newer Android versions
			int resourceId = activity.getResources().getIdentifier("status_bar_height", "dimen", "android");
			if (resourceId > 0) {
				result = activity.getResources().getDimensionPixelSize(resourceId);
			}
		} else {
			//Log.d("LL", "getStatusSize old");
			// Android 11 and earlier
			int id = activity.getResources().getIdentifier("config_enableTranslucentDecor", "bool", "android");
			if (isTransparentNav || isTransparentStatus) {
				if (id != 0) {
					if (isFullscreen && isTransparentNav) {
						// Do nothing, keep result as 0
					} else if (isFullscreen) {
						result = 0;
					} else if (isTransparentNav) {
						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
							result = 0;
						} else {
							result = Tools.getStatusBarHeight(activity.getResources());
						}
					} else {
						if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
							result = 0;
						} else {
							result = Tools.getStatusBarHeight(activity.getResources());
						}
					}
				}
			}
		}

		return result;
	}
  
//  public static int getActionBarSize(Context context){
////	  int actionBarHeight = LayoutParams.MATCH_PARENT;//fallback size
////		TypedValue tv = new TypedValue();
////		if (MainActivity.activity.getTheme().resolveAttribute(android.R.attr.actionBarSize, tv, true))
////		{
////		    actionBarHeight = TypedValue.complexToDimensionPixelSize(tv.data,MainActivity.activity.getResources().getDisplayMetrics());
////		}
//		return (int)Properties.numToDp(100, context);
//		//return (int) context.getResources().getDimension(R.dimen.actionBarSize);
//  }

	public static void launchIntentForResult(Intent i, View v, Activity activity, int requestCode){
		Log.d("LL","launchIntentForResult");
		ActivityOptionsCompat options = Tools.getActivityAnimation(v, activity);

		try {
			if (options != null)
				ActivityCompat.startActivityForResult(activity, i, requestCode, options.toBundle());
			else
				activity.startActivityForResult(i,requestCode);
		}catch (Exception e){
			e.printStackTrace();
		}
	}


	public static ActivityOptionsCompat getActivityAnimation(View v, Activity activity){
		ActivityOptionsCompat options = null;

		if (v==null && (activity instanceof MainActivity) && ((MainActivity)activity).contentFrame!=null)
			v = ((MainActivity)activity).contentFrame;

		if (v != null) {
			if (Build.VERSION.SDK_INT >= 23)
				options = ActivityOptionsCompat.makeClipRevealAnimation(v, 0, 0, v.getWidth(), v.getHeight());
			else
				options = ActivityOptionsCompat.makeScaleUpAnimation(v, 0, 0, v.getWidth(), v.getHeight());
		}

		return options;
	}

  
}
