package dev.itskimlot.captive

import com.comphenix.protocol.PacketType
import com.comphenix.protocol.ProtocolManager
import com.comphenix.protocol.events.ListenerPriority
import com.comphenix.protocol.events.PacketAdapter
import com.comphenix.protocol.events.PacketEvent
import org.bukkit.Bukkit

class ProtocolHook(private val plugin: CaptivePlugin, private val protocol: ProtocolManager, private val shared: SharedInventory) {
    private var adapter: PacketAdapter? = null

    fun register() {
        object : PacketAdapter(
            plugin, ListenerPriority.NORMAL,
            PacketType.Play.Client.WINDOW_CLICK,
            PacketType.Play.Client.CLOSE_WINDOW
        ) {
            override fun onPacketReceiving(event: PacketEvent) {
                val p = event.player ?: return
                Bukkit.getScheduler().runTask(plugin, Runnable {
                    shared.updateFromAndBroadcast(p)
                })
            }
        }.also { adapter = it }
        protocol.addPacketListener(adapter!!)
    }

    fun unregister() {
        adapter?.let { protocol.removePacketListener(it) }
    }

    /** 온라인 전원에게 updateInventory() 호출로 컨테이너 리프레시 유도 */
    fun nudgeContainerRefresh() {
        Bukkit.getOnlinePlayers().forEach { it.updateInventory() }
    }
}