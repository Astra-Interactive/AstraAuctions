plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    alias(libs.plugins.klibs.rules.gradle.linter)
    id("ru.astrainteractive.gradleplugin.java.version")
}

dependencies {
    implementation(libs.klibs.kstorage)
    compileOnly(libs.minecraft.brigadier)
    compileOnly(libs.minecraft.kyori.api)
    compileOnly(libs.minecraft.paper.api)
    implementation(libs.klibs.mikro.core)
    implementation(libs.kotlin.coroutines.core)
    implementation(libs.kotlin.json.serialization)
    implementation(libs.minecraft.astralibs.command)
    implementation(libs.minecraft.astralibs.core)
    implementation(libs.minecraft.astralibs.bukkit.core)
    implementation(projects.modules.data.dao)
    implementation(projects.modules.core)
    implementation(projects.modules.coreBukkit)
    implementation(projects.modules.gui.api)

    testImplementation(libs.minecraft.astralibs.test.fixtures)
    testImplementation(libs.minecraft.brigadier)
    testImplementation(libs.minecraft.kyori.legacy)
    testImplementation(libs.minecraft.kyori.minimessage)
    testImplementation(libs.minecraft.kyori.plain)
    testImplementation(libs.tests.kotlin.test)
}

linter {
    unit(ru.astrainteractive.klibs.rules.core.unit.model.UnitRole.Context())
    rootPackage.set("ru.astrainteractive.astramarket.command")
}
