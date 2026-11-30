/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.tasks

import dev.zacsweers.metro.ContributesBinding
import io.element.android.features.preferences.impl.DefaultCacheService
import io.element.android.features.preferences.impl.normalizedServerAddress
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.core.extensions.runCatchingExceptions
import io.element.android.libraries.di.SessionScope
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.sessionstorage.api.SessionStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import timber.log.Timber

interface ReconnectUseCase {
    /**
     * Store [homeserverUrl] for [sessionId] and reconnect the session against it.
     *
     * The client is destroyed and rebuilt from the stored session; the access token is kept.
     */
    suspend operator fun invoke(sessionId: SessionId, homeserverUrl: String): Result<Unit>
}

@ContributesBinding(SessionScope::class)
class DefaultReconnectUseCase(
    private val matrixClient: MatrixClient,
    private val sessionStore: SessionStore,
    private val defaultCacheService: DefaultCacheService,
    private val coroutineDispatchers: CoroutineDispatchers,
) : ReconnectUseCase {
    override suspend fun invoke(sessionId: SessionId, homeserverUrl: String): Result<Unit> {
        return withContext(coroutineDispatchers.io) {
            runCatchingExceptions {
                val normalizedUrl = requireNotNull(normalizedServerAddress(homeserverUrl)) {
                    "Invalid homeserver URL: $homeserverUrl"
                }
                val sessionData = sessionStore.getSession(sessionId.value)
                    ?: error("Unknown session: $sessionId")
                Timber.d("Reconnecting session $sessionId to $normalizedUrl")
                sessionStore.updateData(sessionData.copy(homeserverUrl = normalizedUrl))
                // Close the current client before the app restores a new one from the updated session,
                // since clients of a session must not open the same local store at the same time.
                // Do it in a non cancellable context: if the screen is disposed while reconnecting,
                // the app must still be told to recreate the session.
                withContext(NonCancellable) {
                    matrixClient.destroy()
                    // The same event as the clear cache flow is used to make the app recreate the session.
                    defaultCacheService.onClearedCache(sessionId)
                }
            }
        }
    }
}
