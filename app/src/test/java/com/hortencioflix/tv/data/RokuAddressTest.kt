package com.hortencioflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RokuAddressTest {
    @Test fun normalizesPastedAddresses() {
        for (input in listOf("192.168.0.105", "192.168.0.105:8888",
            "http://192.168.0.105:8888", "http://192.168.0.105:8888/restore",
            " 192.168.0.105 ", "https://192.168.0.105/")) {
            assertEquals(input, "192.168.0.105", RokuAddress.host(input))
        }
    }

    @Test fun acceptsOtherPrivateNetworks() {
        for (ip in listOf("10.0.0.2", "172.16.0.2", "172.31.255.254", "169.254.1.2"))
            assertEquals(ip, ip, RokuAddress.host(ip))
    }

    @Test fun rejectsInvalidAndPublicAddresses() {
        for (input in listOf("", "192.168.0.105:8888:8889", "192.168.0.105:65536",
            "192.168.0.105:0", "192.168.0.256", "https://example.com",
            "8.8.8.8", "172.32.0.1", "http://user@192.168.0.105",
            "http://192.168.0.105/?token=x", "ftp://192.168.0.105",
            "192.168.0.105#fragment", "192.168.0.105 123")) {
            assertNull(input, RokuAddress.host(input))
        }
    }
}
