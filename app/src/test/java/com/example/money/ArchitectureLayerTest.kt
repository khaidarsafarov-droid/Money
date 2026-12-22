package com.example.money

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Enforces the clean architecture layering rule from AGENTS.md / GLOSSARY.md:
 * domain, data, and di packages must never import from com.example.money.ui.*.
 */
class ArchitectureLayerTest {

    @Test
    fun domainDataAndDiDoNotImportUiPackage() {
        val baseDir = resolveMainSourceRoot()
        val restrictedLayers = listOf("domain", "data", "di")
        val violations = mutableListOf<String>()
        var scannedFiles = 0

        for (layer in restrictedLayers) {
            val layerDir = File(baseDir, layer)
            assertTrue("Expected layer directory to exist: ${layerDir.path}", layerDir.isDirectory)
            layerDir.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { file ->
                    scannedFiles++
                    file.readLines().forEachIndexed { index, line ->
                        val trimmed = line.trim()
                        if (trimmed.startsWith("import com.example.money.ui.")) {
                            val relPath = file.relativeTo(baseDir).path.replace('\\', '/')
                            violations += "$relPath:${index + 1}: $trimmed"
                        }
                    }
                }
        }

        assertTrue("Expected to scan Kotlin source files in domain/data/di", scannedFiles > 0)
        assertTrue(
            "Found forbidden ui.* imports in domain/data/di:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    private fun resolveMainSourceRoot(): File {
        val candidates = listOf(
            File("app/src/main/java/com/example/money"),
            File("src/main/java/com/example/money"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate app/src/main/java/com/example/money from ${File(".").absolutePath}")
    }
}
