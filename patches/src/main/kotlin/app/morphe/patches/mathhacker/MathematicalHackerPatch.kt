package app.morphe.patches.mathhacker

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import com.android.tools.smali.dexlib2.Opcode
import java.io.File

// Fingerprint: Busca cualquier método que sea onCreate (void, Bundle) y llame al super
internal object UniversalOnCreateFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    opcodes = listOf(Opcode.INVOKE_SUPER)
)

val mathHackerResourcePatch = resourcePatch(
    name = "Math Hacker Resource",
    description = "Inyecta el HTML en assets"
) {
    execute { context ->
        val htmlContent = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body { margin: 0; background-color: #050914; background-image: linear-gradient(rgba(57, 255, 20, 0.1) 1px, transparent 1px), linear-gradient(90deg, rgba(57, 255, 20, 0.1) 1px, transparent 1px); background-size: 20px 20px; font-family: 'Courier New', monospace; color: #fff; display: flex; justify-content: center; align-items: center; height: 100vh; }
                    .container { text-align: center; padding: 20px; background: rgba(0,0,0,0.8); border: 2px solid #39ff14; border-radius: 10px; box-shadow: 0 0 20px #39ff14; }
                    .title { font-family: 'Impact', sans-serif; font-size: 3em; color: #39ff14; margin: 0; text-shadow: 0 0 10px #39ff14; }
                    .subtitle { color: #00ffff; text-shadow: 0 0 8px #00ffff; font-weight: bold; margin: 10px 0; }
                    .formula { font-size: 2.5em; color: #39ff14; text-shadow: 0 0 10px #39ff14; margin: 15px 0; }
                    button { padding: 10px; font-weight: bold; border: none; border-radius: 5px; cursor: pointer; text-transform: uppercase; width: 100%; margin-top: 10px; }
                    .btn1 { background: #39ff14; color: #000; }
                    .btn2 { background: transparent; color: #00ffff; border: 2px solid #00ffff; }
                </style>
            </head>
            <body>
                <div class="container" id="popup">
                    <h1 class="title">MATH HACKER</h1>
                    <div class="subtitle">Más Mods vienen en camino</div>
                    <div class="formula">T=2ⁿ/R</div>
                    <button class="btn1" onclick="noAgain()">No volver a mostrar</button>
                    <button class="btn2" onclick="noNow()">No mostrar</button>
                </div>
                <script>
                    if (localStorage.getItem("ocultarMathHacker") === "true") document.getElementById("popup").style.display = "none";
                    function noAgain() { localStorage.setItem("ocultarMathHacker", "true"); document.getElementById("popup").style.display = "none"; }
                    function noNow() { document.getElementById("popup").style.display = "none"; }
                </script>
            </body>
            </html>
        """.trimIndent()
        
        val assetsDir = context["assets"].toFile()
        assetsDir.mkdirs()
        File(assetsDir, "popup.html").writeText(htmlContent)
    }
}

val mathHackerPatch = bytecodePatch(
    name = "Math Hacker Super Popup",
    description = "Muestra el popup usando memoria interna para no fallar.",
    dependencies = setOf(mathHackerResourcePatch)
) {
    execute { context ->
        val result = UniversalOnCreateFingerprint.resolve(context) ?: return@execute
        val method = result.mutableMethod
        val implementation = method.implementation ?: return@execute

        val newLocals = implementation.registerCount + 8
        implementation.registerCount = newLocals

        val smali = """
            # 1. Verificar que sea una Activity (Evita crash en Inshot)
            instance-of v4, p0, Landroid/app/Activity;
            if-eqz v4, :cond_skip

            # 2. Revisar si ya se mostró antes usando SharedPreferences (Memoria de Android)
            const-string v5, "math_hacker_prefs"
            const/4 v6, 0x0
            invoke-virtual {p0, v5, v6}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
            move-result-object v5

            const-string v6, "shown"
            const/4 v7, 0x0
            invoke-interface {v5, v6, v7}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z
            move-result v7
            if-eqz v7, :cond_skip

            # 3. Guardar en memoria que ya se mostró
            invoke-interface {v5}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences\$Editor;
            move-result-object v5
            const/4 v7, 0x1
            invoke-interface {v5, v6, v7}, Landroid/content/SharedPreferences\$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences\$Editor;
            move-result-object v5
            invoke-interface {v5}, Landroid/content/SharedPreferences\$Editor;->apply()V

            # 4. Bloque Try-Catch en Smali para evitar que la app se cierre si falla el dibujo
            :try_start
            new-instance v0, Landroid/app/Dialog;
            invoke-direct {v0, p0}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V
            invoke-virtual {v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;
            move-result-object v1
            const/4 v2, 0x1
            invoke-virtual {v1, v2}, Landroid/view/Window;->requestFeature(I)V

            new-instance v1, Landroid/webkit/WebView;
            invoke-direct {v1, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V
            invoke-virtual {v1}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;
            move-result-object v3
            invoke-virtual {v3, v2}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V
            invoke-virtual {v3, v2}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V

            const-string v2, "file:///android_asset/popup.html"
            invoke-virtual {v1, v2}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
            invoke-virtual {v0, v1}, Landroid/app/Dialog;->setContentView(Landroid/view/View;)V

            invoke-virtual {v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;
            move-result-object v1
            const/4 v2, -0x1
            invoke-virtual {v1, v2}, Landroid/view/Window;->setBackgroundDrawableResource(I)V
            invoke-virtual {v0}, Landroid/app/Dialog;->show()V
            :try_end
            .catch Ljava/lang/Exception; {:try_start .. :try_end} :catch_error

            goto :cond_skip

            :catch_error
            move-exception v0

            :cond_skip
        """.trimIndent()

        method.addInstructions(0, smali)
    }
}
