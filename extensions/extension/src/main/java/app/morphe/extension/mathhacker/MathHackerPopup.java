package app.morphe.extension.mathhacker;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import java.lang.ref.WeakReference;

public class MathHackerPopup {
    private static boolean popupMostrado = false;
    private static WeakReference<Activity> currentActivity = new WeakReference<>(null);

    private static final String HTML_POPUP =
        "<!DOCTYPE html>\n" +
        "<html lang=\"es\">\n" +
        "<head>\n" +
        "<meta charset=\"UTF-8\">\n" +
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no\">\n" +
        "<style>\n" +
        "body { margin: 0; padding: 0; background-color: rgba(0,0,0,0.8); font-family: monospace, sans-serif; display: flex; justify-content: center; align-items: center; height: 100vh; overflow: hidden; }\n" +
        ".content { background-color: #050a10; border: 2px solid #39FF14; border-radius: 10px; padding: 20px; width: 90%; max-width: 400px; text-align: center; box-shadow: 0 0 15px rgba(57, 255, 20, 0.5); }\n" +
        "h1 { font-family: monospace; font-weight: bold; font-size: 2.5rem; margin: 0; color: #39FF14; text-transform: uppercase; letter-spacing: 1px; text-shadow: 0 0 5px #39FF14, 0 0 10px #39FF14; line-height: 1.1; }\n" +
        "h2 { font-family: sans-serif; font-weight: bold; font-size: 1.2rem; color: #00FFFF; margin: 10px 0 20px 0; text-shadow: 0 0 5px #00FFFF; }\n" +
        ".equation { font-family: monospace; font-weight: bold; font-size: 2rem; color: #39FF14; margin-bottom: 25px; text-shadow: 0 0 5px #39FF14; }\n" +
        ".buttons { display: flex; flex-direction: row; justify-content: space-between; gap: 10px; width: 100%; }\n" +
        "button { background: rgba(5, 10, 16, 1); border: 2px solid #39FF14; color: #39FF14; padding: 12px 5px; font-size: 0.9rem; font-family: monospace; font-weight: bold; cursor: pointer; text-transform: uppercase; border-radius: 5px; flex: 1; transition: all 0.2s ease; box-shadow: 0 0 5px rgba(57, 255, 20, 0.2); }\n" +
        "button:active { background: #39FF14; color: #050a10; box-shadow: 0 0 15px #39FF14; }\n" +
        "button.secondary { border-color: #00FFFF; color: #00FFFF; box-shadow: 0 0 5px rgba(0, 255, 255, 0.2); }\n" +
        "button.secondary:active { background: #00FFFF; color: #050a10; box-shadow: 0 0 15px #00FFFF; }\n" +
        "</style>\n" +
        "</head>\n" +
        "<body>\n" +
        "<div class=\"content\">\n" +
        "<h1>MATH HACKER</h1>\n" +
        "<h2>Más Mods en camino</h2>\n" +
        "<div class=\"equation\">T=2<sup>n</sup>/R</div>\n" +
        "<div class=\"buttons\">\n" +
        "<button onclick=\"Android.ocultar()\">Ocultar</button>\n" +
        "<button class=\"secondary\" onclick=\"Android.noMostrar()\">No mostrar</button>\n" +
        "</div>\n" +
        "</div>\n" +
        "</body>\n" +
        "</html>";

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
                            // Esperamos 3 segundos a que la app cargue completamente
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    showPopup(activity);
                                }
                            }, 3000);
                        }
                    }
                });
            } else if (!popupMostrado) {
                popupMostrado = true;
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        showPopup(context);
                    }
                }, 3000);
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
            @Override
            public void run() {
                try {
                    SharedPreferences prefs = finalActivity.getSharedPreferences("math_hacker_prefs", Context.MODE_PRIVATE);
                    if (!prefs.getBoolean("show_popup", true)) return;

                    // En lugar de un AlertDialog, creamos un FrameLayout que cubre toda la pantalla
                    FrameLayout overlay = new FrameLayout(finalActivity);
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

                    // Inyectamos la interfaz de comunicación de los botones
                    WebAppInterface webInterface = new WebAppInterface(finalActivity, overlay);
                    webView.addJavascriptInterface(webInterface, "Android");
                    webView.loadDataWithBaseURL(null, HTML_POPUP, "text/html", "UTF-8", null);

                    overlay.addView(webView);
                    
                    // Lo añadimos directamente a la ventana principal de la app
                    finalActivity.addContentView(overlay, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    ));
                    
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

        @JavascriptInterface
        public void ocultar() {
            try {
                if (mOverlay != null && mOverlay.getParent() != null) {
                    ((ViewGroup) mOverlay.getParent()).removeView(mOverlay);
                }
            } catch (Exception e) {}
        }

        @JavascriptInterface
        public void noMostrar() {
            try {
                mContext.getSharedPreferences("math_hacker_prefs", Context.MODE_PRIVATE)
                        .edit().putBoolean("show_popup", false).apply();
                ocultar();
            } catch (Exception e) {}
        }
    }
}
