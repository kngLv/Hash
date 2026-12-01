package com.hash.database

import android.app.Application
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hash.database.dao.CrashLogDao
import com.hash.database.entity.CrashLogEntity
import com.hash.database.migration.MergeGsonExceptionLogs
import com.hash.database.store.CrashLogStore

@Database(
    entities = [CrashLogEntity::class],
    version = 3,
    // 1 → 2 只新增 crash_log，Room 根据已导出的版本结构自动生成迁移。
    // 旧设备会先执行这一步，再执行下方注册的 2 → 3 合表迁移。
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDataBase : RoomDatabase() {

//    abstract fun userInfoDao(): UserInfoDao

    abstract fun crashLogDao(): CrashLogDao

    companion object {
        const val DATABASE_NAME = "hash_database.db"
        lateinit var db: AppDataBase

        fun init(application: Application) {
            db = Room.databaseBuilder(application, AppDataBase::class.java, DATABASE_NAME)
                // 2 → 3 需要先复制旧 Gson 记录，再删除旧表，因此手动迁移。
                .addMigrations(MergeGsonExceptionLogs)
                .build()
            CrashLogStore.importPending(application)
        }
    }

}