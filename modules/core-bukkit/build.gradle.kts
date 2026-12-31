plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    alias(libs.plugins.klibs.rules.gradle.linter)
    id("ru.astrainteractive.gradleplugin.java.version")
}

dependencies {
    implementation(libs.klibs.kstorage)
    compileOnly(libs.minecraft.paper.api)
    compileOnly(libs.minecraft.vaultapi)
    implementation(libs.klibs.mikro.core)
    implementation(libs.kotlin.coroutines.core)
    implementation(libs.kotlin.json.serialization)
    implementation(libs.kotlin.kaml.serialization)
    implementation(libs.minecraft.astralibs.command)
    implementation(libs.minecraft.astralibs.core)
    implementation(libs.minecraft.astralibs.bukkit.core)
    implementation(libs.minecraft.astralibs.menu.bukkit)
    implementation(libs.minecraft.bstats)
    implementation(projects.modules.core)

    testImplementation(libs.minecraft.mockbukkit)
    testImplementation(libs.minecraft.paper.api)
    testImplementation(libs.tests.kotlin.test)
}

linter {
    unit(ru.astrainteractive.klibs.rules.core.unit.model.UnitRole.CorePlatform())
    rootPackage.set("ru.astrainteractive.astramarket.core")
}
