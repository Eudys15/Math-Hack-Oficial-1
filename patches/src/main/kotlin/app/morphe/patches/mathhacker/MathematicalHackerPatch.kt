package app.morphe.patches.mathhacker

import app.morphe.patcher.data.BytecodeContext
import app.morphe.patcher.data.ResourceContext
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.fingerprint.MethodFingerprint
import app.morphe.patcher.patch.BytecodePatch
import app.morphe.patcher.patch.ResourcePatch
import app.morphe.patcher.patch.Patch

// 1. FINGERPRINT: Busca la pantalla que tenga "setContentView" en un método onCreate
internal val UniversalOnCreateFingerprint = MethodFingerprint(
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    strings = listOf("setContentView")
)

// 2. RESOURCE PATCH: Escribe el HTML directamente en la carpeta assets
@Patch(
    name = "Math Hacker Resource",
    description = "Inyecta el HTML en assets"
)
object MathHackerResourcePatch : ResourcePatch() {
    override fun execute(context: ResourceContext) {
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
        java.io.File(assetsDir, "popup.html").writeText(htmlContent)
    }
}

// 3. BYTECODE PATCH: Inyecta el WebView en el código
@Patch(
    name = "Math Hacker Super Popup",
    description = "Muestra la ventana emergente al abrir la app.",
    dependencies = [MathHackerResourcePatch::class]
)
object MathHackerPatch : BytecodePatch(
    setOf(UniversalOnCreateFingerprint)
) {
    override fun execute(context: BytecodeContext) {
        val result = UniversalOnCreateFingerprint.result ?: return
        val method = result.mutableMethod
        val implementation = method.implementation ?: return
        
        // Calcular registros extra
        val newLocals = implementation.registerCount + 7
        implementation.registerCount = newLocals

        val vStart = newLocals - 7
        val v0 = "v${vStart}"
        val v1 = "v${vStart + 1}"
        val v2 = "v${vStart + 2}"
        val v3 = "v${vStart + 3}"

        val smali = """
            new-instance $v0, Landroid/app/Dialog;
            invoke-direct {$v0, p0}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V
            
            invoke-virtual {$v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;
            move-result-object $v1
            const/4 $v2, 0x1
            invoke-virtual {$v1, $v2}, Landroid/view/Window;->requestFeature(I)V

            new-instance $v1, Landroid/webkit/WebView;
            invoke-direct {$v1, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V
            
            invoke-virtual {$v1}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;
            move-result-object $v3
            const/4 $v2, 0x1
            invoke-virtual {$v3, $v2}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V
            invoke-virtual {$v3, $v2}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V

            const-string $v2, "file:///android_asset/popup.html"
            invoke-virtual {$v1, $v2}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
            
            invoke-virtual {$v0, $v1}, Landroid/app/Dialog;->setContentView(Landroid/view/View;)V
            
            invoke-virtual {$v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;
            move-result-object $v1
            const/4 $v2, -0x1
            invoke-virtual {$v1, $v2}, Landroid/view/Window;->setBackgroundDrawableResource(I)V
            
            invoke-virtual {$v0}, Landroid/app/Dialog;->show()V
        """.trimIndent()

        method.addInstructions(0, smali)
    }
}
