package com.hash.mine.setting

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.alibaba.android.arouter.facade.annotation.Route
import com.hash.common.base.activity.BaseBindingActivity
import com.hash.common.ui.insets.applyScrollContentInsets
import com.hash.common.ui.insets.applyTopBarInsets
import com.hash.database.AppDataBase
import com.hash.database.entity.CrashLogKind
import com.hash.database.entity.CrashLogSummary
import com.hash.mine.R
import com.hash.mine.databinding.ActivityMineCrashLogsBinding
import com.hash.mine.databinding.ItemMineCrashLogBinding
import com.hash.router.RouterActivityPath
import kotlinx.coroutines.launch

@Route(path = RouterActivityPath.Mine.CRASH_LOGS)
class CrashLogsActivity : BaseBindingActivity<ActivityMineCrashLogsBinding>() {
    private val dao by lazy { AppDataBase.db.crashLogDao() }
    private val adapter = CrashLogAdapter(::showDetails)

    override fun layoutId(): Int = R.layout.activity_mine_crash_logs

    override fun initView() {
        binding.toolbar.applyTopBarInsets(binding.root)
        binding.logs.applyScrollContentInsets()
        binding.logs.layoutManager = LinearLayoutManager(this)
        binding.logs.adapter = adapter
    }

    override fun observer() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeAll().collect { logs ->
                    adapter.submitList(logs)
                    binding.empty.isVisible = logs.isEmpty()
                }
            }
        }
    }

    private fun showDetails(log: CrashLogSummary) {
        lifecycleScope.launch {
            val stack = dao.getStackTrace(log.id)
            val details = listOfNotNull(
                log.message.takeIf { it.isNotBlank() },
                stack?.takeIf { it.isNotBlank() } ?: getString(R.string.mine_crash_logs_no_stack),
            ).joinToString("\n\n")
            AlertDialog.Builder(this@CrashLogsActivity)
                .setTitle(log.name.ifBlank { getString(log.kind.label()) })
                .setMessage(details)
                .setPositiveButton(android.R.string.ok, null)
                .show()
                .findViewById<TextView>(android.R.id.message)?.setTextIsSelectable(true)
        }
    }
}

private class CrashLogAdapter(private val openDetails: (CrashLogSummary) -> Unit) :
    ListAdapter<CrashLogSummary, CrashLogAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemMineCrashLogBinding.inflate(LayoutInflater.from(parent.context), parent, false),
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemMineCrashLogBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(log: CrashLogSummary) = with(binding) {
            val context = root.context
            val kind = context.getString(log.kind.label())
            val time = DateUtils.formatDateTime(
                context, log.timestamp,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME,
            )
            name.text = log.name.ifBlank { kind }
            message.text = log.message
            message.isVisible = log.message.isNotBlank()
            metadata.text = context.getString(R.string.mine_crash_logs_metadata, kind, time)
            root.setOnClickListener { openDetails(log) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CrashLogSummary>() {
        override fun areItemsTheSame(oldItem: CrashLogSummary, newItem: CrashLogSummary) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: CrashLogSummary, newItem: CrashLogSummary) =
            oldItem == newItem
    }
}

@StringRes
private fun CrashLogKind.label(): Int = when (this) {
    CrashLogKind.JAVA_CRASH -> R.string.mine_crash_java
    CrashLogKind.NATIVE_CRASH -> R.string.mine_crash_native
    CrashLogKind.ANR -> R.string.mine_crash_anr
    CrashLogKind.OTHER_CRASH -> R.string.mine_crash_other
    CrashLogKind.CAUGHT_EXCEPTION -> R.string.mine_crash_caught
    CrashLogKind.NETWORK_EXCEPTION -> R.string.mine_crash_network
}
