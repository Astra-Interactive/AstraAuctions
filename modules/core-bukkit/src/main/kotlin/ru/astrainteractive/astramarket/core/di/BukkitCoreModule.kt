package ru.astrainteractive.astramarket.core.di

import com.charleskorn.kaml.PolymorphismStyle
import com.charleskorn.kaml.Yaml
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.serialization.StringFormat
import org.bstats.bukkit.Metrics
import ru.astrainteractive.astralibs.command.api.brigadier.command.MultiplatformCommand
import ru.astrainteractive.astralibs.coroutines.DefaultBukkitDispatchers
import ru.astrainteractive.astralibs.coroutines.withTimings
import ru.astrainteractive.astralibs.encoding.encoder.BukkitObjectEncoder
import ru.astrainteractive.astralibs.encoding.encoder.ObjectEncoder
import ru.astrainteractive.astralibs.event.EventListener
import ru.astrainteractive.astralibs.lifecycle.Lifecycle
import ru.astrainteractive.astralibs.lifecycle.LifecyclePlugin
import ru.astrainteractive.astralibs.menu.event.DefaultInventoryClickEvent
import ru.astrainteractive.astralibs.util.YamlStringFormat
import ru.astrainteractive.astralibs.util.parseOrWriteIntoDefault
import ru.astrainteractive.astramarket.core.economy.api.CurrencyEconomyProviderResolver
import ru.astrainteractive.astramarket.core.economy.vault.VaultCurrencyEconomyProviderResolver
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import ru.astrainteractive.astramarket.core.settings.model.PluginTranslation
import ru.astrainteractive.klibs.kstorage.api.CachedKrate
import ru.astrainteractive.klibs.kstorage.api.asCachedKrate
import ru.astrainteractive.klibs.kstorage.api.impl.DefaultMutableKrate
import ru.astrainteractive.klibs.mikro.core.coroutines.CoroutineFeature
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

        override val yamlStringFormat: StringFormat = YamlStringFormat(
            configuration = Yaml.default.configuration.copy(
                encodeDefaults = true,
                strictMode = false,
                polymorphismStyle = PolymorphismStyle.Property
            ),
        )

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

        override val ioScope = CoroutineFeature
            .Default(dispatchers.IO + SupervisorJob() + buildCoroutineExceptionHandler())
            .withTimings()

        override val mainScope: CoroutineScope by lazy {
            CoroutineFeature
                .Default(dispatchers.Main + SupervisorJob() + buildCoroutineExceptionHandler())
                .withTimings()
        }

        override val unconfinedScope: CoroutineScope = CoroutineFeature
            .Default(dispatchers.Unconfined + SupervisorJob() + buildCoroutineExceptionHandler())
            .withTimings()

        override val economyProviderFactory: CurrencyEconomyProviderResolver = VaultCurrencyEconomyProviderResolver(
            lifecyclePlugin
        )

        override val lifecycle: Lifecycle by lazy {
            Lifecycle.Lambda(
                onEnable = {
                    buildBStats()
                    inventoryClickEventListener.onEnable(lifecyclePlugin)
                },
                onDisable = {
                    inventoryClickEventListener.onDisable()
                    unconfinedScope.cancel()
                    ioScope.cancel()
                },
                onReload = {
                    configKrate.getValue()
                    pluginTranslationKrate.getValue()
                }
            )
        }

        @Suppress("MagicNumber")
        private fun buildBStats() = Metrics(lifecyclePlugin, 15771)

        private fun buildCoroutineExceptionHandler(): CoroutineExceptionHandler {
            return CoroutineExceptionHandler { _, t ->
                val logger = JUtiltLogger("CoroutineExceptionHandler-AspeKt")
                logger.error(t) { "Error happened inside global coroutine scope!" }
            }
        }
    }
}
