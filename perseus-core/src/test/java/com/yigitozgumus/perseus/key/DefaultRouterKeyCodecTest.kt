package com.yigitozgumus.perseus.key

import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultNavigationKeyCodecTest {

    @Test
    fun encodesAndDecodesDataObjectKeys() {
        val encoded = DefaultNavigationKeyCodec.encode(CodecObjectKey)

        val decoded = DefaultNavigationKeyCodec.decode(encoded)

        assertEquals(CodecObjectKey, decoded)
    }

    @Test
    fun encodesAndDecodesDataClassKeysWithArguments() {
        val key = CodecDetailKey(itemId = 42, title = "Answer")
        val encoded = DefaultNavigationKeyCodec.encode(key)

        val decoded = DefaultNavigationKeyCodec.decode(encoded)

        assertEquals(key, decoded)
        assertTrue(decoded is CodecDetailKey)
    }

    @Test
    fun encodesAndDecodesNestedKeys() {
        val keys = listOf(CodecRoutes.Home, CodecRoutes.Detail(itemId = 7))

        val decoded = keys.map { DefaultNavigationKeyCodec.decode(DefaultNavigationKeyCodec.encode(it)) }

        assertEquals(keys, decoded)
    }
}

sealed interface CodecRoutes : NavigationKey {
    @Serializable
    data object Home : CodecRoutes

    @Serializable
    data class Detail(val itemId: Int) : CodecRoutes
}

@Serializable
data object CodecObjectKey : NavigationKey

@Serializable
data class CodecDetailKey(
    val itemId: Int,
    val title: String,
) : NavigationKey
