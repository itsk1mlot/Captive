package dev.itskimlot.captive

import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.util.UUID

class SharedInventory {
    private val storage: Array<ItemStack?> = arrayOfNulls(36)
    private val armor: Array<ItemStack?> = arrayOfNulls(4)
    private var offhand: ItemStack? = null
    private var initialized = false

    // Track which slots are unlocked (slot 0 starts unlocked)
    private val unlockedSlots = mutableSetOf<Int>(0)

    // Track which armor slots are unlocked (none by default)
    private val unlockedArmorSlots = mutableSetOf<Int>()

    // Track if offhand is unlocked
    private var offhandUnlocked = false

    // Create barrier item for locked slots
    private val barrierItem = ItemStack(Material.BARRIER).apply {
        val meta = itemMeta
        meta?.setDisplayName("§c잠긴 슬롯")
        meta?.lore = listOf("§7특정 블럭을 파괴하여 잠금 해제")
        itemMeta = meta
    }

    // Create golden apple for newly unlocked slots
    private val releaseSlotItem = ItemStack(Material.GOLDEN_APPLE).apply {
        val meta = itemMeta
        meta?.setDisplayName("§6새로운 인벤토리")
        itemMeta = meta
    }

    /** 플레이어 인벤을 공유 상태로 복사 (초기화/업데이트) */
    fun pullFrom(p: Player) {
        // Only pull from unlocked slots to preserve barriers in locked slots
        val playerStorage = p.inventory.storageContents
        for (i in 0 until 36) {
            if (unlockedSlots.contains(i)) {
                storage[i] = playerStorage[i]?.clone()
            }
        }

        // Only pull from unlocked armor slots
        val playerArmor = p.inventory.armorContents
        for (i in 0 until 4) {
            if (unlockedArmorSlots.contains(i)) {
                armor[i] = playerArmor[i]?.clone()
            }
        }

        if (offhandUnlocked) {
            offhand = p.inventory.itemInOffHand.clone()
        }

        initialized = true
    }

    /** 공유 상태를 플레이어에게 적용 */
    fun pushTo(p: Player) {
        // Apply barriers to locked slots, real items to unlocked slots
        val inventoryContents = arrayOfNulls<ItemStack>(36)
        for (i in 0 until 36) {
            if (unlockedSlots.contains(i)) {
                inventoryContents[i] = storage[i]?.clone()
            } else {
                inventoryContents[i] = barrierItem.clone()
            }
        }

        // Apply barriers to locked armor slots, real items to unlocked armor slots
        val armorContents = arrayOfNulls<ItemStack>(4)
        for (i in 0 until 4) {
            if (unlockedArmorSlots.contains(i)) {
                armorContents[i] = armor[i]?.clone()
            } else {
                armorContents[i] = barrierItem.clone()
            }
        }

        p.inventory.storageContents = inventoryContents
        p.inventory.armorContents = armorContents

        // Set offhand - barrier if locked, actual item if unlocked
        if (offhandUnlocked) {
            p.inventory.setItemInOffHand(offhand?.clone())
        } else {
            p.inventory.setItemInOffHand(barrierItem.clone())
        }

        p.updateInventory()
    }

    /** 한 플레이어 변경 → 상태 업데이트 → 전체 브로드캐스트 */
    fun updateFromAndBroadcast(source: Player) {
        pullFrom(source)
        broadcast(source.uniqueId)
    }

    /** 온라인 모든 플레이어에게 푸시 (source 제외 가능) */
    private fun broadcast(except: UUID? = null) {
        for (p in Bukkit.getOnlinePlayers()) {
            if (except != null && p.uniqueId == except) continue
            pushTo(p)
        }
    }

    /** 조인 시 상태 보장: 초기화 안 됐으면 해당 플레이어로 초기화, 됐으면 푸시 */
    fun onJoinEnsure(p: Player) {
        if (!initialized) {
            // Initialize with empty inventory but set up barriers
            initializeEmpty()
        }
        pushTo(p)
    }

    /** Initialize empty inventory with barriers in all slots */
    private fun initializeEmpty() {
        for (i in 0 until 36) {
            storage[i] = null
        }
        for (i in 0 until 4) {
            armor[i] = null
        }
        offhand = null
        initialized = true
    }

    /** Unlock a specific slot */
    fun unlockSlot(slot: Int): Boolean {
        if (slot in 0 until 36 && !unlockedSlots.contains(slot)) {
            unlockedSlots.add(slot)
            // Place golden apple in the newly unlocked slot
            storage[slot] = releaseSlotItem.clone()
            broadcast()
            return true
        }
        return false
    }

