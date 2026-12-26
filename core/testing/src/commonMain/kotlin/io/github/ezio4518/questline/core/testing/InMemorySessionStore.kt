package io.github.ezio4518.questline.core.testing

import io.github.ezio4518.questline.core.sync.Session
import io.github.ezio4518.questline.core.sync.SessionStore

class InMemorySessionStore(var saved: Session? = null) : SessionStore {
    override suspend fun read(): Session? = saved

    override suspend fun write(session: Session?) {
        saved = session
    }
}
