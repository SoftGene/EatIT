package cz.ap7mt.eatit.ui.scanner

/** Whether the scanner may use the camera, and if not, why. */
enum class CameraAccess {
    /** The device has no camera; there is nothing to ask for. */
    NO_CAMERA,
    GRANTED,
    /** The system dialog has not been answered on this screen yet. */
    NOT_ASKED,
    /** Refused once: the system will show its dialog again. */
    DENIED,
    /** Refused for good: only the app settings can change it. */
    BLOCKED,
}

/**
 * Android has no "blocked" flag. It only says whether the app should explain itself
 * ([shouldExplain]), and that is false both before the first question and after a final
 * refusal. [wasAnswered] (the dialog was already answered on this screen) tells them apart.
 */
fun cameraAccess(
    hasCamera: Boolean,
    isGranted: Boolean,
    shouldExplain: Boolean,
    wasAnswered: Boolean,
): CameraAccess = when {
    !hasCamera -> CameraAccess.NO_CAMERA
    isGranted -> CameraAccess.GRANTED
    shouldExplain -> CameraAccess.DENIED
    wasAnswered -> CameraAccess.BLOCKED
    else -> CameraAccess.NOT_ASKED
}
