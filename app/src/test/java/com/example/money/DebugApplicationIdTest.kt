package com.example.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DebugApplicationIdTest {

    @Test
    fun debugBuildKeepsLegacyPackageWhileReleaseStaysOnPlayId() {
        assertEquals("com.example.money", BuildConfig.APPLICATION_ID)
        val gradle = sequenceOf(
            File("build.gradle.kts"),
            File("app/build.gradle.kts"),
        ).first { it.isFile }.readText()
        assertTrue(gradle.contains("variant.applicationId.set(\"com.example.money\")"))
        assertTrue(gradle.contains("applicationId = \"com.finhome.money\""))
    }
}
