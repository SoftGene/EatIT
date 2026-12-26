package cz.ap7mt.eatit.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.data.remote.dto.ProductDto
import cz.ap7mt.eatit.di.FakeOpenFoodFactsApi
import cz.ap7mt.eatit.di.FakeProductPhotos
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.ProductLookup
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

/** Photos in the list, the detail and the form. They come from [FakeProductPhotos], never from the network. */
@HiltAndroidTest
class ProductPhotoTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var openFoodFacts: FakeOpenFoodFactsApi

    @Inject
    lateinit var photos: FakeProductPhotos

    @Inject
    lateinit var products: ProductRepository

    @Inject
    lateinit var inventory: InventoryRepository

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    private fun addNutella(imageUrl: String? = "https://images.openfoodfacts.org/nutella.jpg") = runBlocking {
        openFoodFacts.products["3017620422003"] = ProductDto(productName = "Nutella", imageFrontSmallUrl = imageUrl)
        val found = products.lookUp("3017620422003") as ProductLookup.Found
        inventory.addBatch(found.product.id, Location.PANTRY, count = 1, expiryDate = null)
    }

    private fun photo(): SemanticsNodeInteraction = composeRule.onNodeWithTag(ProductPhotoTags.PHOTO, useUnmergedTree = true)

    private fun waitForIcon() = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasTestTag(ProductPhotoTags.ICON), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun middleColor(): Int = photo().captureToImage().toPixelMap().let { it[it.width / 2, it.height / 2].toArgb() }

    private fun waitForPhoto() = composeRule.waitUntil(5_000) { middleColor() == FakeProductPhotos.COLOR }

    @Test
    fun listShowsPhoto() {
        addNutella()
        waitForText("Nutella")

        waitForPhoto()
    }

    @Test
    fun detailAndEditFormShowPhoto() {
        addNutella()
        waitForText("Nutella")
        composeRule.onNodeWithText("Nutella").performClick()
        waitForText(str(R.string.action_edit))
        waitForPhoto()

        composeRule.onNodeWithText(str(R.string.action_edit)).performClick()

        waitForText(str(R.string.action_save))
        waitForPhoto()
    }

    @Test
    fun productWithoutPhotoHasIcon() {
        addNutella(imageUrl = null)

        waitForText("Nutella")
        waitForIcon()
    }

    @Test
    fun failedPhotoIsReplacedByIcon() {
        photos.isOffline = true

        addNutella()

        waitForText("Nutella")
        waitForIcon()
    }

    @Test
    fun rowKeepsItsSizeWhenPhotoArrives() {
        photos.mayFinish.value = false
        addNutella()
        waitForText("Nutella")
        val photoBefore = photo().fetchSemanticsNode().boundsInRoot
        val rowBefore = composeRule.onNodeWithText("Nutella").fetchSemanticsNode().boundsInRoot

        photos.mayFinish.value = true
        waitForPhoto()

        assertEquals(photoBefore, photo().fetchSemanticsNode().boundsInRoot)
        assertEquals(rowBefore, composeRule.onNodeWithText("Nutella").fetchSemanticsNode().boundsInRoot)
    }
}
