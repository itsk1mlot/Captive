package dev.itskimlot.captive

import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.ItemSpawnEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerSwapHandItemsEvent

class InventoryProtectListener: Listener {

    @EventHandler
    fun onInteract(event: PlayerInteractEvent) {
        if (event.item?.type == Material.BARRIER) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onSwap(event: PlayerSwapHandItemsEvent) {
        if (event.offHandItem?.type == Material.BARRIER || event.mainHandItem?.type == Material.BARRIER) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        event.drops.removeIf { it.type == Material.BARRIER }
    }

    @EventHandler
    fun onItemSpawn(event: ItemSpawnEvent) {
        if (event.entity.itemStack.type == Material.BARRIER) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onDrop(event: PlayerDropItemEvent) {
        if (event.itemDrop.itemStack.type == Material.BARRIER) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        // Check current item for barriers
        event.currentItem?.let {
            if (it.type == Material.BARRIER) {
                event.isCancelled = true
                return
            }
        }

        // Check hotbar swap actions
        if (event.action == InventoryAction.HOTBAR_SWAP) {
            val hotbarButton = event.hotbarButton
            if (hotbarButton >= 0 && hotbarButton < 9) { // Valid hotbar slot range
                val item = event.whoClicked.inventory.getItem(hotbarButton)
                if (item != null && item.type == Material.BARRIER) {
                    event.isCancelled = true
                    return
                }
            }
        }

        // Prevent moving barriers with cursor
        val cursor = event.cursor
        if (cursor?.type == Material.BARRIER) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onInventoryDrag(event: InventoryDragEvent) {
        // Prevent dragging barriers
        if (event.cursor?.type == Material.BARRIER) {
            event.isCancelled = true
        }
    }
}