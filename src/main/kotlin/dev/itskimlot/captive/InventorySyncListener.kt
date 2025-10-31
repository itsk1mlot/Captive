package dev.itskimlot.captive

import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityPickupItemEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.CraftItemEvent
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerSwapHandItemsEvent

class InventorySyncListener(private val plugin: CaptivePlugin): Listener {

    private fun syncFromAnyChange(playerName: String) {
        val p = plugin.server.getPlayerExact(playerName) ?: return
        plugin.shared.updateFromAndBroadcast(p)
        plugin.protocol.nudgeContainerRefresh()
    }

    @EventHandler
    fun onJoin(e: PlayerJoinEvent) {
        plugin.shared.onJoinEnsure(e.player)
    }

    @EventHandler
    fun onClick(e: InventoryClickEvent) {
        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(e.whoClicked.name) } )
    }

    @EventHandler
    fun onDrag(e: InventoryDragEvent) {
        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(e.whoClicked.name) } )
    }

    @EventHandler
    fun onPickup(e: EntityPickupItemEvent) {
        val p = e.entity
        if (p is Player) plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) } )
    }

    @EventHandler
    fun onDrop(e: PlayerDropItemEvent) {
        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(e.player.name) } )
    }

    @EventHandler
    fun onCraft(e: CraftItemEvent) {
        val p = e.whoClicked
        if (p is Player) plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) } )
    }

    @EventHandler
    fun onClose(e: InventoryCloseEvent) {
        val p = e.player
        if (p is Player) plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) } )
    }

    @EventHandler
    fun onPlace(e: BlockPlaceEvent) {
        val p = e.player
        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) } )
    }

    @EventHandler
    fun onSwap(e: PlayerSwapHandItemsEvent) {
        val p = e.player
        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) } )
    }

    @EventHandler
    fun onBreak(e: BlockBreakEvent) {
        val p = e.player

        // Check if this block type unlocks a slot
        val brokenBlockType = e.block.type
        val slotToUnlock = plugin.slotsByType[brokenBlockType]

        if (slotToUnlock != null) {
            val wasUnlocked = when {
                slotToUnlock == -1 -> {
                    // Offhand unlock
                    plugin.shared.unlockOffhand()
                }
                slotToUnlock in 36..39 -> {
                    // Armor slot unlock
                    plugin.shared.unlockArmorSlot(slotToUnlock - 36)
                }
                else -> {
                    // Regular slot unlock
                    plugin.shared.unlockSlot(slotToUnlock)
                }
            }

            if (wasUnlocked) {
                // Save progress immediately when a slot is unlocked
                plugin.shared.saveToConfig(plugin)

                // Spawn fireworks for all players like in the original
                plugin.server.onlinePlayers.forEach { player ->
                    player.world.spawn(player.location, org.bukkit.entity.Firework::class.java)
                }

                // Send notification
                val slotName = when {
                    slotToUnlock == -1 -> "왼손"
                    slotToUnlock in 36..39 -> "갑옷 슬롯 ${slotToUnlock - 35}"
                    else -> "슬롯 ${slotToUnlock + 1}"
                }
                plugin.server.onlinePlayers.forEach { player ->
                    player.sendMessage("§c${p.name}§f님이 §6${brokenBlockType.name.lowercase().replace("_", " ")}§f 블록을 파괴하여 ${slotName}이(가) 해제되었습니다!")
                    player.playSound(player.location, org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.0f)
                }
            }
        }

        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) })
    }

    @EventHandler
    fun onFoodLevelChange(e: org.bukkit.event.entity.FoodLevelChangeEvent) {
        val p = e.entity
        if (p is Player) plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(p.name) })
    }

    @EventHandler
    fun onDeath(e: PlayerDeathEvent) {
        plugin.server.scheduler.runTask(plugin, Runnable { syncFromAnyChange(e.player.name) })
    }
}