package com.blueskybone.arkscreen.ui.recruit

import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.core.content.FileProvider
import com.blueskybone.arkscreen.platform.recruit.ocr.exportRecruitSteps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.blueskybone.arkscreen.R
import com.blueskybone.arkscreen.platform.recruit.ocr.RecruitStep
import com.blueskybone.arkscreen.platform.recruit.ocr.RecruitTrace
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

class RecruitLogActivity : AppCompatActivity() {
    private var exporting = false

    private fun dp(value: Int) = (resources.displayMetrics.density * value).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val toolbar = MaterialToolbar(this).apply {
            setTitle(R.string.recruit_log)
            setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
            setNavigationOnClickListener { finish() }
        }
        val export = toolbar.menu.add("一键导出").apply {
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            isEnabled = false
            setOnMenuItemClickListener { shareSnapshot(this); true }
        }
        layout.addView(toolbar)
        val empty = TextView(this).apply {
            text = "暂无公招记录"
            gravity = android.view.Gravity.CENTER
        }
        val rows = StepsAdapter()
        val list = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@RecruitLogActivity)
            adapter = rows
        }
        layout.addView(empty, -1, dp(96))
        layout.addView(list, -1, -1)
        setContentView(layout)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RecruitTrace.steps.collect { steps ->
                    export.isEnabled = steps.isNotEmpty() && !exporting
                    empty.visibility = if (steps.isEmpty()) View.VISIBLE else View.GONE
                    val atTop = !list.canScrollVertically(-1)
                    rows.submitList(steps.sortedByDescending { it.request }) {
                        if (atTop && rows.itemCount > 0) list.scrollToPosition(0)
                    }
                }
            }
        }
    }

    private fun shareSnapshot(button: MenuItem) {
        val snapshot = RecruitTrace.steps.value
        if (snapshot.isEmpty() || exporting) return
        exporting = true
        button.isEnabled = false
        lifecycleScope.launch {
            try {
                val file = withContext(Dispatchers.IO) { exportRecruitSteps(cacheDir, snapshot) }
                val uri = FileProvider.getUriForFile(this@RecruitLogActivity, "$packageName.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri(file.name, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "分享公招调试日志"))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                timber.log.Timber.w(error, "Recruit log export failed")
                Toast.makeText(this@RecruitLogActivity, "导出失败：${error.localizedMessage}", Toast.LENGTH_LONG).show()
            } finally {
                exporting = false
                button.isEnabled = RecruitTrace.steps.value.isNotEmpty()
            }
        }
    }

    private class Row(val layout: LinearLayout, val label: TextView, val image: ImageView) :
        RecyclerView.ViewHolder(layout)

    private inner class StepsAdapter : ListAdapter<RecruitStep, Row>(object : DiffUtil.ItemCallback<RecruitStep>() {
        override fun areItemsTheSame(oldItem: RecruitStep, newItem: RecruitStep) = oldItem === newItem
        override fun areContentsTheSame(oldItem: RecruitStep, newItem: RecruitStep) = oldItem == newItem
    }) {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Row {
            val layout = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(8), dp(16), dp(8))
                layoutParams = RecyclerView.LayoutParams(-1, -2)
            }
            val label = TextView(parent.context)
            val image = ImageView(parent.context)
            layout.addView(label)
            layout.addView(image, -1, dp(144))
            return Row(layout, label, image)
        }

        override fun onBindViewHolder(holder: Row, position: Int) {
            val step = getItem(position)
            val first = position == 0 || getItem(position - 1).request != step.request
            val prefix = if (first) "第 ${step.request} 次公招  ·  " else ""
            holder.label.text = "$prefix${step.time}  ${step.text}"
            holder.label.textSize = if (first) 16f else 14f
            holder.image.visibility = if (step.image == null) View.GONE else View.VISIBLE
            holder.image.load(step.image)
            holder.image.contentDescription = step.text
            holder.image.setOnClickListener {
                val full = ImageView(this@RecruitLogActivity).apply {
                    adjustViewBounds = true
                    load(step.image)
                }
                AlertDialog.Builder(this@RecruitLogActivity).setTitle(step.text)
                    .setView(full).setPositiveButton(android.R.string.ok, null).show()
            }
        }
    }
}
