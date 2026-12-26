package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import cz.ap7mt.eatit.notification.AndroidDigestNotifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {

    @Binds
    abstract fun bindDigestNotifier(impl: AndroidDigestNotifier): DigestNotifier
}
