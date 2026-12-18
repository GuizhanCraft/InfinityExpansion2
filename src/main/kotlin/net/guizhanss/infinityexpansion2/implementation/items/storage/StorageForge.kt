package net.guizhanss.infinityexpansion2.implementation.items.storage

import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType
import io.github.thebusybiscuit.slimefun4.libraries.dough.data.persistent.PersistentDataAPI
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu
import net.guizhanss.infinityexpansion2.InfinityExpansion2
import net.guizhanss.infinityexpansion2.core.IERegistry
import net.guizhanss.infinityexpansion2.core.menu.MenuLayout
import net.guizhanss.infinityexpansion2.core.persistent.PersistentStorageCacheType
import net.guizhanss.infinityexpansion2.core.recipes.MachineRecipe
import net.guizhanss.infinityexpansion2.implementation.items.machines.abstracts.AbstractCraftingMachine
import net.guizhanss.infinityexpansion2.utils.items.GuiItems
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

class StorageForge(
    itemGroup: ItemGroup,
    itemStack: SlimefunItemStack,
    recipeType: RecipeType,
    recipe: Array<out ItemStack?>,
) : AbstractCraftingMachine(itemGroup, itemStack, recipeType, recipe, MenuLayout.CRAFTING_DEFAULT) {

    override val recipes: List<MachineRecipe>
        get() = IERegistry.storageForgeRecipes

    override val strictIngredientCheck = false

    override fun craft(menu: BlockMenu, p: Player) {
        val input = Array(inputSlots.size) { index -> menu.getItemInSlot(inputSlots[index]) }
        val recipe = recipes.firstOrNull { it.check(input, strictIngredientCheck) }

        if (recipe == null || !recipe.check(p)) {
            menu.setStatus { GuiItems.INVALID_INPUT }
            InfinityExpansion2.integrationService.sendMessage(p, "crafting.invalid-input")
            return
        }

        val oldStorageItem = input.getOrNull(4)
        val oldStorage = oldStorageItem?.let { SlimefunItem.getByItem(it) as? StorageUnit }
        val newStorage = SlimefunItem.getByItem(recipe.output) as? StorageUnit

        if (newStorage == null) {
            menu.setStatus { GuiItems.INVALID_INPUT }
            InfinityExpansion2.integrationService.sendMessage(p, "crafting.invalid-input")
            return
        }

        // Tier 1 is crafted from raw materials, so it has no existing storage cache to transfer.
        // Upgrade recipes have a Storage Unit in the center slot and must preserve its cache.
        if (oldStorage == null) {
            val output = recipe.output.clone()
            if (!menu.fits(output, *outputSlots)) {
                menu.setStatus { GuiItems.NO_ROOM }
                return
            }

            recipe.consume(input)
            menu.pushItem(output, *outputSlots)
            menu.setStatus { GuiItems.SUCCESS }
            InfinityExpansion2.integrationService.sendMessage(
                p,
                "crafting.success",
                InfinityExpansion2.integrationService.getTranslatedItemName(p, output)
            )
            return
        }

        val oldCache = PersistentDataAPI.get(
            oldStorageItem!!.itemMeta,
            StorageUnit.STORAGE_KEY,
            PersistentStorageCacheType.TYPE
        ) ?: StorageCache(null, 0L, oldStorage.capacity, false)

        if (oldCache.amount > newStorage.capacity) {
            menu.setStatus { GuiItems.INVALID_INPUT }
            InfinityExpansion2.integrationService.sendMessage(p, "crafting.invalid-input")
            return
        }

        val upgradedCache = StorageCache(
            oldCache.itemStack?.clone(),
            oldCache.amount,
            newStorage.capacity,
            oldCache.voidExcess
        )

        val output = newStorage.item.clone()
        val outputMeta = output.itemMeta
        PersistentDataAPI.set(outputMeta, StorageUnit.STORAGE_KEY, PersistentStorageCacheType.TYPE, upgradedCache)
        upgradedCache.addLore(outputMeta)
        output.itemMeta = outputMeta

        if (!menu.fits(output, *outputSlots)) {
            menu.setStatus { GuiItems.NO_ROOM }
            return
        }

        // Only consume the old unit and materials after the replacement is ready and fits.
        recipe.consume(input)
        menu.pushItem(output, *outputSlots)
        menu.setStatus { GuiItems.SUCCESS }
        InfinityExpansion2.integrationService.sendMessage(
            p,
            "crafting.success",
            InfinityExpansion2.integrationService.getTranslatedItemName(p, output)
        )
    }
}
