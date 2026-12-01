package com.hash.mine.setting

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.alibaba.android.arouter.facade.annotation.Route
import com.alibaba.android.arouter.launcher.ARouter
import com.hash.common.base.activity.BaseBindingActivity
import com.hash.common.base.dialog.BaseDialog
import com.hash.common.ui.insets.applyScrollContentInsets
import com.hash.common.ui.insets.applyTopBarInsets
import com.hash.mine.R
import com.hash.mine.data.repository.UserInfoRepository
import com.hash.mine.databinding.ActivityMineSettingsBinding
import com.hash.mine.databinding.DialogMineLogoutBinding
import com.hash.router.RouterActivityPath
import kotlinx.coroutines.launch

@Route(path = RouterActivityPath.Mine.SETTINGS)
class SettingsActivity : BaseBindingActivity<ActivityMineSettingsBinding>() {

    private val userInfoRepository = UserInfoRepository.instance

    override fun layoutId(): Int = R.layout.activity_mine_settings

    override fun initView() {
        binding.toolbar.applyTopBarInsets(binding.root)
        binding.content.applyScrollContentInsets()
    }

    override fun listener() {
        binding.crashLogs.setOnClickListener {
            ARouter.getInstance().build(RouterActivityPath.Mine.CRASH_LOGS).navigation(this)
        }
        binding.login.setOnClickListener {
            ARouter.getInstance().build(RouterActivityPath.Login.LOGIN).navigation(this)
        }
        binding.logout.setOnClickListener {
            LogoutDialogBuilder(this, userInfoRepository::logout).show()
        }
    }

    override fun observer() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                userInfoRepository.userInfoFlow.collect { account ->
                    val user = account?.userInfo
                    binding.accountName.text = user?.nickname?.ifBlank { user.username }
                        ?: getString(R.string.mine_settings_signed_out)
                    binding.accountStatus.isVisible = user != null
                    binding.login.isVisible = user == null
                    binding.logout.isVisible = user != null
                }
            }
        }
    }

    private class LogoutDialogBuilder(context: Context, onConfirm: () -> Unit) :
        BaseDialog.Builder<LogoutDialogBuilder>(context) {

        init {
            val binding = DialogMineLogoutBinding.inflate(LayoutInflater.from(context))
            binding.root.applyScrollContentInsets()
            setContentView(binding.root)
            setWidth(ViewGroup.LayoutParams.MATCH_PARENT)
            setGravity(Gravity.BOTTOM)
            binding.cancelLogout.setOnClickListener { dismiss() }
            binding.confirmLogout.setOnClickListener {
                dismiss()
                onConfirm()
            }
        }
    }
}
