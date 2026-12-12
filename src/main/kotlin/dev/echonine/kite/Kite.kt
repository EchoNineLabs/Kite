package dev.echonine.kite

import dev.echonine.kite.commands.KiteCommands
import dev.echonine.kite.scripting.ScriptManager
import dev.echonine.kite.scripting.cache.ImportsCache
import dev.echonine.kite.util.checkForUpdates
import dev.faststats.FastStatsContext
import dev.faststats.Metrics
import dev.faststats.bukkit.FastStatsBukkit
import kotlinx.coroutines.runBlocking
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.server.ServerLoadEvent
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.util.concurrent.TimeUnit

@Suppress("unused")
class Kite : JavaPlugin(), Listener {

    internal lateinit var scriptManager: ScriptManager
    internal lateinit var fastStats: FastStatsContext

    companion object {
        var INSTANCE: Kite? = null
            private set
        // Global instance of ImportsCache for ease of access.
        var IMPORTS_CACHE: ImportsCache? = null
    }

    override fun onEnable() {
        INSTANCE = this
        // Initializing ImportsCache.
        IMPORTS_CACHE = ImportsCache()
        // Initializing ScriptManager and loading all scripts.
        this.scriptManager = ScriptManager(this)
        this.scriptManager.loadAll()
        // Registering command(s).
        this.server.commandMap.register("kite", KiteCommands(this))
        // Registering event listener(s).
        this.server.pluginManager.registerEvents(this, this)
        // Enabling FastStats instance.
        fastStats = FastStatsBukkit.builder(this).token("07d3945a3186e2496be316aaf948c24b")
            .metrics(Metrics.Factory::create)
            .build()
        fastStats.ready()
    }

    override fun onDisable() {
        // Unloading all scripts.
        runBlocking {
            scriptManager.getLoadedScripts().keys.forEach {
                scriptManager.unload(it, false)
            }
        }
        // Shutting down FastStats instance.
        fastStats.shutdown()
    }

    // Scheduled after server has been fully loaded so that message appears at the very end of the initial log.
    @EventHandler
    fun onServerLoad(event: ServerLoadEvent) {
        server.asyncScheduler.runDelayed(this, {
            checkForUpdates()
        }, 1, TimeUnit.SECONDS)
    }

    object Structure {
        // This property includes a fallback to not throw in case it was accessed in non-server environment.
        // E.g., when Kite's running inside IDEA.
        val KITE_DIR: File
            get() = INSTANCE?.dataFolder ?: File(System.getProperty("user.dir"))
        val SCRIPTS_DIR: File
            get() = KITE_DIR.resolve("scripts")
        val CACHE_DIR: File
            get() = KITE_DIR.resolve("cache")
        val LIBS_DIR: File
            get() = KITE_DIR.resolve("libs")
    }

    object Environment {
        // Bump this if cache is no longer compatible between releases.
        const val CACHE_VERSION = "4"
    }

}