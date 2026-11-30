package com.hash.mine.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hash.common.shared.session.LoginSession
import com.hash.mine.data.repository.UserInfoRepository

class MineViewModel(
    private val userInfoRepository: UserInfoRepository = UserInfoRepository.instance
) : ViewModel() {

    val tabList = arrayListOf("笔记", "评论", "收藏", "赞过")

    val userInfoFlow = userInfoRepository.userInfoFlow

    val loginState = LoginSession.loginStateFlow


    suspend fun refreshUserInfo() {
        userInfoRepository.refreshUserInfo(viewModelScope)
    }
}
