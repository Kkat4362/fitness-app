package com.austun.fitness.net

import com.austun.fitness.data.Macros
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

/** A searchable food with nutrition per 100 g (and optionally a serving size). */
data class FoodItem(
    val name: String,
    val brand: String,
    val per100g: Macros,
    val servingGrams: Double?,
    val servingLabel: String?,
    val source: String,          // "usda" | "off"
)

object FoodApi {

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** Searches USDA and Open Food Facts in parallel and merges the results. */
    suspend fun search(query: String, usdaKey: String): Pair<List<FoodItem>, String?> = coroutineScope {
        val usda = async(Dispatchers.IO) { runCatching { searchUsda(query, usdaKey.ifBlank { "DEMO_KEY" }) } }
        val off = async(Dispatchers.IO) { runCatching { searchOff(query) } }
        val u = usda.await()
        val o = off.await()
        val items = (u.getOrNull().orEmpty().take(15) + o.getOrNull().orEmpty().take(15))
        val err = when {
            items.isNotEmpty() -> null
            u.exceptionOrNull() is HttpException && (u.exceptionOrNull() as HttpException).code == 429 ->
                "USDA rate limit hit. Add your own free USDA key in Settings."
            u.isFailure && o.isFailure -> "Couldn't reach the food databases. Check your connection."
            else -> "No foods found."
        }
        items to err
    }

    private fun searchUsda(query: String, key: String): List<FoodItem> {
        val url = "https://api.nal.usda.gov/fdc/v1/foods/search?api_key=${enc(key)}&query=${enc(query)}" +
            "&pageSize=20&dataType=${enc("Foundation,SR Legacy,Survey (FNDDS),Branded")}"
        val root = JSONObject(Http.get(url))
        val foods = root.optJSONArray("foods") ?: return emptyList()
        val out = ArrayList<FoodItem>()
        for (i in 0 until foods.length()) {
            val f = foods.getJSONObject(i)
            val nutrients = f.optJSONArray("foodNutrients") ?: continue
            var kcal: Double? = null; var kcalAtwater: Double? = null
            var p = 0.0; var c = 0.0; var fat = 0.0
            for (j in 0 until nutrients.length()) {
                val n = nutrients.getJSONObject(j)
                val v = n.optDouble("value", 0.0)
                when (n.optInt("nutrientId")) {
                    1008 -> if (n.optString("unitName").equals("KCAL", true)) kcal = v
                    2047, 2048 -> if (kcalAtwater == null) kcalAtwater = v
                    1003 -> p = v
                    1005 -> c = v
                    1004 -> fat = v
                }
            }
            val energy = kcal ?: kcalAtwater ?: (p * 4 + c * 4 + fat * 9)
            val unit = f.optString("servingSizeUnit")
            val serving = f.optDouble("servingSize").takeIf { !it.isNaN() && (unit.equals("g", true) || unit.equals("GRM", true)) }
            out += FoodItem(
                name = f.optString("description").lowercase().replaceFirstChar { it.uppercase() },
                brand = f.optString("brandName").ifBlank { f.optString("brandOwner") },
                per100g = Macros(energy, p, c, fat),
                servingGrams = serving,
                servingLabel = f.optString("householdServingFullText").ifBlank { null },
                source = "usda",
            )
        }
        return out
    }

    private fun parseOffProduct(p: JSONObject): FoodItem? {
        val n = p.optJSONObject("nutriments") ?: return null
        val kcal = n.optDouble("energy-kcal_100g").takeIf { !it.isNaN() }
            ?: n.optDouble("energy_100g").takeIf { !it.isNaN() }?.let { it / 4.184 }
            ?: return null
        val name = p.optString("product_name").ifBlank { p.optString("generic_name") }.ifBlank { return null }
        val serving = p.optDouble("serving_quantity").takeIf { !it.isNaN() && it > 0 }
        return FoodItem(
            name = name,
            brand = p.optString("brands").split(",").firstOrNull()?.trim().orEmpty(),
            per100g = Macros(
                kcal,
                n.optDouble("proteins_100g", 0.0),
                n.optDouble("carbohydrates_100g", 0.0),
                n.optDouble("fat_100g", 0.0),
            ),
            servingGrams = serving,
            servingLabel = p.optString("serving_size").ifBlank { null },
            source = "off",
        )
    }

    private const val OFF_FIELDS = "product_name,generic_name,brands,nutriments,serving_size,serving_quantity"

    private fun searchOff(query: String): List<FoodItem> {
        val url = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=${enc(query)}" +
            "&search_simple=1&action=process&json=1&page_size=20&fields=$OFF_FIELDS"
        val products = JSONObject(Http.get(url)).optJSONArray("products") ?: return emptyList()
        return (0 until products.length()).mapNotNull { parseOffProduct(products.getJSONObject(it)) }
    }

    /** Looks up a scanned barcode on Open Food Facts. */
    suspend fun barcode(code: String): FoodItem? = withContext(Dispatchers.IO) {
        val url = "https://world.openfoodfacts.org/api/v2/product/${enc(code)}.json?fields=$OFF_FIELDS"
        val root = runCatching { JSONObject(Http.get(url)) }.getOrElse {
            if (it is HttpException && it.code == 404) return@withContext null else throw it
        }
        if (root.optInt("status") != 1) return@withContext null
        parseOffProduct(root.getJSONObject("product"))
    }
}
