package com.example.mimeproductivity.ui.stock

import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ItemProductBinding
import com.example.mimeproductivity.model.Product

class ProductAdapter : ListAdapter<Product, ProductAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemProductBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) = with(binding) {
            val context = root.context
            val low = product.isLowStock
            textName.text = product.name
            textCategory.text = product.label
            textUnit.text = product.unit
            // The design swaps the unit tag for a "Low" tag on low-stock items.
            textUnit.isVisible = !low
            textLow.isVisible = low
            textPrice.text = product.price
            textCost.text = context.getString(R.string.stock_cost, product.cost)
            stripeLow.isInvisible = !low
            val amount = context.getString(
                if (low) R.string.stock_amount_low else R.string.stock_amount, product.stock
            )
            // Shrinks the leading dot or warning sign.
            textStock.text = SpannableString(amount).apply {
                setSpan(RelativeSizeSpan(SIGN_SCALE), 0, 1, 0)
            }
            textStock.contentDescription =
                if (low) context.getString(R.string.stock_low_description, product.stock) else null
            textStock.setBackgroundResource(
                if (low) R.drawable.bg_badge_low else R.drawable.bg_badge_ok
            )
            textStock.setTextColor(context.getColor(if (low) R.color.error else R.color.secondary))
        }
    }

    private companion object {
        const val SIGN_SCALE = 0.75f
    }

    private object Diff : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product) =
            oldItem.name == newItem.name

        override fun areContentsTheSame(oldItem: Product, newItem: Product) = oldItem == newItem
    }
}
