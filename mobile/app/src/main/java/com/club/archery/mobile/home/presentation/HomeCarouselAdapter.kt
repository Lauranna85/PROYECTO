package com.club.archery.mobile.home.presentation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.club.archery.mobile.databinding.ItemHomeCarouselSlideBinding

class HomeCarouselAdapter :
    ListAdapter<HomeCarouselSlideModel, HomeCarouselAdapter.HomeCarouselViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HomeCarouselViewHolder {
        val binding = ItemHomeCarouselSlideBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HomeCarouselViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HomeCarouselViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class HomeCarouselViewHolder(
        private val binding: ItemHomeCarouselSlideBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HomeCarouselSlideModel) {
            binding.slideImage.setImageResource(item.imageResId)
            binding.slideIllustration.setImageResource(item.illustrationResId)
            binding.slideIcon.setImageResource(item.iconResId)
            binding.slideTitle.setText(item.titleResId)
            binding.slideTagPrimary.setText(item.primaryTagResId)
            binding.slideTagSecondary.setText(item.secondaryTagResId)
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<HomeCarouselSlideModel>() {
        override fun areItemsTheSame(
            oldItem: HomeCarouselSlideModel,
            newItem: HomeCarouselSlideModel
        ): Boolean = oldItem.titleResId == newItem.titleResId

        override fun areContentsTheSame(
            oldItem: HomeCarouselSlideModel,
            newItem: HomeCarouselSlideModel
        ): Boolean = oldItem == newItem
    }
}
