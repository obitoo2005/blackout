package io.github.obitoo2005.blackout

import android.app.Application
import io.github.obitoo2005.blackout.core.BlockStore
import io.github.obitoo2005.blackout.core.Settings

class BlackoutApp : Application() {
    lateinit var blockStore: BlockStore
        private set

    override fun onCreate() {
        super.onCreate()
        blockStore = BlockStore(this, Settings.get(this))
    }
}
