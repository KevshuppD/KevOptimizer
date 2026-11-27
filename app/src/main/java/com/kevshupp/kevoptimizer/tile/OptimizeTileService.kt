package com.kevshupp.kevoptimizer.tile

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.kevshupp.kevoptimizer.data.Optimizer
import kotlinx.coroutines.*

/** Tile de ajustes rápidos: caché y apps pesadas con un toque. */
class OptimizeTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() { qsTile?.apply { state = Tile.STATE_INACTIVE; label = "Optimizar"; updateTile() } }

    override fun onClick() {
        qsTile?.apply { state = Tile.STATE_ACTIVE; label = "Optimizando…"; updateTile() }
        scope.launch {
            val msg = Optimizer.smartOptimize(applicationContext).summary()
            qsTile?.apply { state = Tile.STATE_INACTIVE; label = msg; updateTile() }
            delay(3000)
            qsTile?.apply { label = "Optimizar"; updateTile() }
        }
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
