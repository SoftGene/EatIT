package cz.ap7mt.eatit.notification

import cz.ap7mt.eatit.domain.expiry.Digest
import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import javax.inject.Inject

/** The notification itself comes in the next step; until then nothing is shown. */
class AndroidDigestNotifier @Inject constructor() : DigestNotifier {

    override fun show(digest: Digest): Boolean = false
}
