import com.android.build.api.variant.SigningConfigInfo
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "com.quenan.duji"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.quenan.duji"
        minSdk = 33
        targetSdk = 37
        val releaseVersion = "1.0.0"
        val parts = releaseVersion.split('.').map(String::toInt)
        require(parts.size == 3 && parts.all { it in 0..999 })
        versionCode = parts.fold(0) { code, part -> code * 1000 + part }
        versionName = "v$releaseVersion"
        for (source in listOf("gitee", "github")) {
            val repository = providers.gradleProperty("duji.update.$source").orNull.orEmpty().trim()
            require(repository.isEmpty() || repository.matches(Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_-][A-Za-z0-9_.-]*"))) {
                "duji.update.$source must be owner/repository"
            }
            buildConfigField("String", "${source.uppercase()}_REPOSITORY", "\"$repository\"")
        }
    }

    buildFeatures {
        aidl = true
        buildConfig = true
        compose = true
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.create("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val keystore = File(System.getProperty("user.home"), ".android/duji/duji-release.p12")
        val passwordFile = gradle.gradleUserHomeDir.resolve("duji/duji-release.password")
        val password = providers.fileContents(layout.projectDirectory.file(passwordFile.absolutePath)).asText
        val signingInfo = password.orElse("").map { text ->
            val secret = text.trim()
            require(secret.isNotEmpty()) { "Missing Duji release password in $passwordFile" }
            SigningConfigInfo(
                storeFile = keystore,
                storePassword = secret,
                keyAlias = "duji-release",
                keyPassword = secret,
                storeType = "PKCS12"
            )
        }
        variant.signingConfig.from(signingInfo)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.activity.compose)
    implementation(libs.navigation.event.compose)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.icons.symbol)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.ui)
    implementation(libs.miuix.nav)
    implementation(libs.room.runtime)
    implementation(libs.room.paging)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.paging.compose)
    implementation(libs.coroutines.android)
}
