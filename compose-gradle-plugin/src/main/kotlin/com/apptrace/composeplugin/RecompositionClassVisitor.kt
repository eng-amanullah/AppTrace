package com.apptrace.composeplugin

import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

/**
 * ASM [ClassVisitor] that detects compiled `@Composable` methods (by `Composer` parameter
 * descriptor) and injects `AppTrace.INSTANCE.trackRecomposition(name, tag)` at method entry.
 *
 * Works across Kotlin versions without coupling to Kotlin compiler IR internals.
 */
class RecompositionClassVisitor(
    api: Int,
    nextVisitor: ClassVisitor,
    private val internalClassName: String,
) : ClassVisitor(api, nextVisitor) {

    private val tag: String = internalClassName
        .substringAfterLast(delimiter = '/')
        .substringBefore(delimiter = '$')
        .removeSuffix(suffix = "Kt")
        .ifBlank { "Compose" }

    override fun visitMethod(
        access: Int,
        name: String,
        descriptor: String,
        signature: String?,
        exceptions: Array<out String>?,
    ): MethodVisitor {
        val mv = super.visitMethod(access, name, descriptor, signature, exceptions)
        if (!shouldCandidateMethod(access = access, name = name, descriptor = descriptor)) {
            return mv
        }
        return RecompositionMethodVisitor(
            api = api,
            mv = mv,
            composableName = name,
            tag = tag,
        )
    }

    private fun shouldCandidateMethod(
        access: Int,
        name: String,
        descriptor: String,
    ): Boolean {
        if ((access and Opcodes.ACC_ABSTRACT) != 0) return false
        if ((access and Opcodes.ACC_NATIVE) != 0) return false
        if ((access and Opcodes.ACC_SYNTHETIC) != 0) return false
        if ((access and Opcodes.ACC_BRIDGE) != 0) return false
        if (name.startsWith(prefix = "<")) return false
        if (name.contains(char = '$')) return false
        if (name == "invoke") return false
        return descriptor.contains(other = COMPOSER_DESCRIPTOR)
    }

    private class RecompositionMethodVisitor(
        api: Int,
        mv: MethodVisitor,
        private val composableName: String,
        private val tag: String,
    ) : MethodVisitor(api, mv) {

        private var isPreview: Boolean = false

        override fun visitAnnotation(descriptor: String?, visible: Boolean): AnnotationVisitor? {
            if (descriptor == PREVIEW_DESCRIPTOR) {
                isPreview = true
            }
            return super.visitAnnotation(descriptor, visible)
        }

        override fun visitCode() {
            super.visitCode()
            if (isPreview) return
            super.visitFieldInsn(
                Opcodes.GETSTATIC,
                APPTRACE_INTERNAL_NAME,
                "INSTANCE",
                "L$APPTRACE_INTERNAL_NAME;",
            )
            super.visitLdcInsn(composableName)
            super.visitLdcInsn(tag)
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                APPTRACE_INTERNAL_NAME,
                "trackRecomposition",
                "(Ljava/lang/String;Ljava/lang/String;)V",
                false,
            )
        }
    }

    companion object {
        const val COMPOSER_DESCRIPTOR = "Landroidx/compose/runtime/Composer;"
        const val PREVIEW_DESCRIPTOR = "Landroidx/compose/ui/tooling/preview/Preview;"
        const val APPTRACE_INTERNAL_NAME = "com/apptrace/AppTrace"
    }
}
