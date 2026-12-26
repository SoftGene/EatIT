package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.domain.expiry.Digest
import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Inject
import javax.inject.Singleton

/** Tests do not depend on the device's notification settings: [FakeDigestNotifier] keeps what was shown. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NotificationModule::class])
abstract class TestNotificationModule {

    @Binds
    abstract fun bindDigestNotifier(fake: FakeDigestNotifier): DigestNotifier
}

/** Set [isAllowed] to false to act like a user who blocked notifications in Android. */
@Singleton
class FakeDigestNotifier @Inject constructor() : DigestNotifier {

    @Volatile
    var isAllowed: Boolean = true

    val shown = mutableListOf<Digest>()

    override fun show(digest: Digest): Boolean {
        if (isAllowed) shown += digest
        return isAllowed
    }
}
