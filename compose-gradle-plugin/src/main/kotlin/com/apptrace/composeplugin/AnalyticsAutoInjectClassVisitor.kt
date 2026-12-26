package com.apptrace.composeplugin

import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Label
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

/**
 * ASM [ClassVisitor] that instruments `com.google.firebase.analytics.FirebaseAnalytics.logEvent(String, Bundle)`
 * in debug builds so Firebase Analytics events automatically appear in AppTrace's **Events** tab
 * with zero host code.
 *
 * Uses `AppTrace.INSTANCE.logEvent(title, subtitle, meta, details)` directly with zero extra local
 * variables and zero changes to AppTrace's public API.
 */
class AnalyticsAutoInjectClassVisitor(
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
        if (name != LOG_EVENT_METHOD_NAME || descriptor != LOG_EVENT_METHOD_DESCRIPTOR) {
            return mv
        }
        return LogEventMethodVisitor(api = api, mv = mv)
    }

    private class LogEventMethodVisitor(
        api: Int,
        mv: MethodVisitor,
    ) : MethodVisitor(api, mv) {

        override fun visitCode() {
            super.visitCode()
            val nameOkLabel = Label()
            val paramsNullLabel = Label()
            val paramsDoneLabel = Label()

            // Receiver: AppTrace.INSTANCE
            super.visitFieldInsn(
                Opcodes.GETSTATIC,
                APPTRACE_INTERNAL_NAME,
                "INSTANCE",
                "L$APPTRACE_INTERNAL_NAME;",
            )

            // Arg 1 (title): name != null ? name : "event"
            super.visitVarInsn(Opcodes.ALOAD, 1)
            super.visitInsn(Opcodes.DUP)
            super.visitJumpInsn(Opcodes.IFNONNULL, nameOkLabel)
            super.visitInsn(Opcodes.POP)
            super.visitLdcInsn(DEFAULT_EVENT_NAME)
            super.visitLabel(nameOkLabel)

            // Arg 2 (subtitle): params != null ? params.toString() : ""
            super.visitVarInsn(Opcodes.ALOAD, 2)
            super.visitJumpInsn(Opcodes.IFNULL, paramsNullLabel)
            super.visitVarInsn(Opcodes.ALOAD, 2)
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                BUNDLE_INTERNAL_NAME,
                "toString",
                "()Ljava/lang/String;",
                false,
            )
            super.visitJumpInsn(Opcodes.GOTO, paramsDoneLabel)
            super.visitLabel(paramsNullLabel)
            super.visitLdcInsn("")
            super.visitLabel(paramsDoneLabel)

            // Arg 3 (meta)
            super.visitLdcInsn(ANALYTICS_META_LABEL)

            // Arg 4 (details)
            super.visitInsn(Opcodes.ACONST_NULL)

            // AppTrace.INSTANCE.logEvent(title, subtitle, meta, details)
            super.visitMethodInsn(
                Opcodes.INVOKEVIRTUAL,
                APPTRACE_INTERNAL_NAME,
                "logEvent",
                APPTRACE_LOG_EVENT_DESCRIPTOR,
                false,
            )
        }
    }

    companion object {
        const val FIREBASE_ANALYTICS_CLASS_NAME = "com.google.firebase.analytics.FirebaseAnalytics"
        const val FIREBASE_ANALYTICS_INTERNAL_NAME = "com/google/firebase/analytics/FirebaseAnalytics"
        const val LOG_EVENT_METHOD_NAME = "logEvent"
        const val LOG_EVENT_METHOD_DESCRIPTOR = "(Ljava/lang/String;Landroid/os/Bundle;)V"
        const val BUNDLE_INTERNAL_NAME = "android/os/Bundle"
        const val APPTRACE_INTERNAL_NAME = "com/apptrace/AppTrace"
        const val APPTRACE_LOG_EVENT_DESCRIPTOR =
            "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V"
        const val ANALYTICS_META_LABEL = "Firebase Analytics"
        const val DEFAULT_EVENT_NAME = "event"
    }
}
