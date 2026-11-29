package com.pamn.gamematch.data.remote.auth

import com.pamn.gamematch.data.remote.api.TwitchAuthApiService
import com.pamn.gamematch.data.remote.dto.igdb.TwitchTokenResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class IgdbTokenProviderTest {

    @Test
    fun `getAccessToken solicita token a Twitch y lo reutiliza desde cache`() = runTest {
        val twitchApi = mockk<TwitchAuthApiService>()
        coEvery { twitchApi.getAccessToken(any(), any(), any()) } returns TwitchTokenResponseDto(
            accessToken = "token_abc_123",
            expiresIn = 3600L,
            tokenType = "bearer"
        )

        val provider = IgdbTokenProvider(twitchApi)

        val firstToken = provider.getAccessToken()
        val secondToken = provider.getAccessToken()

        assertEquals("token_abc_123", firstToken)
        assertEquals("token_abc_123", secondToken)
        coVerify(exactly = 1) { twitchApi.getAccessToken(any(), any(), any()) }
    }

    @Test
    fun `getAccessToken con forceRefresh true renueva el token ignorando cache`() = runTest {
        val twitchApi = mockk<TwitchAuthApiService>()
        coEvery { twitchApi.getAccessToken(any(), any(), any()) } returnsMany listOf(
            TwitchTokenResponseDto("token_viejo", 3600L, "bearer"),
            TwitchTokenResponseDto("token_nuevo", 3600L, "bearer")
        )

        val provider = IgdbTokenProvider(twitchApi)

        assertEquals("token_viejo", provider.getAccessToken())
        assertEquals("token_nuevo", provider.getAccessToken(forceRefresh = true))
        coVerify(exactly = 2) { twitchApi.getAccessToken(any(), any(), any()) }
    }
}