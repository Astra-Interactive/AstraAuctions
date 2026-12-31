package ru.astrainteractive.astramarket.data.exposed.di

import com.charleskorn.kaml.YamlException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.StringFormat
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import ru.astrainteractive.astralibs.lifecycle.Lifecycle
import ru.astrainteractive.astralibs.util.parse
import ru.astrainteractive.astralibs.util.parseOrWriteIntoDefault
import ru.astrainteractive.astramarket.data.dao.market.api.LegacyItemConverter
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.exposed.market.ExposedMarketRepository
import ru.astrainteractive.astramarket.data.exposed.market.LegacyAuctionImporter
import ru.astrainteractive.astramarket.data.exposed.model.DatabaseConfig
import ru.astrainteractive.astramarket.data.exposed.table.AuctionTable
import ru.astrainteractive.klibs.kstorage.api.asStateFlowMutableKrate
import ru.astrainteractive.klibs.kstorage.api.impl.DefaultMutableKrate
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger
import ru.astrainteractive.klibs.mikro.core.util.tryCast
import ru.astrainteractive.klibs.mikro.exposed.model.DatabaseConfiguration
import ru.astrainteractive.klibs.mikro.exposed.util.connectAsFlow
import java.io.File
import java.sql.Connection
import kotlin.time.Duration.Companion.seconds

class ExposedModule(
    dispatchers: KotlinDispatchers,
    yamlStringFormat: StringFormat,
    dataFolder: File,
    ioScope: CoroutineScope,
    legacyItemConverter: LegacyItemConverter
) : Logger by JUtiltLogger("AstraMarket-ExposedModule") {
    private val legacyAuctionImporter = LegacyAuctionImporter(legacyItemConverter)

    private val defaultConfig = DatabaseConfig(DatabaseConfiguration.H2(dataFolder.resolve("database").absolutePath))

    private val configFile = dataFolder.resolve("database.yaml")

    private val dbConfig = DefaultMutableKrate(
        factory = { defaultConfig },
        loader = {
            yamlStringFormat.parseOrWriteIntoDefault(file = configFile, default = { defaultConfig })
        }
    ).asStateFlowMutableKrate()

    private val mutex = Mutex()

    private val databaseFlow: Flow<Database> = dbConfig.cachedStateFlow
        .map(::databaseConfiguration)
        .connectAsFlow(mutex)
        .onEach { database ->
            TransactionManager.managerFor(database).defaultIsolationLevel = Connection.TRANSACTION_SERIALIZABLE
            transaction(database) {
                SchemaUtils.create(AuctionTable)
            }
            legacyAuctionImporter.importLots(database)
        }
        .retryWhen { t, _ ->
            error(t) { "#databaseFlow could not open the database, next attempt in 5 seconds" }
            delay(5.seconds)
            true
        }
        .shareIn(
            scope = ioScope,
            started = SharingStarted.Eagerly,
            replay = 1
        )

    val marketRepository: MarketRepository = ExposedMarketRepository(
        databaseFlow = databaseFlow,
        mutex = mutex,
        dispatchers = dispatchers
    )

    @Suppress("TrivialLambdaReference")
    val lifecycle: Lifecycle by lazy {
        Lifecycle.Lambda(
            onReload = {
                yamlStringFormat.parse<DatabaseConfig>(configFile)
                    .onSuccess { config -> dbConfig.save(config) }
                    .onFailure { t ->
                        val place = t.tryCast<YamlException>()?.run { " at line $line, column $column" }.orEmpty()
                        error { "Could not read ${configFile.name}, settings are kept: ${t::class.simpleName}$place" }
                    }
            }
        )
    }

    private fun databaseConfiguration(config: DatabaseConfig): DatabaseConfiguration {
        return config.configuration
    }
}
