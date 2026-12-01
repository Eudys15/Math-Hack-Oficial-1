package app.morphe.extension.mathhacker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

public class MathHackerPopup {
    private static boolean popupMostrado = false;

    private static final String HTML_POPUP =
        "<!DOCTYPE html>\n" +
        "<html lang=\"es\">\n" +
        "<head>\n" +
        "<meta charset=\"UTF-8\">\n" +
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no\">\n" +
        "<style>\n" +
        "@import url('https://fonts.googleapis.com/css2?family=Creepster&family=Permanent+Marker&display=swap');\n" +
        "body { margin: 0; padding: 0; background-color: #050a10; background-image: linear-gradient(rgba(0, 255, 170, 0.05) 1px, transparent 1px), linear-gradient(90deg, rgba(0, 255, 170, 0.05) 1px, transparent 1px); background-size: 20px 20px; color: #ffffff; font-family: 'Permanent Marker', cursive, sans-serif; text-align: center; display: flex; flex-direction: column; justify-content: center; align-items: center; height: 100vh; overflow: hidden; position: relative; }\n" +
        ".circuit-lines { position: absolute; top: 0; left: 0; width: 100%; height: 100%; pointer-events: none; background: radial-gradient(circle at 10% 90%, rgba(57, 255, 20, 0.1) 0%, transparent 20%), radial-gradient(circle at 90% 10%, rgba(0, 255, 255, 0.1) 0%, transparent 20%); z-index: 1; }\n" +
        ".binary-bg { position: absolute; font-family: monospace; color: rgba(57, 255, 20, 0.1); font-size: 12px; line-height: 1; letter-spacing: 2px; z-index: 0; text-align: left; }\n" +
        ".binary-left { top: 10%; left: 5%; }\n" +
        ".binary-right { bottom: 10%; right: 5%; }\n" +
        ".math-symbols { position: absolute; color: rgba(0, 255, 255, 0.3); font-family: serif; z-index: 1; }\n" +
        ".sym1 { top: 15%; left: 10%; font-size: 30px; color: #39FF14; }\n" +
        ".sym2 { bottom: 20%; left: 15%; font-size: 40px; }\n" +
        ".sym3 { bottom: 10%; right: 15%; font-size: 50px; color: #39FF14; }\n" +
        ".content { z-index: 2; position: relative; width: 90%; max-width: 600px; }\n" +
        "h1 { font-family: 'Creepster', cursive, sans-serif; font-size: 4rem; margin: 0; color: #39FF14; text-transform: uppercase; letter-spacing: 2px; text-shadow: 0 0 5px #39FF14, 0 0 10px #39FF14, 0 0 20px #39FF14, 0 0 40px #39FF14, 0 0 80px #39FF14; line-height: 1; }\n" +
        "h2 { font-size: 1.8rem; color: #00FFFF; margin: 10px 0 20px 0; text-shadow: 0 0 5px #00FFFF, 0 0 10px #00FFFF, 0 0 20px #00FFFF; }\n" +
        ".equation { font-size: 3rem; color: #39FF14; margin-bottom: 30px; text-shadow: 0 0 5px #39FF14, 0 0 15px #39FF14, 0 0 30px #39FF14; }\n" +
        ".buttons { display: flex; flex-direction: column; gap: 15px; width: 100%; align-items: center; }\n" +
        "button { background: rgba(5, 10, 16, 0.8); border: 2px solid #39FF14; color: #39FF14; padding: 12px 20px; font-size: 1.2rem; font-family: 'Permanent Marker', cursive, sans-serif; cursor: pointer; text-transform: uppercase; letter-spacing: 2px; border-radius: 5px; width: 80%; max-width: 300px; transition: all 0.3s ease; box-shadow: 0 0 10px rgba(57, 255, 20, 0.2); }\n" +
        "button:hover, button:active { background: #39FF14; color: #050a10; box-shadow: 0 0 20px #39FF14; transform: scale(1.05); }\n" +
        "button.secondary { border-color: #00FFFF; color: #00FFFF; box-shadow: 0 0 10px rgba(0, 255, 255, 0.2); }\n" +
        "button.secondary:hover, button.secondary:active { background: #00FFFF; color: #050a10; box-shadow: 0 0 20px #00FFFF; transform: scale(1.05); }\n" +
        "</style>\n" +
        "</head>\n" +
        "<body>\n" +
        "<div class=\"circuit-lines\"></div>\n" +
        "<div class=\"binary-bg binary-left\">010101<br>101010<br>010101</div>\n" +
        "<div class=\"binary-bg binary-right\">101010<br>010101<br>101010</div>\n" +
        "<div class=\"math-symbols sym1\">∫ = √π</div>\n" +
        "<div class=\"math-symbols sym2\">x y</div>\n" +
        "<div class=\"math-symbols sym3\">Σ</div>\n" +
        "<div class=\"content\">\n" +
        "<h1>MATH HACKER</h1>\n" +
        "<h2>Más Mods vienen en camino</h2>\n" +
        "<div class=\"equation\">T=2<sup>n</sup>/R</div>\n" +
        "<div class=\"buttons\">\n" +
        "<button onclick=\"Android.ocultar()\">Ocultar</button>\n" +
        "<button class=\"secondary\" onclick=\"Android.noMostrar()\">No volver a mostrar</button>\n" +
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
                        if (!popupMostrado) {
                            popupMostrado = true;
                            showPopup(activity);
                        }
                    }
                });
            } else {
                showPopup(context);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void showPopup(final Context context) {
        try {
            if (context == null) return;
            SharedPreferences prefs = context.getSharedPreferences("math_hacker_prefs", Context.MODE_PRIVATE);
            if (!prefs.getBoolean("show_popup", true)) return;

            WebView webView = new WebView(context);
            webView.getSettings().setJavaScriptEnabled(true);

            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setView(webView);
            final AlertDialog dialog = builder.create();

            webView.addJavascriptInterface(new WebAppInterface(context, dialog), "Android");
            webView.loadDataWithBaseURL(null, HTML_POPUP, "text/html", "UTF-8", null);

            dialog.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class WebAppInterface {
        Context mContext;
        AlertDialog mDialog;

        WebAppInterface(Context c, AlertDialog d) {
            mContext = c;
            mDialog = d;
        }

        @JavascriptInterface
        public void ocultar() {
            try {
                if (mDialog != null && mDialog.isShowing()) mDialog.dismiss();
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
