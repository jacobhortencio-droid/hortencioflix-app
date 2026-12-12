package com.hortencioflix.tv

import com.hortencioflix.tv.data.ReleaseArtifact
import com.hortencioflix.tv.data.ReleaseTransport
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.ByteString.Companion.toByteString
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest

class ReleaseTransportTest {
    @get:Rule val folder = TemporaryFolder()
    private val payload = byteArrayOf(1, 2, 3, 4)
    private val hash = MessageDigest.getInstance("SHA-256").digest(payload).toByteString().hex()
    private val artifact = ReleaseArtifact("1.9.139", "Hortencioflix-android.apk", hash, payload.size)

    private fun response(code: Int, bytes: ByteArray, range: String? = null) = OkHttpClient.Builder().addInterceptor { chain ->
        assertEquals("bytes=2-", chain.request().header("Range"))
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
            .code(code).message("Fixture").body(bytes.toResponseBody()).apply {
                if (range != null) header("Content-Range", range)
            }.build()
    }.build()

    @Test fun resumesAndAuthenticatesTheFullFile() {
        val target = folder.newFile().apply { writeBytes(payload.copyOf(2)) }
        val client = response(206, payload.copyOfRange(2, 4), "bytes 2-3/4")
        assertTrue(ReleaseTransport.transfer(client, "https://fixture.invalid/apk", artifact, target, resume = true))
        assertArrayEquals(payload, target.readBytes())
    }

    @Test fun fullResponseReplacesPartialInsteadOfAppending() {
        val target = folder.newFile().apply { writeBytes(byteArrayOf(7, 8)) }
        assertTrue(ReleaseTransport.transfer(response(200, payload), "https://fixture.invalid/apk", artifact, target, resume = true))
        assertArrayEquals(payload, target.readBytes())
    }

    @Test fun wrongRangePreservesPrefixAndBadHashDiscardsFile() {
        val prefix = payload.copyOf(2)
        val suffix = payload.copyOfRange(2, 4)
        val target = folder.newFile().apply { writeBytes(prefix) }
        assertFalse(ReleaseTransport.transfer(response(206, suffix, "bytes 1-2/4"), "https://fixture.invalid/apk", artifact, target, resume = true))
        assertArrayEquals(prefix, target.readBytes())
        assertFalse(ReleaseTransport.transfer(response(206, byteArrayOf(6, 7), "bytes 2-3/4"), "https://fixture.invalid/apk", artifact, target, resume = true))
        assertFalse(target.exists())
    }

    @Test fun missingSnapshotPreservesRangeOnLegacyFeed() {
        val requested = mutableListOf<String>()
        val target = folder.newFile().apply { writeBytes(payload.copyOf(2)) }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requested.add(request.url.encodedPath)
            assertEquals("bytes=2-", request.header("Range"))
            assertEquals("identity", request.header("Accept-Encoding"))
            val builder = Response.Builder().request(request).protocol(Protocol.HTTP_1_1).message("Fixture")
            if (request.url.encodedPath == "/snapshot") {
                builder.code(404).body(byteArrayOf().toResponseBody()).build()
            } else {
                builder.code(206).header("Content-Range", "bytes 2-3/4")
                    .body(payload.copyOfRange(2, 4).toResponseBody()).build()
            }
        }.build()
        assertTrue(ReleaseTransport.transfer(client, "https://fixture.invalid/snapshot", artifact, target,
            resume = true, legacyUrl = "https://fixture.invalid/apk"))
        assertEquals(listOf("/snapshot", "/apk"), requested)
        assertArrayEquals(payload, target.readBytes())
    }

    @Test fun rejectedOrCorruptSnapshotNeverGoesToLegacyFeed() {
        val target = folder.newFile().apply { writeBytes(payload.copyOf(2)) }
        for (status in listOf(403, 200)) {
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                assertEquals("/snapshot", chain.request().url.encodedPath)
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("Fixture")
                    .code(status).body(byteArrayOf(5, 6, 7, 8).toResponseBody()).build()
            }.build()
            assertFalse(ReleaseTransport.transfer(client, "https://fixture.invalid/snapshot", artifact, target,
                resume = true, legacyUrl = "https://fixture.invalid/apk"))
        }
        assertFalse(target.exists())
    }
}
