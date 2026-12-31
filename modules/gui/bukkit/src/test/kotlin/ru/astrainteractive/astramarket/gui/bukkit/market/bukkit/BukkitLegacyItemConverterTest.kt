package ru.astrainteractive.astramarket.gui.bukkit.market.bukkit

import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.mockbukkit.mockbukkit.MockBukkit
import ru.astrainteractive.astralibs.encoding.encoder.BukkitObjectEncoder
import ru.astrainteractive.astramarket.core.item.ItemStackSerializer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class BukkitLegacyItemConverterTest {
    private val objectEncoder = BukkitObjectEncoder()
    private val converter = BukkitLegacyItemConverter(objectEncoder)

    @BeforeTest
    fun setUp() {
        MockBukkit.mock()
    }

    @AfterTest
    fun tearDown() {
        MockBukkit.unmock()
    }

    private fun createItemStack(): ItemStack {
        return ItemStack(Material.DIAMOND_PICKAXE, 1).apply {
            addEnchantment(Enchantment.EFFICIENCY, 4)
            editMeta { meta -> meta.setDisplayName("Кирка") }
        }
    }

    @Test
    fun GIVEN_item_saved_as_bukkit_object_stream_WHEN_converted_THEN_item_is_the_same() {
        val itemStack = createItemStack()
        val bytes = objectEncoder.toByteArray(itemStack).value

        val encodedItem = converter.convert(bytes).getOrThrow()

        assertEquals(itemStack, ItemStackSerializer.decodeFromString(encodedItem).getOrThrow())
    }

    @Test
    fun GIVEN_item_saved_as_paper_bytes_WHEN_converted_THEN_item_is_the_same() {
        val itemStack = createItemStack()
        val bytes = itemStack.serializeAsBytes()

        val encodedItem = converter.convert(bytes).getOrThrow()

        assertEquals(itemStack, ItemStackSerializer.decodeFromString(encodedItem).getOrThrow())
    }

    @Test
    fun GIVEN_broken_bytes_WHEN_converted_THEN_returns_failure() {
        assertTrue(converter.convert(byteArrayOf(1, 2)).isFailure)
        assertTrue(converter.convert(byteArrayOf()).isFailure)
    }
}
