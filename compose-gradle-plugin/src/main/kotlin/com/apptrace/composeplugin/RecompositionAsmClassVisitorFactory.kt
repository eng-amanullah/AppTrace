package com.apptrace.composeplugin

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import org.objectweb.asm.ClassVisitor

/**
 * AGP bytecode visitor factory that attaches [RecompositionClassVisitor] to host-project
 * classes in debug builds only.
 */
abstract class RecompositionAsmClassVisitorFactory :
    AsmClassVisitorFactory<InstrumentationParameters.None> {

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor,
    ): ClassVisitor {
        return RecompositionClassVisitor(
            api = instrumentationContext.apiVersion.get(),
            nextVisitor = nextClassVisitor,
            internalClassName = classContext.currentClassData.className.replace(oldChar = '.', newChar = '/'),
        )
    }

    override fun isInstrumentable(classData: ClassData): Boolean {
        val name = classData.className
        return !name.startsWith(prefix = "com.apptrace.") &&
            !name.startsWith(prefix = "androidx.") &&
            !name.startsWith(prefix = "android.") &&
            !name.startsWith(prefix = "kotlin.") &&
            !name.startsWith(prefix = "kotlinx.") &&
            !name.startsWith(prefix = "java.") &&
            !name.startsWith(prefix = "javax.") &&
            !name.startsWith(prefix = "com.google.") &&
            !name.startsWith(prefix = "okhttp3.") &&
            !name.startsWith(prefix = "okio.") &&
            !name.startsWith(prefix = "org.jetbrains.") &&
            !name.startsWith(prefix = "org.intellij.")
    }
}
