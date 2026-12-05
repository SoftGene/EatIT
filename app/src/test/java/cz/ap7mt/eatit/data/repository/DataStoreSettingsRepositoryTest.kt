package cz.ap7mt.eatit.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import cz.ap7mt.eatit.domain.model.Settings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.repository(file: File = File(folder.root, "settings.preferences_pb")) =
        DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        )

    @Test
    fun defaultsBeforeAnythingIsSaved() = runTest {
        assertEquals(Settings(notificationsEnabled = false, thresholdDays = 2), repository().settings.first())
    }

    @Test
    fun savedThresholdIsReadBack() = runTest {
        val repository = repository()

        repository.setThresholdDays(5)

        assertEquals(5, repository.settings.first().thresholdDays)
    }

    @Test
    fun unsupportedThresholdIsRejected() = runTest {
        val repository = repository()

        val error = runCatching { repository.setThresholdDays(4) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(2, repository.settings.first().thresholdDays)
    }
}
