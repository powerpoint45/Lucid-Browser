package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.media.MediaPlayer.OnCompletionListener;
import android.media.MediaPlayer.OnErrorListener;
import android.media.MediaPlayer.OnPreparedListener;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.webkit.ConsoleMessage;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.powerpoint45.lucidbrowserpro.R;

import java.lang.ref.WeakReference;

import views.CustomWebView;

public class VideoEnabledWebChromeClient extends WebChromeClient implements OnPreparedListener, OnCompletionListener, OnErrorListener
{
    interface ToggledFullscreenCallback
    {
        void toggledFullscreen(boolean fullscreen);
    }

    private CustomWebView webView;
    private View loadingView;
    private ProgressBar PB;

    private boolean isVideoFullscreen; // Indicates if the video is being displayed using a custom view (typically full-screen)
    private FrameLayout videoViewContainer;
    private CustomViewCallback videoViewCallback;

    private ToggledFullscreenCallback toggledFullscreenCallback;
    protected WeakReference<MainActivity> activityRef;

    /**
     * Never use this constructor alone.
     * This constructor allows this class to be defined as an inline inner class in which the user can override methods
     */
    public VideoEnabledWebChromeClient(Context activity)
    {

    }

    /**
     * Builds a video enabled WebChromeClient.
     * @param webView A View in the activity's layout that contains every other view that should be hidden when the video goes full-screen.
     */
    public VideoEnabledWebChromeClient(CustomWebView webView, MainActivity activity)
    {
        activityRef = new WeakReference<MainActivity>(activity);
        this.webView = webView;
        this.loadingView = null;
        this.isVideoFullscreen = false;
        setOnToggledFullscreen(new ToggledFullscreenCallback() {
            @Override
            public void toggledFullscreen(boolean fullscreen) {
                Log.d("LB", "toggledFullscreen");
            }
        });
    }

    public void onProgressChanged(WebView view, int progress)
    {
        if (activityRef.get()!=null && activityRef.get().webLayout!=null) {
            CustomWebView WV = activityRef.get().webLayout.findViewById(R.id.browser_page);
            if (WV != null) {
                if (WV == webView) {
                    if (PB == null)
                        PB = activityRef.get().webLayout.findViewById(R.id.webpgbar);
                    if (PB != null)
                        PB.setProgress(progress);
                }
            }
        }
    }

    @Override
    public boolean onConsoleMessage(ConsoleMessage cm) {
        MainActivity a = activityRef.get();
        if (a != null && a.webLayout != null) {
            CustomWebView current = a.webLayout.findViewById(R.id.browser_page);
            if (current == webView) {
                String level = cm.messageLevel() == ConsoleMessage.MessageLevel.ERROR ? "E" :
                               cm.messageLevel() == ConsoleMessage.MessageLevel.WARNING ? "W" :
                               cm.messageLevel() == ConsoleMessage.MessageLevel.LOG ? "L" : "D";
                String src = cm.sourceId();
                if (src != null && src.length() > 50) src = "…" + src.substring(src.length() - 47);
                String entry = "[" + level + "] " + cm.message() +
                        "\n  " + (src != null ? src : "") + ":" + cm.lineNumber();
                if (MainActivity.consoleLog.size() >= 500) MainActivity.consoleLog.remove(0);
                MainActivity.consoleLog.add(entry);
            }
        }
        return false;
    }



    /**
     * Indicates if the video is being displayed using a custom view (typically full-screen)
     * @return true it the video is being displayed using a custom view (typically full-screen)
     */
    public boolean isVideoFullscreen()
    {
        return isVideoFullscreen;
    }

    /**
     * Set a callback that will be fired when the video starts or finishes displaying using a custom view (typically full-screen)
     * @param callback A VideoEnabledWebChromeClient.ToggledFullscreenCallback callback
     */
    public void setOnToggledFullscreen(ToggledFullscreenCallback callback)
    {
        Log.d("LB", "setOnToggledFullscreen");
        this.toggledFullscreenCallback = callback;
    }

    public void showActionBar(){
        MainActivity a = activityRef.get();
        if (a == null) return;
        a.actionBarControls.show();
        if (a.tintManager != null && Properties.appProp.TransparentStatus)
            a.tintManager.setStatusBarAlpha(1.0f);
    }

