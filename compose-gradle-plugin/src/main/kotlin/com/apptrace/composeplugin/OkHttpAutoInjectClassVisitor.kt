package com.apptrace.composeplugin

import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Label
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

/**
 * ASM [ClassVisitor] that instruments `okhttp3.OkHttpClient$Builder.build()` in debug builds
 * so every [okhttp3.OkHttpClient] created by the host app (or libraries like Retrofit, Coil,
 * or Apollo) automatically attaches `AppTrace.INSTANCE.okhttpInterceptor()` with zero host code.
 *
 * Skips insertion if any interceptor from `com.apptrace.` is already present on the builder,
 * preventing duplicate capture even if the host also attaches the interceptor manually.
 */
class OkHttpAutoInjectClassVisitor(
    api: Int,
    nextVisitor: ClassVisitor,
) : ClassVisitor(api, nextVisitor) {

    override fun visitMethod(
        access: Int,
        name: String,
        descriptor: String,
        signature: String?,
        exceptions: Array<out String>?,
    ): MethodVisitor {
        val mv = super.visitMethod(access, name, descriptor, signature, exceptions)
        if (name != BUILD_METHOD_NAME || descriptor != BUILD_METHOD_DESCRIPTOR) {
            return mv
        }
        return BuildMethodVisitor(api = api, mv = mv)
    }

    private class BuildMethodVisitor(
        api: Int,
        mv: MethodVisitor,
    ) : MethodVisitor(api, mv) {

        override fun visitCode() {
            super.visitCode()
            val loopLabel = Label()
            val notFoundLabel = Label()
            val foundLabel = Label()
            val doneLabel = Label()

            // List<Interceptor> list = this.interceptors();
            super.visitVarInsn(Opcodes.ALOAD, 0)
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                BUILDER_INTERNAL_NAME,
                "interceptors",
                "()Ljava/util/List;",
                false,
            )
            // Iterator<?> it = list.iterator();
            super.visitMethodInsn(
                Opcodes.INVOKEINTERFACE,
                "java/util/List",
                "iterator",
                "()Ljava/util/Iterator;",
                true,
            )

            // Stack-only loop (zero extra local variables required):
            // while (it.hasNext()) {
            //   if (it.next().getClass().getName().startsWith("com.apptrace.")) goto found;
            // }
            super.visitLabel(loopLabel)
            super.visitInsn(Opcodes.DUP)
            super.visitMethodInsn(
                Opcodes.INVOKEINTERFACE,
                "java/util/Iterator",
                "hasNext",
                "()Z",
                true,
            )
            super.visitJumpInsn(Opcodes.IFEQ, notFoundLabel)

            super.visitInsn(Opcodes.DUP)
            super.visitMethodInsn(
                Opcodes.INVOKEINTERFACE,
                "java/util/Iterator",
                "next",
                "()Ljava/lang/Object;",
                true,
            )
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                "java/lang/Object",
                "getClass",
                "()Ljava/lang/Class;",
                false,
            )
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                "java/lang/Class",
                "getName",
                "()Ljava/lang/String;",
                false,
            )
            super.visitLdcInsn(APPTRACE_PACKAGE_PREFIX)
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                "java/lang/String",
                "startsWith",
                "(Ljava/lang/String;)Z",
                false,
            )
            super.visitJumpInsn(Opcodes.IFNE, foundLabel)
            super.visitJumpInsn(Opcodes.GOTO, loopLabel)

            // Not found: pop iterator, call this.addInterceptor(AppTrace.INSTANCE.okhttpInterceptor())
            super.visitLabel(notFoundLabel)
            super.visitInsn(Opcodes.POP)
            super.visitVarInsn(Opcodes.ALOAD, 0)
            super.visitFieldInsn(
                Opcodes.GETSTATIC,
                APPTRACE_INTERNAL_NAME,
                "INSTANCE",
                "L$APPTRACE_INTERNAL_NAME;",
            )
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                APPTRACE_INTERNAL_NAME,
                "okhttpInterceptor",
                "()Lokhttp3/Interceptor;",
                false,
            )
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                BUILDER_INTERNAL_NAME,
                "addInterceptor",
                "(Lokhttp3/Interceptor;)L$BUILDER_INTERNAL_NAME;",
                false,
            )
            super.visitInsn(Opcodes.POP)
            super.visitJumpInsn(Opcodes.GOTO, doneLabel)

            // Already present: pop iterator and continue with original build() body.
            super.visitLabel(foundLabel)
            super.visitInsn(Opcodes.POP)

            super.visitLabel(doneLabel)
        }
    }

    companion object {
        const val BUILDER_CLASS_NAME = "okhttp3.OkHttpClient\$Builder"
        const val BUILDER_INTERNAL_NAME = "okhttp3/OkHttpClient\$Builder"
        const val BUILD_METHOD_NAME = "build"
        const val BUILD_METHOD_DESCRIPTOR = "()Lokhttp3/OkHttpClient;"
        const val APPTRACE_INTERNAL_NAME = "com/apptrace/AppTrace"
        const val APPTRACE_PACKAGE_PREFIX = "com.apptrace."
    }
}
