package com.example.mimeproductivity.ui.guide

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mimeproductivity.R
import com.example.mimeproductivity.databinding.ItemGuideModuleBinding
import com.example.mimeproductivity.model.GuideCategory
import com.example.mimeproductivity.model.GuideModule
import com.example.mimeproductivity.model.GuideNote

class GuideModuleAdapter : ListAdapter<GuideModule, GuideModuleAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemGuideModuleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemGuideModuleBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(module: GuideModule) = with(binding) {
            val context = root.context
            textTitle.text = module.title
            textInfo.text = module.info
            val (name, tag, color) = when (module.category) {
                GuideCategory.LEGAL -> Triple(
                    R.string.guide_legal, R.drawable.bg_tag_primary, R.color.primary
                )
                GuideCategory.MARKETING -> Triple(
                    R.string.guide_marketing, R.drawable.bg_tag_tertiary, R.color.tertiary
                )
                GuideCategory.FINANCE -> Triple(
                    R.string.guide_finance, R.drawable.bg_tag_secondary,
                    R.color.on_secondary_container
                )
            }
            textCategory.setText(name)
            textCategory.setBackgroundResource(tag)
            textCategory.setTextColor(context.getColor(color))

            val started = module.progress > 0
            textStatus.text =
                if (started) context.getString(R.string.guide_progress_module, module.progress)
                else context.getString(R.string.guide_not_started)
            textStatus.setBackgroundResource(if (started) 0 else R.drawable.bg_tag_surface)
            textStatus.setTextColor(
                context.getColor(if (started) R.color.primary else R.color.on_surface_variant)
            )

            textNote.text = module.noteText
            textNote.setCompoundDrawablesRelativeWithIntrinsicBounds(
                when (module.note) {
                    GuideNote.OFFICIAL -> R.drawable.ic_official
                    GuideNote.RATING -> R.drawable.ic_star
                    GuideNote.RECOMMENDED -> R.drawable.ic_bookmark
                }, 0, 0, 0
            )
            textNote.compoundDrawableTintList = ColorStateList.valueOf(
                context.getColor(
                    if (module.note == GuideNote.OFFICIAL) R.color.secondary else R.color.primary
                )
            )

            buttonOpen.setText(if (started) R.string.guide_continue else R.string.guide_start)
            buttonOpen.setIconResource(
                if (started) R.drawable.ic_play else R.drawable.ic_arrow_next
            )
            val content = ColorStateList.valueOf(
                context.getColor(if (started) R.color.on_primary else R.color.on_surface)
            )
            buttonOpen.setTextColor(content)
            buttonOpen.iconTint = content
            buttonOpen.backgroundTintList = ColorStateList.valueOf(
                context.getColor(if (started) R.color.primary else R.color.surface_container)
            )
            // TODO: open the module.
        }
    }

    private object Diff : DiffUtil.ItemCallback<GuideModule>() {
        override fun areItemsTheSame(oldItem: GuideModule, newItem: GuideModule) =
            oldItem.title == newItem.title

        override fun areContentsTheSame(oldItem: GuideModule, newItem: GuideModule) =
            oldItem == newItem
    }
}
