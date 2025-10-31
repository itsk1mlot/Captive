package dev.itskimlot.captive

import com.comphenix.protocol.ProtocolLibrary
import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.world.WorldSaveEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.EnumMap
import kotlin.random.Random

class CaptivePlugin: JavaPlugin(), Listener {
    lateinit var shared: SharedInventory
        private set

    lateinit var protocol: ProtocolHook
        private set

    lateinit var slotsByType: EnumMap<Material, Int>

    override fun onEnable() {
        saveDefaultConfig()
        val seed = loadSeed()

        val blocks = Material.entries.filter { it.isBlock && !it.isAir && it.isSolid }.shuffled(Random(seed))
        val count = 9 * 4 + 1 + 4 // 36 main slots + 1 offhand slot + 4 armor slots = 41 total

        val map = EnumMap<Material, Int>(Material::class.java)
        for (i in 0 until count) {
            when {
                i == count - 5 -> map[blocks[i]] = -1 // Offhand
                i >= count - 4 -> map[blocks[i]] = 36 + (i - (count - 4)) // Armor slots (36-39)
                else -> map[blocks[i]] = i // Regular slots (0-35)
            }
        }
        this.slotsByType = map

//        println("Unlockable slots assigned to blocks:")
//        slotsByType.forEach { (material, slot) ->
//            val slotDesc = when (slot) {
//                -1 -> "Offhand"
//                in 36..39 -> "Armor Slot ${slot - 36}"
//                else -> "Slot $slot"
//            }
//            println("- ${material.name}: $slotDesc")
//        }

        shared = SharedInventory()

        // Load saved progress from config
        shared.loadFromConfig(this)

        protocol = ProtocolHook(this, ProtocolLibrary.getProtocolManager(), shared)
        protocol.register()

        server.pluginManager.registerEvents(this, this)
        server.pluginManager.registerEvents(InventorySyncListener(this), this)
        server.pluginManager.registerEvents(InventoryProtectListener(), this)

        server.onlinePlayers.forEach { shared.onJoinEnsure(it) }

        // Set up periodic auto-save every 5 minutes (6000 ticks)
        server.scheduler.runTaskTimer(this, Runnable {
            if (::shared.isInitialized) {
                shared.saveToConfig(this)
                logger.info("Auto-saved captive progress")
            }
        }, 6000L, 6000L)

        logger.info("Captive plugin enabled. Captive inventory system active with ${count} unlockable slots (including offhand and armor).")
    }

    override fun onDisable() {
        // Save progress before disabling
        if (::shared.isInitialized) {
            shared.saveToConfig(this)
        }
        protocol.unregister()
        logger.info("Captive plugin disabled. Progress saved.")
    }

    private fun loadSeed(): Long {
        val config = this.config
        if (config.contains("seed")) return config.getLong("seed")

        val seed = Random.nextLong()
        config.set("seed", seed)
        this.saveConfig()
        return seed
    }

    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent) {
        // Save progress when any player leaves the server
        if (::shared.isInitialized) {
            shared.saveToConfig(this)
        }
    }

    @EventHandler
    fun onWorldSave(event: WorldSaveEvent) {
        // Save progress when the world is saved
        if (::shared.isInitialized) {
            shared.saveToConfig(this)
        }
    }
}