package com.yigitozgumus.perseus.internal

import com.yigitozgumus.perseus.PerseusNavigationOwner
import com.yigitozgumus.perseus.PerseusResult
import com.yigitozgumus.perseus.ScopeNavigationHandle
import com.yigitozgumus.perseus.SingleStackSpec
import com.yigitozgumus.perseus.awaitResult
import com.yigitozgumus.perseus.createTestPerseusNavigationOwner
import com.yigitozgumus.perseus.key.NavigationKey
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScopeResultCancellationTest {

    private val owner: PerseusNavigationOwner =
        createTestPerseusNavigationOwner(SingleStackSpec(ScopeResultHome))

    private fun pushScope(): ScopeNavigationHandle =
        owner.scopeNavigator.pushScopeForResult(SingleStackSpec(ScopeResultCheckout))

    @Test
    fun removeScopeWithoutResultCancelsHandle() {
        val handle = pushScope()
        owner.scopeNavigator.removeScope(handle.scopeId)
        assertCompletesWith(PerseusResult.Cancelled, handle)
    }

    @Test
    fun removeScopeWithResultDeliversResult() {
        val handle = pushScope()
        owner.scopeNavigator.removeScope(handle.scopeId, "paid")
        assertCompletesWith(PerseusResult.Success("paid"), handle)
    }

    @Test
    fun setRootScopeCancelsEveryPushedScope() {
        val handles = listOf(pushScope(), pushScope())
        owner.scopeNavigator.setRootScope(SingleStackSpec(ScopeResultHome))
        handles.forEach { assertCompletesWith(PerseusResult.Cancelled, it) }
    }

    @Test
    fun replaceCurrentScopeCancelsOnlyReplacedScope() {
        val parent = pushScope()
        val replaced = pushScope()
        owner.scopeNavigator.replaceCurrentScope(SingleStackSpec(ScopeResultHome))
        assertCompletesWith(PerseusResult.Cancelled, replaced)
        assertNull(runBlocking { withTimeoutOrNull(100) { parent.awaitResult<String>() } })
    }

    private fun assertCompletesWith(expected: PerseusResult<String>, handle: ScopeNavigationHandle) {
        assertEquals(expected, runBlocking { withTimeout(1_000) { handle.awaitResult<String>() } })
    }
}

@Serializable
private data object ScopeResultHome : NavigationKey

@Serializable
private data object ScopeResultCheckout : NavigationKey
