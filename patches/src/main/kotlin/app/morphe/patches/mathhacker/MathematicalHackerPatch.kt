package app.morphe.patches.mathhacker

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import com.android.tools.smali.dexlib2.AccessFlags
import java.io.File

// Variable global para guardar el nombre de la actividad principal
val mainActivityName = mutableListOf<String>()

// Parche 1: Leer el AndroidManifest.xml para encontrar la MainActivity
val manifestReaderPatch = resourcePatch(
    name = "Read Manifest",
    description = "Extrae la actividad principal del manifiesto"
) {
    execute {
        try {
            val manifestFile = File(context.getFile("AndroidManifest.xml").path)
            val content = manifestFile.readText()
            
            // Regex para buscar la activity con MAIN y LAUNCHER
            val regex = """<activity[^>]*android:name="([^"]+)"[^>]*>.*?<intent-filter>.*?<action android:name="android.intent.action.MAIN".*?<category android:name="android.intent.category.LAUNCHER".*?</intent-filter>""".toRegex(RegexOption.DOT_MATCHES_ALL)
            val match = regex.find(content)
            
            if (match != null) {
                var activityName = match.groupValues[1]
                // Si el nombre empieza con punto, le añadimos el paquete
                if (activityName.startsWith(".")) {
                    val packageName = content.substringAfter("package=\"").substringBefore("\"")
                    activityName = packageName + activityName
                }
                mainActivityName.add(activityName)
            }
        } catch (e: Exception) {
            // Si falla, no hacemos nada
        }
    }
}

// Parche 2: Inyectar en la clase principal
val mathematicalHackerPatch = bytecodePatch(
    name = "Math Hacker Popup Universal",
    description = "Inyecta un popup con múltiples métodos de búsqueda.",
    default = false
) {
    dependsOn(manifestReaderPatch)
    extendWith("extensions/extension.mpe")
    
    execute {
        var injected = false

        // Estrategia 1: Usar el nombre de la MainActivity del manifiesto
        if (mainActivityName.isNotEmpty()) {
            val activityName = mainActivityName.first()
            val smaliName = "L" + activityName.replace('.', '/') + ";"
            
            try {
                val fingerprint = Fingerprint(
                    returnType = "V",
                    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED),
                    name = "onCreate",
                    parameters = listOf("Landroid/os/Bundle;"),
                    custom = { _, classDef -> classDef.type == smaliName }
                )
                
                val match = fingerprint.matchOrNull()
                if (match != null) {
                    match.method.addInstructions(
                        0,
                        """
                            invoke-static { p0 }, Lapp/morphe/extension/mathhacker/MathHackerPopup;->showPopup(Landroid/content/Context;)V
                        """
                    )
                    injected = true
                }
            } catch (e: Exception) {}
        }

        // Estrategia 2: Si falla, usar los buscadores clásicos (Application, Activity, Flutter, React Native)
        if (!injected) {
            val fallbacks = listOf(
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "onCreate", custom = { _, c -> c.superclass?.contains("Application;") == true }),
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "onCreate", parameters = listOf("Landroid/os/Bundle;"), custom = { _, c -> c.superclass?.contains("Activity;") == true }),
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "onCreate", parameters = listOf("Landroid/os/Bundle;"), custom = { _, c -> c.superclass?.contains("FlutterActivity;") == true }),
                Fingerprint(returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED), name = "onCreate", parameters = listOf("Landroid/os/Bundle;"), custom = { _, c -> c.superclass?.contains("ReactActivity;") == true })
            )

            for (fp in fallbacks) {
                try {
                    val match = fp.matchOrNull()
                    if (match != null) {
                        val reg = if (fp.name == "attachBaseContext") "p1" else "p0"
                        match.method.addInstructions(
                            0,
                            """
                                invoke-static { $reg }, Lapp/morphe/extension/mathhacker/MathHackerPopup;->init(Landroid/content/Context;)V
                            """
                        )
                        injected = true
                        break
                    }
                } catch (e: Exception) {}
            }
        }

        if (!injected) {
            throw Exception("No se encontró la actividad principal ni un punto de inyección compatible.")
        }
    }
}