    public void hideActionBar(){
        MainActivity a = activityRef.get();
        if (a == null) return;
        a.actionBarControls.hide();
        View swipe = a.findViewById(R.id.swipe_refresh);
        if (swipe != null) swipe.setEnabled(false);
        if (a.tintManager != null && Properties.appProp.TransparentStatus)
            a.tintManager.setStatusBarAlpha(0);
    }

    @Override
    public void onShowCustomView(View view, CustomViewCallback callback)
    {
        Log.d("LB","onShowCustomView");
        if (view instanceof FrameLayout)
        {
            Log.d("LB",view.toString());
            hideActionBar();
            // A video wants to be shown
            FrameLayout frameLayout = (FrameLayout) view;
            View focusedChild = frameLayout.getFocusedChild();

            // Save video related variables
//            webView.setVideoPlaying(true);
            webView.setVisibility(View.GONE);
            this.isVideoFullscreen = true;
            if (videoViewContainer!=null){
                ((FrameLayout)activityRef.get().getWindow().getDecorView()).removeView(videoViewContainer);
            }

            this.videoViewContainer = frameLayout;
            videoViewContainer.setBackgroundColor(Color.BLACK);
            videoViewContainer.setVisibility(View.VISIBLE);
            int w = webView.getMeasuredWidth();
            int h = webView.getMeasuredHeight();
            int smallerSize = w<h? w: h;
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
            lp.gravity = Gravity.CENTER;
            lp.bottomMargin = Properties.numToDp(10,activityRef.get());

            ((FrameLayout)activityRef.get().getWindow().getDecorView()).addView(this.videoViewContainer, lp);




            if (focusedChild instanceof android.widget.VideoView)
            {
                // android.widget.VideoView (typically API level <11)
                android.widget.VideoView videoView = (android.widget.VideoView) focusedChild;

                // Handle all the required events
                videoView.getHolder().setFixedSize(w,h);
                videoView.setOnPreparedListener(this);
                videoView.setOnCompletionListener(this);
                videoView.setOnErrorListener(this);
            }
            else
            {
                // Other classes, including:
                // - android.webkit.HTML5VideoFullScreen$VideoSurfaceView, which inherits from android.view.SurfaceView (typically API level 11-18)
                // - android.webkit.HTML5VideoFullScreen$VideoTextureView, which inherits from android.view.TextureView (typically API level 11-18)
                // - com.android.org.chromium.content.browser.ContentVideoView$VideoSurfaceView, which inherits from android.view.SurfaceView (typically API level 19+)

                // Handle HTML5 video ended event only if the class is a SurfaceView
                // Test case: TextureView of Sony Xperia T API level 16 doesn't work fullscreen when loading the javascript below
                if (webView != null && webView.getSettings().getJavaScriptEnabled() && focusedChild instanceof SurfaceView)
                {
                    // Run javascript code that detects the video end and notifies the Javascript interface
                    String js = "javascript:";
                    js += "$(document).on('webkitExitFullScreen', function()      {       \n" +
                            "_CustomWebView.notifyVideoEnd();"+
                            "});";
                    js += "var _ytrp_html5_video_last;";
                    js += "var _ytrp_html5_video = document.getElementsByTagName('video')[0];";
                    js += "if (_ytrp_html5_video != undefined && _ytrp_html5_video != _ytrp_html5_video_last) {";
                    {
                        js += "_ytrp_html5_video_last = _ytrp_html5_video;";
                        js += "function _ytrp_html5_video_ended() {";
                        {
                            js += "_CustomWebView.notifyVideoEnd();"; // Must match Javascript interface name and method of VideoEnableWebView
                        }
                        js += "}";
                        js += "_ytrp_html5_video.addEventListener('ended', _ytrp_html5_video_ended);";
                    }
                    js += "}";
                    webView.loadUrl(js);
                }
            }

            // Notify full-screen change
            if (toggledFullscreenCallback != null)
            {
                toggledFullscreenCallback.toggledFullscreen(true);
            }
        }
        //super.onShowCustomView(view, callback);
    }

    @Override public void onShowCustomView(View view, int requestedOrientation, CustomViewCallback callback) // Available in API level 14+, deprecated in API level 18+
    {
        onShowCustomView(view, callback);
        //super.onShowCustomView(view, requestedOrientation,callback);
    }

