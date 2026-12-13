import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val versions = Properties().apply {
    rootProject.file("release/versions.properties").inputStream().use { load(it) }
}
fun versionValue(key: String): String = requireNotNull(versions.getProperty(key)) {
    "Falta $key em release/versions.properties"
}
fun versionCodeFor(channel: String): Int = versionValue("android.$channel.versionCode").toInt().also {
    require(it in 1..2_100_000_000) { "versionCode Android inválido para $channel" }
}
val releaseChannel = providers.gradleProperty("hfChannel").getOrElse("stable")
require(releaseChannel in setOf("beta", "stable")) { "hfChannel deve ser beta ou stable" }
val betaOrigin = if (releaseChannel == "beta") providers.gradleProperty("hfBetaOrigin").orElse("").get().trimEnd('/') else ""
require(betaOrigin.isEmpty() || Regex("https://[a-z0-9-]+(?:\\.[a-z0-9-]+)+").matches(betaOrigin)) {
    "hfBetaOrigin deve ser uma origem HTTPS sem caminho, query ou credenciais"
}
val floor = versionValue("android.distributedFloor").toInt()
val betaCode = versionCodeFor("beta")
val stableCode = versionCodeFor("stable")
require(betaCode > floor && stableCode > floor && betaCode != stableCode) {
    "Os códigos beta e stable devem ser distintos e superar o histórico distribuído"
}
val buildCommit = providers.exec {
    workingDir(rootProject.projectDir)
    commandLine("git", "rev-parse", "HEAD")
}.standardOutput.asText.get().trim()
require(Regex("[0-9a-f]{40}").matches(buildCommit)) { "SHA de compilação inválido" }

android {
    namespace = "com.hortencioflix.tv"
    compileSdk = 34
    if (providers.gradleProperty("hfSignedUpdateTest").orNull == "true") testBuildType = "release"

    defaultConfig {
        applicationId = versionValue("android.packageName")
        minSdk = 21
        targetSdk = 34
        versionCode = versionCodeFor(releaseChannel)
        versionName = versionValue("android.$releaseChannel.versionName")
        testInstrumentationRunner = "com.hortencioflix.tv.ReleaseManifestInstrumentation"
        buildConfigField("String", "UPDATE_CHANNEL", "\"$releaseChannel\"")
        buildConfigField("String", "BETA_ORIGIN", "\"$betaOrigin\"")
        buildConfigField("String", "BUILD_COMMIT", "\"$buildCommit\"")
    }

    signingConfigs {
        create("release") {
            // A chave vem do segredo do GitHub (o ficheiro .jks não está no repositório)
            storeFile = file("hortencioflix.jks")
            val pass = System.getenv("HF_KS_PASS")?.takeIf { it.isNotBlank() } ?: "hortencioflix"
            storePassword = pass
            keyAlias = "hortencioflix"
            keyPassword = pass
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "UPDATE_CHANNEL", "\"debug\"")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    sourceSets.getByName("main").assets.srcDir(rootProject.file("release/notes"))

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    buildFeatures {
        buildConfig = true
    }
    lint {
        checkReleaseBuilds = false
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.outputs.forEach { output ->
            output.versionCode.set(versionCodeFor("debug"))
            output.versionName.set(versionValue("android.debug.versionName"))
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.fragment:fragment-ktx:1.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
    implementation("androidx.leanback:leanback:1.0.0")
    implementation("androidx.tvprovider:tvprovider:1.0.0")
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.3.1")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("io.coil-kt:coil:2.6.0")
}
