package com.club.archery.mobile.features.profile.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.club.archery.mobile.ArcheryClubApplication
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.FragmentProfileBinding
import com.club.archery.mobile.features.auth.data.MemberProfile
import com.club.archery.mobile.features.auth.data.UpdateMemberProfileRequest
import com.club.archery.mobile.shared.catalog.MemberOptionItem
import com.club.archery.mobile.shared.catalog.MemberOptionCatalog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding: FragmentProfileBinding
        get() = checkNotNull(_binding)

    private val viewModel: ProfileViewModel by viewModels {
        ProfileViewModelFactory((requireActivity().application as ArcheryClubApplication).appContainer.authRepository)
    }

    private var boundProfile: MemberProfile? = null

    private val bowTypeOptions by lazy {
        resolveOptions(MemberOptionCatalog.bowTypes)
    }

    private val defaultBowCategoryLabel by lazy { getString(R.string.profile_option_not_reported) }

    private val competitionCategoryOptions by lazy {
        resolveOptions(MemberOptionCatalog.competitionCategories)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupOptionAdapters()
        setupInteractions()
        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupOptionAdapters() {
        binding.bowTypeInput.setAdapter(createAdapter(bowTypeOptions))
        binding.competitionCategoryInput.setAdapter(createAdapter(competitionCategoryOptions))
    }

    private fun createAdapter(options: List<ProfileOption>): ArrayAdapter<String> =
        ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, options.map { it.label })

    private fun resolveOptions(items: List<MemberOptionItem>): List<ProfileOption> =
        items.map { item ->
            ProfileOption(item.value.ifBlank { null }, getString(item.labelResId))
        }

    private fun setupInteractions() {
        binding.refreshButton.setOnClickListener {
            viewModel.loadProfile()
        }

        binding.emptyStateRefreshButton.setOnClickListener {
            viewModel.loadProfile()
        }

        binding.saveButton.setOnClickListener {
            submitProfile()
        }

        binding.logoutButton.setOnClickListener {
            viewModel.startLogout()
        }

        binding.firstNameInput.doAfterTextChanged {
            binding.firstNameLayout.error = null
        }
        binding.lastNameInput.doAfterTextChanged {
            binding.lastNameLayout.error = null
        }
        binding.phoneInput.doAfterTextChanged {
            binding.phoneLayout.error = null
        }
        binding.bowTypeInput.setOnItemClickListener { _, _, position, _ ->
            val bowType = bowTypeOptions[position].value
            val currentCategory = resolveSelectedValue(binding.bowCategoryInput.text?.toString().orEmpty(), resolveBowCategoryOptions(bowType))
            syncBowCategoryUi(bowType, currentCategory)
        }
        binding.bowCategoryInput.setOnItemClickListener { _, _, position, _ ->
            val bowType = resolveSelectedValue(binding.bowTypeInput.text?.toString().orEmpty(), bowTypeOptions)
            val options = resolveBowCategoryOptions(bowType)
            binding.bowCategoryInput.setText(options[position].label, false)
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            val isBusy = state.isLoading || state.isSaving || state.isLoggingOut
            binding.profileLoading.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.loadErrorMessage.apply {
                text = state.loadErrorMessage
                visibility = if (state.loadErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.saveErrorMessage.apply {
                text = state.saveErrorMessage
                visibility = if (state.saveErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.successMessage.apply {
                text = state.successMessage
                visibility = if (state.successMessage.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            binding.refreshButton.isEnabled = !isBusy
            binding.saveButton.isEnabled = !isBusy
            binding.logoutButton.isEnabled = !isBusy
            binding.emptyStateRefreshButton.isEnabled = !isBusy
            binding.saveButton.text = getString(
                if (state.isSaving) R.string.profile_save_loading_cta else R.string.profile_save_cta
            )
            binding.logoutButton.text = getString(
                if (state.isLoggingOut) R.string.profile_logout_loading_cta else R.string.profile_logout_cta
            )
            binding.editableCard.alpha = if (state.memberProfile == null) 0.6f else 1f
            setInputsEnabled(state.memberProfile != null && !isBusy)

            if (state.shouldClearLocalSession) {
                state.logoutWarningMessage?.let { message ->
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                }
                viewModel.finalizeLogoutLocally()
                return@observe
            }

            val memberProfile = state.memberProfile
            if (memberProfile != null) {
                binding.profileContent.visibility = View.VISIBLE
                binding.emptyState.visibility = View.GONE

                if (boundProfile != memberProfile) {
                    bindProfile(memberProfile)
                    boundProfile = memberProfile
                }
            } else {
                binding.profileContent.visibility = View.GONE
                binding.emptyState.visibility = View.VISIBLE
            }
        }
    }

    private fun submitProfile() {
        if (!validateForm()) {
            return
        }

        viewModel.saveProfile(
            UpdateMemberProfileRequest(
                firstName = binding.firstNameInput.text?.toString().orEmpty().trim(),
                lastName = binding.lastNameInput.text?.toString().orEmpty().trim(),
                phone = binding.phoneInput.text?.toString().orEmpty().trim(),
                bowType = resolveSelectedValue(binding.bowTypeInput.text?.toString().orEmpty(), bowTypeOptions),
                bowCategory = MemberOptionCatalog.normalizeBowCategory(
                    resolveSelectedValue(binding.bowTypeInput.text?.toString().orEmpty(), bowTypeOptions),
                    resolveSelectedValue(
                        binding.bowCategoryInput.text?.toString().orEmpty(),
                        resolveBowCategoryOptions(resolveSelectedValue(binding.bowTypeInput.text?.toString().orEmpty(), bowTypeOptions))
                    )
                ).ifBlank { null },
                competitionCategory = MemberOptionCatalog.normalizeCompetitionCategory(
                    resolveSelectedValue(
                        binding.competitionCategoryInput.text?.toString().orEmpty(),
                        competitionCategoryOptions
                    )
                )
            )
        )
    }

    private fun validateForm(): Boolean {
        var isValid = true

        if (binding.firstNameInput.text?.toString().orEmpty().trim().isBlank()) {
            binding.firstNameLayout.error = getString(R.string.profile_validation_required)
            isValid = false
        }

        if (binding.lastNameInput.text?.toString().orEmpty().trim().isBlank()) {
            binding.lastNameLayout.error = getString(R.string.profile_validation_required)
            isValid = false
        }

        if (binding.phoneInput.text?.toString().orEmpty().trim().isBlank()) {
            binding.phoneLayout.error = getString(R.string.profile_validation_required)
            isValid = false
        }

        return isValid
    }

    private fun bindProfile(profile: MemberProfile) {
        binding.firstNameInput.setText(profile.firstName)
        binding.lastNameInput.setText(profile.lastName)
        binding.phoneInput.setText(profile.phone.orEmpty())
        binding.bowTypeInput.setText(resolveLabel(profile.bowType, bowTypeOptions), false)
        syncBowCategoryUi(profile.bowType, profile.bowCategory)
        binding.competitionCategoryInput.setText(
            resolveLabel(MemberOptionCatalog.normalizeCompetitionCategory(profile.competitionCategory), competitionCategoryOptions),
            false
        )

        binding.readOnlyEmailValue.text = profile.email
        binding.readOnlyDniValue.text = formatText(profile.dni)
        binding.readOnlyBirthDateValue.text = formatDate(profile.birthDate)
        binding.readOnlyLicenseNumberValue.text = formatText(profile.licenseNumber)
        binding.readOnlyLicenseExpiryValue.text = formatDate(profile.licenseExpiryDate)
        binding.readOnlyAccountStatusValue.text = formatStatus(profile.accountStatus)
        binding.readOnlyMemberTypeValue.text = formatMemberType(profile.memberType)
        binding.readOnlyRolesValue.text = profile.roles.joinToString(separator = " · ") { formatRole(it) }
    }

    private fun setInputsEnabled(enabled: Boolean) {
        binding.firstNameInput.isEnabled = enabled
        binding.lastNameInput.isEnabled = enabled
        binding.phoneInput.isEnabled = enabled
        binding.bowTypeInput.isEnabled = enabled
        binding.bowCategoryInput.isEnabled = enabled
        binding.competitionCategoryInput.isEnabled = enabled
    }

    private fun resolveSelectedValue(label: String, options: List<ProfileOption>): String? =
        options.firstOrNull { it.label == label }?.value

    private fun resolveLabel(value: String?, options: List<ProfileOption>): String =
        options.firstOrNull { it.value == value }?.label ?: getString(R.string.profile_option_not_reported)

    private fun resolveBowCategoryOptions(bowType: String?): List<ProfileOption> =
        resolveOptions(MemberOptionCatalog.resolveBowCategories(bowType))

    private fun syncBowCategoryUi(bowType: String?, bowCategory: String?) {
        val options = resolveBowCategoryOptions(bowType)
        val normalizedBowCategory = MemberOptionCatalog.normalizeBowCategory(bowType, bowCategory).ifBlank { null }

        binding.bowCategoryLayout.visibility = if (MemberOptionCatalog.shouldShowBowCategoryChoice(bowType)) View.VISIBLE else View.GONE
        binding.bowCategoryInput.setAdapter(createAdapter(options))

        val label = if (MemberOptionCatalog.shouldShowBowCategoryChoice(bowType)) {
            resolveLabel(normalizedBowCategory, options)
        } else {
            defaultBowCategoryLabel
        }

        if (binding.bowCategoryInput.text?.toString() != label) {
            binding.bowCategoryInput.setText(label, false)
        }
    }

    private fun formatText(value: String?): String = value?.takeIf { it.isNotBlank() }
        ?: getString(R.string.profile_option_not_reported)

    private fun formatDate(value: String?): String {
        if (value.isNullOrBlank()) {
            return getString(R.string.profile_option_not_reported)
        }

        return runCatching {
            val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(Locale("es", "ES"))
            LocalDate.parse(value).format(formatter)
        }.getOrElse { value }
    }

    private fun formatStatus(value: String): String = when (value) {
        "ACTIVE" -> getString(R.string.profile_account_status_active)
        "PENDING_APPROVAL" -> getString(R.string.profile_account_status_pending_approval)
        "DISABLED" -> getString(R.string.profile_account_status_disabled)
        else -> formatFallbackEnum(value)
    }

    private fun formatMemberType(value: String): String = when (value) {
        "STUDENT" -> getString(R.string.profile_member_type_student)
        "MONITOR" -> getString(R.string.profile_member_type_monitor)
        else -> formatFallbackEnum(value)
    }

    private fun formatRole(value: String): String = when (value) {
        "ROLE_ADMIN" -> getString(R.string.profile_role_admin)
        "ROLE_MONITOR" -> getString(R.string.profile_role_monitor)
        "ROLE_STUDENT" -> getString(R.string.profile_role_student)
        else -> formatFallbackEnum(value.removePrefix("ROLE_"))
    }

    private fun formatFallbackEnum(value: String): String = value
        .lowercase(Locale.getDefault())
        .split('_')
        .joinToString(" ") { token -> token.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() } }

    companion object {
        fun newInstance() = ProfileFragment()
    }
}

private data class ProfileOption(
    val value: String?,
    val label: String
)
