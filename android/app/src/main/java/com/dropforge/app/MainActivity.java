package com.dropforge.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.HashMap;

/** Drop Forge: the web app bundled in a WebView, with a small bridge so exports save to Downloads. */
public class MainActivity extends Activity {
    private WebView web;
    private final HashMap<String, OutputStream> outs = new HashMap<>();
    private final HashMap<String, String> where = new HashMap<>();
    private PowerManager.WakeLock wake;
    private boolean perfOn = false, askedNotify = false, playingNow = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#141416"));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "DropForgeAndroid");

        if (state != null) web.restoreState(state);
        else web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (wake != null && wake.isHeld()) wake.release();
        stopService(new Intent(this, PlaybackService.class));
        web.destroy();
        super.onDestroy();
    }

    /** The page streams a file in base64 chunks: begin, write, write, ..., finish. */
    class Bridge {
        /** Performance mode: sustained CPU clocks where supported, high renderer priority, CPU wake lock. Returns what the phone supports. */
        @JavascriptInterface
        public String setPerformance(final boolean on) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            final boolean sustained = Build.VERSION.SDK_INT >= 24 && pm != null && pm.isSustainedPerformanceModeSupported();
            perfOn = on;
            runOnUiThread(() -> {
                if (sustained) getWindow().setSustainedPerformanceMode(on);
                if (Build.VERSION.SDK_INT >= 26) web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, !on && !playingNow);
            });
            try {
                if (on) {
                    if (wake == null && pm != null) {
                        wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DropForge:audio");
                        wake.setReferenceCounted(false);
                    }
                    if (wake != null && !wake.isHeld()) wake.acquire();
                } else if (wake != null && wake.isHeld()) {
                    wake.release();
                }
            } catch (Exception ignored) { }
            return "{\"sustained\":" + sustained + ",\"priority\":" + (Build.VERSION.SDK_INT >= 26) + ",\"wakeLock\":" + (wake != null && wake.isHeld()) + ",\"sdk\":" + Build.VERSION.SDK_INT + "}";
        }

        /** Called by the page when playback starts or stops, and when the track changes. */
        @JavascriptInterface
        public void setPlaying(final boolean on, final String title) {
            playingNow = on;
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, PlaybackService.class);
                if (on) {
                    i.putExtra("title", title);
                    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED && !askedNotify) {
                        askedNotify = true;
                        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
                    }
                    try {
                        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                    } catch (Exception ignored) { }
                    // keep the audio renderer at high priority even when the screen is off
                    if (Build.VERSION.SDK_INT >= 26) web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);
                } else {
                    stopService(i);
                    if (Build.VERSION.SDK_INT >= 26 && !perfOn) web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true);
                }
            });
        }

        @JavascriptInterface
        public String begin(String name, String mime) {
            try {
                String id = String.valueOf(System.nanoTime());
                OutputStream os;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Drop Forge");
                    Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (u == null) return "";
                    os = getContentResolver().openOutputStream(u);
                    where.put(id, "Downloads/Drop Forge/" + name);
                } else {
                    File dir = new File(getExternalFilesDir(null), "exports");
                    dir.mkdirs();
                    File f = new File(dir, name);
                    os = new FileOutputStream(f);
                    where.put(id, f.getAbsolutePath());
                }
                if (os == null) return "";
                outs.put(id, new BufferedOutputStream(os, 1 << 20));
                return id;
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public boolean write(String id, String b64) {
            try {
                OutputStream os = outs.get(id);
                if (os == null) return false;
                os.write(Base64.decode(b64, Base64.DEFAULT));
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public String finish(String id) {
            try {
                OutputStream os = outs.remove(id);
                if (os != null) os.close();
                final String w = where.remove(id);
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Saved to " + w, Toast.LENGTH_LONG).show());
                return w == null ? "" : w;
            } catch (Exception e) {
                return "";
            }
        }
    }
}
