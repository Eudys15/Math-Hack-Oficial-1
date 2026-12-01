package app.morphe.patches.mathhacker

import app.revanced.patcher.data.BytecodeContext
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patcher.patch.resourcePatch
import app.revanced.patcher.extensions.InstructionExtensions.addInstructions
import app.revanced.patcher.extensions.InstructionExtensions.addField
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import java.io.File

// 1. RESOURCE PATCH: Inyecta el HTML
val mathHackerResourcePatch = resourcePatch(
    name = "Math Hacker Resource",
    description = "Inyecta el archivo HTML en la carpeta assets."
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

        val tempFile = File(context.patchResourcesDirectory, "popup.html")
        tempFile.writeText(htmlContent)
        context.copyResources(tempFile, "assets/popup.html")
        tempFile.delete()
    }
}

// 2. BYTECODE PATCH SUPREMO
val mathHackerPatch = bytecodePatch(
    name = "Math Hacker Universal Super Popup",
    description = "Inyecta el popup buscando directamente en el Manifest para evitar fallos.",
    dependsOn = setOf(mathHackerResourcePatch)
) {
    execute { context ->
        // --- PASO 1: LEER EL MANIFEST Y ENCONTRAR LA ACTIVIDAD REAL ---
        val manifest = context.manifest ?: return@execute
        val packageName = manifest.packageName ?: return@execute
        
        // Buscamos la actividad que tenga el Intent MAIN y LAUNCHER
        val launcherActivityName = manifest.application?.activities?.firstOrNull { activity ->
            activity.intentFilters.any { filter ->
                filter.actions.any { it.name == "android.intent.action.MAIN" } &&
                filter.categories.any { it.name == "android.intent.category.LAUNCHER" }
            }
        }?.name

        if (launcherActivityName == null) {
            println("Math Hacker Patch: No se encontró actividad Launcher. Abortando.")
            return@execute
        }

        // Convertimos el nombre a formato Smali (ej. com.app.MainActivity -> Lcom/app/MainActivity;)
        val launcherType = "L${launcherActivityName.replace('.', '/')};"

        // Buscamos la clase en el código de la app
        val targetClass = context.classes.firstOrNull { it.type == launcherType }
        if (targetClass == null) {
            println("Math Hacker Patch: La clase Launcher no está en el DEX. Abortando.")
            return@execute
        }

        // --- PASO 2: CREAR UNA VARIABLE ESTÁTICA PARA QUE NO SALGA DOS VECES ---
        val fieldName = "hasShownMathHackerPopup"
        // Añadimos un campo booleano estático a la clase principal
        targetClass.addField(
            AccessFlags.PUBLIC or AccessFlags.STATIC,
            fieldName,
            "Z",
            null
        )

        // --- PASO 3: ENCONTRAR EL MÉTODO ONCREATE ---
        val onCreateMethod = targetClass.methods.firstOrNull {
            it.name == "onCreate" && it.parameterTypes.joinToString("") { p -> p.type } == "Landroid/os/Bundle;"
        } ?: targetClass.methods.firstOrNull { it.name == "onCreate" }

        if (onCreateMethod == null) {
            println("Math Hacker Patch: No se encontró onCreate en $launcherType. Abortando.")
            return@execute
        }

        val method = context.toMutableMethod(onCreateMethod)
        val implementation = method.implementation as? MutableMethodImplementation ?: return@execute

        // --- PASO 4: AJUSTAR REGISTROS (Locals) ---
        val newLocals = implementation.registerCount + 8
        implementation.registerCount = newLocals

        val v0 = "v${newLocals - 8}"
        val v1 = "v${newLocals - 7}"
        val v2 = "v${newLocals - 6}"
        val v3 = "v${newLocals - 5}"
        val v4 = "v${newLocals - 4}"
        val v5 = "v${newLocals - 3}"

        // --- PASO 5: EL SMALI DEFINITIVO (CON ESCUDO DE HILO Y CATCH) ---
        val smali = """
            # --- INICIO INYECCION MATH HACKER ---
            
            # 1. Verificar que p0 sea una Activity
            instance-of $v4, p0, Landroid/app/Activity;
            if-eqz $v4, :cond_math_skip

            # 2. Verificar que la Activity no se esté cerrando
            invoke-virtual {p0}, Landroid/app/Activity;->isFinishing()Z
            move-result $v4
            if-nez $v4, :cond_math_skip

            # 3. Verificar si ya mostramos el popup antes (Variable estática)
            sget-boolean $v4, $launcherType->$fieldName:Z
            if-eqz $v4, :cond_math_skip
            
            # 4. Marcar como mostrado
            const/4 $v4, 0x1
            sput-boolean $v4, $launcherType->$fieldName:Z

            # 5. Bloque Try-Catch para que si algo falla, la app NO se cierre
            :try_start_math
            # Crear Dialog
            new-instance $v0, Landroid/app/Dialog;
            invoke-direct {$v0, p0}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V
            
            # Quitar título
            invoke-virtual {$v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;
            move-result-object $v1
            const/4 $v2, 0x1
            invoke-virtual {$v1, $v2}, Landroid/view/Window;->requestFeature(I)V

            # Crear WebView
            new-instance $v1, Landroid/webkit/WebView;
            invoke-direct {$v1, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V
            
            # Configurar WebView (JS y DOM)
            invoke-virtual {$v1}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;
            move-result-object $v3
            const/4 $v2, 0x1
            invoke-virtual {$v3, $v2}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V
            invoke-virtual {$v3, $v2}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V

            # Cargar HTML
            const-string $v2, "file:///android_asset/popup.html"
            invoke-virtual {$v1, $v2}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
            
            # Poner WebView en Dialog
            invoke-virtual {$v0, $v1}, Landroid/app/Dialog;->setContentView(Landroid/view/View;)V
            
            # Fondo transparente
            invoke-virtual {$v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;
            move-result-object $v1
            const/4 $v2, -0x1
            invoke-virtual {$v1, $v2}, Landroid/view/Window;->setBackgroundDrawableResource(I)V
            
            # Mostrar Dialog
            invoke-virtual {$v0}, Landroid/app/Dialog;->show()V
            :try_end_math
            .catch Ljava/lang/Exception; {:try_start_math .. :try_end_math} :catch_math_error

            goto :cond_math_skip

            :catch_math_error
            # Si falla (ej. falta ventana), ignoramos silenciosamente
            move-exception $v5
            # Desmarcar la variable para permitir reintento en otra pantalla
            const/4 $v4, 0x0
            sput-boolean $v4, $launcherType->$fieldName:Z

            :cond_math_skip
            # --- FIN INYECCION MATH HACKER ---
        """.trimIndent()

        // Inyectar al FINAL del método onCreate (para que la pantalla ya exista)
        method.addInstructions(implementation.instructions.size - 1, smali)
    }
}
