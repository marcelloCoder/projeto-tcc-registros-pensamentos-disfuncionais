// Arquivo da raiz. Declara os plugins, mas ainda não os aplica nos módulos.
plugins {
    // Plugin do Android, disponível para o módulo :app.
    alias(libs.plugins.android.application) apply false
    // Plugin do Kotlin, disponível para o módulo :app.
    alias(libs.plugins.kotlin.android) apply false

    // Plugin que lê o google-services.json do Firebase.
    id("com.google.gms.google-services") version "4.5.0" apply false
}
