package com.example.mobileapp.ui.screens.history

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
import com.example.mobileapp.data.remote.dto.DesignPlantDto
import com.example.mobileapp.data.remote.dto.DesignTagsDto
import com.example.mobileapp.data.remote.dto.GardenDesignDto
import com.example.mobileapp.data.repository.ConversationHistoryItem
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryFilter { ALL, GARDENS, CHATS }

data class GeneratedGardenHistoryUi(
    val designId: String,
    val title: String,
    val dateLabel: String,
    val primaryTag: String,
    val secondaryTag: String,
    val heroImageUrl: String?,
    @DrawableRes val fallbackImageRes: Int,
    val dto: GardenDesignDto,
)

data class HistoryUiState(
    val selectedFilter: HistoryFilter = HistoryFilter.ALL,
    val gardens: List<GeneratedGardenHistoryUi> = defaultSampleGardens(),
    val conversations: List<ConversationHistoryItem> = defaultSampleConversations(),
    val isLoading: Boolean = false,
) {
    val totalCount: Int get() = gardens.size + conversations.size
    val showGardens: Boolean get() = selectedFilter == HistoryFilter.ALL || selectedFilter == HistoryFilter.GARDENS
    val showChats: Boolean get() = selectedFilter == HistoryFilter.ALL || selectedFilter == HistoryFilter.CHATS
}

private fun defaultSampleGardens(): List<GeneratedGardenHistoryUi> {
    val dto1 = GardenDesignDto(
        designId = "sample_courtyard",
        title = "Taman Halaman Tenang & Asri",
        subtitle = "Taman teduh berlapis yang tenang, dirancang untuk kopi pagi santai dan keindahan alami.",
        heroImageUrl = null,
        tags = DesignTagsDto(style = "Zen Jepang", light = "Minimalis", maintenance = "Perawatan Rendah"),
        plants = listOf(
            DesignPlantDto("p1", "01", "Maple Jepang", "Pohon fokus berdaun anggun dengan kanopi teduh.", "Teduh Sebagian", "Sedang"),
            DesignPlantDto("p2", "02", "Hydrangea Putih", "Bunga mekar lembut untuk sudut taman yang terang.", "Sinar Pagi", "Rutin"),
            DesignPlantDto("p3", "03", "Pakis Musim Gugur", "Tanaman penutup tanah hijau sepanjang tahun.", "Teduh Penuh", "Rendah–Sedang"),
        ),
    )
    val dto2 = GardenDesignDto(
        designId = "sample_patio",
        title = "Teras Herbal & Zaitun Cerah",
        subtitle = "Teras hangat bermandikan sinar matahari dengan pot terakota, herbal aromatik, dan pohon zaitun.",
        heroImageUrl = null,
        tags = DesignTagsDto(style = "Mediterania", light = "Herbal", maintenance = "Perawatan Rendah"),
        plants = listOf(
            DesignPlantDto("p4", "01", "Rosemary", "Herbal wangi tahan panas untuk pot terakota.", "Matahari Penuh", "Rendah"),
            DesignPlantDto("p5", "02", "Lavender", "Bunga ungu harum yang menarik penyerbuk.", "Matahari Penuh", "Rendah"),
        ),
    )
    val dto3 = GardenDesignDto(
        designId = "sample_fern",
        title = "Sudut Pakis Hutan Asri",
        subtitle = "Jalan setapak batu alam dikelilingi pakis rimbun dan tanaman penutup tanah alami.",
        heroImageUrl = null,
        tags = DesignTagsDto(style = "Taman Teduh", light = "Alami", maintenance = "Perawatan Sedang"),
        plants = listOf(
            DesignPlantDto("p6", "01", "Pakis Hutan", "Dedaunan rimbun sejuk untuk area teduh.", "Teduh Penuh", "Lembap"),
        ),
    )
    return listOf(
        GeneratedGardenHistoryUi(
            designId = dto1.designId,
            title = dto1.title,
            dateLabel = "Hari ini",
            primaryTag = dto1.tags.style,
            secondaryTag = dto1.tags.light,
            heroImageUrl = null,
            fallbackImageRes = R.drawable.design_result_hero,
            dto = dto1,
        ),
        GeneratedGardenHistoryUi(
            designId = dto2.designId,
            title = dto2.title,
            dateLabel = "18 Okt",
            primaryTag = dto2.tags.style,
            secondaryTag = dto2.tags.light,
            heroImageUrl = null,
            fallbackImageRes = R.drawable.pref_atmo_elegant,
            dto = dto2,
        ),
        GeneratedGardenHistoryUi(
            designId = dto3.designId,
            title = dto3.title,
            dateLabel = "12 Okt",
            primaryTag = dto3.tags.style,
            secondaryTag = dto3.tags.light,
            heroImageUrl = null,
            fallbackImageRes = R.drawable.pref_atmo_natural,
            dto = dto3,
        ),
    )
}

