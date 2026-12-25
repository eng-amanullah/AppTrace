package com.apptrace.composeplugin

import org.junit.Assert.assertEquals
import org.junit.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes

class RecompositionClassVisitorTest {

    @Test
    fun instrumentsComposableMethodAndSkipsPreviewAndNonComposable() {
        val cw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        cw.visit(
            Opcodes.V17,
            Opcodes.ACC_PUBLIC or Opcodes.ACC_FINAL,
            "com/example/HomeScreenKt",
            null,
            "java/lang/Object",
            null,
        )

        // 1) Normal @Composable function (has Composer parameter) -> MUST be instrumented
        cw.visitMethod(
            Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC,
            "ProductCard",
            "(Landroidx/compose/runtime/Composer;I)V",
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 2)
            visitEnd()
        }

        // 2) @Preview composable -> MUST be skipped
        cw.visitMethod(
            Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC,
            "ProductCardPreview",
            "(Landroidx/compose/runtime/Composer;I)V",
            null,
            null,
        ).apply {
            visitAnnotation(RecompositionClassVisitor.PREVIEW_DESCRIPTOR, false)?.visitEnd()
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 2)
            visitEnd()
        }

        // 3) Synthetic $default helper -> MUST be skipped
        cw.visitMethod(
            Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC or Opcodes.ACC_SYNTHETIC,
            "ProductCard\$default",
            "(Landroidx/compose/runtime/Composer;II)V",
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 3)
            visitEnd()
        }

        // 4) Non-composable method -> MUST be skipped
        cw.visitMethod(
            Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC,
            "helper",
            "()V",
            null,
            null,
        ).apply {
            visitCode()
            visitInsn(Opcodes.RETURN)
            visitMaxs(0, 0)
            visitEnd()
        }
        cw.visitEnd()

        val transformedCw = ClassWriter(ClassWriter.COMPUTE_MAXS)
        ClassReader(cw.toByteArray()).accept(
            RecompositionClassVisitor(
                api = Opcodes.ASM9,
                nextVisitor = transformedCw,
                internalClassName = "com/example/HomeScreenKt",
            ),
            0,
        )

        val instrumentedCalls = mutableListOf<Pair<String, String>>()
        ClassReader(transformedCw.toByteArray()).accept(
            object : org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(
                    access: Int,
                    name: String,
                    descriptor: String,
                    signature: String?,
                    exceptions: Array<out String>?,
                ): org.objectweb.asm.MethodVisitor {
                    val constants = mutableListOf<String>()
                    return object : org.objectweb.asm.MethodVisitor(Opcodes.ASM9) {
                        override fun visitLdcInsn(value: Any?) {
                            if (value is String) constants.add(value)
                        }

                        override fun visitMethodInsn(
                            opcode: Int,
                            owner: String?,
                            mName: String?,
                            mDesc: String?,
                            isInterface: Boolean,
                        ) {
                            if (owner == RecompositionClassVisitor.APPTRACE_INTERNAL_NAME &&
                                mName == "trackRecomposition"
                            ) {
                                instrumentedCalls.add(name to constants.joinToString(":"))
                            }
                        }
                    }
                }
            },
            0,
        )

        assertEquals(listOf("ProductCard" to "ProductCard:HomeScreen"), instrumentedCalls)
    }
}
