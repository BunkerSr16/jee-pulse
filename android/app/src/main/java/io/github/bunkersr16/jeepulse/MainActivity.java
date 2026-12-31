package io.github.bunkersr16.jeepulse;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0B1220);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (url.toString().startsWith(FeedChecker.SITE)) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, url));
                } catch (ActivityNotFoundException e) {
                    Log.w("JeePulse", "No app can open " + url, e);
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                // The app handles alerts and installation itself.
                view.evaluateJavascript("['notifyBtn','installBtn'].forEach(function(i){"
                        + "var e=document.getElementById(i);if(e)e.style.display='none';});", null);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (!request.isForMainFrame()) return;
                view.loadDataWithBaseURL(null, "<body style='background:#0b1220;color:#eff5ff;"
                        + "font-family:sans-serif;text-align:center;padding-top:40vh'>"
                        + "<p>Could not load JEE Pulse.</p><a style='color:#63d6d0' href='"
                        + FeedChecker.SITE + "'>Try again</a></body>", "text/html", "utf-8", null);
            }
        });
        setContentView(web);
        web.loadUrl(FeedChecker.SITE);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        FeedJob.schedule(this);
        new Thread(() -> {
            try {
                FeedChecker.check(getApplicationContext());
            } catch (Exception e) {
                Log.w("JeePulse", "Feed check failed", e);
            }
        }).start();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
