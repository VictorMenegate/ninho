import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Sem google-services.json o app compila igual e conversa com os emuladores do Firebase.
val temFirebase = file("google-services.json").exists()
if (temFirebase) apply(plugin = "com.google.gms.google-services")

val chave = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

// Cada commit é uma versão: o número só cresce, e é por ele que o app sabe que há outra mais nova.
val commits = providers.exec {
    commandLine("git", "rev-list", "--count", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim().toIntOrNull() ?: 1

android {
    namespace = "com.victormenegate.ninho"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.victormenegate.ninho"
        minSdk = 26
        targetSdk = 37
        versionCode = commits
        versionName = "1.$commits"
        buildConfigField("boolean", "EMULADOR", "${!temFirebase}")
        // De onde o app baixa a versão nova que `scripts/lancar.sh` publicou. Vazio, ele não procura.
        buildConfigField("String", "VERSOES", "\"${chave.getProperty("versoes").orEmpty()}\"")
        buildConfigField("boolean", "LOJA", "false")
    }

    if (!chave.isEmpty) {
        signingConfigs.create("pessoal") {
            storeFile = file(chave.getProperty("arquivo"))
            storePassword = chave.getProperty("senha")
            keyAlias = chave.getProperty("apelido")
            keyPassword = chave.getProperty("senha")
        }
        buildTypes.configureEach { signingConfig = signingConfigs.getByName("pessoal") }
    }

    buildTypes.getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
    // O mesmo app para a Play Store, sem o que ela não aceita (src/play). Sai por `scripts/loja.sh`.
    buildTypes.create("play") {
        initWith(buildTypes.getByName("release"))
        matchingFallbacks += "release"
        buildConfigField("boolean", "LOJA", "true")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Preços, efeitos e truques do filhote: o mesmo arquivo que o servidor usa.
    sourceSets.getByName("main").assets.srcDir("../servidor/src/contrato")

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.maxHeapSize = "2g"
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
        }
    }
}

// Fora da loja, é o próprio app que busca e instala as versões novas.
androidComponents.onVariants { if (it.buildType != "play") it.sources.kotlin?.addStaticSourceDirectory("src/fora/java") }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.glance:glance-appwidget:1.2.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")

    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-installations")

    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.2.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.83.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.83.0")
    testImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
