package com.apptrace.composeplugin

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import org.objectweb.asm.ClassVisitor

/**
 * AGP bytecode visitor factory that attaches:
 * - [OkHttpAutoInjectClassVisitor] to `okhttp3.OkHttpClient$Builder` for zero-line HTTP capture
 * - [AnalyticsAutoInjectClassVisitor] to `com.google.firebase.analytics.FirebaseAnalytics` for zero-line event capture
 * - [RecompositionClassVisitor] to host-project classes for automatic Compose & Screen tracking
 *
 * Runs in debug builds only; release builds are completely untouched.
 */
abstract class RecompositionAsmClassVisitorFactory :
    AsmClassVisitorFactory<InstrumentationParameters.None> {

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor,
    ): ClassVisitor {
        val className = classContext.currentClassData.className
        if (className == OkHttpAutoInjectClassVisitor.BUILDER_CLASS_NAME) {
            return OkHttpAutoInjectClassVisitor(
                api = instrumentationContext.apiVersion.get(),
                nextVisitor = nextClassVisitor,
            )
        }
        if (className == AnalyticsAutoInjectClassVisitor.FIREBASE_ANALYTICS_CLASS_NAME) {
            return AnalyticsAutoInjectClassVisitor(
                api = instrumentationContext.apiVersion.get(),
                nextVisitor = nextClassVisitor,
            )
        }
        return RecompositionClassVisitor(
            api = instrumentationContext.apiVersion.get(),
            nextVisitor = nextClassVisitor,
            internalClassName = className.replace(oldChar = '.', newChar = '/'),
        )
    }

    override fun isInstrumentable(classData: ClassData): Boolean {
        val name = classData.className
        if (name == OkHttpAutoInjectClassVisitor.BUILDER_CLASS_NAME ||
            name == AnalyticsAutoInjectClassVisitor.FIREBASE_ANALYTICS_CLASS_NAME
        ) {
            return true
        }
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
