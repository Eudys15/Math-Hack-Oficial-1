package app.morphe.extension.mathhacker;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import java.lang.ref.WeakReference;

public class MathHackerPopup {
    private static boolean popupMostrado = false;
    private static WeakReference<Activity> currentActivity = new WeakReference<>(null);
    private static View currentOverlay = null;
    
    private static final String HTML_POPUP = "<html><head><meta name='viewport' content='width=device-width, initial-scale=1.0'><style>body{margin:0;padding:0;display:flex;justify-content:center;align-items:center;height:100vh;background:rgba(0,0,0,0.7);font-family:Arial,sans-serif;} .card{background:#1e1e2f;color:#fff;border-radius:16px;padding:24px;text-align:center;box-shadow:0 10px 30px rgba(0,0,0,0.5);max-width:320px;width:90%;} h1{color:#00ffcc;margin-top:0;} .btn{display:block;width:100%;padding:12px;margin-top:12px;border:none;border-radius:8px;font-size:16px;font-weight:bold;cursor:pointer;} .btn-primary{background:#00ffcc;color:#000;} .btn-secondary{background:#444;color:#fff;}</style></head><body><div class='card'><h1>MATH HACKER</h1><p>Más Mods en camino</p><p style='font-size:12px;color:#aaa;'>T=2^{n}/R</p><button class='btn btn-primary' onclick='Android.ocultar()'>Ocultar</button><button class='btn btn-secondary' onclick='Android.noMostrar()'>No mostrar</button></div></body></html>";

    public static void init(final Context context) {
        try {
            if (context instanceof Application) {
                Application app = (Application) context;
                app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                    @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
                    @Override public void onActivityStarted(Activity activity) {}
                    @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
                    @Override public void onActivityPaused(Activity activity) {}
                    @Override public void onActivityStopped(Activity activity) {}
                    @Override public void onActivityDestroyed(Activity activity) {}
                    @Override public void onActivityResumed(Activity activity) {
                        currentActivity = new WeakReference<>(activity);
                        if (!popupMostrado) {
                            popupMostrado = true;
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override public void run() { showPopup(activity); }
                            }, 5000);
                        }
                    }
                });
            } else if (!popupMostrado) {
                popupMostrado = true;
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override public void run() { showPopup(context); }
                }, 5000);
            }
        } catch (Throwable t) {
            Log.e("MathHackerMod", "Error en init: " + t.getMessage());
        }
    }

    public static void showPopup(final Context context) {
        if (context == null) return;
        Activity activity = (context instanceof Activity) ? (Activity) context : currentActivity.get();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        
        final Activity finalActivity = activity;
        finalActivity.runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    SharedPreferences prefs = finalActivity.getSharedPreferences("math_hacker_prefs", Context.MODE_PRIVATE);
                    if (!prefs.getBoolean("show_popup", true)) return;
                    if (currentOverlay != null) return;

                    final FrameLayout overlay = new FrameLayout(finalActivity);
                    overlay.setLayoutParams(new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    ));

                    WebView webView = new WebView(finalActivity);
                    webView.getSettings().setJavaScriptEnabled(true);
                    webView.setBackgroundColor(Color.TRANSPARENT);
                    webView.setLayoutParams(new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    ));

                    WebAppInterface webInterface = new WebAppInterface(finalActivity, overlay);
                    webView.addJavascriptInterface(webInterface, "Android");
                    webView.loadDataWithBaseURL(null, HTML_POPUP, "text/html", "UTF-8", null);
                    overlay.addView(webView);

                    WindowManager windowManager = (WindowManager) finalActivity.getSystemService(Context.WINDOW_SERVICE);
                    WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.TYPE_APPLICATION,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                            PixelFormat.TRANSLUCENT
                    );
                    
                    windowManager.addView(overlay, params);
                    currentOverlay = overlay;

                } catch (Throwable t) {
                    Log.e("MathHackerMod", "Error mostrando popup: " + t.getMessage());
                }
            }
        });
    }

    public static class WebAppInterface {
        Context mContext;
        FrameLayout mOverlay;
        WebAppInterface(Context c, FrameLayout overlay) {
            mContext = c;
            mOverlay = overlay;
        }
        @JavascriptInterface public void ocultar() {
            try {
                if (mOverlay != null && mOverlay.getParent() != null) {
                    WindowManager wm = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
                    wm.removeView(mOverlay);
                    currentOverlay = null;
                }
            } catch (Exception e) {}
        }
        @JavascriptInterface public void noMostrar() {
            try {
                mContext.getSharedPreferences("math_hacker_prefs", Context.MODE_PRIVATE)
                        .edit().putBoolean("show_popup", false).apply();
                ocultar();
            } catch (Exception e) {}
        }
    }
}
