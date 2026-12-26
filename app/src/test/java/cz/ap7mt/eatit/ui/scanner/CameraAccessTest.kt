package cz.ap7mt.eatit.ui.scanner

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraAccessTest {

    private fun access(
        hasCamera: Boolean = true,
        isGranted: Boolean = false,
        shouldExplain: Boolean = false,
        wasAnswered: Boolean = false,
    ) = cameraAccess(hasCamera, isGranted, shouldExplain, wasAnswered)

    @Test
    fun beforeTheFirstQuestionPermissionIsNotAsked() {
        assertEquals(CameraAccess.NOT_ASKED, access())
    }

    @Test
    fun grantedPermissionWins() {
        assertEquals(CameraAccess.GRANTED, access(isGranted = true))
        assertEquals(CameraAccess.GRANTED, access(isGranted = true, wasAnswered = true))
    }

    @Test
    fun firstRefusalCanBeAskedAgain() {
        assertEquals(CameraAccess.DENIED, access(shouldExplain = true, wasAnswered = true))
    }

    @Test
    fun refusalFromAnEarlierVisitIsRemembered() {
        assertEquals(CameraAccess.DENIED, access(shouldExplain = true))
    }

    @Test
    fun refusalWithoutExplanationIsFinal() {
        assertEquals(CameraAccess.BLOCKED, access(wasAnswered = true))
    }

    @Test
    fun withoutCameraPermissionDoesNotMatter() {
        assertEquals(CameraAccess.NO_CAMERA, access(hasCamera = false))
        assertEquals(CameraAccess.NO_CAMERA, access(hasCamera = false, isGranted = true))
    }
}
