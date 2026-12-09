import java.io.File
import java.io.FileInputStream
import java.util.Properties

// import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  // alias(libs.plugins.google.services)
}

val versionPropsFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
  if (!versionPropsFile.exists()) {
    throw GradleException("Missing centralized version file: ${versionPropsFile.absolutePath}")
  }
  FileInputStream(versionPropsFile).use { load(it) }
}
val resolvedVersionCode = versionProps.getProperty("VERSION_CODE")?.trim()?.toIntOrNull()
  ?.takeIf { it >= 1 }
  ?: throw GradleException("Invalid or missing VERSION_CODE in version.properties")
val resolvedVersionName = versionProps.getProperty("VERSION_NAME")?.trim()
  ?.takeIf { it.isNotEmpty() }
  ?: throw GradleException("Invalid or missing VERSION_NAME in version.properties")

val releaseSigningPropsFile = rootProject.file("signing/release-signing.properties")
val releaseSigningProps = Properties().apply {
  if (releaseSigningPropsFile.exists()) {
    FileInputStream(releaseSigningPropsFile).use { load(it) }
  }
}

val resolvedReleaseKeystorePath = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
  ?: releaseSigningProps.getProperty("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
  ?: "${rootDir}/my-upload-key.jks"
val resolvedReleaseKeystoreFile = File(resolvedReleaseKeystorePath).let {
  if (it.isAbsolute) it else rootProject.file(resolvedReleaseKeystorePath)
}
val resolvedReleaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")?.takeIf { it.isNotBlank() }
  ?: releaseSigningProps.getProperty("KEY_ALIAS")?.takeIf { it.isNotBlank() }
  ?: "upload"
val resolvedReleaseStorePassword = System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
  ?: releaseSigningProps.getProperty("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
val resolvedReleaseKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
  ?: releaseSigningProps.getProperty("KEY_PASSWORD")?.takeIf { it.isNotBlank() }

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  val sdkRootPath = System.getenv("ANDROID_SDK_ROOT") ?: System.getenv("ANDROID_HOME")
  val installedNdkDir = sdkRootPath?.let { root ->
    file("$root/ndk").listFiles()
      ?.filter {
        it.isDirectory &&
          file("${it.absolutePath}/source.properties").exists() &&
          file("${it.absolutePath}/build/cmake/android.toolchain.cmake").exists()
      }
      ?.maxByOrNull { it.name }
  }
  val hasNativeNdkToolchain = sdkRootPath != null &&
    installedNdkDir != null &&
    file("$sdkRootPath/cmake/3.22.1").exists()
  installedNdkDir?.takeIf { hasNativeNdkToolchain }?.let {
    ndkVersion = it.name
  }

  defaultConfig {
    applicationId = "com.aistudio.pixelforge.mrxkqp"
    minSdk = 36
    targetSdk = 36
    versionCode = resolvedVersionCode
    versionName = resolvedVersionName

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    ndk {
      abiFilters.clear()
      abiFilters.add("arm64-v8a")
    }

    if (hasNativeNdkToolchain) {
      externalNativeBuild {
        cmake {
          cppFlags += listOf("-std=c++17", "-O3")
        }
      }
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      storeFile = resolvedReleaseKeystoreFile
      storePassword = resolvedReleaseStorePassword
      keyAlias = resolvedReleaseKeyAlias
      keyPassword = resolvedReleaseKeyPassword
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { testTask ->
        val cachedRobolectricDir = file("/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7")
        val homeM2 = file("${System.getProperty("user.home")}/.m2/repository")
        if (cachedRobolectricDir.exists() && !homeM2.exists()) {
          testTask.systemProperty("robolectric.offline", "true")
          testTask.systemProperty("robolectric.dependency.dir", cachedRobolectricDir.absolutePath)
        }
      }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  if (hasNativeNdkToolchain) {
    externalNativeBuild {
      cmake {
        path = file("src/main/cpp/CMakeLists.txt")
        version = "3.22.1"
      }
    }
  }
  packaging {
    jniLibs {
      excludes += listOf(
        "lib/armeabi/**",
        "lib/armeabi-v7a/**",
        "lib/x86/**",
        "lib/x86_64/**"
      )
    }
  }
  sourceSets {
    getByName("main") {
      kotlin.directories.add("${rootDir}/effects/engine")
      assets.directories.add("${rootDir}/effects")
    }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

// googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.serialization.json)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.onnxruntime.android)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)

  // Media3 dependencies for FrameScope player and cropper
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui.compose)
  // implementation(libs.androidx.media3.ui)
  // implementation(libs.androidx.media3.transformer)
  // implementation(libs.androidx.media3.effect)
  // implementation(libs.androidx.media3.common)

  // Archive Extraction (ZIP, 7Z, TAR, GZIP, BZIP2, XZ, RAR) & WOFF2 Brotli
  implementation(libs.commons.compress)
  implementation(libs.tukaani.xz)
  implementation(libs.junrar)
  implementation(libs.brotli.dec)

  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}




