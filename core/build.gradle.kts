plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(17) }

dependencies {
    api(libs.okio)
    implementation(libs.moshi)
    testImplementation(libs.junit)
}
