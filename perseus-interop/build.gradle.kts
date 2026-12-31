import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.maven.publish)
}

version = requireNotNull(project.property("LIBRARY_VERSION")) { "LIBRARY_VERSION not set" }
group = requireNotNull(project.property("LIBRARY_GROUP")) { "LIBRARY_GROUP not set" }


android {
    namespace = "com.yigitozgumus.perseus.interop"
    compileSdk = 36

    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

}

kotlin {
    explicitApi()
    compilerOptions {
        // Consumers cannot inline our public inline functions into a lower JVM target.
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

mavenPublishing {
    coordinates(group.toString(), "perseus-interop", version.toString())
    publishToMavenCentral()
    signAllPublications()
    configure(
        AndroidSingleVariantLibrary(
            variant = "release",
            sourcesJar = true,
            publishJavadocJar = true,
        )
    )
}

dependencies {
    api(project(":perseus-core"))
    api(libs.androidx.fragment.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
}
