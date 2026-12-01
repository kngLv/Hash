package com.hash.database.store

import android.app.Application
import android.util.AtomicFile
import android.util.Log
import com.hash.database.AppDataBase
import com.hash.database.entity.CrashLogEntity
import com.hash.database.entity.CrashLogKind
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

object CrashLogStore {
    private const val TAG = "CrashLogStore"
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, error ->
            Log.e(TAG, "Unable to store crash log", error)
        },
    )
    private val importLock = Mutex()

    /** 记录已捕获的异常。调用时取时间戳，随后在后台写文件并尝试入库。 */
    fun recordException(application: Application, kind: CrashLogKind, exception: Throwable) {
        val timestamp = System.currentTimeMillis()
        scope.launch {
            writePending(
                application, timestamp, kind, exception.javaClass.name,
                exception.message.orEmpty(), exception.stackTraceToString(),
            )
            importFiles(application)
        }
    }

    /**
     * 记录 Bugly 崩溃回调传入的信息。回调返回后进程可能立即退出，因此先同步写文件，
     * 再调度后台导入。没来得及入库的文件会在下次数据库初始化时补写。
     */
    fun recordCrash(
        application: Application,
        kind: CrashLogKind,
        name: String,
        message: String,
        stack: String,
    ) {
        try {
            writePending(application, System.currentTimeMillis(), kind, name, message, stack)
            importPending(application)
        } catch (error: Exception) {
            Log.e(TAG, "Unable to save crash log", error)
        }
    }

    /** 在后台扫描并导入待处理文件。数据库初始化和崩溃文件落盘后都会调用。 */
    internal fun importPending(application: Application) {
        scope.launch { importFiles(application) }
    }

    /** 返回应用私有的待入库目录，该目录不参与系统备份。 */
    private fun directory(application: Application) =
        File(application.noBackupFilesDir, "pending_crash_logs")

    /**
     * 将单条记录原子写入 JSON 文件。UUID 文件名同时用作入库主键，
     * 字段长度限制用于控制单条日志的大小。
     */
    private fun writePending(
        application: Application,
        timestamp: Long,
        kind: CrashLogKind,
        name: String,
        message: String,
        stack: String,
    ) {
        val directory = directory(application)
        val file = AtomicFile(File(directory, "${UUID.randomUUID()}.json"))
        val data = JSONObject()
            .put("timestamp", timestamp)
            .put("kind", kind.name)
            .put("name", name.take(512))
            .put("message", message.take(2048))
            .put("stack", if (stack.length > 128_000) stack.take(128_000) + "\n…" else stack)
            .toString()
            .toByteArray(Charsets.UTF_8)
        val output = file.startWrite()
        try {
            output.write(data)
            file.finishWrite(output)
        } catch (error: IOException) {
            file.failWrite(output)
            throw error
        }
    }

    /**
     * 串行导入已写完整的 JSON 文件，避免多个后台任务同时处理同一文件。
     * Room 写入成功后才删除文件。若进程在入库后、删除前退出，重试时会按主键忽略重复记录。
     * 读取失败的文件会保留并跳过，入库失败的文件会留待下一次导入。
     */
    private suspend fun importFiles(application: Application) = importLock.withLock {
        val files = directory(application).listFiles { file -> file.extension == "json" }.orEmpty()
        for (file in files) {
            val log = try {
                val data = JSONObject(file.readText())
                CrashLogEntity(
                    id = file.nameWithoutExtension,
                    timestamp = data.getLong("timestamp"),
                    kind = CrashLogKind.valueOf(data.getString("kind")),
                    name = data.getString("name"),
                    message = data.getString("message"),
                    stackTrace = data.getString("stack"),
                )
            } catch (error: Exception) {
                Log.w(TAG, "Unable to read pending crash log", error)
                continue
            }
            AppDataBase.db.crashLogDao().insert(log)
            file.delete()
        }
    }
}
