package com.hash.common.base.activity

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import androidx.core.widget.addTextChangedListener
import androidx.core.view.WindowCompat
import com.hash.common.R
import com.hash.common.base.viewmodel.BaseViewModel
import com.hash.common.ui.loading.LoadingController
import com.hash.common.ui.loading.observeLoading

/**
 * @name BaseAppActivity
 * @package com.hash.common.base.activity
 * @author 345 QQ:1831712732
 * @time 2024/11/26 22:56
 * @description
 */
abstract class BaseAppActivity : BaseActivity() {

    private val loadingController = lazy { LoadingController(this, lifecycle) }

    /** 返回使用默认 Loading 的 ViewModel。 */
    protected open fun loadingViewModel(): BaseViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadingViewModel()?.let { viewModel ->
            observeLoading(viewModel) { cancelable ->
                if (cancelable == null) dismissLoading() else showLoading(cancelable)
            }
        }
    }

    /**
     * 显示当前 Activity 唯一持有的 Loading Dialog。
     *
     * [cancelable] 为 true 时，用户可以关闭弹窗，当前请求继续执行。
     */
    fun showLoading(cancelable: Boolean) {
        if (!isFinishing && !isDestroyed) loadingController.value.show(cancelable)
    }

    /**
     * 隐藏加载对话框
     */
    fun dismissLoading() {
        if (loadingController.isInitialized()) loadingController.value.dismiss()
    }

    override fun initLayout() {
        super.initLayout()
        configureSystemBarIcons()
        setBack()
    }

    private fun setBack() {
        findViewById<View>(R.id.back)?.setOnClickListener {
            finish()
        }
    }

    private fun configureSystemBarIcons() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = useDarkStatusBarIcons()
            isAppearanceLightNavigationBars = useDarkNavigationBarIcons()
        }
    }

    /**
     * 状态栏和导航栏图标是否统一使用深色，默认随应用深色模式自动切换。
     *
     * 若两个系统栏需要不同图标颜色，分别覆写 [useDarkStatusBarIcons] 和
     * [useDarkNavigationBarIcons]。
     */
    open fun useDarkSystemBarIcons(): Boolean =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK !=
            Configuration.UI_MODE_NIGHT_YES

    /** 状态栏图标是否使用深色。 */
    open fun useDarkStatusBarIcons(): Boolean = useDarkSystemBarIcons()

    /** 导航栏图标是否使用深色。 */
    open fun useDarkNavigationBarIcons(): Boolean = useDarkSystemBarIcons()

    override fun onDestroy() {
        super.onDestroy()
        getContentView()?.run {
            traverse(this)
        }
    }

    private fun traverse(root: ViewGroup) {
        val childCount = root.childCount
        for (i in 0 until childCount) {
            val child = root.getChildAt(i)
            if (child is ViewGroup) {
                child.background = null
                traverse(child)
            } else {
                EditText(this).addTextChangedListener { }
                child.background = null
                when {
                    child is ImageView -> child.setImageDrawable(null)
                }
            }
        }
    }

    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        super.startActivityForResult(intent, requestCode, options)
        overridePendingTransition(R.anim.right_in_activity, R.anim.right_out_activity)
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.left_in_activity, R.anim.left_out_activity)
    }

}
