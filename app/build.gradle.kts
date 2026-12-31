import java.security.KeyStore

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Numéro de fabrication fourni par GitHub Actions (1 sur un ordinateur)
val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
val versionPrefix = providers.gradleProperty("tdu.version").get()

// Vraie clé de signature : seulement si GitHub Actions la fournit (secrets KEYSTORE_BASE64 et
// KEYSTORE_PASSWORD, KEY_ALIAS facultatif). Sans elle, l'appli devient une appli d'essai
// (« ….traitdunion.dev ») signée avec la clé d'essai publique de keystore/.
val keystoreFile: File? = System.getenv("KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
val keystorePassword = System.getenv("KEYSTORE_PASSWORD").orEmpty()

// Les icônes ne sont pas dans le dépôt : outils/generer.py les récupère dans le dépôt de chaque app
// et fabrique les ressources du pack dans app/genere/.
val dossierGenere = layout.projectDirectory.dir("genere")
val genererIcones by tasks.registering(Exec::class) {
    description = "Récupère les dessins au trait des apps et fabrique les ressources du pack."
    workingDir = rootDir
    val local = providers.gradleProperty("tdu.dessins").orNull
    commandLine(listOf("python3", "outils/generer.py", dossierGenere.asFile.path) + (local?.let { listOf("--local", it) } ?: emptyList()))
    outputs.dir(dossierGenere)
    outputs.upToDateWhen { false }
}

// Le journal des changements sert aussi à l'écran « Quoi de neuf ».
val copierJournal by tasks.registering(Copy::class) {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("journal"))
}

android {
    namespace = "io.github.auborddulit.traitdunion"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.auborddulit.traitdunion"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = "$versionPrefix.$buildNumber"
        if (keystoreFile == null) {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
    }

    // Deux packs, fabriqués ensemble avec les mêmes dessins : trait blanc (Trait d'Union), et trait noir
    // pour les fonds d'écran clairs (Trait d'Union noir, une app à part, comme chez Arcticons).
    flavorDimensions += "trait"
    productFlavors {
        create("blanc") { dimension = "trait" }
        create("noir") {
            dimension = "trait"
            applicationIdSuffix = ".noir"
        }
    }

    signingConfigs {
        create("tdu") {
            if (keystoreFile != null) {
                storeFile = keystoreFile
                storePassword = keystorePassword
                // Sans KEY_ALIAS, on prend la première clé du fichier : le même .jks que les autres apps convient.
                keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
                    ?: KeyStore.getInstance(keystoreFile, keystorePassword.toCharArray()).aliases().nextElement()
                keyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: keystorePassword
            } else {
                storeFile = rootProject.file("keystore/dev.keystore")
                storePassword = "traitdev"
                keyAlias = "trait"
                keyPassword = "traitdev"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("tdu")
        }
        debug {
            signingConfig = signingConfigs.getByName("tdu")
        }
    }

    sourceSets {
        getByName("main") {
            res.srcDir(dossierGenere.dir("res"))
            assets.srcDir(dossierGenere.dir("assets"))
            assets.srcDir(layout.buildDirectory.dir("journal"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    dependenciesInfo {
        // Pas de bloc de dépendances chiffré par Google (exigence F-Droid).
        includeInApk = false
        includeInBundle = false
    }
}

// L'APK au trait noir, sous le nom publié à côté de TraitDUnion.apk (.github/workflows/build.yml).
val preparerNoir by tasks.registering(Copy::class) {
    dependsOn("assembleNoirRelease")
    from(layout.buildDirectory.file("outputs/apk/noir/release/app-noir-release.apk"))
    into(layout.buildDirectory.dir("noir"))
    rename { "TraitDUnionNoir.apk" }
}

tasks.named("preBuild") {
    dependsOn(genererIcones, copierJournal)
}

dependencies {
    // Kit graphisme commun (sous-module kit-graphisme-app/) : thème, couleurs, police Outfit, composants.
    implementation(project(":kit-compose"))

    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
}
