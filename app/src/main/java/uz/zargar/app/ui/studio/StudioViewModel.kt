package uz.zargar.app.ui.studio

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import uz.zargar.app.ZargarApplication
import uz.zargar.app.ai.BandWidth
import uz.zargar.app.ai.ChatBrief
import uz.zargar.app.ai.ChatReply
import uz.zargar.app.ai.ChatTurn
import uz.zargar.app.ai.DesignBrief
import uz.zargar.app.ai.DesignJson
import uz.zargar.app.ai.DesignRefusedException
import uz.zargar.app.ai.DesignStatus
import uz.zargar.app.ai.DesignVersion
import uz.zargar.app.ai.EngravingSpec
import uz.zargar.app.ai.ItemType
import uz.zargar.app.ai.Metal
import uz.zargar.app.ai.PickedImage
import uz.zargar.app.ai.StoneColor
import uz.zargar.app.ai.WorkingDesign
import uz.zargar.app.data.MatchQuery
import uz.zargar.app.data.MatchSort
import uz.zargar.app.data.MasterMatch
import uz.zargar.app.data.PriceEstimator
import uz.zargar.app.data.SampleData

sealed interface ChatItem {
    data class Message(val fromUser: Boolean, val text: String, val image: Bitmap? = null) : ChatItem
    data class Designs(val designs: List<DesignVersion>) : ChatItem
    data object Generating : ChatItem
    data class Error(val text: String) : ChatItem
}

data class Generation(val step: Int = 0, val ready: Int = 0, val total: Int = 4, val withImages: Boolean = false, val startedAt: Long = System.currentTimeMillis())

data class StudioState(
    val images: List<PickedImage> = emptyList(),
    val brief: DesignBrief = DesignBrief(),
    val generation: Generation? = null,
    val results: List<DesignVersion> = emptyList(),
    val compare: List<Int> = emptyList(),
    val error: String? = null,
    val refused: Boolean = false,
    val design: WorkingDesign? = null,
    val editing: Boolean = false,
    val editMessage: String? = null,
    val chat: List<ChatItem> = emptyList(),
    val chatBusy: Boolean = false,
    val quickReplies: List<String> = emptyList(),
    val chatBrief: ChatBrief = ChatBrief(),
    val chatImage: PickedImage? = null,
    val usedToday: Int = 6,
    val dailyLimit: Int = 20,
    val forceOffline: Boolean = false,
    val aiAvailable: Boolean = true,
    val matchSort: MatchSort = MatchSort.BEST,
    val pickup: Boolean = false,
    val minRating: Double = 0.0,
    val selectedMasters: List<String> = emptyList(),
) {
    val left: Int get() = (dailyLimit - usedToday).coerceAtLeast(0)
    val offline: Boolean get() = forceOffline || !aiAvailable
}

class StudioViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as ZargarApplication).container
    private val engine = container.engine

    private val _state = MutableStateFlow(StudioState(aiAvailable = engine.aiAvailable))
    val state: StateFlow<StudioState> = _state.asStateFlow()

    private var genJob: Job? = null
    private var editJob: Job? = null
    private val chatTurns = mutableListOf<ChatTurn>()
    private var lastFailed: ChatTurn? = null

    private val language get() = container.session.value.language.promptName

    // ------------------------------------------------------------------ inputs (A-02, A-03)

    fun reset() {
        genJob?.cancel(); editJob?.cancel(); chatTurns.clear()
        _state.update { StudioState(usedToday = it.usedToday, aiAvailable = it.aiAvailable, forceOffline = it.forceOffline) }
    }

    fun quickStart(type: ItemType) = _state.update { it.copy(brief = it.brief.copy(itemType = type)) }
    fun addImage(img: PickedImage) = _state.update { if (it.images.size >= 3) it else it.copy(images = it.images + img) }
    fun replaceImage(i: Int, img: PickedImage) = _state.update { it.copy(images = it.images.mapIndexed { j, o -> if (j == i) img else o }) }
    fun removeImage(i: Int) = _state.update { it.copy(images = it.images.filterIndexed { j, _ -> j != i }) }
    fun updateBrief(f: (DesignBrief) -> DesignBrief) = _state.update { it.copy(brief = f(it.brief)) }
    fun setForceOffline(v: Boolean) = _state.update { it.copy(forceOffline = v) }
    fun clearError() = _state.update { it.copy(error = null, refused = false) }

    // ------------------------------------------------------------------ generation (A-03 → results)

    /** Runs four variations in parallel. Returns false if nothing could start (limit reached). */
    fun generate(): Boolean {
        val s = _state.value
        if (s.left <= 0) {
            _state.update { it.copy(error = "You've used today's ${it.dailyLimit} free generations. Come back tomorrow.") }
            return false
        }
        genJob?.cancel()
        _state.update { it.copy(results = emptyList(), compare = emptyList(), error = null, refused = false, generation = Generation(withImages = it.images.isNotEmpty())) }
        genJob = viewModelScope.launch {
            val designs = runGeneration(s.brief, s.images.map { it.input }, s.offline)
            _state.update { st ->
                if (designs.isNotEmpty()) st.copy(results = designs, generation = null, usedToday = st.usedToday + 1)
                else st.copy(generation = null)
            }
        }
        return true
    }

    fun cancelGeneration() {
        genJob?.cancel()
        _state.update { it.copy(generation = null) }
    }

    private suspend fun runGeneration(brief: DesignBrief, images: List<uz.zargar.app.ai.ImageInput>, offline: Boolean): List<DesignVersion> =
        kotlinx.coroutines.coroutineScope {
            val ticker = launch {
                while (isActive) {
                    delay(500)
                    _state.update { st ->
                        val g = st.generation ?: return@update st
                        val elapsed = System.currentTimeMillis() - g.startedAt
                        val step = when {
                            g.ready > 0 -> 2
                            elapsed > 9_000 -> 2
                            elapsed > 3_500 -> 1
                            else -> 0
                        }
                        st.copy(generation = g.copy(step = step))
                    }
                }
            }
            val jobs = (0 until 4).map { i ->
                async {
                    val r = runCatching {
                        if (offline) delay(900L + i * 350L) // let the progress screen breathe in demo mode
                        engine.generate(brief, i, images, language, offline)
                    }
                    if (r.isSuccess) _state.update { st -> st.generation?.let { st.copy(generation = it.copy(ready = it.ready + 1)) } ?: st }
                    r
                }
            }
            val results = jobs.map { it.await() }
            ticker.cancel()
            val ok = results.mapNotNull { it.getOrNull() }
            if (ok.isEmpty()) {
                val failure = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                if (failure is kotlinx.coroutines.CancellationException) throw failure
                _state.update { it.copy(error = failure?.message ?: "Something went wrong. Try again.", refused = failure is DesignRefusedException) }
            }
            ok
        }

    // ------------------------------------------------------------------ results (A-04)

    fun toggleCompare(i: Int) = _state.update { st ->
        val c = if (i in st.compare) st.compare - i else (st.compare + i).takeLast(2)
        st.copy(compare = c)
    }

    fun keep(version: DesignVersion) {
        val brief = _state.value.brief
        val spec = version.spec
        val metal = brief.metal ?: PriceEstimator.metalOf(spec)
        val stone = brief.stoneColor ?: StoneColor.parse(spec.stones.firstOrNull()?.colour) ?: StoneColor.parse(spec.stones.firstOrNull()?.type) ?: StoneColor.DIAMOND
        val design = WorkingDesign(
            versions = listOf(version),
            metal = metal,
            fineness = spec.fineness.ifBlank { metal.defaultFineness },
            stoneColor = stone,
            stonesVisible = !brief.noStones,
            size = brief.size.ifBlank { spec.size },
        )
        _state.update { it.copy(design = design, editMessage = null) }
        container.saveDesign(design)
    }

    fun open(design: WorkingDesign) = _state.update { it.copy(design = design, editMessage = null) }

    // ------------------------------------------------------------------ edit (A-05)

    private fun updateDesign(f: (WorkingDesign) -> WorkingDesign) {
        _state.update { st -> st.design?.let { st.copy(design = f(it).copy(updatedAt = System.currentTimeMillis())) } ?: st }
        _state.value.design?.let { container.saveDesign(it) }
    }

    fun setMetal(m: Metal) = updateDesign { d ->
        val fineness = when {
            m == Metal.SILVER -> "925"
            d.fineness == "925" -> "585"
            else -> d.fineness
        }
        d.copy(metal = m, fineness = fineness)
    }
    fun setFineness(f: String) = updateDesign { it.copy(fineness = f) }
    fun setStonesVisible(v: Boolean) = updateDesign { it.copy(stonesVisible = v) }
    fun setStoneColor(c: StoneColor) = updateDesign { it.copy(stoneColor = c, stonesVisible = true) }
    fun setBandWidth(w: BandWidth) = updateDesign { it.copy(bandWidth = w) }
    fun setSize(s: String) = updateDesign { it.copy(size = s) }
    fun setEngraving(e: EngravingSpec) = updateDesign { it.copy(engraving = e.copy(text = e.text.take(20))) }
    fun undo() = updateDesign { if (it.canUndo) it.copy(index = it.index - 1) else it }
    fun redo() = updateDesign { if (it.canRedo) it.copy(index = it.index + 1) else it }
    fun selectVersion(i: Int) = updateDesign { it.copy(index = i.coerceIn(0, it.versions.lastIndex)) }
    fun dismissEditMessage() = _state.update { it.copy(editMessage = null) }

    /** Band width, engraving and size change the geometry, so they go to the AI as one edit. */
    fun applyControls() {
        val d = _state.value.design ?: return
        val parts = buildList {
            add("Make the band ${d.bandWidth.label.lowercase()} (about ${d.bandWidth.mm} wide).")
            if (d.engraving.text.isNotBlank()) {
                add("Engrave \"${d.engraving.text}\" in ${d.engraving.font.ifBlank { "Classic" }.lowercase()} lettering on the ${d.engraving.position.ifBlank { "outside" }}${if (d.engraving.position == "inside") " (show it subtly, as if seen through the opening)" else ""}.")
            }
            if (d.size.isNotBlank()) add("Size: ${d.size}.")
        }
        applyEdit(parts.joinToString(" "), region = null)
    }

    fun applyEdit(instruction: String, region: String?) {
        val d = _state.value.design ?: return
        if (instruction.isBlank()) return
        if (_state.value.left <= 0) {
            _state.update { it.copy(editMessage = "You've used today's free generations. Direct controls still work.") }
            return
        }
        editJob?.cancel()
        _state.update { it.copy(editing = true, editMessage = null) }
        editJob = viewModelScope.launch {
            val r = runCatching { engine.edit(d, instruction, region, language, _state.value.offline) }
            r.onSuccess { (version, summary) ->
                updateDesign { cur ->
                    val kept = cur.versions.take(cur.index + 1)
                    cur.copy(versions = kept + version, index = kept.size)
                }
                _state.update { it.copy(editing = false, editMessage = summary, usedToday = it.usedToday + 1) }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.update { it.copy(editing = false, editMessage = e.message ?: "The edit didn't work. Try again.") }
            }
        }
    }

    fun cancelEdit() {
        editJob?.cancel()
        _state.update { it.copy(editing = false) }
    }

    // ------------------------------------------------------------------ chat (A-06)

    fun startChat() {
        if (_state.value.chat.isNotEmpty()) return
        val greeting = "Hi! I'll help you design a piece. Who is it for, and what would you like to make?"
        val quick = listOf("A ring for my partner", "Earrings for my mother", "A pendant with a family pattern", "Show me ideas")
        chatTurns.clear()
        // The first assistant turn is local, so the API history starts with the customer.
        _state.update { it.copy(chat = listOf(ChatItem.Message(false, greeting)), quickReplies = quick) }
    }

    fun attachChatImage(img: PickedImage?) = _state.update { it.copy(chatImage = img) }

    fun sendChat(text: String) {
        val s = _state.value
        if (s.chatBusy || (text.isBlank() && s.chatImage == null)) return
        val img = s.chatImage
        chatTurns += ChatTurn(true, text, img?.input)
        _state.update {
            it.copy(chat = it.chat + ChatItem.Message(true, text, img?.bitmap), chatBusy = true, quickReplies = emptyList(), chatImage = null)
        }
        viewModelScope.launch { respond() }
    }

    private suspend fun respond() {
        val r = runCatching { engine.chat(chatTurns.toList(), language, _state.value.offline) }
        r.onSuccess { reply: ChatReply ->
            chatTurns += ChatTurn(false, DesignJson.encodeToString(ChatReply.serializer(), reply))
            _state.update {
                it.copy(
                    chat = it.chat + ChatItem.Message(false, reply.reply),
                    chatBusy = false,
                    quickReplies = (reply.quickReplies + if (!reply.ready) listOf("Show me") else emptyList()).distinct(),
                    chatBrief = reply.brief,
                )
            }
            if (reply.ready) showMe()
        }.onFailure { e ->
            if (e is kotlinx.coroutines.CancellationException) throw e
            lastFailed = chatTurns.removeAt(chatTurns.lastIndex)
            _state.update { it.copy(chat = it.chat + ChatItem.Error(e.message ?: "Something went wrong."), chatBusy = false, quickReplies = listOf("Try again")) }
        }
    }

    /** Re-send the message that failed, with its photo. */
    fun retryChat() {
        val t = lastFailed ?: return
        lastFailed = null
        chatTurns += t
        // The customer's bubble stays; only the error goes.
        _state.update { st -> st.copy(chat = st.chat.filterNot { it is ChatItem.Error }, chatBusy = true, quickReplies = emptyList()) }
        viewModelScope.launch { respond() }
    }

    /** "Show me": four images inline in the chat, from what we know so far. */
    fun showMe() {
        val s = _state.value
        if (s.left <= 0) {
            _state.update { it.copy(chat = it.chat + ChatItem.Error("You've used today's free generations.")) }
            return
        }
        val brief = s.chatBrief.toDesignBrief()
        val images = chatTurns.mapNotNull { it.image }.takeLast(3)
        _state.update { it.copy(chat = it.chat + ChatItem.Generating, chatBusy = true, brief = brief) }
        viewModelScope.launch {
            _state.update { it.copy(generation = Generation(withImages = images.isNotEmpty())) }
            val designs = runGeneration(brief, images, s.offline)
            _state.update { st ->
                val chat = st.chat.filterNot { it is ChatItem.Generating } +
                    if (designs.isNotEmpty()) ChatItem.Designs(designs) else ChatItem.Error(st.error ?: "No designs this time. Try again.")
                st.copy(
                    chat = chat, chatBusy = false, generation = null, error = null, results = designs.ifEmpty { st.results },
                    usedToday = st.usedToday + if (designs.isNotEmpty()) 1 else 0,
                    quickReplies = listOf("Make it more minimal", "Add a small stone", "Try rose gold"),
                )
            }
        }
    }

    private fun ChatBrief.toDesignBrief(): DesignBrief {
        val none = stones.lowercase().trim().let { it in setOf("none", "no", "no stones", "yo'q", "без камней", "нет") }
        return DesignBrief(
            itemType = ItemType.parse(itemType),
            metal = Metal.parse(metal),
            stoneColor = StoneColor.parse(stones),
            noStones = none,
            recipient = recipient,
            occasion = occasion,
            style = style,
            symbol = symbol,
            budgetMin = budgetMin,
            budgetMax = budgetMax,
            note = notes,
        )
    }

    // ------------------------------------------------------------------ masters (A-08) and quotes

    fun setSort(s: MatchSort) = _state.update { it.copy(matchSort = s) }
    fun setPickup(v: Boolean) = _state.update { it.copy(pickup = v) }
    fun setMinRating(v: Double) = _state.update { it.copy(minRating = v) }
    fun setBudget(min: Long, max: Long) = _state.update { it.copy(brief = it.brief.copy(budgetMin = min, budgetMax = max)) }

    fun toggleMaster(id: String) = _state.update { st ->
        val sel = if (id in st.selectedMasters) st.selectedMasters - id else if (st.selectedMasters.size >= 3) st.selectedMasters else st.selectedMasters + id
        st.copy(selectedMasters = sel)
    }

    fun matches(): List<MasterMatch> {
        val s = _state.value
        val d = s.design ?: return emptyList()
        return PriceEstimator.match(
            SampleData.masters,
            MatchQuery(
                spec = d.effectiveSpec,
                customerCity = container.session.value.city,
                pickup = s.pickup,
                budgetMin = s.brief.budgetMin,
                budgetMax = s.brief.budgetMax,
                minRating = s.minRating,
                sort = s.matchSort,
            ),
            rotationSeed = java.time.LocalDate.now().dayOfYear,
        )
    }

    fun requestQuotes() = updateDesign { it.copy(status = DesignStatus.QUOTES_RECEIVED) }
}
