package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.powerpoint45.lucidbrowser.R;

public class PwaActivity extends AppCompatActivity {

    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        setContentView(R.layout.activity_pwa);

        webView = findViewById(R.id.pwa_webview);
        ProgressBar progressBar = findViewById(R.id.pwa_progress);
        TextView titleView = findViewById(R.id.pwa_title);
        ImageButton backBtn = findViewById(R.id.pwa_back);
        ImageButton openBrowserBtn = findViewById(R.id.pwa_open_browser);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return false;
                }
                view.stopLoading();
                showIntentDialog(view, url);
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                progressBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress == 100 ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                titleView.setText(title);
            }
        });

        backBtn.setOnClickListener(v -> {
            if (webView.canGoBack()) webView.goBack();
            else finish();
        });

        openBrowserBtn.setOnClickListener(v -> {
            String url = webView.getUrl();
            if (url == null) return;
            Intent intent = new Intent(this, MainActivity.class);
            intent.setAction(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });

        String url = null;
        if (getIntent() != null && getIntent().getData() != null) {
            url = getIntent().getData().toString();
        }
        if (url != null) webView.loadUrl(url);
    }

    private void showIntentDialog(WebView view, String url) {
        Intent intent;
        String fallbackUrl = null;
        String appDescription;

        if (url.startsWith("mailto:")) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            appDescription = getString(R.string.external_app_email);
        } else if (url.startsWith("tel:")) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            appDescription = getString(R.string.external_app_phone);
        } else if (url.startsWith("market://")) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            appDescription = getString(R.string.external_app_play_store);
        } else {
            try {
                intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                fallbackUrl = intent.getStringExtra("browser_fallback_url");
                ResolveInfo info = getPackageManager().resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
                if (info != null) {
                    appDescription = info.loadLabel(getPackageManager()).toString();
                } else if (fallbackUrl != null) {
                    view.loadUrl(fallbackUrl);
                    return;
                } else {
                    return;
                }
            } catch (Exception e) {
                return;
            }
        }

        final Intent finalIntent = intent;
        final String finalFallback = fallbackUrl;
         MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.open_external_app_title)
            .setMessage(String.format(getString(R.string.open_external_app_message), appDescription))
            .setPositiveButton(R.string.btn_open, (d, w) -> {
                try { startActivity(finalIntent); } catch (Exception ignored) {}
            })
            .setNegativeButton(R.string.btn_stay_on_page, null);
        if (finalFallback != null) {
            builder.setNeutralButton(R.string.btn_load_website, (d, w) -> view.loadUrl(finalFallback));
        }
        builder.show();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
