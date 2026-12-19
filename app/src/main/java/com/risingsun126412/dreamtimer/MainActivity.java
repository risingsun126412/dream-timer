package com.risingsun126412.dreamtimer;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        webView = new WebView(this);
        webView.setBackgroundColor(0xff11111f);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(false);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new TimerBridge(), "AndroidDreamTimer");
        setContentView(webView);
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 22);
        }
        webView.loadUrl("https://risingsun126412.github.io/dream-timer/");
    }

    private boolean exactAlarmAllowed() {
        if (Build.VERSION.SDK_INT < 31) return true;
        return ((AlarmManager)getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
    }

    private class TimerBridge {
        @JavascriptInterface public boolean schedule(long durationMs, String ringtone) {
            if (durationMs <= 0) return false;
            if (!exactAlarmAllowed()) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Allow Dream Timer under Alarms & reminders, then press Start again.", Toast.LENGTH_LONG).show();
                    Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                });
                return false;
            }
            AlarmScheduler.schedule(MainActivity.this, durationMs, ringtone);
            return true;
        }
        @JavascriptInterface public void cancel() {
            AlarmScheduler.cancel(MainActivity.this);
        }
        @JavascriptInterface public void dismiss() {
            stopService(new Intent(MainActivity.this, AlarmService.class).setAction(AlarmService.ACTION_STOP));
            AlarmScheduler.clear(MainActivity.this);
        }
        @JavascriptInterface public boolean isNativeApp() { return true; }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}