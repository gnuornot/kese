// Saf Kotlin (JVM) modülü: Android bağımlılığı YOK, emülatörsüz test edilir.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.junit)
}
