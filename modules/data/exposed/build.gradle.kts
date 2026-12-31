plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    alias(libs.plugins.klibs.rules.gradle.linter)
    id("ru.astrainteractive.gradleplugin.java.version")
}
dependencies {
    implementation(libs.exposed.core)
    implementation(libs.exposed.dao)
    implementation(libs.exposed.jdbc)
    implementation(libs.klibs.kstorage)
    implementation(libs.klibs.mikro.core)
    implementation(libs.klibs.mikro.extensions)
    implementation(libs.kotlin.coroutines.core)
    implementation(libs.kotlin.json.serialization)
    implementation(libs.kotlin.kaml.serialization)
    implementation(libs.minecraft.astralibs.core)
    implementation(projects.modules.data.dao)
    testImplementation(libs.driver.h2)
    testImplementation(libs.driver.jdbc)
    testImplementation(libs.kotlin.coroutines.test)
    testImplementation(libs.tests.kotlin.test)
}

linter {
    unit(ru.astrainteractive.klibs.rules.core.unit.model.UnitRole.Technology())
    rootPackage.set("ru.astrainteractive.astramarket.data.exposed")
}
