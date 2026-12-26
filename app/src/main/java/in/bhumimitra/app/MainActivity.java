package in.bhumimitra.app;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final String BHUMIMITRA_URL = "https://bhummitra-2026.ai.studio";
    private static final String BANGLAR_URL = "https://banglarbhumi.gov.in";
    private static final int FILE_CHOOSER_REQ = 1001;

    private WebView appWebView;
    private WebView banglarWebView;
    private ProgressBar progressBar;
    private TextView tabHome;
    private TextView tabBanglar;
    private boolean showingBanglar = false;
    private boolean banglarLoaded = false;
    private ValueCallback<Uri[]> uploadCallback;

    private int colorIndigo;
    private int colorGold;
    private int colorInactive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        colorIndigo = Color.parseColor("#1E1B4B");
        colorGold = Color.parseColor("#F5C542");
        colorInactive = Color.parseColor("#CBD5E1");

        getWindow().setStatusBarColor(colorIndigo);
        getWindow().setNavigationBarColor(colorIndigo);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(colorIndigo);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(ColorStateList.valueOf(colorGold));
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        FrameLayout container = new FrameLayout(this);
        appWebView = createWebView(false);
        banglarWebView = createWebView(true);
        banglarWebView.setVisibility(View.GONE);
        container.addView(appWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        container.addView(banglarWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(container, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#312E81"));
        root.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(colorIndigo);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        tabHome = makeBarButton("BhumiMitra", 13);
        tabBanglar = makeBarButton("BanglarBhumi", 13);
        TextView btnBack = makeBarButton("←", 18);
        TextView btnReload = makeBarButton("↻", 18);

        bottomBar.addView(tabHome, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.3f));
        bottomBar.addView(tabBanglar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.4f));
        bottomBar.addView(btnBack, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.6f));
        bottomBar.addView(btnReload, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.6f));

        root.addView(bottomBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        setContentView(root);

        tabHome.setOnClickListener(v -> switchTab(false, null));
        tabBanglar.setOnClickListener(v -> switchTab(true, null));
        btnBack.setOnClickListener(v -> onBackPressed());
        btnReload.setOnClickListener(v -> {
            WebView active = showingBanglar ? banglarWebView : appWebView;
            active.reload();
        });

        appWebView.loadUrl(BHUMIMITRA_URL);
        updateTabStyles();
    }

    private WebView createWebView(final boolean isBanglar) {
        WebView wv = new WebView(this);
        wv.setBackgroundColor(Color.WHITE);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setUserAgentString(s.getUserAgentString().replace("; wv", ""));

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(wv, true);

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String url = uri.toString();
                String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase() : "";
                if (!scheme.equals("http") && !scheme.equals("https")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Exception ignored) {
                    }
                    return true;
                }
                if (!isBanglar && url.toLowerCase().contains("banglarbhumi.gov.in")) {
                    switchTab(true, url);
                    return true;
                }
                return false;
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                boolean isActive = (isBanglar == showingBanglar);
                if (!isActive) return;
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                if (uploadCallback != null) {
                    uploadCallback.onReceiveValue(null);
                }
                uploadCallback = filePathCallback;
                try {
                    startActivityForResult(fileChooserParams.createIntent(), FILE_CHOOSER_REQ);
                } catch (ActivityNotFoundException e) {
                    uploadCallback = null;
                    Toast.makeText(MainActivity.this, "File picker unavailable", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }
        });

        wv.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimetype, long contentLength) {
                if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                    try {
                        String fileName = URLUtil.guessFileName(url, contentDisposition, mimetype);
                        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                        req.setMimeType(mimetype);
                        String cookies = CookieManager.getInstance().getCookie(url);
                        if (cookies != null) req.addRequestHeader("cookie", cookies);
                        req.addRequestHeader("User-Agent", userAgent);
                        req.setTitle(fileName);
                        req.setNotificationVisibility(
                                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                        req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
                        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                        if (dm != null) {
                            dm.enqueue(req);
                            Toast.makeText(MainActivity.this, "Downloading: " + fileName, Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Download failed", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MainActivity.this, "Download link not supported", Toast.LENGTH_SHORT).show();
                }
            }
        });

        return wv;
    }

    private void switchTab(boolean showBanglar, String customUrl) {
        showingBanglar = showBanglar;
        appWebView.setVisibility(showBanglar ? View.GONE : View.VISIBLE);
        banglarWebView.setVisibility(showBanglar ? View.VISIBLE : View.GONE);
        progressBar.setVisibility(View.GONE);
        if (showBanglar) {
            if (customUrl != null && !customUrl.isEmpty()) {
                banglarWebView.loadUrl(customUrl);
                banglarLoaded = true;
            } else if (!banglarLoaded) {
                banglarWebView.loadUrl(BANGLAR_URL);
                banglarLoaded = true;
            }
        }
        updateTabStyles();
    }

    private void updateTabStyles() {
        tabHome.setTextColor(showingBanglar ? colorInactive : colorGold);
        tabHome.setTypeface(null, showingBanglar ? Typeface.NORMAL : Typeface.BOLD);
        tabBanglar.setTextColor(showingBanglar ? colorGold : colorInactive);
        tabBanglar.setTypeface(null, showingBanglar ? Typeface.BOLD : Typeface.NORMAL);
    }

    private TextView makeBarButton(String text, float sizeSp) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(colorInactive);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        return tv;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQ && uploadCallback != null) {
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            uploadCallback.onReceiveValue(results);
            uploadCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        WebView active = showingBanglar ? banglarWebView : appWebView;
        if (active.canGoBack()) {
            active.goBack();
        } else if (showingBanglar) {
            switchTab(false, null);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }
}
