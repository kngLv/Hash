package com.hash.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CrashLogKind {
    JAVA_CRASH, NATIVE_CRASH, ANR, OTHER_CRASH, CAUGHT_EXCEPTION, NETWORK_EXCEPTION,
}

@Entity(tableName = "crash_log")
data class CrashLogEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val kind: CrashLogKind,
    val name: String,
    val message: String,
    val stackTrace: String,
)

data class CrashLogSummary(
    val id: String,
    val timestamp: Long,
    val kind: CrashLogKind,
    val name: String,
    val message: String,
)
