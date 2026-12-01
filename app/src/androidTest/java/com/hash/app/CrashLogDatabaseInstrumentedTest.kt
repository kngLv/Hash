package com.hash.app

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hash.database.AppDataBase
import com.hash.database.entity.CrashLogEntity
import com.hash.database.entity.CrashLogKind
import com.hash.database.migration.MergeGsonExceptionLogs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CrashLogDatabaseInstrumentedTest {
    @Test
    fun migrationFromVersion1PreservesGsonLogs() = runBlocking {
        verifyMigration(1)
    }

    @Test
    fun migrationFromVersion2PreservesBothLogSources() = runBlocking {
        verifyMigration(2)
    }

    private suspend fun verifyMigration(fromVersion: Int) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "crash-log-migration-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, 0, null).use { database ->
                database.execSQL(
                    "CREATE TABLE gson_factory_parse_exception (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, isDebug INTEGER NOT NULL, " +
                        "message TEXT, timestamp INTEGER NOT NULL)",
                )
                database.execSQL(
                    "INSERT INTO gson_factory_parse_exception (isDebug, message, timestamp) " +
                        "VALUES (0, '旧解析记录', 1)",
                )
                if (fromVersion == 2) {
                    database.execSQL(
                        "CREATE TABLE crash_log (id TEXT NOT NULL PRIMARY KEY, timestamp INTEGER NOT NULL, " +
                            "kind TEXT NOT NULL, name TEXT NOT NULL, message TEXT NOT NULL, stackTrace TEXT NOT NULL)",
                    )
                    database.execSQL(
                        "INSERT INTO crash_log VALUES ('existing', 0, 'JAVA_CRASH', 'Java', '历史崩溃', '历史堆栈')",
                    )
                }
                database.version = fromVersion
            }
            val database = Room.databaseBuilder(context, AppDataBase::class.java, name)
                .addMigrations(MergeGsonExceptionLogs)
                .build()
            try {
                val dao = database.crashLogDao()
                val migrated = dao.observeAll().first().first()
                assertEquals("gson-1", migrated.id)
                assertEquals("旧解析记录", migrated.message)
                assertEquals(1L, migrated.timestamp)
                assertEquals(CrashLogKind.CAUGHT_EXCEPTION, migrated.kind)
                assertEquals("", dao.getStackTrace(migrated.id))
                if (fromVersion == 2) {
                    assertEquals("历史堆栈", dao.getStackTrace("existing"))
                }
                database.openHelper.readableDatabase.query(
                    "SELECT COUNT(*) FROM sqlite_master WHERE name = 'gson_factory_parse_exception'",
                ).use { cursor ->
                    cursor.moveToFirst()
                    assertEquals(0, cursor.getInt(0))
                }

                val older = CrashLogEntity("older", 2L, CrashLogKind.JAVA_CRASH, "Java", "异常", "旧堆栈")
                val newer = older.copy(id = "newer", timestamp = 3L, stackTrace = "新堆栈")
                dao.insert(older)
                dao.insert(newer)
                dao.insert(newer)

                val ids = listOf(newer.id, older.id, migrated.id)
                val expected = if (fromVersion == 2) ids + "existing" else ids
                assertEquals(expected, dao.observeAll().first().map { it.id })
                assertEquals("新堆栈", dao.getStackTrace(newer.id))
            } finally {
                database.close()
            }
        } finally {
            SQLiteDatabase.deleteDatabase(context.getDatabasePath(name))
        }
    }
}
