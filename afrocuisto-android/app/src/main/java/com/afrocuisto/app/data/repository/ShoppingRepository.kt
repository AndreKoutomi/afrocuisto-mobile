package com.afrocuisto.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.afrocuisto.app.data.model.Ingredient
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.model.ShoppingItem
import com.afrocuisto.app.data.shopping.Need
import com.afrocuisto.app.data.shopping.ShoppingLine
import com.afrocuisto.app.data.shopping.aisleOf
import com.afrocuisto.app.data.shopping.ingredientKey
import com.afrocuisto.app.data.shopping.needOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The two lists at one moment, to undo a change. */
class ShoppingSnapshot internal constructor(
    internal val items: List<ShoppingItem>,
    internal val archived: List<ShoppingItem>
)

class ShoppingRepository {

    val items: StateFlow<List<ShoppingItem>> = sharedItems.asStateFlow()
    val archivedItems: StateFlow<List<ShoppingItem>> = sharedArchivedItems.asStateFlow()
    val currency: StateFlow<MarketCurrency> = sharedCurrency.asStateFlow()

    fun setCurrency(currency: MarketCurrency) {
        sharedCurrency.value = currency
    }

    fun snapshot() = ShoppingSnapshot(sharedItems.value, sharedArchivedItems.value)

    fun restore(snapshot: ShoppingSnapshot) {
        sharedItems.value = snapshot.items
        sharedArchivedItems.value = snapshot.archived
    }

    fun setChecked(ids: Set<String>, checked: Boolean) {
        val (changed, others) = sharedItems.value.partition { it.id in ids }
        // First in the list: the last product picked up is the first one shown in the basket.
        sharedItems.value = changed.map { it.copy(isChecked = checked) } + others
    }

