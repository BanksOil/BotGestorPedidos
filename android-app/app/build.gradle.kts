import java.util.Properties
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.gradle.api.tasks.Copy

plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.android")
  id("org.jetbrains.kotlin.plugin.compose")
  id("com.google.dagger.hilt.android")
  id("com.google.devtools.ksp")
}

if (file("google-services.json").exists()) {
  apply(plugin = "com.google.gms.google-services")
}

fun normalizeBaseUrl(value: String): String =
  if (value.endsWith("/")) value else "$value/"

fun sanitizeFileName(value: String): String =
  value.replace(Regex("[^A-Za-z0-9._-]+"), "-").trim('-')

val appNameBase = (project.findProperty("APP_NAME_BASE") as String?)
  ?: ((project.findProperty("APP_DISPLAY_NAME") as String?)?.substringBefore(" v"))
  ?: "Fruta Mix"

val appVersionName = (project.findProperty("APP_VERSION_NAME") as String?)
  ?: "1.0"

val appVersionCode = (project.findProperty("APP_VERSION_CODE") as String?)
  ?.toIntOrNull()
  ?: 1

val buildTimestamp = LocalDateTime.now(ZoneId.of("America/Mexico_City"))
val buildDateDisplay = buildTimestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
val buildDateFileStamp = buildTimestamp.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
val appDisplayName = "$appNameBase v$appVersionName"
val apkBaseName = sanitizeFileName(appNameBase)
val debugApkName = "${apkBaseName}-v${appVersionName}-${buildDateFileStamp}-debug.apk"
val releaseApkName = "${apkBaseName}-v${appVersionName}-${buildDateFileStamp}-release.apk"

val releaseBaseUrl = normalizeBaseUrl(
  (project.findProperty("APP_BASE_URL_RELEASE") as String?)
    ?: "https://jrhmedical.com.mx/orders-api/"
)

val debugBaseUrl = normalizeBaseUrl(
  (project.findProperty("APP_BASE_URL_DEBUG") as String?)
    ?: releaseBaseUrl
)

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
val hasReleaseKeystore = keystorePropertiesFile.exists()

val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties()
if (localPropertiesFile.exists()) {
  localPropertiesFile.inputStream().use { stream ->
    localProperties.load(stream)
  }
}

val mapsApiKey = (
  project.findProperty("MAPS_API_KEY") as String?
    ?: project.findProperty("GOOGLE_MAPS_API_KEY") as String?
    ?: localProperties.getProperty("MAPS_API_KEY")
    ?: localProperties.getProperty("GOOGLE_MAPS_API_KEY")
).orEmpty()

if (hasReleaseKeystore) {
  keystorePropertiesFile.inputStream().use { stream ->
    keystoreProperties.load(stream)
  }
}

android {
  namespace = "com.pedidosagua.app"
  compileSdk = 35

  signingConfigs {
    getByName("debug")

    if (hasReleaseKeystore) {
      create("release") {
        storeFile = file(keystoreProperties["storeFile"] as String)
        storePassword = keystoreProperties["storePassword"] as String
        keyAlias = keystoreProperties["keyAlias"] as String
        keyPassword = keystoreProperties["keyPassword"] as String
      }
    }
  }

  defaultConfig {
    applicationId = "com.pedidosagua.app"
    minSdk = 26
    targetSdk = 35
    versionCode = appVersionCode
    versionName = appVersionName

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    vectorDrawables.useSupportLibrary = true
    buildConfigField("String", "APP_NAME_BASE", "\"$appNameBase\"")
    buildConfigField("String", "APP_DISPLAY_NAME", "\"$appDisplayName\"")
    buildConfigField("String", "CREATION_DATE", "\"$buildDateDisplay\"")
    buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
    manifestPlaceholders["appLabel"] = appDisplayName
    manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey.ifBlank { "YOUR_MAPS_API_KEY" }
  }

  buildTypes {
    debug {
      signingConfig = signingConfigs.getByName("debug")
      buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
      buildConfigField("String", "APK_NAME", "\"$debugApkName\"")
      buildConfigField("String", "APP_ENV", "\"debug\"")
    }

    release {
      isMinifyEnabled = false
      signingConfig = signingConfigs.getByName(if (hasReleaseKeystore) "release" else "debug")
      buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")
      buildConfigField("String", "APK_NAME", "\"$releaseApkName\"")
      buildConfigField("String", "APP_ENV", "\"production\"")
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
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
    buildConfig = true
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

val copyReleaseApkWithMetadata by tasks.registering(Copy::class) {
  from(layout.buildDirectory.file("outputs/apk/release/app-release.apk"))
  into(layout.buildDirectory.dir("outputs/generated-apk/release"))
  rename { releaseApkName }
}

val copyDebugApkWithMetadata by tasks.registering(Copy::class) {
  from(layout.buildDirectory.file("outputs/apk/debug/app-debug.apk"))
  into(layout.buildDirectory.dir("outputs/generated-apk/debug"))
  rename { debugApkName }
}

afterEvaluate {
  tasks.findByName("assembleRelease")?.finalizedBy(copyReleaseApkWithMetadata)
  tasks.findByName("assembleDebug")?.finalizedBy(copyDebugApkWithMetadata)
}

dependencies {
  val bom = platform("androidx.compose:compose-bom:2024.09.00")
  implementation(bom)
  androidTestImplementation(bom)

  implementation("androidx.core:core-ktx:1.13.1")
  implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")
  implementation("androidx.activity:activity-compose:1.9.2")
  implementation("androidx.navigation:navigation-compose:2.8.0")
  implementation("androidx.compose.ui:ui")
  implementation("androidx.compose.ui:ui-tooling-preview")
  implementation("androidx.compose.material:material-icons-extended")
  implementation("androidx.compose.material3:material3")
  implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
  implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
  implementation("androidx.datastore:datastore-preferences:1.1.1")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

  implementation("com.squareup.retrofit2:retrofit:2.11.0")
  implementation("com.squareup.retrofit2:converter-gson:2.11.0")
  implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
  implementation("com.google.android.gms:play-services-maps:18.1.0")

  implementation("com.google.dagger:hilt-android:2.52")
  ksp("com.google.dagger:hilt-compiler:2.52")
  implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

  implementation("com.google.firebase:firebase-messaging-ktx:24.0.1")

  debugImplementation("androidx.compose.ui:ui-tooling")
  debugImplementation("androidx.compose.ui:ui-test-manifest")
}
