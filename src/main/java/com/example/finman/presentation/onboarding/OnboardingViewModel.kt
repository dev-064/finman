@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefsRepo: AppPreferencesRepository
) : ViewModel() {

    val onboardingComplete: Flow<Boolean> = prefsRepo.onboardingComplete
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingComplete(true) }
    }

    // No app picker needed - universal notification parsing reads all SMS
    val installedApps = emptyList<AppInfo>()
}