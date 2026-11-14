plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
//    kotlin("multiplatform") version "2.4.0"
//    id("ch.ubique.uniffi.plugin") version "1.3.0"
}


//uniffi {
//    generateFromLibrary()
//}

//kotlin {
//    jvmToolchain(17)
//
//    jvm()
//    iosArm64()
//    iosSimulatorArm64()
//    macosArm64()
//    linuxX64()
//
//    sourceSets {
//        commonTest.dependencies {
//            implementation(kotlin("test"))
//        }
//    }
//}