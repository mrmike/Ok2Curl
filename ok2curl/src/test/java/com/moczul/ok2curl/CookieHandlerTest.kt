package com.moczul.ok2curl

import com.moczul.ok2curl.logger.Logger
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.contains
import org.mockito.Mock
import org.mockito.Mockito.verify
import org.mockito.junit.jupiter.MockitoExtension
import java.io.IOException

@ExtendWith(MockitoExtension::class)
class CookieHandlerTest {

    @Mock
    private lateinit var logger: Logger

    private lateinit var server: MockWebServer
    private lateinit var url: String

    @BeforeEach
    fun setUpOkHttp() {
        server = MockWebServer()
        server.start()
        server.enqueue(MockResponse.Builder().body("ok").build())
        url = server.url("/test").toString()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `should intercept failed request and log error information`() {
        // given
        val request: Request = Request.Builder().url(url).patch(object : RequestBody() {
            override fun contentType(): MediaType? {
                return "application/json".toMediaTypeOrNull()
            }

            override fun writeTo(sink: BufferedSink) {
                throw IOException("exception")
            }
        }).build()
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(CurlInterceptor(logger))
            .cookieJar(createCookieJar())
            .build()

        // when
        try {
            okHttpClient.newCall(request).execute().close()
        } catch (_: IOException) {
        }

        // then
        verify(logger).log(contains("Error"))
    }

    @Test
    fun `should intercept request with application interceptor`() {
        // given
        val request: Request = Request.Builder().url(url).build()
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(CurlInterceptor(logger))
            .cookieJar(createCookieJar())
            .build()

        // when
        okHttpClient.newCall(request).execute().close()

        // then
        val expectedCurl = String.format("curl -X GET \"%s\"", url)
        verify(logger).log(expectedCurl)
    }

    @Test
    fun `should intercept request with SAM logger`() {
        // given
        var loggedCurl: String? = null
        val request: Request = Request.Builder().url(url).build()
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(CurlInterceptor { message -> loggedCurl = message })
            .build()

        // when
        okHttpClient.newCall(request).execute().close()

        // then
        assertEquals("curl -X GET \"$url\"", loggedCurl)
    }

    @Test
    fun `should intercept request with network interceptor`() {
        // given
        val request: Request = Request.Builder().url(url).build()
        val okHttpClient = OkHttpClient.Builder()
            .addNetworkInterceptor(CurlInterceptor(logger))
            .cookieJar(createCookieJar())
            .build()

        // when
        okHttpClient.newCall(request).execute().close()

        // then
        verify(logger).log(contains("-H \"Cookie:foo=bar; banana=rama\""))
    }

    private fun createCookieJar(): CookieJar {
        return object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {}
            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                val foo: Cookie = Cookie.Builder()
                    .name("foo")
                    .value("bar")
                    .domain(url.host)
                    .build()
                val banana: Cookie = Cookie.Builder()
                    .name("banana")
                    .value("rama")
                    .domain(url.host)
                    .build()
                return listOf(foo, banana)
            }
        }
    }
}
