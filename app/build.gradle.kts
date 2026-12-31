import java.security.KeyStore

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Version façon commune (guide de style, § 13) : X.Y décidé dans gradle.properties,
// N = numéro de fabrication de GitHub Actions (1 sur un ordinateur).
val numeroFabrication = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
val versionXY = providers.gradleProperty("mardi.version").get()

// Vraie clé de signature : seulement si GitHub Actions la fournit (fusion dans main).
// Sans elle, l'app devient une app d'essai (« ….mardimcfly.dev »), signée avec la clé d'essai
// publique de keystore/ : elle s'installe à côté de la vraie app, sans la remplacer.
val fichierCle: File? = System.getenv("KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
val motDePasseCle = System.getenv("KEYSTORE_PASSWORD").orEmpty()

android {
    namespace = "io.github.auborddulit.mardimcfly"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.auborddulit.mardimcfly"
        minSdk = 29 // Android 10
        targetSdk = 37
        versionCode = numeroFabrication
        versionName = "$versionXY.$numeroFabrication"
        if (fichierCle == null) {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
    }

    signingConfigs {
        create("mardi") {
            if (fichierCle != null) {
                storeFile = fichierCle
                storePassword = motDePasseCle
                // Sans KEY_ALIAS, on prend la première clé du fichier.
                keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
                    ?: KeyStore.getInstance(fichierCle, motDePasseCle.toCharArray()).aliases().nextElement()
                keyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: motDePasseCle
            } else {
                storeFile = rootProject.file("keystore/essai.keystore")
                storePassword = "mardiessai"
                keyAlias = "essai"
                keyPassword = "mardiessai"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("mardi")
        }
        debug {
            signingConfig = signingConfigs.getByName("mardi")
        }
    }

    buildFeatures {
        compose = true
    }
    androidResources {
        // L'app parle anglais et français : pas la peine d'emporter les textes des bibliothèques
        // dans cent autres langues.
        localeFilters += listOf("en", "fr")
    }
    testOptions {
        unitTests {
            // Les essais d'écran (CapturesTest) dessinent les vrais écrans, avec leurs textes et leurs icônes.
            isIncludeAndroidResources = true
            all { it.systemProperty("roborazzi.test.record", "true") }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    dependenciesInfo {
        // Pas de bloc de dépendances chiffré par Google (exigence F-Droid).
        includeInApk = false
        includeInBundle = false
    }
}

// « Quoi de neuf » lit le journal des changements du dépôt : il est copié dans l'app à chaque fabrication.
val copierLeJournal = tasks.register<Copy>("copierLeJournal") {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("journal"))
}
android.sourceSets.getByName("main").assets.directories.add(layout.buildDirectory.dir("journal").get().asFile.path)
tasks.named("preBuild") { dependsOn(copierLeJournal) }

dependencies {
    // Kit graphisme commun (sous-module kit-graphisme-app/) : thème, couleurs, police Outfit, composants.
    implementation(project(":kit-compose"))

    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")

    testImplementation("junit:junit:4.13.2")
    // Pour dessiner les écrans en image sans téléphone (essais seulement, rien de tout cela n'est dans l'APK).
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.85.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.85.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
