package com.hash.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** 将版本 2 的 Gson 解析记录合并到 crash_log，保留原有的崩溃记录。 */
object MergeGsonExceptionLogs : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        // 旧表用整数作为 ID，加 gson- 前缀以区别 crash_log 中的 UUID。
        // 按已捕获异常导入并保留原时间和消息，旧表未记录堆栈，因此堆栈留空。
        // crash_log 的消息字段不可为空，旧记录的 NULL 转为空字符串。
        connection.execSQL(
            """
            INSERT INTO crash_log (id, timestamp, kind, name, message, stackTrace)
            SELECT 'gson-' || id, timestamp, 'CAUGHT_EXCEPTION',
                   'java.lang.IllegalArgumentException', COALESCE(message, ''), ''
            FROM gson_factory_parse_exception
            """.trimIndent(),
        )
        // 复制完成后再删除旧表。
        connection.execSQL("DROP TABLE gson_factory_parse_exception")
    }
}
