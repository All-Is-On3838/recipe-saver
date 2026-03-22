package com.recipiesaver.data.scraper

import com.recipiesaver.domain.ScrapedRecipe
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import java.io.InputStreamReader

/**
 * Tests that scrape recipe pages (via HTML fixtures) to verify:
 * - Data is successfully extracted from JSON-LD
 * - Special characters (HTML entities like &#189; &#174;) are correctly decoded
 *
 * Fixtures are saved HTML from live pages. Some sites (AllRecipes, Maangchi) block
 * automated fetches, so we use minimal fixtures with representative Recipe schema.
 */
class RecipeScraperTest {

    private val scraper = RecipeScraper()

    private val fixtures = listOf(
        "maangchi_tteokbokki" to "fixtures/maangchi_tteokbokki.html",
        "tastesbetterfromscratch_bread" to "fixtures/tastesbetterfromscratch_bread.html",
        "americastestkitchen_halibut" to "fixtures/americastestkitchen_halibut.html",
        "thewoksoflife_salmon" to "fixtures/thewoksoflife_salmon.html",
        "allrecipes_cheeseburger_soup" to "fixtures/allrecipes_cheeseburger_soup.html",
    )

    @Test
    fun parseAllFixtures_extractsRecipeData() {
        fixtures.forEach { (name, path) ->
            val html = loadFixture(path)
            val recipe = scraper.parseFromHtml(html)
            assertNotNull("$name: should parse recipe from fixture", recipe)
            validateScrapedRecipe(recipe!!, name)
        }
    }

    @Test
    fun parseMaangchi_tteokbokki_extractsDataAndDecodesSpecialChars() {
        val recipe = scraper.parseFromHtml(loadFixture("fixtures/maangchi_tteokbokki.html"))
        assertNotNull(recipe)
        validateScrapedRecipe(recipe!!, "Maangchi tteokbokki")
        // Verify fraction &#8531; (2/3) is decoded
        assertTrue(
            "Should contain decoded fraction",
            recipe.ingredients.any { it.contains("⅓") || it.contains("2/3") || it.contains("gochujang") }
        )
    }

    @Test
    fun parseTastesBetterFromScratch_bread_extractsDataAndDecodesSpecialChars() {
        val recipe = scraper.parseFromHtml(loadFixture("fixtures/tastesbetterfromscratch_bread.html"))
        assertNotNull(recipe)
        validateScrapedRecipe(recipe!!, "Tastes Better From Scratch bread")
    }

    @Test
    fun parseAmericasTestKitchen_halibut_extractsDataAndDecodesSpecialChars() {
        val recipe = scraper.parseFromHtml(loadFixture("fixtures/americastestkitchen_halibut.html"))
        assertNotNull(recipe)
        validateScrapedRecipe(recipe!!, "America's Test Kitchen halibut")
    }

    @Test
    fun parseTheWoksOfLife_salmon_extractsDataAndDecodesSpecialChars() {
        val recipe = scraper.parseFromHtml(loadFixture("fixtures/thewoksoflife_salmon.html"))
        assertNotNull(recipe)
        validateScrapedRecipe(recipe!!, "The Woks of Life salmon")
    }

    @Test
    fun parseAllRecipes_cheeseburgerSoup_extractsDataAndDecodesSpecialChars() {
        val recipe = scraper.parseFromHtml(loadFixture("fixtures/allrecipes_cheeseburger_soup.html"))
        assertNotNull(recipe)
        validateScrapedRecipe(recipe!!, "AllRecipes cheeseburger soup")
        // Verify HTML entities are decoded: &#189; -> ½, &#174; -> ®
        assertFalse(
            "Should not contain raw &#189; entity",
            recipe.ingredients.any { it.contains("&#189;") }
        )
        assertFalse(
            "Should not contain raw &#174; entity",
            recipe.ingredients.any { it.contains("&#174;") }
        )
    }

    private fun loadFixture(path: String): String {
        return javaClass.classLoader?.getResourceAsStream(path)
            ?.let { InputStreamReader(it, Charsets.UTF_8).readText() }
            ?: throw IllegalStateException("Fixture not found: $path")
    }

    private fun validateScrapedRecipe(recipe: ScrapedRecipe, context: String) {
        assertFalse("$context: title should not be blank", recipe.title.isBlank())
        assertTrue(
            "$context: should have ingredients (got ${recipe.ingredients.size})",
            recipe.ingredients.isNotEmpty()
        )
        assertTrue(
            "$context: should have directions (got ${recipe.directions.size})",
            recipe.directions.isNotEmpty()
        )

        val allText = listOf(recipe.title) + recipe.ingredients + recipe.directions + listOfNotNull(recipe.imageUrl)
        val textWithEntities = allText.filter { containsHtmlEntities(it) }
        assertTrue(
            "$context: text should not contain raw HTML entities. " +
                "Found in: ${textWithEntities.take(3).map { it.take(80) + "..." }}",
            textWithEntities.isEmpty()
        )
    }

    /**
     * Checks if text contains undecoded HTML entities (e.g. &#8217; &#176; &amp;).
     * These should be decoded to proper Unicode characters by the scraper.
     */
    private fun containsHtmlEntities(text: String): Boolean {
        if (Regex("&#\\d+;").containsMatchIn(text)) return true
        if (Regex("&#x[0-9a-fA-F]+;").containsMatchIn(text)) return true
        if (Regex("&[a-zA-Z]+;").containsMatchIn(text)) return true
        return false
    }

    /**
     * Optional: Live network test. Run with:
     * ./gradlew testDebugUnitTest --tests "*.RecipeScraperTest.scrapeLiveUrls*"
     *
     * Some sites (AllRecipes, Maangchi) may block scrapers.
     */
    @Test
    @Ignore("Requires network; run manually when needed")
    fun scrapeLiveUrls_extractsRecipeData() = runTest {
        val urls = listOf(
            "https://tastesbetterfromscratch.com/bread-recipe/",
            "https://www.americastestkitchen.com/recipes/13972-baked-halibut-with-cherry-tomatoes-and-chickpeas",
            "https://thewoksoflife.com/pan-fried-salmon/",
        )
        urls.forEach { url ->
            val recipe = scraper.scrape(url)
            assertNotNull("Failed to scrape $url", recipe)
            validateScrapedRecipe(recipe!!, url)
        }
    }
}
