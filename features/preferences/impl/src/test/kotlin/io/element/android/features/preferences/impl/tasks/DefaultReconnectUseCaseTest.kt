/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.tasks

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.element.android.features.preferences.impl.DefaultCacheService
import io.element.android.libraries.matrix.test.A_SESSION_ID
import io.element.android.libraries.matrix.test.FakeMatrixClient
import io.element.android.libraries.sessionstorage.test.InMemorySessionStore
import io.element.android.libraries.sessionstorage.test.aSessionData
import io.element.android.tests.testutils.lambda.lambdaRecorder
import io.element.android.tests.testutils.testCoroutineDispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DefaultReconnectUseCaseTest {
    @Test
    fun `reconnect stores the new address and restarts the session`() = runTest {
        val sessionData = aSessionData(sessionId = A_SESSION_ID.value)
        val sessionStore = InMemorySessionStore(initialList = listOf(sessionData))
        val destroyLambda = lambdaRecorder<Unit> { }
        val matrixClient = FakeMatrixClient(
            sessionId = A_SESSION_ID,
            destroyLambda = destroyLambda,
        )
        val cacheService = DefaultCacheService()
        val sut = DefaultReconnectUseCase(
            matrixClient = matrixClient,
            sessionStore = sessionStore,
            defaultCacheService = cacheService,
            coroutineDispatchers = testCoroutineDispatchers(),
        )

        cacheService.clearedCacheEventFlow.test {
            val result = sut(A_SESSION_ID, "https://matrix.local.whuanle.cn/")

            assertThat(result.isSuccess).isTrue()
            assertThat(sessionStore.getSession(A_SESSION_ID.value)?.homeserverUrl).isEqualTo("https://matrix.local.whuanle.cn")
            destroyLambda.assertions().isCalledOnce()
            assertThat(awaitItem()).isEqualTo(A_SESSION_ID)
        }
    }

    @Test
    fun `reconnect with an invalid address returns a failure and keeps the client`() = runTest {
        val sessionData = aSessionData(sessionId = A_SESSION_ID.value)
        val sessionStore = InMemorySessionStore(initialList = listOf(sessionData))
        val destroyLambda = lambdaRecorder<Unit> { }
        val matrixClient = FakeMatrixClient(
            sessionId = A_SESSION_ID,
            destroyLambda = destroyLambda,
        )
        val sut = DefaultReconnectUseCase(
            matrixClient = matrixClient,
            sessionStore = sessionStore,
            defaultCacheService = DefaultCacheService(),
            coroutineDispatchers = testCoroutineDispatchers(),
        )

        val result = sut(A_SESSION_ID, "matrix.local.whuanle.cn")

        assertThat(result.isFailure).isTrue()
        assertThat(sessionStore.getSession(A_SESSION_ID.value)?.homeserverUrl).isEqualTo("aHomeserverUrl")
        destroyLambda.assertions().isNeverCalled()
    }
}
