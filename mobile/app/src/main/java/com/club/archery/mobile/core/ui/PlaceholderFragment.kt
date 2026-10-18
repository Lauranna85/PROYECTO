package com.club.archery.mobile.core.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import com.club.archery.mobile.databinding.FragmentFeaturePlaceholderBinding

abstract class PlaceholderFragment : Fragment() {

    private var _binding: FragmentFeaturePlaceholderBinding? = null
    protected val binding: FragmentFeaturePlaceholderBinding
        get() = checkNotNull(_binding)

    abstract val content: LiveData<PlaceholderContent>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFeaturePlaceholderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        content.observe(viewLifecycleOwner) { placeholder ->
            binding.placeholderTitle.setText(placeholder.titleResId)
            binding.placeholderSummary.setText(placeholder.summaryResId)
            binding.placeholderPrimaryChip.setText(placeholder.primaryLabelResId)
            binding.placeholderSecondaryChip.setText(placeholder.secondaryLabelResId)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
