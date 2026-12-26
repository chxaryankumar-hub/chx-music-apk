package com.chx.music;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private WebView webView;

    private final BroadcastReceiver mediaReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String ctrl = intent.getStringExtra("control");
            if (MusicService.ACTION_PLAY_PAUSE.equals(ctrl)) {
                webView.evaluateJavascript("if(window.togglePlay) togglePlay();", null);
            } else if (MusicService.ACTION_NEXT.equals(ctrl)) {
                webView.evaluateJavascript("if(window.nextTrack) nextTrack();", null);
            } else if (MusicService.ACTION_PREV.equals(ctrl)) {
                webView.evaluateJavascript("if(window.prevTrack) prevTrack();", null);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }

        webView = new WebView(this);
        setContentView(webView);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setAllowFileAccess(true);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidMusic");
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/index.html");

        IntentFilter filter = new IntentFilter("CHX_MEDIA_CONTROL");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mediaReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(mediaReceiver, filter);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        webView.resumeTimers();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(mediaReceiver);
        super.onDestroy();
    }

    public class AndroidBridge {
        @JavascriptInterface
        public void updateNotification(String title, String artist, boolean isPlaying) {
            Intent i = new Intent(MainActivity.this, MusicService.class);
            i.setAction(MusicService.ACTION_UPDATE);
            i.putExtra("title", title);
            i.putExtra("artist", artist);
            i.putExtra("isPlaying", isPlaying);
            ContextCompat.startForegroundService(MainActivity.this, i);
        }
    }
}
