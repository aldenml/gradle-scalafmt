/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.gradle.api.GradleException
import java.nio.file.Path
import kotlin.io.path.absolutePathString

class ScalafmtException(
    val unformattedFiles: List<Path>,
) : GradleException() {
    override val message: String
        get() {
            val parts = listOf("Files incorrectly formatted:") + unformattedFiles.map { it.absolutePathString() }

            return parts.joinToString(System.lineSeparator())
        }
}
