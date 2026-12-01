package app.morphe.patches.mathhacker

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import com.android.tools.smali.dexlib2.AccessFlags

val mainActivityName = mutableListOf<String>()

// Parche oculto para leer el manifiesto
val manifestReaderPatch = resourcePatch(
    name = "Read Manifest",
    description = "Extrae la actividad principal del manifiesto",
    default = false,
    use = false
) {
    execute {
        try {
            val manifestFile = get("AndroidManifest.xml")
            val content = manifestFile.readText()
            val regex = """<activity[^>]*android:name="([^"]+)"[^>]*>.*?<intent-filter>.*?<action android:name="android.intent.action.MAIN".*?<category android:name="android.intent.category.LAUNCHER".*?</intent-filter>""".toRegex(RegexOption.DOT_MATCHES_ALL)
            val match = regex.find(content)
            if (match != null) {
                var activityName = match.groupValues[1]
                if (activityName.startsWith(".")) {
                    val packageName = content.substringAfter("package=\"").substringBefore("\"")
                    activityName = packageName + activityName
                }
                mainActivityName.add(activityName)
            }
        } catch (e: Exception) {}
    }
}

val mathematicalHackerPatch = bytecodePatch(
    name = "Math Hacker Popup Universal",
    description = "Inyecta un popup con múltiples métodos de búsqueda.",
    default = false
) {
    dependsOn(manifestReaderPatch)
    extendWith("extensions/extension.mpe")
    
    execute {
        var injected = false

        // 1. Intentar en la MainActivity exacta que dice el Manifiesto
        if (mainActivityName.isNotEmpty()) {
            val activityName = mainActivityName.first()
            val smaliName = "L" + activityName.replace('.', '/') + ";"
            try {
                val fp = Fingerprint(
                    returnType = "V",
                    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED),
                    name = "onCreate",
                    parameters = listOf("Landroid/os/Bundle;"),
                    definingClass = smaliName
                )
                val match = fp.matchOrNull()
                if (match != null) {
                    match.method.addInstructions(0, "invoke-static { p0 }, Lapp/morphe/extension/mathhacker/MathHackerPopup;->showPopup(Landroid/content/Context;)V")
                    injected = true
                }
            } catch (e: Exception) {}
        }

        // 2. Buscadores agresivos (Inmunes a la ofuscación de clases)
        if (!injected) {
            val aggressiveFallbacks = listOf(
                // Busca attachBaseContext en cualquier Application
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "attachBaseContext", parameters = listOf("Landroid/content/Context;")) to "p1",
                // Busca onCreate() de Application
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "onCreate") to "p0",
                // Busca cualquier onCreate(Bundle) de cualquier Activity (incluso si la clase tiene nombre raro)
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "onCreate", parameters = listOf("Landroid/os/Bundle;")) to "p0"
            )

            for ((fp, reg) in aggressiveFallbacks) {
                try {
                    val match = fp.matchOrNull()
                    if (match != null) {
                        // Si es onCreate() de Application, usamos init(). Si es Activity, usamos showPopup()
                        val methodToCall = if (fp.name == "onCreate" && (fp.parameters == null || fp.parameters.isEmpty())) "init" else "showPopup"
                        match.method.addInstructions(0, "invoke-static { $reg }, Lapp/morphe/extension/mathhacker/MathHackerPopup;->$methodToCall(Landroid/content/Context;)V")
                        injected = true
                        break
                    }
                } catch (e: Exception) {}
            }
        }

        if (!injected) {
            throw Exception("No se encontró ningún punto de inyección compatible.")
        }
    }
}
