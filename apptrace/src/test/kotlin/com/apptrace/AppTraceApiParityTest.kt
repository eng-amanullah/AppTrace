package com.apptrace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppTraceApiParityTest {
    @Test
    fun debugAndNoOpExposeSamePublicFunctions() {
        val debugFile = findSourceFile(
            relativePath = "apptrace/src/main/kotlin/com/apptrace/AppTrace.kt",
        )
        val noOpFile = findSourceFile(
            relativePath = "apptrace-no-op/src/main/kotlin/com/apptrace/AppTrace.kt",
        )
        assertTrue("Debug AppTrace.kt not found", debugFile != null)
        assertTrue("No-op AppTrace.kt not found", noOpFile != null)

        val debugFunctions = extractPublicFunctionNames(file = debugFile!!)
        val noOpFunctions = extractPublicFunctionNames(file = noOpFile!!)
        assertEquals(
            "Public API mismatch between :apptrace and :apptrace-no-op",
            debugFunctions,
            noOpFunctions,
        )
    }

    private fun extractPublicFunctionNames(file: File): Set<String> {
        val regex = Regex(pattern = """^\s*fun\s+([A-Za-z0-9_]+)\s*\(""")
        return file.readLines()
            .mapNotNull { line -> regex.find(line)?.groupValues?.getOrNull(1) }
            .toSet()
    }

    private fun findSourceFile(relativePath: String): File? {
        var current = File(System.getProperty("user.dir"))
        repeat(8) {
            val candidate = File(current, relativePath)
            if (candidate.exists()) return candidate
            current = current.parentFile ?: return null
        }
        return null
    }
}
