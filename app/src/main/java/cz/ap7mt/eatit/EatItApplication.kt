package cz.ap7mt.eatit

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Entry point of the Hilt dependency graph; created once per app process. */
@HiltAndroidApp
class EatItApplication : Application()
