import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// IDs de TESTE oficiais do Google AdMob (nunca clique em anúncio real durante o desenvolvimento).
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"

// IDs de produção e assinatura ficam fora do repositório, em android/keystore.properties
// (ou como -P / ~/.gradle/gradle.properties). Veja android/README.md.
val secrets = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String): String? =
    (secrets.getProperty(name) ?: providers.gradleProperty(name).orNull)?.takeIf { it.isNotBlank() }

val releaseAdmobAppId = secret("ONEWORD_ADMOB_APP_ID")
val releaseBannerId = secret("ONEWORD_ADMOB_BANNER_ID")

android {
    namespace = "com.oneword.rsvp"
    // Compose 1.13 exige compilar contra a API 37.1.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.oneword.rsvp"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            secret("ONEWORD_STORE_FILE")?.let { storeFile = rootProject.file(it) }
            storePassword = secret("ONEWORD_STORE_PASSWORD")
            keyAlias = secret("ONEWORD_KEY_ALIAS")
            keyPassword = secret("ONEWORD_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$testBannerId\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["admobAppId"] = releaseAdmobAppId ?: testAdmobAppId
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"${releaseBannerId ?: testBannerId}\"")
            if (secret("ONEWORD_STORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    androidResources {
        generateLocaleConfig = true
    }
}

kotlin {
    jvmToolchain(17)
}

// Trava: a versão de loja não pode sair com IDs de teste do AdMob nem sem assinatura.
tasks.configureEach {
    if (name == "bundleRelease" || name == "assembleRelease") {
        doFirst {
            val missing = listOf(
                "ONEWORD_ADMOB_APP_ID" to releaseAdmobAppId,
                "ONEWORD_ADMOB_BANNER_ID" to releaseBannerId,
                "ONEWORD_STORE_FILE" to secret("ONEWORD_STORE_FILE"),
            ).filter { it.second == null }.map { it.first }
            if (missing.isNotEmpty()) {
                throw GradleException("Build de loja bloqueado: faltam $missing em android/keystore.properties.")
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.billing.ktx)
    implementation(libs.jsoup)
    implementation(libs.pdfbox.android)
    // O pdfbox-android traz BouncyCastle 1.72, com CVEs conhecidos (docs/CONFORMIDADE.md #10).
    constraints {
        listOf("bcprov", "bcpkix", "bcutil").forEach { artifact ->
            implementation("org.bouncycastle:$artifact-jdk15to18:1.87") {
                because("corrige CVE-2024-29857, CVE-2023-33202, CVE-2025-8916 e outros da 1.72")
            }
        }
    }

    // O SDK de anúncios/Play Services traz androidx.fragment 1.1.0 (alerta da Play: SDK desatualizado).
    constraints {
        implementation("androidx.fragment:fragment:1.9.1") {
            because("a Play apontou androidx.fragment desatualizado na versão 1.0.1 (2)")
        }
    }

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
