package cz.ap7mt.eatit.ui.scanner

import com.google.mlkit.vision.common.InputImage
import cz.ap7mt.eatit.domain.expiry.ExpiryDateParser
import cz.ap7mt.eatit.testing.TextImages
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** The real bundled ML Kit together with the parser: from a picture to a date. */
class MlKitTextReaderTest {

    private val reader = MlKitTextReader()

    @After
    fun tearDown() = reader.close()

    private fun dateIn(vararg lines: String): LocalDate? = runBlocking {
        val text = reader.read(InputImage.fromBitmap(TextImages.lines(*lines), 0))
        ExpiryDateParser.parse(text, today = LocalDate.of(2026, 12, 1))
    }

    @Test
    fun readsCzechDate() {
        assertEquals(LocalDate.of(2027, 3, 12), dateIn("12.03.2027"))
    }

    @Test
    fun readsShortYear() {
        assertEquals(LocalDate.of(2027, 1, 5), dateIn("05.01.27"))
    }

    @Test
    fun readsMonthAndYearAsEndOfMonth() {
        assertEquals(LocalDate.of(2028, 2, 29), dateIn("MHD 02/2028"))
    }

    @Test
    fun dateAfterKeywordWinsOverLaterOne() {
        assertEquals(
            LocalDate.of(2027, 3, 12),
            dateIn("Spotřebujte do: 12.03.2027", "Soutěž do 30.06.2027"),
        )
    }

    @Test
    fun textWithoutDateGivesNothing() {
        assertEquals(null, dateIn("Jogurt bílý 150 g", "Cena 12.30"))
    }
}
