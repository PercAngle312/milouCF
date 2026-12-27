package com.santiifm.milou.data.service

import org.junit.Assert.*
import org.junit.Test

class ArchiveSafetyTest {
    @Test fun nestedRomNames() {
        assertEquals("Game (USA).nds", safeEntryName("folder/Game (USA).nds"))
    }

    @Test fun rejectsTraversalAndSaves() {
        for (path in listOf("../rom", "foo/../../save", "/absolute", "C:\\bad", "folder/..",
            "nested\\..\\bad", "old.sav", "install.apk", "file\u0000.zip", "folder//file")) {
            assertTrue(path, runCatching { safeEntryName(path) }.isFailure)
        }
    }
}
