package dev.habita.app.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.habita.app.core.db.CoreDatabase
import dev.habita.app.shared.api.SyncRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MascotSettingTest {
    private fun database() = CoreDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { CoreDatabase.Schema.create(it) })

    @Test
    fun `the mascot is off until turned on`() {
        val settings = Settings(database(), CoroutineScope(Dispatchers.Unconfined))

        assertFalse(settings.mascot.value)
    }

    @Test
    fun `turning the mascot on saves it, marks it to sync and asks for a sync`() {
        val database = database()
        val settings = Settings(database, CoroutineScope(Dispatchers.Unconfined))
        var asked = 0
        settings.onPreferenceChanged = { asked++ }

        settings.setMascot(true)

        assertEquals(1, asked)
        val record = PreferenceSyncTable(database).dirty().single()
        assertEquals("mascot", record.id)
        assertEquals("true", record.data["value"].toString().trim('"'))
    }

    @Test
    fun `the mascot turned on on another device shows here`() {
        val database = database()
        PreferenceSyncTable(database).applyRemote(listOf(SyncRecord("mascot", 5, data = buildJsonObject { put("value", "true") })))

        val settings = Settings(database, CoroutineScope(Dispatchers.Unconfined))

        assertTrue(settings.mascot.value)
    }
}