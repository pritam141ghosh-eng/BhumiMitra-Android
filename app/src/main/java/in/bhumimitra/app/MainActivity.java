package in.bhumimitra.app;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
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

import org.json.JSONTokener;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final String BHUMIMITRA_URL = "https://bhummitra-2026.ai.studio";
    private static final String BANGLAR_URL = "https://banglarbhumi.gov.in";
    private static final int FILE_CHOOSER_REQ = 1001;

    private LinearLayout root;
    private WebView appWebView;
    private WebView banglarWebView;
    private ProgressBar progressBar;
    private TextView btnCapture;
    private View divider;
    private LinearLayout bottomBar;
    private TextView tabHome;
    private TextView tabBanglar;
    private TextView btnBack;
    private TextView btnReload;

    private boolean showingBanglar = false;
    private boolean banglarLoaded = false;
    private boolean isLightMode = false;
    private ValueCallback<Uri[]> uploadCallback;

    private int colorBg;
    private int colorAccent;
    private int colorInactive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        colorBg = Color.parseColor("#1E1B4B");
        colorAccent = Color.parseColor("#F5C542");
        colorInactive = Color.parseColor("#CBD5E1");

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        FrameLayout container = new FrameLayout(this);
        appWebView = createWebView(false);
        appWebView.addJavascriptInterface(new NativeBridge(), "BhumiMitraNative");
        banglarWebView = createWebView(true);
        banglarWebView.setVisibility(View.GONE);

        container.addView(appWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        container.addView(banglarWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(container, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        btnCapture = new TextView(this);
        btnCapture.setText("তথ্য কপি করে BhumiMitra-তে আনুন");
        btnCapture.setTextColor(Color.parseColor("#1E1B4B"));
        btnCapture.setBackgroundColor(Color.parseColor("#F5C542"));
        btnCapture.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnCapture.setTypeface(null, Typeface.BOLD);
        btnCapture.setGravity(Gravity.CENTER);
        btnCapture.setVisibility(View.GONE);
        root.addView(btnCapture, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));

        divider = new View(this);
        root.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        tabHome = makeBarButton("BhumiMitra", 13);
        tabBanglar = makeBarButton("BanglarBhumi", 13);
        btnBack = makeBarButton("←", 18);
        btnReload = makeBarButton("↻", 18);

        bottomBar.addView(tabHome, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.3f));
        bottomBar.addView(tabBanglar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.4f));
        bottomBar.addView(btnBack, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.6f));
        bottomBar.addView(btnReload, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.6f));

        root.addView(bottomBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));

        setContentView(root);

        tabHome.setOnClickListener(v -> switchTab(false, null));
        tabBanglar.setOnClickListener(v -> switchTab(true, null));
        btnCapture.setOnClickListener(v -> captureBanglarRecord());
        btnBack.setOnClickListener(v -> onBackPressed());
        btnReload.setOnClickListener(v -> {
            WebView active = showingBanglar ? banglarWebView : appWebView;
            active.reload();
        });

        applyChromeColors();
        appWebView.loadUrl(BHUMIMITRA_URL);
    }

    private WebView createWebView(final boolean isBanglar) {
        WebView wv = new WebView(this);
        wv.setBackgroundColor(isBanglar ? Color.WHITE : colorBg);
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
                String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
                if (!scheme.equals("http") && !scheme.equals("https")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Exception ignored) {
                    }
                    return true;
                }
                if (!isBanglar && url.toLowerCase(Locale.ROOT).contains("banglarbhumi.gov.in")) {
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

    private void captureBanglarRecord() {
        String js = "(function(){"
                + "var parts=[];"
                + "function collect(doc){"
                + "  try{"
                + "    var txt=(doc.body&&doc.body.innerText)?doc.body.innerText.trim():'';"
                + "    if(txt.length>0){parts.push(txt.replace(/\\n{3,}/g,'\\n\\n'));}"
                + "    var frames=doc.querySelectorAll('iframe,frame');"
                + "    for(var i=0;i<frames.length;i++){"
                + "      try{if(frames[i].contentDocument){collect(frames[i].contentDocument);}}catch(e){}"
                + "    }"
                + "  }catch(e){}"
                + "}"
                + "collect(document);"
                + "return parts.join('\\n\\n').trim();"
                + "})()";

        banglarWebView.evaluateJavascript(js, value -> {
            String text = "";
            if (value != null && !value.equals("null")) {
                try {
                    Object parsed = new JSONTokener(value).nextValue();
                    if (parsed instanceof String) {
                        text = ((String) parsed).trim();
                    }
                } catch (Exception e) {
                    text = value;
                }
            }
            if (text.length() < 10) {
                Toast.makeText(MainActivity.this,
                        "এই পেজে কোনো তথ্য পাওয়া যায়নি। আগে BanglarBhumi-তে দাগ বা খতিয়ান সার্চ করুন।",
                        Toast.LENGTH_LONG).show();
                return;
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                ClipData clip = ClipData.newPlainText("BanglarBhumiRecord", text);
                cm.setPrimaryClip(clip);
            }
            switchTab(false, null);
            Toast.makeText(MainActivity.this,
                    "তথ্য কপি হয়েছে! এখন 'তথ্য পেস্ট বা এন্ট্রি করুন'-এ পেস্ট করুন।",
                    Toast.LENGTH_LONG).show();
        });
    }

    private void switchTab(boolean showBanglar, String customUrl) {
        showingBanglar = showBanglar;
        appWebView.setVisibility(showBanglar ? View.GONE : View.VISIBLE);
        banglarWebView.setVisibility(showBanglar ? View.VISIBLE : View.GONE);
        btnCapture.setVisibility(showBanglar ? View.VISIBLE : View.GONE);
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

    private void applyChromeColors() {
        colorInactive = isLightMode ? Color.parseColor("#475569") : Color.parseColor("#CBD5E1");
        root.setBackgroundColor(colorBg);
        bottomBar.setBackgroundColor(colorBg);
        appWebView.setBackgroundColor(colorBg);
        divider.setBackgroundColor(isLightMode ? Color.parseColor("#CBD5E1") : Color.parseColor("#312E81"));
        progressBar.setProgressTintList(ColorStateList.valueOf(colorAccent));

        Window window = getWindow();
        window.setStatusBarColor(colorBg);
        window.setNavigationBarColor(colorBg);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(isLightMode ? mask : 0, mask);
            }
        } else {
            int flags = window.getDecorView().getSystemUiVisibility();
            if (isLightMode) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            window.getDecorView().setSystemUiVisibility(flags);
        }

        btnBack.setTextColor(colorInactive);
        btnReload.setTextColor(colorInactive);
        updateTabStyles();
    }

    private void updateTabStyles() {
        tabHome.setTextColor(showingBanglar ? colorInactive : colorAccent);
        tabHome.setTypeface(null, showingBanglar ? Typeface.NORMAL : Typeface.BOLD);
        tabBanglar.setTextColor(showingBanglar ? colorAccent : colorInactive);
        tabBanglar.setTypeface(null, showingBanglar ? Typeface.BOLD : Typeface.NORMAL);
    }

    private class NativeBridge {
        @JavascriptInterface
        public void setTheme(final String bgHex, final String accentHex, final boolean isLight) {
            runOnUiThread(() -> {
                try {
                    if (bgHex != null && !bgHex.isEmpty()) {
                        colorBg = Color.parseColor(bgHex);
                    }
                    if (accentHex != null && !accentHex.isEmpty()) {
                        colorAccent = Color.parseColor(accentHex);
                    }
                    isLightMode = isLight;
                    applyChromeColors();
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public void openBanglarBhumi(final String url) {
            runOnUiThread(() -> {
                if (url != null && (url.startsWith("https://") || url.startsWith("http://"))) {
                    switchTab(true, url);
                } else {
                    switchTab(true, null);
                }
            });
        }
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
