plugins {
    `kotlin-dsl`
}

group = "io.github.alessandrosmarques.xadrezbruxo.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // compileOnly: as versões reais dos plugins vêm do build raiz (apply false), sem duplicar classpath
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
    compileOnly(libs.ktlint.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.xadrezbruxo.android.application.get().pluginId
            implementationClass = "ConvencaoAndroidApplication"
        }
        register("androidLibrary") {
            id = libs.plugins.xadrezbruxo.android.library.get().pluginId
            implementationClass = "ConvencaoAndroidLibrary"
        }
        register("androidCompose") {
            id = libs.plugins.xadrezbruxo.android.compose.get().pluginId
            implementationClass = "ConvencaoAndroidCompose"
        }
        register("androidHilt") {
            id = libs.plugins.xadrezbruxo.android.hilt.get().pluginId
            implementationClass = "ConvencaoAndroidHilt"
        }
        register("androidTest") {
            id = libs.plugins.xadrezbruxo.android.test.get().pluginId
            implementationClass = "ConvencaoAndroidTeste"
        }
        register("jvmLibrary") {
            id = libs.plugins.xadrezbruxo.jvm.library.get().pluginId
            implementationClass = "ConvencaoJvmLibrary"
        }
    }
}
