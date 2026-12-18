package net.guizhanss.infinityexpansion2.core.persistent

import com.jeff_media.morepersistentdatatypes.DataType
import net.guizhanss.infinityexpansion2.implementation.items.storage.StorageCache
import net.guizhanss.infinityexpansion2.utils.bukkitext.ie2Key
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType

class PersistentStorageCacheType : PersistentDataType<PersistentDataContainer, StorageCache> {

    override fun getPrimitiveType() = PersistentDataContainer::class.java

    override fun getComplexType() = StorageCache::class.java

    override fun fromPrimitive(
        container: PersistentDataContainer,
        context: PersistentDataAdapterContext
    ): StorageCache {
        val item = container.get(ITEM_KEY, DataType.ITEM_STACK)
        // Read old Integer values so storage items created before the Long migration remain valid.
        val amount = if (container.has(AMOUNT_KEY, PersistentDataType.LONG)) {
            container.getOrDefault(AMOUNT_KEY, PersistentDataType.LONG, 0L)
        } else {
            container.getOrDefault(AMOUNT_KEY, PersistentDataType.INTEGER, 0).toLong()
        }
        val limit = if (container.has(MAX_AMOUNT_KEY, PersistentDataType.LONG)) {
            container.getOrDefault(MAX_AMOUNT_KEY, PersistentDataType.LONG, 0L)
        } else {
            container.getOrDefault(MAX_AMOUNT_KEY, PersistentDataType.INTEGER, 0).toLong()
        }
        val voidExcess = container.getOrDefault(VOID_EXCESS_KEY, PersistentDataType.BOOLEAN, false)

        return StorageCache(item, amount, limit, voidExcess)
    }

    override fun toPrimitive(
        cache: StorageCache,
        context: PersistentDataAdapterContext
    ): PersistentDataContainer {
        val container = context.newPersistentDataContainer()

        cache.itemStack?.let { container.set(ITEM_KEY, DataType.ITEM_STACK, it) }
        container.set(AMOUNT_KEY, PersistentDataType.LONG, cache.amount)
        container.set(MAX_AMOUNT_KEY, PersistentDataType.LONG, cache.limit)
        container.set(VOID_EXCESS_KEY, PersistentDataType.BOOLEAN, cache.voidExcess)

        return container
    }

    companion object {

        private val ITEM_KEY = ie2Key("item")
        private val AMOUNT_KEY = ie2Key("amount")
        private val MAX_AMOUNT_KEY = ie2Key("max_amount")
        private val VOID_EXCESS_KEY = ie2Key("void_excess")

        @JvmStatic
        val TYPE = PersistentStorageCacheType()
    }

}
