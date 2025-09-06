/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Suppress("FunctionName")
class ScalafmtPluginFunctionalTest {
    @Test
    fun `can run scalafmt task`() {
        val projectDir = createScalaProject()
        createScalafmtConfig(projectDir, "align.preset = more")
        createSourceFile(projectDir, "main", "Foo.scala", "object Foo")
        val result = runGradle(projectDir, "scalafmt")

        assertTrue(result.output.contains("BUILD SUCCESSFUL"))
    }

    @Test
    fun `check runs scalafmtCheck and does not run scalafmt`() {
        val projectDir = createScalaProject()
        createScalafmtConfig(projectDir, "align.preset = more")
        createSourceFile(projectDir, "main", "Foo.scala", "object Foo")
        val result = runGradle(projectDir, "check", "-m")

        assertTrue(result.output.contains(":scalafmtCheckMain SKIPPED"))
        assertTrue(result.output.contains(":scalafmtCheckTest SKIPPED"))
        assertTrue(result.output.contains(":scalafmtCheck SKIPPED"))
        assertTrue(result.output.contains(":check SKIPPED"))

        assertFalse(result.output.contains(":scalafmtMain SKIPPED"))
        assertFalse(result.output.contains(":scalafmtTest SKIPPED"))
        assertFalse(result.output.contains(":scalafmt SKIPPED"))
    }

    @Test
    fun `scalafmt tasks are grouped`() {
        val projectDir =
            createScalaProject(
                """
                sourceSets {
                    other {
                        compileClasspath += sourceSets.main.compileClasspath
                    }
                }
                """.trimIndent(),
            )
        val result = runGradle(projectDir, "tasks")

        assertTrue(
            result.output.contains(
                """
                Scalafmt tasks
                --------------
                scalafmt - Run scalafmt on all sources.
                scalafmtCheck - Run scalafmt and fail if produces a diff or a format error.
                scalafmtCheckMain - Run scalafmt and fail if produces a diff or a format error. in 'main'
                scalafmtCheckOther - Run scalafmt and fail if produces a diff or a format error. in 'other'
                scalafmtCheckTest - Run scalafmt and fail if produces a diff or a format error. in 'test'
                scalafmtMain - Run scalafmt on all sources. in 'main'
                scalafmtOther - Run scalafmt on all sources. in 'other'
                scalafmtTest - Run scalafmt on all sources. in 'test'
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun `scalafmt and scalafmtCheck run without source files`() {
        val projectDir = createScalaProject()
        createScalafmtConfig(projectDir, "align.preset = more")

        val result1 = runGradle(projectDir, "scalafmt")

        assertTrue(result1.output.contains(":scalafmtMain"))
        assertTrue(result1.output.contains(":scalafmtTest"))
        assertTrue(result1.output.contains("scalafmt"))

        val result2 = runGradle(projectDir, "scalafmtCheck")

        assertTrue(result2.output.contains(":scalafmtCheckMain"))
        assertTrue(result2.output.contains(":scalafmtCheckTest"))
        assertTrue(result2.output.contains(":scalafmtCheck"))
    }

    @Test
    fun `scalafmt perform a format`() {
        val projectDir = createScalaProject()

        createScalafmtConfig(
            projectDir,
            """
            rewrite.trailingCommas.style = always
            """.trimIndent(),
        )
        val srcContent =
            """
            object Foo {
              fun foo(
                a: String,
                b: String
              )
            }
            """.trimIndent()
        val expectedContent =
            """
            object Foo {
              fun foo (
                a: String,
                b: String,
              )
            }

            """.trimIndent()
        val src = createSourceFile(projectDir, "main", "Foo.scala", srcContent)

        runGradle(projectDir, "scalafmt")

        assertEquals(expectedContent, src.readText())
    }

    @Test
    fun `scalafmtCheck perform a linter`() {
        val projectDir = createScalaProject()

        createScalafmtConfig(
            projectDir,
            """
            rewrite.trailingCommas.style = always
            """.trimIndent(),
        )
        val srcContent =
            """
            object Foo {
              fun foo(
                a: String,
                b: String
              )
            }
            """.trimIndent()
        val src = createSourceFile(projectDir, "main", "Foo.scala", srcContent)

        val result =
            assertFails {
                runGradle(projectDir, "scalafmtCheck")
            }

        assertTrue(result.message?.contains("Task :scalafmtCheckMain FAILED") ?: false)
        assertEquals(srcContent, src.readText())
    }
}
