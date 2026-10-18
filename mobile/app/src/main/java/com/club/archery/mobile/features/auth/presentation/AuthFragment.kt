package com.club.archery.mobile.features.auth.presentation

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.club.archery.mobile.ArcheryClubApplication
import com.club.archery.mobile.R
import com.club.archery.mobile.databinding.FragmentAuthBinding
import com.club.archery.mobile.features.auth.data.RegisterMemberRequest
import com.club.archery.mobile.shared.catalog.MemberOptionCatalog
import com.club.archery.mobile.shared.catalog.MemberOptionItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class AuthFragment : Fragment() {

    private var _binding: FragmentAuthBinding? = null
    private val binding: FragmentAuthBinding
        get() = checkNotNull(_binding)

    private val viewModel: AuthViewModel by viewModels {
        AuthViewModelFactory((requireActivity().application as ArcheryClubApplication).appContainer.authRepository)
    }

    private val memberTypeOptions by lazy {
        resolveOptions(MemberOptionCatalog.memberTypes)
    }

    private val bowTypeOptions by lazy {
        resolveOptions(MemberOptionCatalog.bowTypes)
    }

    private val defaultBowCategoryLabel by lazy { getString(R.string.auth_option_not_reported) }

    private val competitionCategoryOptions by lazy {
        resolveOptions(MemberOptionCatalog.competitionCategories)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAuthBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupOptionAdapters()
        setupInputs()
        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupInputs() {
        binding.emailInput.doAfterTextChanged { value ->
            viewModel.onEmailChanged(value?.toString().orEmpty())
        }

        binding.passwordInput.doAfterTextChanged { value ->
            viewModel.onPasswordChanged(value?.toString().orEmpty())
        }

        binding.loginButton.setOnClickListener {
            viewModel.submitLogin()
        }

        binding.openRegisterButton.setOnClickListener {
            viewModel.showRegister()
        }

        binding.backToLoginButton.setOnClickListener {
            viewModel.showLogin()
        }

        binding.registrationSuccessLoginButton.setOnClickListener {
            viewModel.showLogin()
        }

        binding.registerFirstNameInput.doAfterTextChanged {
            binding.registerFirstNameLayout.error = null
            viewModel.onRegistrationFirstNameChanged(it?.toString().orEmpty())
        }
        binding.registerLastNameInput.doAfterTextChanged {
            binding.registerLastNameLayout.error = null
            viewModel.onRegistrationLastNameChanged(it?.toString().orEmpty())
        }
        binding.registerEmailInput.doAfterTextChanged {
            binding.registerEmailLayout.error = null
            viewModel.onRegistrationEmailChanged(it?.toString().orEmpty())
        }
        binding.registerPasswordInput.doAfterTextChanged {
            binding.registerPasswordLayout.error = null
            viewModel.onRegistrationPasswordChanged(it?.toString().orEmpty())
        }
        binding.registerPhoneInput.doAfterTextChanged {
            binding.registerPhoneLayout.error = null
            viewModel.onRegistrationPhoneChanged(it?.toString().orEmpty())
        }
        binding.registerDniInput.doAfterTextChanged {
            binding.registerDniLayout.error = null
            viewModel.onRegistrationDniChanged(it?.toString().orEmpty())
        }
        binding.registerLicenseNumberInput.doAfterTextChanged {
            binding.registerLicenseNumberLayout.error = null
            viewModel.onRegistrationLicenseNumberChanged(it?.toString().orEmpty())
        }

        binding.registerBirthDateInput.setOnClickListener { openBirthDatePicker() }
        binding.registerBirthDateInput.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) openBirthDatePicker() }
        binding.registerLicenseExpiryDateInput.setOnClickListener { openLicenseExpiryDatePicker() }
        binding.registerLicenseExpiryDateInput.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) openLicenseExpiryDatePicker() }

        binding.registerMemberTypeInput.setOnItemClickListener { _, _, position, _ ->
            binding.registerMemberTypeLayout.error = null
            viewModel.onRegistrationMemberTypeChanged(memberTypeOptions[position].value)
        }
        binding.registerBowTypeInput.setOnItemClickListener { _, _, position, _ ->
            viewModel.onRegistrationBowTypeChanged(bowTypeOptions[position].value)
        }
        binding.registerBowCategoryInput.setOnItemClickListener { _, _, position, _ ->
            val form = viewModel.uiState.value?.registrationForm ?: return@setOnItemClickListener
            val options = resolveBowCategoryOptions(form.bowType)
            viewModel.onRegistrationBowCategoryChanged(options[position].value)
        }
        binding.registerCompetitionCategoryInput.setOnItemClickListener { _, _, position, _ ->
            viewModel.onRegistrationCompetitionCategoryChanged(
                MemberOptionCatalog.normalizeCompetitionCategory(competitionCategoryOptions[position].value) ?: ""
            )
        }

        binding.registerButton.setOnClickListener {
            submitRegistration()
        }
    }

    private fun setupOptionAdapters() {
        binding.registerMemberTypeInput.setAdapter(createAdapter(memberTypeOptions))
        binding.registerBowTypeInput.setAdapter(createAdapter(bowTypeOptions))
        binding.registerCompetitionCategoryInput.setAdapter(createAdapter(competitionCategoryOptions))
    }

    private fun createAdapter(options: List<AuthOption>): ArrayAdapter<String> =
        ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, options.map { it.label })

    private fun resolveOptions(items: List<MemberOptionItem>): List<AuthOption> =
        items.map { AuthOption(value = it.value, label = getString(it.labelResId)) }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            if (binding.emailInput.text?.toString() != state.email) {
                binding.emailInput.setText(state.email)
                binding.emailInput.setSelection(state.email.length)
            }

            if (binding.passwordInput.text?.toString() != state.password) {
                binding.passwordInput.setText(state.password)
                binding.passwordInput.setSelection(state.password.length)
            }

            binding.loginButton.isEnabled = !state.isSubmitting
            binding.loginProgress.visibility = if (state.isSubmitting) View.VISIBLE else View.GONE
            binding.errorMessage.text = state.errorMessage
            binding.errorMessage.visibility = if (state.errorMessage.isNullOrBlank()) View.GONE else View.VISIBLE

            binding.loginContainer.visibility = if (state.mode == AuthMode.LOGIN) View.VISIBLE else View.GONE
            binding.registerContainer.visibility = if (state.mode == AuthMode.REGISTER) View.VISIBLE else View.GONE

            bindRegistrationState(state)
        }
    }

    private fun bindRegistrationState(state: AuthUiState) {
        val form = state.registrationForm

        if (binding.registerFirstNameInput.text?.toString() != form.firstName) {
            binding.registerFirstNameInput.setText(form.firstName)
            binding.registerFirstNameInput.setSelection(form.firstName.length)
        }
        if (binding.registerLastNameInput.text?.toString() != form.lastName) {
            binding.registerLastNameInput.setText(form.lastName)
            binding.registerLastNameInput.setSelection(form.lastName.length)
        }
        if (binding.registerEmailInput.text?.toString() != form.email) {
            binding.registerEmailInput.setText(form.email)
            binding.registerEmailInput.setSelection(form.email.length)
        }
        if (binding.registerPasswordInput.text?.toString() != form.password) {
            binding.registerPasswordInput.setText(form.password)
            binding.registerPasswordInput.setSelection(form.password.length)
        }
        if (binding.registerPhoneInput.text?.toString() != form.phone) {
            binding.registerPhoneInput.setText(form.phone)
            binding.registerPhoneInput.setSelection(form.phone.length)
        }
        if (binding.registerDniInput.text?.toString() != form.dni) {
            binding.registerDniInput.setText(form.dni)
            binding.registerDniInput.setSelection(form.dni.length)
        }
        if (binding.registerLicenseNumberInput.text?.toString() != form.licenseNumber) {
            binding.registerLicenseNumberInput.setText(form.licenseNumber)
            binding.registerLicenseNumberInput.setSelection(form.licenseNumber.length)
        }

        val birthDateLabel = formatDate(form.birthDate)
        if (binding.registerBirthDateInput.text?.toString() != birthDateLabel) {
            binding.registerBirthDateInput.setText(birthDateLabel)
        }

        val licenseExpiryDateLabel = formatDate(form.licenseExpiryDate)
        if (binding.registerLicenseExpiryDateInput.text?.toString() != licenseExpiryDateLabel) {
            binding.registerLicenseExpiryDateInput.setText(licenseExpiryDateLabel)
        }

        bindOptionValue(binding.registerMemberTypeInput.text?.toString().orEmpty(), form.memberType, memberTypeOptions) {
            binding.registerMemberTypeInput.setText(it, false)
        }
        bindOptionValue(binding.registerBowTypeInput.text?.toString().orEmpty(), form.bowType, bowTypeOptions) {
            binding.registerBowTypeInput.setText(it, false)
        }
        val bowCategoryOptions = resolveBowCategoryOptions(form.bowType)
        bindOptionValue(binding.registerBowCategoryInput.text?.toString().orEmpty(), form.bowCategory, bowCategoryOptions) {
            binding.registerBowCategoryInput.setText(it, false)
        }
        binding.registerBowCategoryInput.setAdapter(createAdapter(bowCategoryOptions))
        bindOptionValue(
            binding.registerCompetitionCategoryInput.text?.toString().orEmpty(),
            MemberOptionCatalog.normalizeCompetitionCategory(form.competitionCategory) ?: "",
            competitionCategoryOptions
        ) {
            binding.registerCompetitionCategoryInput.setText(it, false)
        }

        binding.registerCompetitionCategoryLayout.visibility = if (form.shouldShowCompetitionCategory) View.VISIBLE else View.GONE
        binding.registerBowCategoryLayout.visibility = if (form.shouldShowBowCategoryChoice) View.VISIBLE else View.GONE
        if (!form.shouldShowBowCategoryChoice && binding.registerBowCategoryInput.text?.toString() != defaultBowCategoryLabel) {
            binding.registerBowCategoryInput.setText(defaultBowCategoryLabel, false)
        }
        binding.registerErrorMessage.text = state.registrationErrorMessage
        binding.registerErrorMessage.visibility = if (state.registrationErrorMessage.isNullOrBlank()) View.GONE else View.VISIBLE
        binding.registerButton.isEnabled = !state.isRegistrationSubmitting
        binding.registerButton.text = getString(
            if (state.isRegistrationSubmitting) R.string.auth_register_loading_cta else R.string.auth_register_cta
        )
        binding.registerProgress.visibility = if (state.isRegistrationSubmitting) View.VISIBLE else View.GONE
        binding.registerFormContainer.visibility = if (state.registrationSuccess == null) View.VISIBLE else View.GONE
        binding.registrationSuccessCard.visibility = if (state.registrationSuccess == null) View.GONE else View.VISIBLE

        state.registrationSuccess?.let { success ->
            binding.registrationSuccessMessage.text = success.message
            binding.registrationSuccessEmail.text = getString(R.string.auth_register_success_email_value, success.email)
            binding.registrationSuccessStatus.text = getString(
                R.string.auth_register_success_status_value,
                formatAccountStatus(success.accountStatus)
            )
            binding.registrationSuccessMemberType.text = getString(
                R.string.auth_register_success_member_type_value,
                formatMemberType(success.memberType)
            )
        }
    }

    private fun bindOptionValue(currentLabel: String, value: String, options: List<AuthOption>, setter: (String) -> Unit) {
        val label = options.firstOrNull { it.value == value }?.label.orEmpty()
        if (currentLabel != label) {
            setter(label)
        }
    }

    private fun resolveBowCategoryOptions(bowType: String): List<AuthOption> =
        resolveOptions(MemberOptionCatalog.resolveBowCategories(bowType))

    private fun submitRegistration() {
        if (!validateRegistrationForm()) {
            return
        }

        val form = viewModel.uiState.value?.registrationForm ?: return
        viewModel.submitRegistration(
            RegisterMemberRequest(
                firstName = form.firstName.trim(),
                lastName = form.lastName.trim(),
                email = form.email.trim(),
                password = form.password,
                phone = form.phone.trim(),
                birthDate = form.birthDate,
                dni = form.dni.trim(),
                licenseNumber = form.licenseNumber.trim(),
                licenseExpiryDate = form.licenseExpiryDate,
                memberType = form.memberType,
                bowType = form.bowType.ifBlank { null },
                bowCategory = form.bowCategory.ifBlank { null },
                competitionCategory = form.competitionCategory.ifBlank { null }
            )
        )
    }

    private fun validateRegistrationForm(): Boolean {
        val form = viewModel.uiState.value?.registrationForm ?: return false
        var isValid = true

        if (form.firstName.trim().isBlank()) {
            binding.registerFirstNameLayout.error = getString(R.string.auth_validation_first_name_required)
            isValid = false
        }
        if (form.lastName.trim().isBlank()) {
            binding.registerLastNameLayout.error = getString(R.string.auth_validation_last_name_required)
            isValid = false
        }
        if (form.email.trim().isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(form.email.trim()).matches()) {
            binding.registerEmailLayout.error = getString(R.string.auth_validation_email_invalid)
            isValid = false
        }
        if (form.password.isBlank()) {
            binding.registerPasswordLayout.error = getString(R.string.auth_validation_password_required)
            isValid = false
        }
        if (form.phone.trim().isBlank()) {
            binding.registerPhoneLayout.error = getString(R.string.auth_validation_phone_required)
            isValid = false
        }
        if (form.birthDate.isBlank()) {
            binding.registerBirthDateLayout.error = getString(R.string.auth_validation_birth_date_required)
            isValid = false
        } else if (!form.isBirthDateInPast) {
            binding.registerBirthDateLayout.error = getString(R.string.auth_validation_birth_date_past)
            isValid = false
        }
        if (form.dni.trim().isBlank()) {
            binding.registerDniLayout.error = getString(R.string.auth_validation_dni_required)
            isValid = false
        }
        if (form.licenseNumber.trim().isBlank()) {
            binding.registerLicenseNumberLayout.error = getString(R.string.auth_validation_license_number_required)
            isValid = false
        }
        if (form.licenseExpiryDate.isBlank()) {
            binding.registerLicenseExpiryDateLayout.error = getString(R.string.auth_validation_license_expiry_required)
            isValid = false
        }
        if (form.memberType.isBlank()) {
            binding.registerMemberTypeLayout.error = getString(R.string.auth_validation_member_type_required)
            isValid = false
        }

        return isValid
    }

    private fun openBirthDatePicker() {
        val selectedDate = viewModel.uiState.value?.registrationForm?.birthDate
            ?.takeIf { it.isNotBlank() }
            ?.let(LocalDate::parse)
            ?: LocalDate.now().minusYears(18)

        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                binding.registerBirthDateLayout.error = null
                viewModel.onRegistrationBirthDateChanged(LocalDate.of(year, month + 1, dayOfMonth).toString())
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).apply {
            datePicker.maxDate = System.currentTimeMillis() - 1000
        }.show()
    }

    private fun openLicenseExpiryDatePicker() {
        val selectedDate = viewModel.uiState.value?.registrationForm?.licenseExpiryDate
            ?.takeIf { it.isNotBlank() }
            ?.let(LocalDate::parse)
            ?: LocalDate.now()

        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                binding.registerLicenseExpiryDateLayout.error = null
                viewModel.onRegistrationLicenseExpiryDateChanged(LocalDate.of(year, month + 1, dayOfMonth).toString())
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).show()
    }

    private fun formatDate(value: String): String = if (value.isBlank()) {
        ""
    } else {
        runCatching {
            LocalDate.parse(value).format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale("es", "ES"))
            )
        }.getOrElse { value }
    }

    private fun formatAccountStatus(value: String): String = when (value) {
        "PENDING_APPROVAL" -> getString(R.string.profile_account_status_pending_approval)
        "ACTIVE" -> getString(R.string.profile_account_status_active)
        else -> value
    }

    private fun formatMemberType(value: String): String = when (value) {
        "STUDENT" -> getString(R.string.profile_member_type_student)
        "MONITOR" -> getString(R.string.profile_member_type_monitor)
        else -> value
    }

    companion object {
        fun newInstance() = AuthFragment()
    }
}

private data class AuthOption(
    val value: String,
    val label: String
)
