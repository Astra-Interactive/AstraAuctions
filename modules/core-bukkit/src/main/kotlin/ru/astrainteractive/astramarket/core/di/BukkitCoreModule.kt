package ru.astrainteractive.astramarket.core.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.StringFormat
import org.bstats.bukkit.Metrics
import ru.astrainteractive.astralibs.command.api.brigadier.command.MultiplatformCommand
import ru.astrainteractive.astralibs.coroutines.CoroutineScopes
import ru.astrainteractive.astralibs.coroutines.DefaultBukkitDispatchers
import ru.astrainteractive.astralibs.coroutines.DefaultCoroutineScopes
import ru.astrainteractive.astralibs.economy.EconomyFacadeResolver
import ru.astrainteractive.astralibs.economy.VaultEconomyFacadeResolver
import ru.astrainteractive.astralibs.encoding.encoder.BukkitObjectEncoder
import ru.astrainteractive.astralibs.encoding.encoder.ObjectEncoder
import ru.astrainteractive.astralibs.event.EventListener
import ru.astrainteractive.astralibs.lifecycle.Lifecycle
import ru.astrainteractive.astralibs.lifecycle.LifecyclePlugin
import ru.astrainteractive.astralibs.lifecycle.compositeLifecycle
import ru.astrainteractive.astralibs.menu.event.DefaultInventoryClickEvent
import ru.astrainteractive.astralibs.server.plugin.PluginStatusProvider
import ru.astrainteractive.astralibs.server.plugin.asPluginStatusProvider
import ru.astrainteractive.astralibs.util.YamlStringFormat
import ru.astrainteractive.astralibs.util.parseOrWriteIntoDefault
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import ru.astrainteractive.astramarket.core.settings.model.PluginTranslation
import ru.astrainteractive.klibs.kstorage.api.CachedKrate
import ru.astrainteractive.klibs.kstorage.api.asCachedKrate
import ru.astrainteractive.klibs.kstorage.api.impl.DefaultMutableKrate
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import kotlin.time.Clock

interface BukkitCoreModule : CoreModule {

    val lifecycle: Lifecycle
    override val lifecyclePlugin: LifecyclePlugin
    val yamlStringFormat: StringFormat
    val objectEncoder: ObjectEncoder
    val inventoryClickEventListener: EventListener

    class Default(
        override val lifecyclePlugin: LifecyclePlugin,
        override val multiplatformCommand: MultiplatformCommand
    ) : BukkitCoreModule {

        override val objectEncoder: ObjectEncoder = BukkitObjectEncoder()

        override val clock: Clock = Clock.System

        override val inventoryClickEventListener = DefaultInventoryClickEvent()

        override val yamlStringFormat: StringFormat = YamlStringFormat.withPropertyPolymorphism()

        private val logger = JUtiltLogger("AstraMarket-BukkitCoreModule")

        override val configKrate: CachedKrate<PluginConfig> = DefaultMutableKrate(
            factory = ::PluginConfig,
            loader = {
                val config = yamlStringFormat.parseOrWriteIntoDefault(
                    file = lifecyclePlugin.dataFolder.resolve("config.yml"),
                    logger = logger,
                    default = ::PluginConfig
                )
                val taxPercent = config.auction.taxPercent
                val taxPercentRange = PluginConfig.Auction.TAX_PERCENT_RANGE
                if (taxPercent !in taxPercentRange) {
                    logger.warn { "tax_percent $taxPercent is out of $taxPercentRange, it is limited to this range" }
                }
                config
            }
        ).asCachedKrate()

        override val pluginTranslationKrate: CachedKrate<PluginTranslation> = DefaultMutableKrate(
            factory = ::PluginTranslation,
            loader = {
                yamlStringFormat.parseOrWriteIntoDefault(
                    file = lifecyclePlugin.dataFolder.resolve("translations.yml"),
                    logger = logger,
                    default = ::PluginTranslation
                )
            }
        ).asCachedKrate()

        override val dispatchers = DefaultBukkitDispatchers(lifecyclePlugin)

        private val coroutineScopes: CoroutineScopes = DefaultCoroutineScopes(
            dispatchers = dispatchers,
            logger = JUtiltLogger("AstraMarket-CoroutineScopes")
        )

        override val ioScope: CoroutineScope
            get() = coroutineScopes.ioScope

        override val mainScope: CoroutineScope
            get() = coroutineScopes.mainScope

        override val unconfinedScope: CoroutineScope
            get() = coroutineScopes.unconfinedScope

        private val pluginStatusProvider: PluginStatusProvider = lifecyclePlugin
            .server
            .pluginManager
            .asPluginStatusProvider()

        override val economyFacadeResolver: EconomyFacadeResolver = VaultEconomyFacadeResolver(
            plugin = lifecyclePlugin,
            pluginStatusProvider = pluginStatusProvider,
            logger = JUtiltLogger("AstraMarket-VaultEconomyFacadeResolver")
        )

        override val lifecycle: Lifecycle by lazy {
            compositeLifecycle(
                coroutineScopes,
                Lifecycle.Lambda(
                    onEnable = {
                        buildBStats()
                        inventoryClickEventListener.onEnable(lifecyclePlugin)
                    },
                    onDisable = {
                        inventoryClickEventListener.onDisable()
                    },
                    onReload = {
                        configKrate.getValue()
                        pluginTranslationKrate.getValue()
                    }
                ),
                logger = logger
            )
        }

        @Suppress("MagicNumber")
        private fun buildBStats() = Metrics(lifecyclePlugin, 15771)
    }
}
