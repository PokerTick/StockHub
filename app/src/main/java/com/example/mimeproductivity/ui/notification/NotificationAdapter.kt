package com.example.mimeproductivity.ui.notification

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ItemNotificationBinding
import com.example.mimeproductivity.model.StockAlert
import com.example.mimeproductivity.model.StockStatus

class NotificationAdapter : ListAdapter<StockAlert, NotificationAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(alert: StockAlert) = with(binding) {
            val context = root.context
            val product = alert.product
            val resources = context.resources
            when (alert) {
                is StockAlert.LowStock -> {
                    val out = product.status == StockStatus.OUT
                    textTitle.text = context.getString(
                        if (out) R.string.notification_out else R.string.notification_low,
                        product.name,
                    )
                    textMessage.text = if (out) {
                        context.getString(R.string.notification_out_message)
                    } else {
                        context.getString(
                            R.string.notification_low_message, product.stock, product.stockUnit
                        )
                    }
                }
                is StockAlert.Expiring -> {
                    val days = alert.daysLeft.toInt()
                    textTitle.text = context.getString(R.string.notification_expiry, product.name)
                    val status = when {
                        days < 0 -> context.getString(R.string.expiry_expired)
                        days == 0 -> context.getString(R.string.expiry_today)
                        else -> resources.getQuantityString(R.plurals.expiry_days, days, days)
                    }
                    textMessage.text = context.getString(
                        R.string.notification_expiry_message,
                        status, alert.batch.code, alert.batch.quantity, product.stockUnit,
                    )
                }
            }
            val urgent = alert.priority <= 1
            iconAlert.setImageResource(
                if (alert is StockAlert.Expiring) R.drawable.ic_calendar
                else R.drawable.ic_notification
            )
            iconAlert.imageTintList = ColorStateList.valueOf(
                context.getColor(if (urgent) R.color.error else R.color.primary)
            )
        }
    }

    private object Diff : DiffUtil.ItemCallback<StockAlert>() {
        override fun areItemsTheSame(oldItem: StockAlert, newItem: StockAlert) =
            oldItem.product.id == newItem.product.id &&
                (oldItem as? StockAlert.Expiring)?.batch?.id ==
                (newItem as? StockAlert.Expiring)?.batch?.id

        override fun areContentsTheSame(oldItem: StockAlert, newItem: StockAlert) =
            oldItem == newItem
    }
}
