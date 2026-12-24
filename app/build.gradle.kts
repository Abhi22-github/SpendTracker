plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("com.google.gms.google-services")
    alias(libs.plugins.kotlin.serialization)
    id("com.google.firebase.crashlytics")
    id("androidx.room")
    jacoco
    // Apply Hilt plugin
}

// Define version components
val versionMajor = 2
val versionMinor = 0
val versionPatch = 0
val isBeta = false
val appVersionCode = versionMajor * 10000 + versionMinor * 100 + versionPatch
val appVersionName = "${versionMajor}.${versionMinor}.${versionPatch}"+if (isBeta) "-beta" else ""

base {
    archivesName = "et" + "-v" + appVersionCode + "(" + appVersionName + ")"
}

android {
    namespace = "com.roaa.expensetracker"
    compileSdk = 37

    room {
        schemaDirectory("$projectDir/schemas")
    }

    defaultConfig {
        applicationId = "com.roaa.expensetracker"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "com.roaa.expensetracker.HiltTestRunner"
        signingConfig = signingConfigs.getByName("debug")
    }


    buildTypes {
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "(Debug)")
        }

        release {
            isMinifyEnabled = false
            isShrinkResources = false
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
    buildFeatures {
        viewBinding = true
        compose = true
        buildConfig = true
        resValues = true
    }
    testCoverage {
        jacocoVersion = "0.8.16"
    }
    testOptions {
        animationsDisabled = true
        unitTests.all {
            // Formatters are top-level vals built from the default locale
            it.jvmArgs("-Duser.language=en", "-Duser.country=US")
        }
    }
}
kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}
dependencies {
    implementation(libs.appcompat)
    implementation(libs.androidx.material3)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.activity)
    implementation(libs.core.ktx)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.material3)
    implementation(libs.backdrop)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.core.testing)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation("androidx.work:work-testing:2.10.0")
    kspAndroidTest(libs.hilt.android.compiler)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation(libs.kotlinx.coroutines.android)

    //add below dependancy for using room.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.core)
    implementation(libs.commons.lang3)
    implementation(libs.lottie)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore)

    implementation(libs.lottie.compose)
    implementation(libs.coil.compose)
    implementation(libs.accompanist.systemuicontroller)
    implementation(libs.androidx.constraintlayout.compose)

    implementation("androidx.work:work-runtime-ktx:2.10.0")
//firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)

    implementation(libs.androidx.core.splashscreen)

    //compose
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // or skip Material Design and build directly on top of foundational components
    implementation(libs.foundation)
    // or only import the main APIs for the underlying toolkit systems,
    // such as input and measurement/layout
    implementation(libs.androidx.ui)

    // Android Studio Preview support
    implementation(libs.androidx.ui.tooling.preview)
    debugImplementation(libs.androidx.ui.tooling)

    // Optional - Included automatically by material, only add when you need
    // the icons but not the material library (e.g. when using Material3 or a
    // custom design system based on Foundation)
    implementation(libs.androidx.material.icons.core)
    // Optional - Add full set of material icons
    implementation(libs.androidx.material.icons.extended)
    // Optional - Add window size utils
    implementation(libs.androidx.adaptive)

    // Optional - Integration with ViewModels
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation("androidx.compose.material3:material3-window-size-class:1.3.1")

    val vicoVersion = "2.0.1"
    // For Jetpack Compose.
    implementation("com.patrykandpatrick.vico:compose:$vicoVersion")

    // For Material 3 theming in Jetpack Compose.
    implementation("com.patrykandpatrick.vico:compose-m3:$vicoVersion")

    implementation("io.github.ehsannarmani:compose-charts:0.1.2")
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
    implementation("com.himanshoe:charty:2.1.0-beta03.1")
    implementation("io.github.thechance101:chart:Beta-0.0.5")
    implementation("com.github.murgupluoglu:flagkit-android:1.0.2")
    // For AppWidgets support
    implementation ("androidx.glance:glance-appwidget:1.0.0")
    // For interop APIs with Material 3
    implementation ("androidx.glance:glance-material3:1.0.0")
}

// Merged unit + instrumented coverage of hand-written code. Run after
// testDebugUnitTest and connectedDebugAndroidTest.
tasks.register<JacocoReport>("jacocoMergedReport") {
    group = "verification"
    val generated = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/databinding/**",
        "**/*_Impl*", "**/*_Factory*", "**/*_HiltModules*", "**/*_MembersInjector*",
        "**/*_GeneratedInjector*", "**/Hilt_*", "**/Dagger*", "**/*_ComponentTreeDeps*",
        "hilt_aggregated_deps/**", "dagger/**", "**/*\$\$serializer*",
    )
    classDirectories.setFrom(
        listOf("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes", "intermediates/javac/debug/compileDebugJavaWithJavac/classes")
            .map { fileTree(layout.buildDirectory.dir(it)) { exclude(generated) } }
    )
    sourceDirectories.setFrom("src/main/java")
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include("outputs/**/*.exec", "outputs/**/*.ec")
        }
    )
    mustRunAfter("testDebugUnitTest", "connectedDebugAndroidTest")
    reports {
        xml.required = true
        html.required = true
    }
}
