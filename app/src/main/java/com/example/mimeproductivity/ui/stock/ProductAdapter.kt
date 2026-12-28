package com.example.mimeproductivity.ui.stock

import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mimeproductivity.R
import com.example.mimeproductivity.core.util.formatRupiah
import com.example.mimeproductivity.databinding.ItemProductBinding
import com.example.mimeproductivity.model.StockStatus
import com.example.mimeproductivity.ui.common.showPhoto
import com.example.mimeproductivity.ui.common.showPhotoPlaceholder

class ProductAdapter(
    private val onOpen: (StockItem) -> Unit,
    private val onMore: (View, StockItem) -> Unit,
) : ListAdapter<StockItem, ProductAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        onOpen,
        onMore,
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(
        private val binding: ItemProductBinding,
        private val onOpen: (StockItem) -> Unit,
        private val onMore: (View, StockItem) -> Unit,
    ) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: StockItem) = with(binding) {
            val product = item.product
            val context = root.context
            root.setOnClickListener { onOpen(item) }
            // Editing and deleting the catalogue is the owner's job (PRD Feature J).
            buttonMore.isVisible = item.showCost
            buttonMore.setOnClickListener { onMore(it, item) }
            textExpiry.showExpiryTag(item.nearestBatch)
            val low = product.isLowStock
            val out = product.status == StockStatus.OUT
            textName.text = product.name
            textCategory.text = product.label
            textUnit.text = product.unit
            // The design swaps the unit tag for a "Low" tag on low-stock items.
            textUnit.isVisible = !low
            textLow.isVisible = low
            textLow.setText(if (out) R.string.stock_out_tag else R.string.stock_low_tag)
            // Fading the picture marks an empty shelf without lowering the text contrast.
            if (!imageProduct.showPhoto(product.photoUri)) {
                imageProduct.showPhotoPlaceholder(R.drawable.ic_stock)
            }
            imageProduct.alpha = if (out) OUT_IMAGE_ALPHA else 1f
            textPrice.text = formatRupiah(product.price)
            textCost.text = context.getString(R.string.stock_cost, formatRupiah(product.cost))
            // Purchase price reveals the margin, which staff accounts must not see.
            textCost.isVisible = item.showCost
            stripeLow.isInvisible = !low
            val quantity = context.getString(
                R.string.stock_quantity, product.stock, product.stockUnit
            )
            val amount = when {
                out -> context.getString(R.string.stock_out_badge)
                low -> context.getString(R.string.stock_amount_low, quantity)
                else -> context.getString(R.string.stock_amount, quantity)
            }
            textStock.text = SpannableString(amount).apply {
                setSpan(RelativeSizeSpan(SIGN_SCALE), 0, 1, 0)
            }
            textStock.contentDescription = when {
                out -> context.getString(R.string.stock_out_description)
                low -> context.getString(R.string.stock_low_description, quantity)
                else -> null
            }
            // Out of stock gets the solid red badge so it stands apart from "running low".
            textStock.setBackgroundResource(
                when {
                    out -> R.drawable.bg_badge_error
                    low -> R.drawable.bg_badge_low
                    else -> R.drawable.bg_badge_ok
                }
            )
            textStock.setTextColor(
                context.getColor(
                    when {
                        out -> R.color.on_error
                        low -> R.color.error
                        else -> R.color.secondary
                    }
                )
            )
        }
    }

    private companion object {
        const val SIGN_SCALE = 0.75f
        const val OUT_IMAGE_ALPHA = 0.5f
    }

    private object Diff : DiffUtil.ItemCallback<StockItem>() {
        override fun areItemsTheSame(oldItem: StockItem, newItem: StockItem) =
            oldItem.product.id == newItem.product.id

        override fun areContentsTheSame(oldItem: StockItem, newItem: StockItem) =
            oldItem == newItem
    }
}
