package com.apptrace.composeplugin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

class OkHttpAutoInjectClassVisitorTest {

    @Test
    fun instrumentsOnlyBuildMethodWithDuplicateGuardAndInterceptorInjection() {
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC or Opcodes.ACC_FINAL,
            OkHttpAutoInjectClassVisitor.BUILDER_INTERNAL_NAME,
            null,
            "java/lang/Object",
            null,
        )

        // 1) build() -> MUST be instrumented
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            OkHttpAutoInjectClassVisitor.BUILD_METHOD_NAME,
            OkHttpAutoInjectClassVisitor.BUILD_METHOD_DESCRIPTOR,
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.ACONST_NULL)
            visitInsn(Opcodes.ARETURN)
            visitMaxs(1, 1)
            visitEnd()
        }

        // 2) Other method -> MUST be skipped
        cw.visitMethod(
            Opcodes.ACC_PUBLIC,
            "retryOnConnectionFailure",
            "(Z)Lokhttp3/OkHttpClient\$Builder;",
            null,
            null,
        ).apply {
            visitCode()
            visitVarInsn(Opcodes.ALOAD, 0)
            visitInsn(Opcodes.ARETURN)
            visitMaxs(1, 2)
            visitEnd()
        }
        cw.visitEnd()

        val transformedCw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        ClassReader(cw.toByteArray()).accept(
            OkHttpAutoInjectClassVisitor(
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
                            calls.add("$owner.$mName")
                        }
                    }
                }
            },
            0,
        )

        val buildCalls = callsByMethod["build"].orEmpty()
        assertTrue(buildCalls.contains("${OkHttpAutoInjectClassVisitor.BUILDER_INTERNAL_NAME}.interceptors"))
        assertTrue(buildCalls.contains("${OkHttpAutoInjectClassVisitor.APPTRACE_INTERNAL_NAME}.okhttpInterceptor"))
        assertTrue(buildCalls.contains("${OkHttpAutoInjectClassVisitor.BUILDER_INTERNAL_NAME}.addInterceptor"))
        assertEquals(
            listOf(OkHttpAutoInjectClassVisitor.APPTRACE_PACKAGE_PREFIX),
            ldcByMethod["build"].orEmpty(),
        )
        assertEquals(emptyList<String>(), callsByMethod["retryOnConnectionFailure"].orEmpty())
    }
}
