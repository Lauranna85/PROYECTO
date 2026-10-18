package com.club.archery.mobile.home.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.FragmentDashboardBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding: FragmentDashboardBinding
        get() = checkNotNull(_binding)

    private val viewModel: HomeViewModel by viewModels { HomeViewModelFactory() }
    private lateinit var carouselAdapter: HomeCarouselAdapter
    private val pagerSnapHelper = PagerSnapHelper()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupList()
        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupList() {
        carouselAdapter = HomeCarouselAdapter()

        binding.carouselList.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = carouselAdapter
            setHasFixedSize(true)
        }

        pagerSnapHelper.attachToRecyclerView(binding.carouselList)
        binding.carouselList.addOnScrollListener(object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: androidx.recyclerview.widget.RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                if (newState == androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_IDLE) {
                    syncIndicatorWithSnapPosition()
                }
            }
        })
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            carouselAdapter.submitList(state.slides)
            renderIndicators(state.slides.size)
            binding.carouselList.post { syncIndicatorWithSnapPosition() }
        }
    }

    private fun renderIndicators(count: Int) {
        binding.carouselIndicator.removeAllViews()
        binding.carouselProgressLabel.text = if (count > 0) {
            getString(R.string.home_carousel_progress, 1, count)
        } else {
            ""
        }
        repeat(count) { index ->
            val indicator = View(requireContext()).apply {
                layoutParams = ViewGroup.MarginLayoutParams(
                    if (index == 0) dpToPx(24) else dpToPx(8),
                    dpToPx(8)
                ).apply {
                    marginEnd = if (index == count - 1) 0 else dpToPx(8)
                }
                background = AppCompatResources.getDrawable(
                    requireContext(),
                    R.drawable.bg_home_indicator_active
                )
                alpha = if (index == 0) 1f else 0.35f
            }
            binding.carouselIndicator.addView(indicator)
        }
    }

    private fun syncIndicatorWithSnapPosition() {
        val layoutManager = binding.carouselList.layoutManager as? LinearLayoutManager ?: return
        val snapView = pagerSnapHelper.findSnapView(layoutManager) ?: return
        val position = layoutManager.getPosition(snapView)
        binding.carouselProgressLabel.text = getString(
            R.string.home_carousel_progress,
            position + 1,
            binding.carouselIndicator.childCount
        )
        for (index in 0 until binding.carouselIndicator.childCount) {
            val child = binding.carouselIndicator.getChildAt(index)
            val layoutParams = child.layoutParams
            layoutParams.width = if (index == position) dpToPx(24) else dpToPx(8)
            child.layoutParams = layoutParams
            child.alpha = if (index == position) 1f else 0.35f
        }
    }

    private fun dpToPx(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        fun newInstance() = HomeFragment()
    }
}
