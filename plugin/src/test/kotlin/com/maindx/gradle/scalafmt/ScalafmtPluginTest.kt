/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.assertFalse
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ScalafmtPluginTest {
    @Test
    fun `plugin registers task`() {
        val scalaProject = buildScalaProject()

        val tasksToVerify =
            listOf(
                "scalafmt",
                "scalafmtMain",
                "scalafmtTest",
                "scalafmtCheck",
                "scalafmtCheckMain",
                "scalafmtCheckTest",
            )

        tasksToVerify.forEach { taskName ->
            assertNotNull(scalaProject.tasks.findByName(taskName))
        }
    }

    @Test
    fun `plugin registers extension`() {
        val scalaProject = buildScalaProject()

        assertNotNull(scalaProject.extensions.findByName(ScalafmtPlugin.EXTENSION))
    }

    @Test
    fun `requires scala plugin`() {
        assertFailsWith<GradleException> {
            buildScalaProject(withScalaPlugin = false)
        }
    }

    @Test
    fun `requires scala 3`() {
        assertFailsWith<GradleException> {
            buildScalaProject(withScalaVersion = "2.13.12")
        }
    }

    @Test
    fun `verify scalafmtCheck task configuration`() {
        val scalaProject = buildScalaProject()

        val scalafmtCheck = scalaProject.tasks.getByName("scalafmtCheck")

        assertTrue(scalafmtCheck.dependsOnTask("scalafmtCheckMain"))
        assertTrue(scalafmtCheck.dependsOnTask("scalafmtCheckTest"))

        val check = scalaProject.tasks.getByName("check")

        assertTrue(check.dependsOnTask("scalafmtCheck"))
    }

    @Test
    fun `verify scalafmtCheckMain task configuration`() {
        val scalaProject = buildScalaProject(evaluate = false)

        val ext = scalaProject.extensions.getByType(ScalafmtExtension::class.java)
        ext.configFile.set(scalaProject.file(".custom.conf"))

        scalaProject.evaluate()

        val task = scalaProject.tasks.getByName("scalafmtCheckMain")
        assertFalse(task.dependsOnTask("scalafmt"))

        assertTrue(task is ScalafmtTask)
        assertEquals(ScalafmtTask.Mode.CHECK, task.mode.get())
        assertEquals(scalaProject.file(".custom.conf"), task.configFile.get().asFile)
        assertEquals(
            setOf(File(scalaProject.projectDir, "/src/main/scala/Foo.scala")),
            task.sourceFiles.files,
        )
    }

    @Test
    fun `verify scalafmtCheckTest task configuration`() {
        val scalaProject = buildScalaProject(evaluate = false)

        val ext = scalaProject.extensions.getByType(ScalafmtExtension::class.java)
        ext.configFile.set(scalaProject.file(".custom.conf"))

        scalaProject.evaluate()

        val task = scalaProject.tasks.getByName("scalafmtCheckTest")

        assertTrue(task is ScalafmtTask)
        assertEquals(ScalafmtTask.Mode.CHECK, task.mode.get())
        assertEquals(scalaProject.file(".custom.conf"), task.configFile.get().asFile)
        assertEquals(
            setOf(File(scalaProject.projectDir, "/src/test/scala/FooTest.scala")),
            task.sourceFiles.files,
        )
    }

    @Test
    fun `verify scalafmt task configuration`() {
        val scalaProject = buildScalaProject()

        val scalafmt = scalaProject.tasks.getByName("scalafmt")

        assertTrue(scalafmt.dependsOnTask("scalafmtMain"))
        assertTrue(scalafmt.dependsOnTask("scalafmtTest"))

        val check = scalaProject.tasks.getByName("check")

        assertFalse(check.dependsOnTask("scalafmt"))
    }

    @Test
    fun `verify scalafmtMain task configuration`() {
        val scalaProject = buildScalaProject(evaluate = false)

        val ext = scalaProject.extensions.getByType(ScalafmtExtension::class.java)
        ext.configFile.set(scalaProject.file(".custom.conf"))

        scalaProject.evaluate()

        val task = scalaProject.tasks.getByName("scalafmtMain")

        assertTrue(task is ScalafmtTask)
        assertEquals(ScalafmtTask.Mode.FORMAT, task.mode.get())
        assertEquals(scalaProject.file(".custom.conf"), task.configFile.get().asFile)
    }

    @Test
    fun `verify scalafmtTest task configuration`() {
        val scalaProject = buildScalaProject(evaluate = false)

        val ext = scalaProject.extensions.getByType(ScalafmtExtension::class.java)
        ext.configFile.set(scalaProject.file(".custom.conf"))

        scalaProject.evaluate()

        val task = scalaProject.tasks.getByName("scalafmtTest")

        assertTrue(task is ScalafmtTask)
        assertEquals(ScalafmtTask.Mode.FORMAT, task.mode.get())
        assertEquals(scalaProject.file(".custom.conf"), task.configFile.get().asFile)
        assertEquals(
            setOf(File(scalaProject.projectDir, "/src/test/scala/FooTest.scala")),
            task.sourceFiles.files,
        )
    }

    @Test
    fun `scalafmt uses the provided config file`() {
        val rootProject = ProjectBuilder.builder().withName("root").build()
        val rootProjectConfig = rootProject.file(".scalafmt.conf")
        rootProjectConfig.writeText("rules = [A, B]")

        val scalaProject = buildScalaProject(parent = rootProject, evaluate = false)
        val scalaProjectConfig = scalaProject.file(".custom.conf")
        scalaProjectConfig.writeText("rules = [C, D]")

        val ext = scalaProject.extensions.getByType(ScalafmtExtension::class.java)
        ext.configFile.set(scalaProjectConfig)

        scalaProject.evaluate()

        val task = scalaProject.tasks.getByName("scalafmtCheckMain")

        assertTrue(task is ScalafmtTask)
        assertEquals(
            scalaProjectConfig.absolutePath,
            task.configFile
                .get()
                .asFile.absolutePath,
        )
    }

    @Test
    fun `scalafmt uses the root config file if not provided`() {
        val rootProject = ProjectBuilder.builder().withName("root").build()
        val rootProjectConfig = rootProject.file(".scalafmt.conf")
        rootProjectConfig.writeText("rules = [A, B]")

        val scalaProject = buildScalaProject(parent = rootProject)

        val task = scalaProject.tasks.getByName("scalafmtCheckMain")

        assertTrue(task is ScalafmtTask)
        assertEquals(
            rootProjectConfig.absolutePath,
            task.configFile
                .get()
                .asFile.absolutePath,
        )
    }

    @Test
    fun `scalafmt uses no config file if not provided`() {
        val rootProject = ProjectBuilder.builder().withName("root").build()

        val scalaProject = buildScalaProject(parent = rootProject)

        val task = scalaProject.tasks.getByName("scalafmtCheckMain")

        assertTrue(task is ScalafmtTask)
        assertTrue(!task.configFile.isPresent)
    }
}