    /**
     * Changes a line of the list. As long as the quantity is not touched, the share of each recipe is kept;
     * a quantity typed by hand replaces them all.
     */
    fun updateLine(line: ShoppingLine, name: String, quantity: String, aisle: String, price: Double?) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cleanPrice = price?.takeIf { it > 0.0 }
        val newName = cleanName.takeIf { it != line.name }
        val newQuantity = quantity.trim().takeIf { it != line.quantity }?.ifBlank { "1" }
        val first = line.items.first().id
        sharedItems.value = sharedItems.value.mapNotNull { item ->
            when {
                item.id !in line.ids -> item
                newQuantity != null && item.id != first -> null
                else -> item.copy(
                    name = newName ?: item.name,
                    quantity = newQuantity ?: item.quantity,
                    recipeName = if (newQuantity != null) null else item.recipeName,
                    category = aisle,
                    price = cleanPrice.takeIf { item.id == first }
                )
            }
        }
    }

    fun addItem(
        name: String,
        quantity: String,
        category: String,
        recipeName: String? = null,
        price: Double? = null
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        val newItem = ShoppingItem(
            id = "item_${System.nanoTime()}",
            name = trimmedName,
            quantity = quantity.trim().ifBlank { "1" },
            category = category.ifBlank { aisleOf(trimmedName) },
            recipeName = recipeName,
            isChecked = false,
            price = price?.takeIf { it > 0.0 }
        )
        sharedItems.value = listOf(newItem) + sharedItems.value
    }

    /**
     * Adds ingredients of a recipe, or replaces its own share if they are already listed.
     * Water is left out. Returns the number of ingredients added or updated.
     */
    fun addRecipeIngredients(
        recipeName: String,
        entries: List<Pair<Ingredient, String>>
    ): Int {
        val current = sharedItems.value.toMutableList()
        val stamp = System.nanoTime()
        val added = entries
            .filter { (ingredient, _) -> ingredient.name.isNotBlank() && needOf(ingredient.name) != Need.ALWAYS_THERE }
            .mapIndexed { position, (ingredient, quantity) ->
                val name = ingredient.name.trim()
                val existing = current.indexOfFirst {
                    it.name.equals(name, ignoreCase = true) && it.recipeName.equals(recipeName, ignoreCase = true)
                }.takeIf { it >= 0 }?.let(current::removeAt)
                val cleanQuantity = quantity.trim().ifBlank { "1" }
                existing?.copy(quantity = cleanQuantity, isChecked = false) ?: ShoppingItem(
                    id = "recipe_${stamp}_$position",
                    name = name,
                    quantity = cleanQuantity,
                    category = aisleOf(name),
                    recipeName = recipeName,
                    isChecked = false
                )
            }
        if (added.isNotEmpty()) sharedItems.value = added + current
        return added.size
    }

    fun deleteItems(ids: Set<String>) {
        sharedItems.value = sharedItems.value.filterNot { it.id in ids }
    }

    fun clearCheckedItems() {
        sharedItems.value = sharedItems.value.filterNot { it.isChecked }
    }

    /**
     * Archives all currently checked (purchased) items into the purchase archive history.
     * Returns the number of archived items.
     */
    fun archiveCheckedItems(): Int {
        val toArchive = sharedItems.value.filter { it.isChecked }
        if (toArchive.isEmpty()) return 0

        val now = System.currentTimeMillis()
        val batchLabel = formatArchiveBatchLabel(now)
        val stamped = toArchive.map {
            it.copy(
                isChecked = true,
                archivedAt = now,
                archiveBatchLabel = batchLabel
            )
        }

        sharedArchivedItems.value = stamped + sharedArchivedItems.value
        sharedItems.value = sharedItems.value.filterNot { it.isChecked }
        return stamped.size
    }

    /**
     * Puts past purchases back on the list. The history keeps them; what is already waiting to be bought is skipped.
     * Returns the number of products added.
     */
    fun buyAgain(ids: Set<String>): Int {
        val waiting = sharedItems.value.filterNot { it.isChecked }
            .map { ingredientKey(it.name) to it.recipeName }
            .toSet()
        val stamp = System.nanoTime()
        val again = sharedArchivedItems.value
            .filter { it.id in ids && (ingredientKey(it.name) to it.recipeName) !in waiting }
            .mapIndexed { position, item ->
                item.copy(id = "again_${stamp}_$position", isChecked = false, archivedAt = null, archiveBatchLabel = null)
            }
        if (again.isNotEmpty()) sharedItems.value = again + sharedItems.value
        return again.distinctBy { ingredientKey(it.name) }.size
    }

    fun deleteArchived(ids: Set<String>) {
        sharedArchivedItems.value = sharedArchivedItems.value.filterNot { it.id in ids }
    }

    fun clearArchives() {
        sharedArchivedItems.value = emptyList()
    }

    fun replaceAllFromRemote(
        active: List<ShoppingItem>,
        archived: List<ShoppingItem>,
        currency: MarketCurrency
    ) {
        sharedItems.value = active
        sharedArchivedItems.value = archived
        // The server may only know FCFA and EUR: it must not undo another choice made on this phone.
        val own = sharedCurrency.value
        if (currency != MarketCurrency.FCFA || own == MarketCurrency.EUR) sharedCurrency.value = currency
    }

    companion object {
        private const val PREFS_NAME = "afrocuisto_shopping_prefs"
        private const val KEY_ITEMS = "shopping_items_json"
        private const val KEY_ARCHIVED = "shopping_archived_json"
        private const val KEY_CURRENCY = "shopping_currency"

        private val json = Json { ignoreUnknownKeys = true }
        private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var prefs: SharedPreferences? = null

        private val sharedCurrency = MutableStateFlow(MarketCurrency.FCFA)

        private val sharedItems = MutableStateFlow<List<ShoppingItem>>(emptyList())

        private val sharedArchivedItems = MutableStateFlow<List<ShoppingItem>>(emptyList())

        fun init(context: Context) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.getString(KEY_ITEMS, null)?.let { raw ->
                runCatching { json.decodeFromString<List<ShoppingItem>>(raw) }
                    .getOrNull()
                    ?.let { if (sharedItems.value.isEmpty()) sharedItems.value = it }
            }
            sp.getString(KEY_ARCHIVED, null)?.let { raw ->
                runCatching { json.decodeFromString<List<ShoppingItem>>(raw) }
                    .getOrNull()
                    ?.let { if (sharedArchivedItems.value.isEmpty()) sharedArchivedItems.value = it }
            }
            sp.getString(KEY_CURRENCY, null)?.let { code ->
                MarketCurrency.fromCode(code)?.let { sharedCurrency.value = it }
            }

            persistScope.launch {
                sharedItems.drop(1).collect { list ->
                    runCatching { json.encodeToString(list) }.getOrNull()?.let { encoded ->
                        sp.edit().putString(KEY_ITEMS, encoded).apply()
                    }
                }
            }
            persistScope.launch {
                sharedArchivedItems.drop(1).collect { list ->
                    runCatching { json.encodeToString(list) }.getOrNull()?.let { encoded ->
                        sp.edit().putString(KEY_ARCHIVED, encoded).apply()
                    }
                }
            }
            persistScope.launch {
                sharedCurrency.drop(1).collect { curr ->
                    sp.edit().putString(KEY_CURRENCY, curr.code).apply()
                }
            }
        }

        private fun formatArchiveBatchLabel(timestampMs: Long): String {
            val fmt = SimpleDateFormat("dd MMM • HH:mm", Locale.FRENCH)
            return "Achat du ${fmt.format(Date(timestampMs))}"
        }
    }
}
