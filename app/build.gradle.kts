plugins {
    // Monta o app Android.
    alias(libs.plugins.android.application)
    // Compila o código Kotlin.
    alias(libs.plugins.kotlin.android)

    // Liga o app ao projeto Firebase descrito no google-services.json.
    id("com.google.gms.google-services")
}

android {
    // Pacote do código.
    namespace = "br.com.mcoder.primeiroprojeto"
    // Versão do Android usada para compilar.
    compileSdk = 36

    defaultConfig {
        // Identidade do app instalado.
        applicationId = "br.com.mcoder.primeiroprojeto"
        // Android mais antigo aceito: 8.0.
        minSdk = 26
        // Versão para a qual o app foi ajustado.
        targetSdk = 36
        // Número interno da versão.
        versionCode = 1
        // Versão mostrada para a pessoa.
        versionName = "1.0"

        // Classe que roda os testes no celular.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // A versão de release ainda não encolhe o código.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    buildFeatures {
        // Gera classes de acesso aos layouts, como ActivityMainBinding.
        viewBinding = true
        // Gera BuildConfig, usado para saber se é versão de teste.
        buildConfig = true
    }
    compileOptions {
        // Java 21 para o código Java gerado.
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        // Kotlin também mira o Java 21.
        jvmTarget = "21"
    }
}

dependencies {
    // Funções básicas do AndroidX.
    implementation(libs.androidx.core.ktx)
    // Compatibilidade com telas antigas.
    implementation(libs.androidx.appcompat)
    // Botões, cards e campos do Material.
    implementation(libs.material)
    // Tela base com borda a borda.
    implementation(libs.androidx.activity)
    // Posicionamento dos elementos na tela principal.
    implementation(libs.androidx.constraintlayout)
    // Testes que rodam no computador.
    testImplementation(libs.junit)
    // Testes que rodam no celular.
    androidTestImplementation(libs.androidx.junit)
    // Toques automáticos nos testes de tela.
    androidTestImplementation(libs.androidx.espresso.core)

    // Lista de versões do Firebase. As linhas abaixo não repetem o número.
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))

    // Medição de uso. Não guarda o diário.
    implementation("com.google.firebase:firebase-analytics")

    // Gemini, usado só nas frases motivacionais.
    implementation("com.google.firebase:firebase-ai")
    // Conferência do app na versão de teste.
    implementation("com.google.firebase:firebase-appcheck-debug")
    // Conferência do app na versão instalada pela loja.
    implementation("com.google.firebase:firebase-appcheck-playintegrity")

    // Corrotinas ligadas ao ciclo de vida das telas.
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
}