    @Override
    public void onHideCustomView()
    {
        // This method should be manually called on video end in all cases because it's not always called automatically.
        // This method must be manually called on back key press (from this class' onBackPressed() method).

        Log.d("LB", "onHideCustomView");
        if (isVideoFullscreen)
        {

            showActionBar();
            webView.setVideoPlaying(false);
            // Hide the video view, remove it, and show the non-video view
            ((FrameLayout)activityRef.get().getWindow().getDecorView()).removeView(videoViewContainer);
            webView.setVisibility(View.VISIBLE);

            // Call back (only in API level <19, because in API level 19+ with chromium webview it crashes)
            if (videoViewCallback != null && !videoViewCallback.getClass().getName().contains(".chromium."))
            {
                videoViewCallback.onCustomViewHidden();
            }

            Log.d("LL", "adv close");


            // Reset video related variables
            isVideoFullscreen = false;
            videoViewContainer = null;
            videoViewCallback = null;

            // Notify full-screen change
            if (toggledFullscreenCallback != null)
            {
                toggledFullscreenCallback.toggledFullscreen(false);
            }

            String js = "javascript:";
            js += "var _ytrp_html5_video = document.getElementsByTagName('video')[0];";
            js += "_ytrp_html5_video.webkitExitFullscreen();";
            js+= "jwplayer().setFullscreen(false);";
            webView.loadUrl(js);
        }
    }




    @Override
    public View getVideoLoadingProgressView() // Video will start loading
    {
        if (loadingView != null)
        {
            loadingView.setVisibility(View.VISIBLE);
            return loadingView;
        }
        else
        {
            return super.getVideoLoadingProgressView();
        }
    }

    @Override
    public void onPrepared(MediaPlayer mp) // Video will start playing, only called in the case of android.widget.VideoView (typically API level <11)
    {
        if (loadingView != null)
        {
            loadingView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onCompletion(MediaPlayer mp) // Video finished playing, only called in the case of android.widget.VideoView (typically API level <11)
    {
        onHideCustomView();
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) // Error while playing video, only called in the case of android.widget.VideoView (typically API level <11)
    {
        return false; // By returning false, onCompletion() will be called
    }


    public static ValueCallback<Uri> mUploadMessage;
    public static ValueCallback<Uri[]> mUploadMessageLol;
    public final static int FILECHOOSER_RESULTCODE=1996;

    //The undocumented magic method override
    //Eclipse will swear at you if you try to put @Override here
    // For Android 3.0+
    public void openFileChooser(ValueCallback<Uri> uploadMsg) {

        mUploadMessage = uploadMsg;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        activityRef.get().startActivityForResult(Intent.createChooser(i,
                activityRef.get().getResources().getString(R.string.choose_upload)), FILECHOOSER_RESULTCODE);

    }

    // For Android 3.0+
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void openFileChooser( ValueCallback uploadMsg, String acceptType ) {
        mUploadMessage = uploadMsg;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        activityRef.get().startActivityForResult(
                Intent.createChooser(i,
                        activityRef.get().getResources().getString(R.string.choose_upload)),
                FILECHOOSER_RESULTCODE);
    }



    //For Android 4.1
    public void openFileChooser(ValueCallback<Uri> uploadMsg, String acceptType, String capture){
        mUploadMessage = uploadMsg;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        activityRef.get().startActivityForResult( Intent.createChooser( i,
                activityRef.get().getResources().getString(R.string.choose_upload) ), FILECHOOSER_RESULTCODE );

    }

    //lollipop
    @SuppressLint("NewApi")
    public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
        // make sure there is no existing message
        if (mUploadMessageLol != null) {
            mUploadMessageLol.onReceiveValue(null);
            mUploadMessageLol = null;
        }

        mUploadMessageLol = filePathCallback;

        Intent intent = fileChooserParams.createIntent();
        try {
            activityRef.get().startActivityForResult(intent, FILECHOOSER_RESULTCODE);
        } catch (ActivityNotFoundException e) {
            mUploadMessageLol = null;
            Toast.makeText(activityRef.get(), R.string.cannot_open_file_chooser, Toast.LENGTH_LONG).show();
            return false;
        }

        return true;
    }


    protected void finalize() throws Throwable {
        super.finalize();
        Log.d("LL","VidoEnabledWebChromeClient disposed");
    }









}