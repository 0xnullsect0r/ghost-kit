package dev.nullsect0r.ghostkit.car

import dev.nullsect0r.ghostkit.App
import dev.nullsect0r.ghostkit.Graph
import dev.nullsect0r.ghostkit.data.Db
import dev.nullsect0r.ghostkit.data.Memory

/** The app with an in-memory database (Robolectric has no Android Keystore for the real one). */
class TestApp : App() {
    override fun onCreate() {
        graph = Graph(this, memoryOverride = Memory(Db.inMemory(this)))
    }
}
