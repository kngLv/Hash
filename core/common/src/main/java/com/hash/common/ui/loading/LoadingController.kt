package com.hash.common.ui.loading

import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.hash.common.base.dialog.BaseDialog
import com.hash.common.base.dialog.LoadingDialog

/** 按页面生命周期管理 Loading 对话框。 */
internal class LoadingController(
    private val activity: Activity,
    private val lifecycle: Lifecycle,
) : DefaultLifecycleObserver {

    private val handler = Handler(Looper.getMainLooper())
    private var requested = false
    private var cancelable = false
    private var dialog: BaseDialog? = null
    private val showDialog = Runnable { display() }

    init {
        lifecycle.addObserver(this)
    }

    fun show(cancelable: Boolean) {
        if (lifecycle.currentState == Lifecycle.State.DESTROYED) return
        this.cancelable = cancelable
        dialog?.apply {
            setCancelable(cancelable)
            setCanceledOnTouchOutside(cancelable)
        }
        if (requested) return
        requested = true
        schedule()
    }

    fun dismiss() {
        requested = false
        hide()
    }

    override fun onResume(owner: LifecycleOwner) = schedule()

    override fun onPause(owner: LifecycleOwner) {
        // 已显示的弹窗随宿主窗口一起退到后台，恢复时继续使用。
        handler.removeCallbacks(showDialog)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        dismiss()
        lifecycle.removeObserver(this)
    }

    private fun schedule() {
        if (requested && dialog == null && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            handler.removeCallbacks(showDialog)
            handler.postDelayed(showDialog, 300L)
        }
    }

    private fun display() {
        if (!requested || dialog != null || activity.isFinishing || activity.isDestroyed ||
            !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) return

        val loading = LoadingDialog.Builder(activity).create()
        loading.setCancelable(cancelable)
        loading.setCanceledOnTouchOutside(cancelable)
        loading.addOnCancelListener(object : BaseDialog.OnCancelListener {
            override fun onCancel(dialog: BaseDialog?) {
                if (this@LoadingController.dialog === loading) dismiss()
            }
        })
        dialog = loading
        loading.show()
    }

    private fun hide() {
        handler.removeCallbacks(showDialog)
        dialog?.dismiss()
        dialog = null
    }
}
