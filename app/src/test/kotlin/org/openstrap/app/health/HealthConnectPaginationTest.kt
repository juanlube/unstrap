package org.openstrap.app.health

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthConnectPaginationTest {
    @Test fun `null and empty tokens both terminate the read`() = runTest {
        for (end in listOf(null, "")) {
            val calls = mutableListOf<String?>()
            val result = readHealthConnectPages<Int> { token ->
                calls += token
                listOf(1) to end
            }
            assertEquals(listOf(1), result)
            assertEquals(listOf<String?>(null), calls)
        }
    }

    @Test fun `multiple pages preserve every record`() = runTest {
        val calls = mutableListOf<String?>()
        val result = readHealthConnectPages<Int> { token ->
            calls += token
            when (token) {
                null -> listOf(1) to "a"
                "a" -> listOf(2) to "b"
                "b" -> listOf(3) to ""
                else -> error("Unexpected token")
            }
        }
        assertEquals(listOf(1, 2, 3), result)
        assertEquals(listOf(null, "a", "b"), calls)
    }

    @Test fun `token cycles fail instead of returning incomplete records`() = runTest {
        for (tokens in listOf(listOf("a", "a"), listOf("a", "b", "a"))) {
            val iterator = tokens.iterator()
            var calls = 0
            val result = runCatching {
                readHealthConnectPages<Int> {
                    calls++
                    listOf(calls) to iterator.next()
                }
            }
            assertTrue(result.exceptionOrNull() is IllegalStateException)
            assertEquals(tokens.size, calls)
        }
    }

    @Test fun `quota errors retry only within the bounded budget`() {
        val quota = IllegalStateException("Request rejected. Rate limited request quota has been exceeded.")
        val wrapped = IllegalStateException("Provider failed", quota)
        for (attempt in 0 until AutoHealthConnect.MAX_QUOTA_RETRIES) {
            assertTrue(AutoHealthConnect.shouldRetry(wrapped, attempt))
        }
        assertFalse(AutoHealthConnect.shouldRetry(quota, AutoHealthConnect.MAX_QUOTA_RETRIES))
        assertFalse(AutoHealthConnect.shouldRetry(SecurityException("Permission denied"), 0))
        assertFalse(AutoHealthConnect.shouldRetry(IllegalStateException("Repeated pagination token"), 0))
    }
}
