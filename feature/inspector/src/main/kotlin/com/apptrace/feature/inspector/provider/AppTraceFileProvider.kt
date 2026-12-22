package com.apptrace.feature.inspector.provider

import androidx.core.content.FileProvider

/**
 * Dedicated [FileProvider] subclass preventing manifest-merge conflicts
 * when a host app already declares `androidx.core.content.FileProvider`.
 */
class AppTraceFileProvider : FileProvider()