private fun defaultSampleConversations(): List<ConversationHistoryItem> = listOf(
    ConversationHistoryItem(
        id = "conv_1",
        title = "Halaman Teduh dengan Maple",
        userPrompt = "Saya ingin halaman teduh menghadap utara dengan pohon maple dan jalan setapak batu.",
        botanistReply = "Untuk dinding menghadap utara, Maple Jepang berpadu indah dengan pakis dan lumut hijau.",
        mood = "japanese",
        timestampLabel = "2 jam lalu",
        designId = "sample_courtyard",
    ),
    ConversationHistoryItem(
        id = "conv_2",
        title = "Herbal Balkon Perawatan Mudah",
        userPrompt = "Balkon kecil terkena matahari pagi, ingin tanaman herbal yang tidak perlu sering disiram.",
        botanistReply = "Coba pot terakota self-watering dengan rosemary, thyme, dan mint yang tahan panas.",
        mood = "minimalist",
        timestampLabel = "19 Okt",
        designId = "sample_patio",
    ),
    ConversationHistoryItem(
        id = "conv_3",
        title = "Tepi Taman Ramah Penyerbuk",
        userPrompt = "Ingin border taman penuh bunga warna lembut yang mengundang kupu-kupu dan lebah.",
        botanistReply = "Lavender, echinacea, dan salvia akan menghadirkan warna indah sekaligus menarik penyerbuk.",
        mood = "cottage",
        timestampLabel = "10 Okt",
        designId = "sample_fern",
    ),
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private fun initialState(): HistoryUiState {
        if (!repository.isLoggedIn) return HistoryUiState()
        val cachedDesigns = repository.historyDesigns.value
        val cachedConvs = repository.conversations.value
        return if (cachedDesigns.isNotEmpty() || cachedConvs.isNotEmpty()) {
            mapHistoryState(cachedDesigns, cachedConvs, isLoading = false)
        } else {
            HistoryUiState(
                gardens = emptyList(),
                conversations = emptyList(),
                isLoading = true,
            )
        }
    }

    init {
        viewModelScope.launch {
            combine(
                repository.historyDesigns,
                repository.conversations,
            ) { designs, convs -> designs to convs }.collect { (designs, convs) ->
                _uiState.update { state ->
                    if (repository.isLoggedIn) {
                        mapHistoryState(
                            designs = designs,
                            convs = convs,
                            selectedFilter = state.selectedFilter,
                            isLoading = state.isLoading && designs.isEmpty() && convs.isEmpty(),
                        )
                    } else {
                        state.copy(
                            gardens = defaultSampleGardens(),
                            conversations = defaultSampleConversations(),
                        )
                    }
                }
            }
        }
        refresh()
    }

    private fun mapHistoryState(
        designs: List<GardenDesignDto>,
        convs: List<ConversationHistoryItem>,
        selectedFilter: HistoryFilter = HistoryFilter.ALL,
        isLoading: Boolean = false,
    ): HistoryUiState {
        val fallbacks = listOf(
            R.drawable.design_result_hero,
            R.drawable.pref_atmo_elegant,
            R.drawable.pref_atmo_natural,
        )
        val mappedGardens = designs.mapIndexed { idx, dto ->
            GeneratedGardenHistoryUi(
                designId = dto.designId,
                title = dto.title.replace("\n", " "),
                dateLabel = formatDateLabel(dto.createdAt, idx),
                primaryTag = dto.tags.style,
                secondaryTag = dto.tags.light,
                heroImageUrl = resolveBackendImageUrl(dto.heroImageUrl),
                fallbackImageRes = fallbacks[idx % fallbacks.size],
                dto = dto,
            )
        }
        val mappedConvs = if (convs.isNotEmpty()) {
            convs
        } else {
            designs.mapIndexed { idx, dto ->
                ConversationHistoryItem(
                    id = dto.designId,
                    title = dto.title.replace("\n", " "),
                    userPrompt = dto.subtitle,
                    botanistReply = dto.subtitle,
                    timestampLabel = formatDateLabel(dto.createdAt, idx),
                    designId = dto.designId,
                )
            }
        }
        return HistoryUiState(
            selectedFilter = selectedFilter,
            gardens = mappedGardens,
            conversations = mappedConvs,
            isLoading = isLoading,
        )
    }

    fun refresh() {
        if (!repository.isLoggedIn) return
        viewModelScope.launch {
            if (_uiState.value.gardens.isEmpty() && _uiState.value.conversations.isEmpty()) {
                _uiState.update { it.copy(isLoading = true) }
            }
            repository.loadLatestDesign()
            repository.getSavedDesigns()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onFilterSelect(filter: HistoryFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onViewDesign(item: GeneratedGardenHistoryUi, onOpenDetail: () -> Unit) {
        repository.selectActiveDesign(item.dto)
        onOpenDetail()
    }

    fun onResumeConversation(item: ConversationHistoryItem, onOpenChat: () -> Unit) {
        repository.resumeConversation(item)
        onOpenChat()
    }

    private fun formatDateLabel(createdAt: String, index: Int): String {
        if (createdAt.isBlank()) return if (index == 0) "Hari ini" else "Tersimpan"
        val datePart = createdAt.substringBefore("T")
        return if (datePart.length == 10) datePart else "Hari ini"
    }
}
