package com.hash.mine.data.repository

import com.hash.net.launch.request
import com.hash.common.shared.model.UserInfoBean
import com.hash.common.shared.session.LoginSession
import com.hash.common.shared.session.LoginState
import com.hash.common.shared.storage.UserSessionStore
import com.hash.mine.data.api.mineApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * UserInfoRepository ：使用 `mineApi` 和 `UserSessionStore`。
 * */
class UserInfoRepository {

    companion object {
        val instance by lazy { UserInfoRepository() }
    }

    private val _userInfo = MutableStateFlow(UserSessionStore.getUserInfoCached())
    val userInfoFlow = combine(LoginSession.loginStateFlow, _userInfo) { state, _ ->
        // 登录模块会先写入缓存，再发出已登录状态。
        if (state == LoginState.LOGGED) UserSessionStore.getUserInfoCached() else null
    }.distinctUntilChanged()
    private var refreshJob: Job? = null

    /**
     * 刷新UserInfo
     */
    suspend fun refreshUserInfo(coroutineScope: CoroutineScope) {
        if (LoginSession.loginStateFlow.value != LoginState.LOGGED) return
        val pendingRefresh = refreshJob?.takeIf { it.isActive }
        if (pendingRefresh != null) {
            pendingRefresh.join()
            return
        }
        val job = request { mineApi.userInfo() }
            .onBody { userInfo ->
                UserSessionStore.saveUserInfo(userInfo)
                _userInfo.value = userInfo
            }
            .enqueue(coroutineScope)
        refreshJob = job
        job.join()
    }

    fun logout() {
        refreshJob?.cancel()
        refreshJob = null
        UserSessionStore.cleanCookie()
        UserSessionStore.clearUserInfo()
        _userInfo.value = null
        LoginSession.refreshLoginState()
    }
}
