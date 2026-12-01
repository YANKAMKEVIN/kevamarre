plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kover)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":kit:core"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

tasks.withType<JavaCompile>().configureEach { options.release.set(17) }


kover {
    reports {
        filters { excludes { packages("dev.kevin.kevamarre.domain.model") } }
        verify {
            rule { minBound(90) }
        }
    }
}

// Outils d'atelier (génération de niveaux) : propriétés `-Pkev.xxx=…` transmises aux tests JVM.
tasks.withType<Test>().configureEach {
    maxHeapSize = "3g"
    providers.gradlePropertiesPrefixedBy("kev.").get().forEach { (k, v) -> systemProperty(k, v) }
    systemProperty("kev.root", rootProject.projectDir.absolutePath)
}
