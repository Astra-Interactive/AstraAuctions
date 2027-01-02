@file:Suppress("MaxLineLength", "LongParameterList", "DataClassContainsFunctions")

package ru.astrainteractive.astramarket.core.settings.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.astrainteractive.astralibs.command.api.exception.CommandErrorMessages
import ru.astrainteractive.astralibs.command.api.reload.ReloadMessages
import ru.astrainteractive.astralibs.localization.component.LocalizableComponent
import ru.astrainteractive.astralibs.localization.component.PlaceholderReplacement
import ru.astrainteractive.astralibs.localization.component.replace
import ru.astrainteractive.astralibs.localization.component.replaceAll
import ru.astrainteractive.astralibs.localization.duration.DurationTranslation
import ru.astrainteractive.astralibs.localization.locale.MinecraftLocales
import ru.astrainteractive.astralibs.localization.text.LocalizedText

@Serializable
data class PluginTranslation(
    @SerialName("menu")
    val menu: Menu = Menu(),
    @SerialName("sell")
    val sell: Sell = Sell(),
    @SerialName("buy")
    val buy: Buy = Buy(),
    @SerialName("remove")
    val remove: Remove = Remove(),
    @SerialName("expire")
    val expire: Expire = Expire(),
    @SerialName("reload")
    val reload: Reload = Reload(),
    @SerialName("error")
    val error: Error = Error()
) {
    @Serializable
    data class Menu(
        @SerialName("title")
        val title: LocalizedText = localized(en = "&6Market", ru = "&6Рынок"),
        @SerialName("previous_page")
        val previousPage: LocalizedText = localized(en = "&6Previous", ru = "&6Раньше"),
        @SerialName("next_page")
        val nextPage: LocalizedText = localized(en = "&6Next", ru = "&6Дальше"),
        @SerialName("back")
        val back: LocalizedText = localized(en = "&6Back", ru = "&6Назад"),
        @SerialName("selected_color")
        val selectedColor: LocalizedText = LocalizedText.shared("&6"),
        @SerialName("unselected_color")
        val unselectedColor: LocalizedText = LocalizedText.shared("&f"),
        @SerialName("filter")
        val filter: Filter = Filter(),
        @SerialName("display")
        val display: Display = Display(),
        @SerialName("sort")
        val sort: Sort = Sort(),
        @SerialName("lot")
        val lot: Lot = Lot(),
        @SerialName("player")
        val player: Player = Player(),
        @SerialName("time_ago")
        val timeAgo: TimeAgo = TimeAgo()
    ) {
        @Serializable
        data class Filter(
            @SerialName("title")
            val title: LocalizedText = localized(en = "&6Age filter", ru = "&6Фильтр новизны"),
            @SerialName("expired")
            val expired: LocalizedText = localized(en = "• Expired", ru = "• Истёкшие"),
            @SerialName("active")
            val active: LocalizedText = localized(en = "• New", ru = "• Новые")
        )

        @Serializable
        data class Display(
            @SerialName("title")
            val title: LocalizedText = localized(en = "&6View", ru = "&6Как показывать"),
            @SerialName("by_player")
            val byPlayer: LocalizedText = localized(en = "• By player", ru = "• По игрокам"),
            @SerialName("by_item")
            val byItem: LocalizedText = localized(en = "• By item", ru = "• По предметам")
        )

        @Serializable
        data class Sort(
            @SerialName("title")
            val title: LocalizedText = localized(en = "&6Sorting", ru = "&6Сортировка"),
            @SerialName("ascending_arrow")
            val ascendingArrow: LocalizedText = LocalizedText.shared(" &6&l↓"),
            @SerialName("descending_arrow")
            val descendingArrow: LocalizedText = LocalizedText.shared(" &6&l↑"),
            @SerialName("by_material")
            val byMaterial: LocalizedText = localized(en = "• By material", ru = "• По материалу"),
            @SerialName("by_date")
            val byDate: LocalizedText = localized(en = "• By date", ru = "• По дате"),
            @SerialName("by_name")
            val byName: LocalizedText = localized(en = "• By name", ru = "• По названию"),
            @SerialName("by_amount")
            val byAmount: LocalizedText = localized(en = "• By amount", ru = "• По количеству"),
            @SerialName("by_price")
            val byPrice: LocalizedText = localized(en = "• By price", ru = "• По цене"),
            @SerialName("by_player")
            val byPlayer: LocalizedText = localized(en = "• By player", ru = "• По игроку")
        )

        @Serializable
        data class Lot(
            @SerialName("buy_hint")
            val buyHint: LocalizedText = localized(
                en = "&#d6a213LMB &#18dbd1- buy",
                ru = "&#d6a213ЛКМ &#18dbd1- купить"
            ),
            @SerialName("remove_hint")
            val removeHint: LocalizedText = localized(
                en = "&#d6a213RMB &#18dbd1- remove",
                ru = "&#d6a213ПКМ &#18dbd1- убрать"
            ),
            @SerialName("expire_hint")
            val expireHint: LocalizedText = localized(
                en = "&#d6a213MMB &#18dbd1- move to expired",
                ru = "&#d6a213СКМ &#18dbd1- убрать в истёкшие"
            ),
            @SerialName("seller")
            private val seller: LocalizedText = localized(
                en = "&7Seller: &#d6a213%player_owner%",
                ru = "&7Продавец: &#d6a213%player_owner%"
            ),
            @SerialName("listed")
            private val listed: LocalizedText = localized(
                en = "&7Listed: &#d6a213%time%",
                ru = "&7Выставлено: &#d6a213%time%"
            ),
            @SerialName("price")
            private val price: LocalizedText = localized(
                en = "&7Price: &#d6a213%price%",
                ru = "&7Цена: &#d6a213%price%"
            ),
            @SerialName("tax")
            private val tax: LocalizedText = localized(en = "&7Tax: &#d6a213%tax%", ru = "&7Налог: &#d6a213%tax%"),
            @SerialName("seller_income")
            private val sellerIncome: LocalizedText = localized(
                en = "&7Seller gets: &#d6a213%income%",
                ru = "&7Продавец получит: &#d6a213%income%"
            )
        ) {
            fun seller(playerName: String): LocalizableComponent = seller.replace("%player_owner%", playerName)

            fun listed(timeAgo: LocalizableComponent): LocalizableComponent = listed.replace("%time%", timeAgo)

            fun price(price: Number): LocalizableComponent = this.price.replace("%price%", "$price")

            fun tax(tax: Number): LocalizableComponent = this.tax.replace("%tax%", "$tax")

            fun sellerIncome(income: Number): LocalizableComponent = sellerIncome.replace("%income%", "$income")
        }

        @Serializable
        data class Player(
            @SerialName("lots")
            private val lots: LocalizedText = localized(en = "&7Lots: %amount%", ru = "&7Лотов: %amount%"),
            @SerialName("latest_lot")
            private val latestLot: LocalizedText = localized(
                en = "&7Latest lot: &#d6a213%time%",
                ru = "&7Последний лот: &#d6a213%time%"
            )
        ) {
            fun lots(amount: Int): LocalizableComponent = lots.replace("%amount%", "$amount")

            fun latestLot(timeAgo: LocalizableComponent): LocalizableComponent = latestLot.replace("%time%", timeAgo)
        }

        @Serializable
        data class TimeAgo(
            @SerialName("days_hours_minutes")
            override val daysHoursMinutes: LocalizedText = localized(
                en = "%days%d %hours%h %minutes%m ago",
                ru = "%days% дн. %hours% ч. %minutes% мин. назад"
            ),
            @SerialName("hours_minutes")
            override val hoursMinutes: LocalizedText = localized(
                en = "%hours%h %minutes%m ago",
                ru = "%hours% ч. %minutes% мин. назад"
            ),
            @SerialName("minutes")
            override val minutes: LocalizedText = localized(en = "%minutes%m ago", ru = "%minutes% мин. назад")
        ) : DurationTranslation {
            override val seconds: LocalizableComponent
                get() = minutes
        }
    }

    @Serializable
    data class Sell(
        @SerialName("wrong_item")
        val wrongItem: LocalizedText = prefixed(
            en = "&#f55442You can't sell the item in your hand",
            ru = "&#f55442Предмет в руке продать нельзя"
        ),
        @SerialName("too_many_lots")
        val tooManyLots: LocalizedText = prefixed(
            en = "&#f55442You can't list more lots, remove an old one",
            ru = "&#f55442Больше лотов выставить нельзя, снимите старый"
        ),
        @SerialName("wrong_price")
        val wrongPrice: LocalizedText = prefixed(
            en = "&#f55442You can't set this price",
            ru = "&#f55442Такую цену поставить нельзя"
        ),
        @SerialName("listed")
        val listed: LocalizedText = prefixed(
            en = "&#18dbd1Your item is on the market",
            ru = "&#18dbd1Предмет выставлен на рынок"
        ),
        @SerialName("income")
        private val income: LocalizedText = prefixed(
            en = "&#18dbd1When it sells, you get &#d6a213%income%",
            ru = "&#18dbd1После продажи вы получите &#d6a213%income%"
        ),
        @SerialName("announcement")
        private val announcement: LocalizedText = prefixed(
            en = "&#d6a213%player% &#18dbd1listed a new item on /market",
            ru = "&#18dbd1Игрок &#d6a213%player% &#18dbd1выставил на /market новый предмет"
        )
    ) {
        fun income(income: Number): LocalizableComponent = this.income.replace("%income%", "$income")

        fun announcement(playerName: String): LocalizableComponent = announcement.replace("%player%", playerName)
    }

    @Serializable
    data class Buy(
        @SerialName("own_lot")
        val ownLot: LocalizedText = prefixed(
            en = "&#f55442You can't buy your own lot",
            ru = "&#f55442Свой лот купить нельзя"
        ),
        @SerialName("not_enough_money")
        val notEnoughMoney: LocalizedText = prefixed(
            en = "&#f55442You don't have enough money",
            ru = "&#f55442Вам не хватает денег"
        ),
        @SerialName("payment_failed")
        val paymentFailed: LocalizedText = prefixed(
            en = "&#f55442Could not pay out the money",
            ru = "&#f55442Не удалось выплатить деньги"
        ),
        @SerialName("bought")
        private val bought: LocalizedText = prefixed(
            en = "&#18dbd1You bought &#dbaa18%item%&#18dbd1 from &#dbaa18%player_owner%&#18dbd1 for &#dbaa18%price%",
            ru = "&#18dbd1Вы купили предмет &#dbaa18%item%&#18dbd1 у игрока &#dbaa18%player_owner%&#18dbd1 за &#dbaa18%price%"
        ),
        @SerialName("sold")
        private val sold: LocalizedText = prefixed(
            en = "&#dbaa18%player%&#18dbd1 bought your &#dbaa18%item%&#18dbd1 for &#dbaa18%price%",
            ru = "&#18dbd1Игрок &#dbaa18%player%&#18dbd1 купил у вас &#dbaa18%item%&#18dbd1 за &#dbaa18%price%"
        ),
        @SerialName("sold_income")
        private val soldIncome: LocalizedText = prefixed(
            en = "&#18dbd1You received &#dbaa18%income%",
            ru = "&#18dbd1Вы получили &#dbaa18%income%"
        )
    ) {
        fun bought(sellerName: String, itemName: String, price: Number): LocalizableComponent {
            return bought.replaceAll(
                PlaceholderReplacement.plain("%item%", itemName),
                PlaceholderReplacement.plain("%player_owner%", sellerName),
                PlaceholderReplacement.plain("%price%", "$price")
            )
        }

        fun sold(buyerName: String, itemName: String, price: Number): LocalizableComponent {
            return sold.replaceAll(
                PlaceholderReplacement.plain("%player%", buyerName),
                PlaceholderReplacement.plain("%item%", itemName),
                PlaceholderReplacement.plain("%price%", "$price")
            )
        }

        fun soldIncome(income: Number): LocalizableComponent = soldIncome.replace("%income%", "$income")
    }

    @Serializable
    data class Remove(
        @SerialName("not_owner")
        val notOwner: LocalizedText = prefixed(en = "&#f55442You don't own this lot", ru = "&#f55442Это не ваш лот"),
        @SerialName("removed")
        val removed: LocalizedText = prefixed(en = "&#f55442Lot removed", ru = "&#f55442Лот убран")
    )

    @Serializable
    data class Expire(
        @SerialName("success")
        val success: LocalizedText = prefixed(
            en = "&#d6a213Lot moved to expired",
            ru = "&#d6a213Лот перенесён в истёкшие"
        ),
        @SerialName("owner_notice")
        private val ownerNotice: LocalizedText = prefixed(
            en = "&#f55442Your lot %item% for %price% expired",
            ru = "&#f55442Срок вашего лота %item% за %price% истёк"
        )
    ) {
        fun ownerNotice(itemName: String, price: Number): LocalizableComponent {
            return ownerNotice.replaceAll(
                PlaceholderReplacement.plain("%item%", itemName),
                PlaceholderReplacement.plain("%price%", "$price")
            )
        }
    }

    @Serializable
    data class Reload(
        @SerialName("started")
        override val started: LocalizedText = prefixed(
            en = "&#dbbb18Reloading the plugin",
            ru = "&#dbbb18Перезагружаю плагин"
        ),
        @SerialName("completed")
        override val completed: LocalizedText = prefixed(
            en = "&#42f596Reload complete",
            ru = "&#42f596Плагин перезагружен"
        )
    ) : ReloadMessages

    @Serializable
    data class Error(
        @SerialName("no_permission")
        override val noPermission: LocalizedText = prefixed(
            en = "&#f55442You don't have permission",
            ru = "&#f55442У вас нет прав"
        ),
        @SerialName("only_player_command")
        val onlyPlayerCommand: LocalizedText = prefixed(
            en = "&#f55442This command is for players only",
            ru = "&#f55442Эта команда только для игроков"
        ),
        @SerialName("wrong_usage")
        override val wrongUsage: LocalizedText = prefixed(
            en = "&#f55442Wrong usage",
            ru = "&#f55442Команда введена неверно"
        ),
        @SerialName("invalid_argument")
        override val invalidArgument: LocalizedText = prefixed(
            en = "&#f55442Invalid argument value",
            ru = "&#f55442Неверное значение аргумента"
        ),
        @SerialName("player_not_found")
        override val playerNotFound: LocalizedText = prefixed(
            en = "&#f55442Player not found",
            ru = "&#f55442Игрок не найден"
        ),
        @SerialName("inventory_full")
        val inventoryFull: LocalizedText = prefixed(
            en = "&#f55442Your inventory is full",
            ru = "&#f55442В инвентаре нет места"
        ),
        @SerialName("lot_gone")
        val lotGone: LocalizedText = prefixed(
            en = "&#f55442This lot is already sold or removed",
            ru = "&#f55442Этот лот уже продан или снят с продажи"
        ),
        @SerialName("database")
        val database: LocalizedText = prefixed(en = "&#f55442Something went wrong", ru = "&#f55442Что-то пошло не так"),
        @SerialName("unexpected")
        val unexpected: LocalizedText = prefixed(en = "&#f55442Unexpected error", ru = "&#f55442Непредвиденная ошибка")
    ) : CommandErrorMessages {
        override val playersOnly: LocalizableComponent
            get() = onlyPlayerCommand

        override val unknownError: LocalizableComponent
            get() = unexpected
    }

    companion object {
        private val PREFIX = localized(en = "&7[&6MARKET&7] ", ru = "&7[&6РЫНОК&7] ")

        private fun localized(en: String, ru: String): LocalizedText {
            return LocalizedText.build {
                translation(MinecraftLocales.RU_RU, ru)
                translation(MinecraftLocales.EN_US, en)
            }
        }

        private fun prefixed(en: String, ru: String): LocalizedText {
            return PREFIX.concat(localized(en, ru))
        }
    }
}