    /** Unlock a specific armor slot */
    fun unlockArmorSlot(armorSlot: Int): Boolean {
        if (armorSlot in 0 until 4 && !unlockedArmorSlots.contains(armorSlot)) {
            unlockedArmorSlots.add(armorSlot)
            // Place golden apple in the newly unlocked armor slot
            armor[armorSlot] = releaseSlotItem.clone()
            broadcast()
            return true
        }
        return false
    }

    /** Unlock offhand slot */
    fun unlockOffhand(): Boolean {
        if (!offhandUnlocked) {
            offhandUnlocked = true
            // Place golden apple in offhand
            offhand = releaseSlotItem.clone()
            broadcast()
            return true
        }
        return false
    }

    /** Get the slot number for a specific material type */
    fun getSlotForMaterial(material: Material, plugin: CaptivePlugin): Int? {
        return plugin.slotsByType[material]
    }

    /** Check if a slot is unlocked */
    fun isSlotUnlocked(slot: Int): Boolean {
        return unlockedSlots.contains(slot)
    }

    /** Check if an armor slot is unlocked */
    fun isArmorSlotUnlocked(slot: Int): Boolean {
        return unlockedArmorSlots.contains(slot)
    }

    /** Check if offhand is unlocked */
    fun isOffhandUnlocked(): Boolean {
        return offhandUnlocked
    }

    /** Reset all slots to locked state */
    fun resetAllSlots() {
        unlockedSlots.clear()
        unlockedSlots.add(0) // Keep slot 0 unlocked
        unlockedArmorSlots.clear() // Lock all armor slots
        offhandUnlocked = false
        for (i in 0 until 36) {
            storage[i] = null
        }
        for (i in 0 until 4) {
            armor[i] = null
        }
        offhand = null
        broadcast()
    }

    /** Open specific slot (for admin command) */
    fun openSlot(slot: Int): Boolean {
        return when {
            slot == -1 -> unlockOffhand() // Special case for offhand
            slot in 36 until 40 -> unlockArmorSlot(slot - 36) // Armor slots (36-39)
            else -> unlockSlot(slot) // Regular slots (0-35)
        }
    }

    /** Save current state to config */
    fun saveToConfig(plugin: CaptivePlugin) {
        val config = plugin.config

        // Save unlocked slots
        config.set("unlockedSlots", unlockedSlots.toList())
        config.set("unlockedArmorSlots", unlockedArmorSlots.toList())
        config.set("offhandUnlocked", offhandUnlocked)

        // Save inventory contents
        val storageList = mutableListOf<Map<String, Any>?>()
        for (i in 0 until 36) {
            storageList.add(storage[i]?.serialize())
        }
        config.set("storage", storageList)

        val armorList = mutableListOf<Map<String, Any>?>()
        for (i in 0 until 4) {
            armorList.add(armor[i]?.serialize())
        }
        config.set("armor", armorList)

        config.set("offhand", offhand?.serialize())
        config.set("initialized", initialized)

        plugin.saveConfig()
    }

    /** Load state from config */
    fun loadFromConfig(plugin: CaptivePlugin) {
        val config = plugin.config

        // Load unlocked slots
        unlockedSlots.clear()
        unlockedSlots.addAll(config.getIntegerList("unlockedSlots"))
        if (unlockedSlots.isEmpty()) {
            unlockedSlots.add(0) // Default: slot 0 unlocked
        }

        unlockedArmorSlots.clear()
        unlockedArmorSlots.addAll(config.getIntegerList("unlockedArmorSlots"))

        offhandUnlocked = config.getBoolean("offhandUnlocked", false)
        initialized = config.getBoolean("initialized", false)

        // Load inventory contents
        val storageList = config.getList("storage", emptyList<Any>()) as List<*>
        for (i in 0 until minOf(36, storageList.size)) {
            val itemMap = storageList[i] as? Map<String, Any>
            storage[i] = itemMap?.let {
                try {
                    org.bukkit.inventory.ItemStack.deserialize(it)
                } catch (e: Exception) {
                    null
                }
            }
        }

        val armorList = config.getList("armor", emptyList<Any>()) as List<*>
        for (i in 0 until minOf(4, armorList.size)) {
            val itemMap = armorList[i] as? Map<String, Any>
            armor[i] = itemMap?.let {
                try {
                    org.bukkit.inventory.ItemStack.deserialize(it)
                } catch (e: Exception) {
                    null
                }
            }
        }

        val offhandMap = config.get("offhand") as? Map<String, Any>
        offhand = offhandMap?.let {
            try {
                org.bukkit.inventory.ItemStack.deserialize(it)
            } catch (e: Exception) {
                null
            }
        }
    }
}