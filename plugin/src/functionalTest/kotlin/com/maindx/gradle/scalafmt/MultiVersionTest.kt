/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import kotlin.collections.forEach
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.text.contains

@Suppress("FunctionName")
class MultiVersionTest {
    private val gradleVersions = listOf("9.0.0", "8.14.3")

    @Test
    fun `scalafmt works with multiple gradle versions`() {
        val projectDir = createScalaProject()
        createScalafmtConfig(projectDir, "align.preset = more")
        createSourceFile(projectDir, "main", "Foo.scala", "object Foo")

        val results = runGradleWithVersions(projectDir, arguments = listOf("scalafmt"), gradleVersions)

        results.forEach { (_, result) ->
            assertTrue(
                result.output.contains("BUILD SUCCESSFUL"),
            )
        }
    }

    @Test
    fun `scalafmtCheck works with multiple gradle versions`() {
        val projectDir = createScalaProject()
        createScalafmtConfig(projectDir, "align.preset = more")
        createSourceFile(
            projectDir,
            "main",
            "Foo.scala",
            """
            object Foo

            """.trimIndent(),
        )

        val results = runGradleWithVersions(projectDir, arguments = listOf("scalafmtCheck"), gradleVersions)

        results.forEach { (_, result) ->
            assertTrue(
                result.output.contains("BUILD SUCCESSFUL"),
            )
        }
    }
}
