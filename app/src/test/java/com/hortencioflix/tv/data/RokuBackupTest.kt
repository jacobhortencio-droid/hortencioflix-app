package com.hortencioflix.tv.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class RokuBackupTest {
    @Test fun readsLegacyAndroidAndUtf8Bom() {
        val old = """{"app":"hortencioflix","v":1,"prefs":{"audioLang":"por"}}"""
        assertEquals(mapOf("audioLang" to "por"), BackupSnapshot.decode(BackupSnapshot.envelope("\uFEFF$old")).prefs)
    }

    @Test fun readsDeclaredSecondaryProfiles() {
        val text = """{"app":"hortencioflix","v":2,"prefs":{"profile":"p1","profiles":"[{\"id\":\"p1\",\"n\":\"Criança\"}]"},
            "profilePrefs":{"p1":{"progress":"[]","watched":"[\"tt1\"]"}}}"""
        val snapshot = BackupSnapshot.decode(BackupSnapshot.envelope(text))
        assertEquals("""["tt1"]""", snapshot.profiles.getValue("p1")["watched"])
    }

    @Test fun rejectsCrossPlatformEmptyFutureAndUndeclaredProfiles() {
        val invalid = listOf(
            """{"app":"hortencioflix","pairs":[]}""",
            """{"app":"hortencioflix","v":1,"prefs":{}}""",
            """{"app":"hortencioflix","v":5,"prefs":{"theme":"dark"}}""",
            """{"app":"hortencioflix","v":2,"prefs":{"profiles":"[]"},"profilePrefs":{"../other":{"progress":"[]"}}}""",
        )
        for (text in invalid) assertThrows(BackupSnapshot.Invalid::class.java) {
            BackupSnapshot.decode(BackupSnapshot.envelope(text))
        }
    }

    @Test fun backupCryptoRecognizesWrongPasswordAndDamagedEnvelope() {
        val plain = """{"app":"hortencioflix","v":1,"prefs":{"audioLang":"por"}}"""
        val wrapped = JSONObject(BackupCrypto.encrypt(plain, "fixture-only"))
        assertEquals(plain, BackupCrypto.decrypt(wrapped, "fixture-only"))
        assertNull(BackupCrypto.decrypt(wrapped, "incorrect"))
        assertNull(BackupCrypto.decrypt(wrapped.put("iv", "00"), "fixture-only"))
    }

    @Test fun recognizesLegacySyncSnapshotAndRequiresAValidStructure() {
        assertNotNull(RokuSync.parseSnapshot("""{"progress":[],"watched":[]}"""))
        assertNotNull(RokuSync.parseSnapshot("""{"app":"hortencioflix-roku","v":1,"ok":true,"progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"ok":false,"progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"app":"other","progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"progress":{},"watched":[]}"""))
        assertTrue(RokuSync.validCode("0045"))
        assertFalse(RokuSync.validCode("12345"))
    }

    @Test fun versionTwoRequiresMainProfileAndRevision() {
        assertNotNull(RokuSync.parseSnapshot("""{"app":"hortencioflix-roku","v":2,"ok":true,"profile":"main","revision":"123-456","progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"v":2,"profile":"p1","revision":"123-456","progress":[],"watched":[]}"""))
        assertNull(RokuSync.parseSnapshot("""{"v":2,"profile":"main","progress":[],"watched":[]}"""))
        assertTrue(RokuSync.accepted("""{"ok":true,"v":2,"revision":"123-456"}""", "123-456"))
        assertFalse(RokuSync.accepted("""{"ok":true,"v":2,"revision":"123-789"}""", "123-456"))
        assertFalse(RokuSync.accepted("""{"ok":true}""", "123-456"))
        assertFalse(RokuSync.accepted("invalid", "123-456"))
    }

    @Test fun discoveryAssociatesTheAdvertisedLocationWithItsSender() {
        val base = "HTTP/1.1 200 OK\r\nST: roku:ecp\r\nLOCATION: http://"
        assertEquals("192.168.1.10", RokuConnection.readAdvertisement(base + "192.168.1.10:8060/\r\n", "192.168.1.10"))
        assertNull(RokuConnection.readAdvertisement(base + "192.168.1.11:8060/\r\n", "192.168.1.10"))
        assertNull(RokuConnection.readAdvertisement(base + "1.2.3.4:8060/\r\n", "1.2.3.4"))
    }
}
