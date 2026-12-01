package app.morphe.patches.mathhacker

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import com.android.tools.smali.dexlib2.AccessFlags

val mathematicalHackerPatch = bytecodePatch(
    name = "Math Hacker Popup Universal",
    description = "Inyecta un popup con múltiples métodos de búsqueda.",
    default = false
) {
    extendWith("extensions/extension.mpe")
    execute {
        // Red de seguridad 1: Application.onCreate
        val appOnCreate = Fingerprint(
            returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED),
            name = "onCreate", custom = { _, classDef -> classDef.superclass?.contains("Application;") == true }
        )

        // Red de seguridad 2: Application.attachBaseContext (muy común en apps ofuscadas)
        val appAttach = Fingerprint(
            returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED),
            name = "attachBaseContext", parameters = listOf("Landroid/content/Context;"),
            custom = { _, classDef -> classDef.superclass?.contains("Application;") == true }
        )

        // Red de seguridad 3: Activity.onCreate
        val actOnCreate = Fingerprint(
            returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED),
            name = "onCreate", parameters = listOf("Landroid/os/Bundle;"),
            custom = { _, classDef -> classDef.superclass?.contains("Activity;") == true }
        )

        // Red de seguridad 4: Activity.onPostCreate (más seguro que onCreate para ventanas)
        val actOnPostCreate = Fingerprint(
            returnType = "V", accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.PROTECTED),
            name = "onPostCreate", parameters = listOf("Landroid/os/Bundle;"),
            custom = { _, classDef -> classDef.superclass?.contains("Activity;") == true }
        )

        val fingerprints = listOf(
            appOnCreate to "p0",
            appAttach to "p1", 
            actOnCreate to "p0",
            actOnPostCreate to "p0"
        )

        var injected = false

        for ((fingerprint, contextReg) in fingerprints) {
            try {
                val match = fingerprint.matchOrNull()
                if (match != null) {
                    match.method.addInstructions(
                        0,
                        """
                            invoke-static { $contextReg }, Lapp/morphe/extension/mathhacker/MathHackerPopup;->init(Landroid/content/Context;)V
                        """
                    )
                    injected = true
                    break
                }
            } catch (e: Throwable) {
                // Si falla este, intenta el siguiente
            }
        }

        if (!injected) {
            throw Exception("No se encontró ningún punto de inyección. Esta app podría estar fuertemente protegida.")
        }
    }
}
