package com.example.mimeproductivity.ui.finance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.formatRupiah
import com.example.mimeproductivity.databinding.ItemTransactionBinding
import com.example.mimeproductivity.model.Transaction
import com.example.mimeproductivity.model.TransactionType

class TransactionAdapter : ListAdapter<Transaction, TransactionAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: Transaction) = with(binding) {
            val color = root.context.getColor(
                if (transaction.isIncome) R.color.secondary else R.color.primary
            )
            textTitle.text = transaction.title
            val time = formatTransactionTime(root.context, transaction.dateTime)
            textTime.text = if (transaction.category.isEmpty()) time else {
                root.context.getString(
                    R.string.transaction_time_category, time, transaction.category
                )
            }
            textAmount.text = formatRupiah(transaction.signedAmount, showPlus = true)
            textAmount.setTextColor(color)
            textMethod.text = transaction.method
            textNote.text = transaction.note
            textNote.isVisible = transaction.note.isNotEmpty()
            iconType.setImageResource(
                when (transaction.type) {
                    TransactionType.SALE -> R.drawable.ic_bag
                    TransactionType.PURCHASE -> R.drawable.ic_truck
                    TransactionType.CATERING -> R.drawable.ic_restaurant
                }
            )
            iconType.setBackgroundResource(
                if (transaction.isIncome) R.drawable.bg_tile_income else R.drawable.bg_tile_expense
            )
            iconType.setColorFilter(color)
        }
    }

    private object Diff : DiffUtil.ItemCallback<Transaction>() {
        override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction) =
            oldItem == newItem
    }
}
