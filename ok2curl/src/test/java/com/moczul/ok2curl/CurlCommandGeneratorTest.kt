package com.moczul.ok2curl

import com.moczul.ok2curl.modifier.HeaderModifier
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class CurlCommandGeneratorTest {

    private val configuration = Configuration()

    @Test
    fun `should generate simple GET command`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder().url("http://example.com/").build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl -X GET \"http://example.com/\"", command)
    }

    @Test
    fun `should generate get command with headers`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("Accept", "application/json")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl -X GET -H \"Accept:application/json\" \"http://example.com/\"", command)
    }

    @Test
    fun `should generate GET command with cache-control header`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .cacheControl(oneDayCache())
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"Cache-Control:max-age=86400, only-if-cached\" \"http://example.com/\"",
            command,
        )
    }

    @Test
    fun `should generate POST command with body`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder().url("http://example.com/").post(body()).build()

        // when
        val command = curlGenerator.generate(request)

        // then
        val expected =
            "curl -X POST -H \"Content-Type:application/x-www-form-urlencoded\" -d 'key1=value1' \"http://example.com/\""
        assertEquals(expected, command)
    }

    @Test
    fun `should not duplicate content-type header when present with different casing`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("content-type", "application/x-www-form-urlencoded")
            .post(body())
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        val expected =
            "curl -X POST -H \"content-type:application/x-www-form-urlencoded\" -d 'key1=value1' \"http://example.com/\""
        assertEquals(expected, command)
    }

    @Test
    fun postRequestBodyWithNullMediaType() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val body = "StringBody".toRequestBody(contentType = null)
        val request: Request = Request.Builder().url("http://example.com/").post(body).build()

        // when
        val command = curlGenerator.generate(request)

        // then
        val expected = "curl -X POST -d 'StringBody' \"http://example.com/\""
        assertEquals(expected, command)
    }

    @Test
    fun `should generate GET command with multi-value header`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .addHeader("Cookie", "FIRST=foo")
            .addHeader("Cookie", "SECOND=bar")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"Cookie:FIRST=foo\" -H \"Cookie:SECOND=bar\" \"http://example.com/\"",
            command,
        )
    }

    @Test
    fun `should generate GET command with insecure flag`() {
        // given
        val insecureConfig = Configuration(flags = Flags.builder().insecure().build())
        val curlGenerator = CurlCommandGenerator(insecureConfig)
        val request: Request = Request.Builder().url("http://example.com/").build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl --insecure -X GET \"http://example.com/\"", command)
    }

    @Test
    fun `should generate GET command with connect-timeout flag`() {
        // given
        val timeoutConfig = Configuration(flags = Flags.builder().connectTimeout(120).build())
        val curlGenerator = CurlCommandGenerator(timeoutConfig)
        val request: Request = Request.Builder().url("http://example.com/").build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl --connect-timeout 120 -X GET \"http://example.com/\"", command)
    }

    @Test
    fun `should generate GET command using specific delimiter`() {
        // given
        val delimiterConfig = Configuration(delimiter = " \\\n")
        val curlGenerator = CurlCommandGenerator(delimiterConfig)
        val request: Request = Request.Builder().url("http://example.com/").build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl \\\n-X GET \\\n\"http://example.com/\"", command)
    }

    @Test
    fun `should generate POST command with specified components`() {
        // given
        val simpleConfig = Configuration(
            components = listOf(
                CommandComponent.Curl,
                CommandComponent.Method,
                CommandComponent.Url,
            ),
        )
        val curlGenerator = CurlCommandGenerator(simpleConfig)
        val request: Request = Request.Builder()
            .url("https://github.com")
            .cacheControl(oneDayCache())
            .post(body())
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl -X POST \"https://github.com/\"", command)
    }

    @Test
    fun `should escape single quote in body so the command stays quoted`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val json = """{"name":"'s-Hertogenbosch"}"""
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X POST -H \"Content-Type:application/json; charset=utf-8\" " +
                "-d '{\"name\":\"'\\''s-Hertogenbosch\"}' \"http://example.com/\"",
            command
        )
    }

    @Test
    fun `should escape double quote in header value`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("If-Match", "\"etag-1\"")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals("curl -X GET -H \"If-Match:\\\"etag-1\\\"\" \"http://example.com/\"", command)
    }

    @Test
    fun `should escape dollar sign in header value`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("Authorization", "Basic \$HOME")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"Authorization:Basic \\\$HOME\" \"http://example.com/\"",
            command
        )
    }

    @Test
    fun `should escape multiple single quotes and preserve backslashes and shell metacharacters in body`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val rawBody = """'a'\'b' \n ${'$'}HOME `whoami` "quoted""""
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .post(rawBody.toRequestBody(contentType = null))
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X POST -d ''\\''a'\\''\\'\\''b'\\'' \\n \$HOME `whoami` \"quoted\"' \"http://example.com/\"",
            command,
        )
    }

    @Test
    fun `should escape backtick in header value`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("X-Cmd", "`whoami`")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"X-Cmd:\\`whoami\\`\" \"http://example.com/\"",
            command,
        )
    }

    @Test
    fun `should escape backslash and combinations with special characters in header value`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("X-Mixed", "a\\b\\\"c\\\$d\\`e\\")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"X-Mixed:a\\\\b\\\\\\\"c\\\\\\\$d\\\\\\`e\\\\\" \"http://example.com/\"",
            command,
        )
    }

    @Test
    fun `should escape special characters in header name`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("X-\$Name`Test", "value")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"X-\\\$Name\\`Test:value\" \"http://example.com/\"",
            command,
        )
    }

    @Test
    fun `should escape special characters in url`() {
        // given
        val curlGenerator = CurlCommandGenerator(configuration)
        val request: Request = Request.Builder()
            .url("http://example.com/items?\$filter=name&\$top=10&q=\$(id)")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET \"http://example.com/items?\\\$filter=name&\\\$top=10&q=\\\$(id)\"",
            command,
        )
    }

    @Test
    fun `should escape header value produced by header modifier`() {
        // given
        val modifier = object : HeaderModifier {
            override fun matches(header: Header): Boolean = header.name == "Authorization"
            override fun modify(header: Header): Header = Header(header.name, "Bearer \"\$TOKEN\"")
        }
        val curlGenerator = CurlCommandGenerator(Configuration(headerModifiers = listOf(modifier)))
        val request: Request = Request.Builder()
            .url("http://example.com/")
            .header("Authorization", "secret")
            .build()

        // when
        val command = curlGenerator.generate(request)

        // then
        assertEquals(
            "curl -X GET -H \"Authorization:Bearer \\\"\\\$TOKEN\\\"\" \"http://example.com/\"",
            command,
        )
    }

    private companion object {
        fun body() = FormBody.Builder().add("key1", "value1").build()

        fun oneDayCache() =
            CacheControl.Builder().maxAge(1, TimeUnit.DAYS).onlyIfCached().build()
    }
}
