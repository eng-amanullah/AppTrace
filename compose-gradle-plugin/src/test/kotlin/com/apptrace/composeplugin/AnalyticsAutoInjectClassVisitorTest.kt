package com.apptrace.composeplugin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

class AnalyticsAutoInjectClassVisitorTest {

    @Test
    fun instrumentsOnlyLogEventMethodAndCallsAppTraceLogEvent() {
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC or Opcodes.ACC_FINAL,
            AnalyticsAutoInjectClassVisitor.FIREBASE_ANALYTICS_INTERNAL_NAME,
            null,
            "java/lang/Object",
            null,
        )

        // 1) logEvent(String, Bundle) -> MUST be instrumented
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            AnalyticsAutoInjectClassVisitor.LOG_EVENT_METHOD_NAME,
            AnalyticsAutoInjectClassVisitor.LOG_EVENT_METHOD_DESCRIPTOR,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 3)
            visitEnd()
        }

        // 2) Other method -> MUST be skipped
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            "setUserId",
            "(Ljava/lang/String;)V",
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 2)
            visitEnd()
        }
        cw.visitEnd()

        val transformedCw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        ClassReader(cw.toByteArray()).accept(
            AnalyticsAutoInjectClassVisitor(
                api = Opcodes.ASM9,
                nextVisitor = transformedCw,
            ),
            0,
        )

        val callsByMethod = mutableMapOf<String, MutableList<String>>()
        val ldcByMethod = mutableMapOf<String, MutableList<String>>()
        ClassReader(transformedCw.toByteArray()).accept(
            object : ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(
                    access: Int,
                    name: String,
                    descriptor: String,
                    signature: String?,
                    exceptions: Array<out String>?,
                ): MethodVisitor {
                    val calls = callsByMethod.getOrPut(name) { mutableListOf() }
                    val ldcs = ldcByMethod.getOrPut(name) { mutableListOf() }
                    return object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitLdcInsn(value: Any?) {
                            if (value is String) ldcs.add(value)
                        }

                        override fun visitMethodInsn(
                            opcode: Int,
                            owner: String?,
                            mName: String?,
                            mDesc: String?,
                            isInterface: Boolean,
                        ) {
                            calls.add("$owner.$mName$mDesc")
                        }
                    }
                }
            },
            0,
        )

        val logEventCalls = callsByMethod["logEvent"].orEmpty()
        assertTrue(
            logEventCalls.contains(
                "${AnalyticsAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME}.logEvent${AnalyticsAutoInjectClassVisitor.APPTRACE_LOG_EVENT_DESCRIPTOR}",
            ),
        )
        assertTrue(
            logEventCalls.contains(
                "${AnalyticsAutoInjectClassVisitor.BUNDLE_INTERNAL_NAME}.toString()Ljava/lang/String;",
            ),
        )
        assertTrue(
            ldcByMethod["logEvent"].orEmpty().contains(AnalyticsAutoInjectClassVisitor.ANALYTICS_META_LABEL),
        )
        assertEquals(emptyList<String>(), callsByMethod["setUserId"].orEmpty())
    }
}
