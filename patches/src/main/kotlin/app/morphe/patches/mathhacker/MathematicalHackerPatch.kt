package app.morphe.patches.mathhacker

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.annotation.Patch
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import com.android.tools.smali.dexlib2.Opcode
import java.io.File

internal object UniversalOnCreateFingerprint : Fingerprint(
    name = "UniversalOnCreateFingerprint",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    opcodes = listOf(Opcode.INVOKE_VIRTUAL),
    strings = listOf("setContentView")
)

val mathHackerResourcePatch = rawResourcePatch(
    name = "Inject Math Hacker Popup HTML",
    description = "Añade el archivo popup.html a la carpeta assets."
) {
    execute { context ->
        val htmlFile = File(context.patcherConfig.patchResourcesDirectory, "assets/popup.html")
        if (htmlFile.exists()) {
            context.copyResources(htmlFile, "assets/popup.html")
        } else {
            throw IllegalStateException("CRITICAL ERROR: popup.html no encontrado.")
        }
    }
}

@Patch(
    name = "Math Hacker Super Popup",
    description = "Inyecta un popup WebView a prueba de balas.",
    compatiblePackages = []
)
val mathHackerPatch = bytecodePatch(
    name = "Math Hacker Super Popup",
    description = "Inyecta un popup WebView a prueba de balas.",
    dependsOn = setOf(mathHackerResourcePatch)
) {
    execute { context ->
        val mainActivityMethod = UniversalOnCreateFingerprint.result?.mutableMethod ?: return@execute

        val implementation = mainActivityMethod.implementation ?: return@execute
        val locals = implementation.registerCount
        val newLocals = locals + 7
        implementation.registerCount = newLocals

        val vStart = newLocals - 7
        val v0 = "v${vStart}"
        val v1 = "v${vStart + 1}"
        val v2 = "v${vStart + 2}"
        val v3 = "v${vStart + 3}"

        val popupSmali = """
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

        mainActivityMethod.addInstructions(0, popupSmali)
    }
}
