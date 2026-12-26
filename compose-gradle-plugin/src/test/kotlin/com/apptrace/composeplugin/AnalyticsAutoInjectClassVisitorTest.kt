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

    @Test
    fun instrumentsMixpanelTrackMethodWithJsonObjectToString() {
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_INTERNAL_NAME,
            null,
            "java/lang/Object",
            null,
        )

        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_METHOD,
            AnalyticsAutoInjectClassVisitor.MIXPANEL_TRACK_DESCRIPTOR,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 3)
            visitEnd()
        }
        cw.visitEnd()

        val transformedCw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        ClassReader(cw.toByteArray()).accept(
            AnalyticsAutoInjectClassVisitor(
                api = Opcodes.ASM9,
                nextVisitor = transformedCw,
                target = AnalyticsAutoInjectClassVisitor.MIXPANEL_TARGET,
            ),
            0,
        )

        val calls = mutableListOf<String>()
        val ldcs = mutableListOf<String>()
        ClassReader(transformedCw.toByteArray()).accept(
            object : ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(
                    access: Int,
                    name: String,
                    descriptor: String,
                    signature: String?,
                    exceptions: Array<out String>?,
                ): MethodVisitor {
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

        assertTrue(
            calls.contains(
                "${AnalyticsAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME}.logEvent${AnalyticsAutoInjectClassVisitor.APPTRACE_LOG_EVENT_DESCRIPTOR}",
            ),
        )
        assertTrue(
            calls.contains(
                "${AnalyticsAutoInjectClassVisitor.JSON_OBJECT_INTERNAL_NAME}.toString()Ljava/lang/String;",
            ),
        )
        assertTrue(ldcs.contains(AnalyticsAutoInjectClassVisitor.MIXPANEL_META_LABEL))
    }

    @Test
    fun instrumentsAllRegisteredAnalyticsTargetsIncludingThreeArgAppsFlyer() {
        AnalyticsAutoInjectClassVisitor.ALL_TARGETS.values.forEach { target ->
            val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, target.internalClassName, null, "java/lang/Object", null)
            val isVoid = target.methodDescriptor.endsWith(")V")
            cw.visitMethod(
                Opcodes.ACC_PUBLIC,
                target.methodName,
                target.methodDescriptor,
                null,
                null,
            ).apply {
                visitCode()
                if (isVoid) {
                    visitInsn(Opcodes.RETURN)
                } else {
                    visitInsn(Opcodes.ACONST_NULL)
                    visitInsn(Opcodes.ARETURN)
                }
                visitMaxs(1, target.paramsLocalSlot + 1)
                visitEnd()
            }
            cw.visitEnd()

            val transformedCw = ClassWriter(ClassWriter.COMPUTE_MAXS)
            ClassReader(cw.toByteArray()).accept(
                AnalyticsAutoInjectClassVisitor(api = Opcodes.ASM9, nextVisitor = transformedCw, target = target),
                0,
            )

            val loadedSlots = mutableListOf<Int>()
            val ldcs = mutableListOf<String>()
            var calledLogEvent = false
            ClassReader(transformedCw.toByteArray()).accept(
                object : ClassVisitor(Opcodes.ASM9) {
                    override fun visitMethod(
                        access: Int,
                        name: String,
                        descriptor: String,
                        signature: String?,
                        exceptions: Array<out String>?,
                    ): MethodVisitor = object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitVarInsn(opcode: Int, varIndex: Int) {
                            if (opcode == Opcodes.ALOAD) loadedSlots.add(varIndex)
                        }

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
                            if (owner == AnalyticsAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME &&
                                mName == "logEvent"
                            ) {
                                calledLogEvent = true
                            }
                        }
                    }
                },
                0,
            )

            assertTrue("Expected logEvent call for ${target.className}", calledLogEvent)
            assertTrue("Expected meta label '${target.metaLabel}' for ${target.className}", ldcs.contains(target.metaLabel))
            assertTrue("Expected name slot ${target.nameLocalSlot} for ${target.className}", loadedSlots.contains(target.nameLocalSlot))
            assertTrue("Expected params slot ${target.paramsLocalSlot} for ${target.className}", loadedSlots.contains(target.paramsLocalSlot))
        }
    }
}
