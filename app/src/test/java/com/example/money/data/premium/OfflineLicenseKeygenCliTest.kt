package com.example.money.data.premium

import com.example.money.domain.premium.OfflineLicenseResult
import com.example.money.domain.premium.SubscriptionPlan
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class OfflineLicenseKeygenCliTest {

    @Test
    fun keySignedByLicenseKeygenPassesOfflineVerifier() {
        val node = findNode()
        assumeTrue("Node.js is required for the license-keygen e2e check", node != null)
        val tool = findTool()
        assumeTrue("license-keygen tool is missing", tool != null)

        val workDir = kotlin.io.path.createTempDirectory(prefix = "money-license-").toFile()
        try {
            val keygen = run(node!!, tool!!, listOf("keygen", "--out-dir", workDir.absolutePath))
            assertEquals(keygen.stderr, 0, keygen.exitCode)
            val publicKey = File(workDir, "money-license-public.b64").readText().trim()
            val privateKey = File(workDir, "money-license-private.pem")
            val signed = run(
                node,
                tool,
                listOf(
                    "sign",
                    "--private", privateKey.absolutePath,
                    "--plan", "LIFETIME",
                    "--lifetime",
                    "--sub", "cli-e2e",
                    "--iat", "1700000000000",
                ),
            )
            assertEquals(signed.stderr, 0, signed.exitCode)
            val token = signed.stdout.trim()
            assertTrue(token.startsWith("MONEY1."))

            val verifiedCli = run(
                node,
                tool,
                listOf("verify", "--public", publicKey, "--key", token),
            )
            assertEquals(verifiedCli.stderr, 0, verifiedCli.exitCode)
            assertTrue(verifiedCli.stdout.contains("\"ok\": true"))

            val verifier = OfflineLicenseVerifier(OfflineLicensePublicKey.decode(publicKey)) {
                1_700_000_000_000L
            }
            val result = verifier.verify(token)
            assertTrue(result is OfflineLicenseResult.Valid)
            val payload = (result as OfflineLicenseResult.Valid).payload
            assertEquals(SubscriptionPlan.LIFETIME, payload.plan)
            assertEquals("cli-e2e", payload.subject)
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun findNode(): String? {
        val candidates = listOf("node", "/usr/bin/node", "/usr/local/bin/node")
        return candidates.firstOrNull { command ->
            runCatching {
                val process = ProcessBuilder(command, "--version").start()
                process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0
            }.getOrDefault(false)
        }
    }

    private fun findTool(): File? {
        var dir = File(".").canonicalFile
        repeat(6) {
            val candidate = File(dir, "tools/license-keygen/license-keygen.js")
            if (candidate.isFile) return candidate
            dir = dir.parentFile ?: return null
        }
        return null
    }

    private fun run(node: String, tool: File, args: List<String>): CliResult {
        val process = ProcessBuilder(listOf(node, tool.absolutePath) + args)
            .redirectErrorStream(false)
            .start()
        val finished = process.waitFor(20, TimeUnit.SECONDS)
        val stdout = process.inputStream.readBytes().toString(StandardCharsets.UTF_8)
        val stderr = process.errorStream.readBytes().toString(StandardCharsets.UTF_8)
        return CliResult(if (finished) process.exitValue() else -1, stdout, stderr)
    }

    private data class CliResult(val exitCode: Int, val stdout: String, val stderr: String)
}
