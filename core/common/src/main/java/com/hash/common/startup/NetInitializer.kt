package com.hash.common.startup

import android.app.Application
import android.content.Context
import androidx.startup.Initializer
import com.hash.common.ext.showToast
import com.hash.common.net.NetConstants
import com.hash.common.net.interceptor.WanCookieInterceptor
import com.hash.common.shared.storage.UserSessionStore
import com.hash.common.BuildConfig
import com.hash.database.entity.CrashLogKind
import com.hash.database.store.CrashLogStore
import com.hash.net.LvHttp
import com.hash.net.error.CodeException
import com.hash.net.error.ErrorKey
import com.hash.net.error.ErrorValue

/**
 * @name NInitializer
 * @package com.hash.net
 * @author 345 QQ:1831712732
 * @time 2024/12/19 23:13
 * @description
 */
class NetInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        val application = context.applicationContext as Application
        LvHttp.Builder(application)
            .setBaseUrl(NetConstants.BASE_URL)
            //是否开启缓存
            .isCache(false)
            .setCode(0,1)
            //是否打印 log
            .isLog(BuildConfig.DEBUG)
            .addInterceptor(WanCookieInterceptor())
            //对 Code 异常的处理，可自定义,参考 ResponseData 类
            .setErrorDispose(ErrorKey.ErrorCode, ErrorValue {
                (it as? CodeException)?.run {
                    if (code == -1001) {
                        UserSessionStore.clearUserInfo()
                    }
                    "${it.code}：${it.message}".showToast()
                }
            })
            .setErrorDispose(ErrorKey.AllException, ErrorValue {
                CrashLogStore.recordException(application, CrashLogKind.NETWORK_EXCEPTION, it)
                it.printStackTrace()
                "NET:${it.message}".showToast()
            })
            .build()
    }

    override fun dependencies(): MutableList<Class<out Initializer<*>>> {
        return mutableListOf()
    }
}
