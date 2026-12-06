package uz.zargar.app

import android.app.Application
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import uz.zargar.app.ai.ClaudeDesignClient
import uz.zargar.app.ai.DesignEngine
import uz.zargar.app.ai.WorkingDesign

enum class AppLanguage(val label: String, val promptName: String) {
    UZ("O‘zbekcha", "Uzbek (Latin script)"), RU("Русский", "Russian"), EN("English", "English")
}

enum class Role { CUSTOMER, MASTER }

data class Session(
    val language: AppLanguage = AppLanguage.EN,
    val role: Role = Role.CUSTOMER,
    val name: String = "Aziz",
    val phone: String = "",
    val city: String = "Tashkent",
)

/** Customer's cart line (C-06). Design only, kept in memory. */
data class CartLine(val pieceId: String, val size: String)

/** App-wide state for the prototype. Real builds would use a backend, Room and Hilt (see the spec's stack). */
class AppContainer {
    val engine = DesignEngine(
        BuildConfig.ANTHROPIC_API_KEY.takeIf { it.isNotBlank() }?.let { ClaudeDesignClient(it, BuildConfig.CLAUDE_MODEL) },
    )

    private val _session = MutableStateFlow(Session())
    val session: StateFlow<Session> = _session.asStateFlow()
    fun updateSession(f: (Session) -> Session) = _session.update(f)

    /** My designs (C-12), newest first. */
    private val _designs = MutableStateFlow<List<WorkingDesign>>(emptyList())
    val designs: StateFlow<List<WorkingDesign>> = _designs.asStateFlow()
    fun saveDesign(d: WorkingDesign) = _designs.update { list -> listOf(d) + list.filterNot { it.id == d.id } }
    fun deleteDesign(id: String) = _designs.update { list -> list.filterNot { it.id == id } }

    private val _saved = MutableStateFlow(setOf("p1", "p4"))
    val savedPieces: StateFlow<Set<String>> = _saved.asStateFlow()
    fun toggleSaved(id: String) = _saved.update { if (id in it) it - id else it + id }

    private val _cart = MutableStateFlow(listOf(CartLine("p3", "One size")))
    val cart: StateFlow<List<CartLine>> = _cart.asStateFlow()
    fun addToCart(line: CartLine) = _cart.update { it + line }
    fun removeFromCart(index: Int) = _cart.update { it.filterIndexed { i, _ -> i != index } }
}

class ZargarApplication : Application() {
    val container by lazy { AppContainer() }
}
