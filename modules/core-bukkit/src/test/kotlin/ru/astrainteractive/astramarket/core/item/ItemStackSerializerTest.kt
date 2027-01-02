package ru.astrainteractive.astramarket.core.item

import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemStack
import org.mockbukkit.mockbukkit.MockBukkit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ItemStackSerializerTest {
    @BeforeTest
    fun setUp() {
        MockBukkit.mock()
    }

    @AfterTest
    fun tearDown() {
        MockBukkit.unmock()
    }

    @Test
    fun GIVEN_named_enchanted_stack_WHEN_encoded_and_decoded_THEN_stack_is_the_same() {
        val itemStack = ItemStack(Material.DIAMOND_SWORD, 1).apply {
            addEnchantment(Enchantment.SHARPNESS, 5)
            editMeta { meta ->
                meta.setDisplayName("Меч: \"Правды\"")
                meta.lore = listOf("first line", "key: value")
            }
        }

        val encoded = ItemStackSerializer.encodeToString(itemStack).getOrThrow()
        val decoded = ItemStackSerializer.decodeFromString(encoded)

        assertEquals(itemStack, decoded.getOrThrow())
    }

    @Test
    fun GIVEN_full_stack_WHEN_encoded_and_decoded_THEN_amount_is_kept() {
        val itemStack = ItemStack(Material.COBBLESTONE, 64)

        val encoded = ItemStackSerializer.encodeToString(itemStack).getOrThrow()
        val decoded = ItemStackSerializer.decodeFromString(encoded)

        assertEquals(64, decoded.getOrThrow().amount)
    }

    @Test
    fun GIVEN_legacy_item_stack_key_WHEN_decoded_THEN_stack_is_the_same() {
        val itemStack = ItemStack(Material.DIAMOND_SWORD, 1).apply { addEnchantment(Enchantment.SHARPNESS, 5) }
        val legacyYaml = YamlConfiguration().apply { set("item_stack", itemStack) }.saveToString()

        val decoded = ItemStackSerializer.decodeFromString(legacyYaml)

        assertEquals(itemStack, decoded.getOrThrow())
    }

    @Test
    fun GIVEN_text_without_item_WHEN_decoded_THEN_returns_failure() {
        assertTrue(ItemStackSerializer.decodeFromString("other: 1").isFailure)
        assertTrue(ItemStackSerializer.decodeFromString("").isFailure)
        assertTrue(ItemStackSerializer.decodeFromString("item_stack: [broken").isFailure)
    }
}
