package com.agv.dashboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.PowerManager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.widget.TextView;

/**
 * AGV 看板主界面：全屏 WebView 加载看板，屏幕常亮，信任隧道自签名证书。
 */
public class DashboardActivity extends Activity {
    private static final String TAG = "AGV-Dashboard";

    // 公网看板地址（frp 隧道，免密）
    private static final String BASE_URL = "https://frp-tip.com:19369/wall.html?area=";

    private WebView webView;
    private View loadingView;
    private TextView errorView;
    private PowerManager.WakeLock wakeLock;

    public static final String PREFS_NAME = "agv_tv";
    public static final String KEY_AREA = "area";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ① 屏幕常亮（核心：防止屏保/休眠）
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "agv:dashboard");
        wakeLock.acquire(10 * 60 * 1000L); // 最多 10 分钟，超时会重新 acquire

        setContentView(R.layout.activity_dashboard);

        webView = findViewById(R.id.webview);
        loadingView = findViewById(R.id.loading);
        errorView = findViewById(R.id.error);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String area = prefs.getString(KEY_AREA, "");
        if (area == null || area.isEmpty()) {
            // 没选过区域 → 回设置页
            startActivity(new Intent(this, SetupActivity.class));
            finish();
            return;
        }
        loadDashboard(area);
    }

    private void loadDashboard(String area) {
        String url = BASE_URL + area;
        Log.i(TAG, "加载看板: " + url);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_NO_CACHE); // 看板要实时，不用缓存
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // frp 隧道是自签名证书，必须信任，否则看板打不开
                handler.proceed();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                loadingView.setVisibility(View.GONE);
                errorView.setVisibility(View.GONE);
                webView.setVisibility(View.VISIBLE);
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                loadingView.setVisibility(View.GONE);
                if (isNetworkAvailable()) {
                    errorView.setText("看板加载失败，正在重试…\n" + description);
                } else {
                    errorView.setText("网络未连接，请检查网络后重试");
                }
                errorView.setVisibility(View.VISIBLE);
                // 15 秒后自动重试
                webView.postDelayed(new Runnable() {
                    @Override public void run() { webView.reload(); }
                }, 15000);
            }
        });

        webView.loadUrl(url);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo ni = cm != null ? cm.getActiveNetworkInfo() : null;
        return ni != null && ni.isConnected();
    }

    /** 遥控器按"菜单"键 → 重新选择区域 */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
            startActivity(new Intent(this, SetupActivity.class));
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onResume() {
        super.onResume();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (wakeLock != null && !wakeLock.isHeld()) {
            wakeLock.acquire(10 * 60 * 1000L);
        }
    }

    @Override
    protected void onDestroy() {
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        super.onDestroy();
    }
}
