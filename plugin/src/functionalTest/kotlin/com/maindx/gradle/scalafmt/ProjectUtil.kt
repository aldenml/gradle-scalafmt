/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.nio.file.Path
import kotlin.collections.plus
import kotlin.collections.toList
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.text.trimIndent

fun createScalaProject(additionalConfig: String = ""): Path {
    val projectDir = createTempDirectory()

    val settingsFile = projectDir.resolve("settings.gradle")
    settingsFile.writeText("""rootProject.name = "test-scalafmt"""")

    val buildFile = projectDir.resolve("build.gradle")
    buildFile.writeText(
        """
        plugins {
            id('scala')
            id('com.maindx.gradle.scalafmt')
        }

        repositories {
            mavenCentral()
        }

        scala {
            scalaVersion = "3.3.6"
        }

        $additionalConfig
        """.trimIndent(),
    )

    return projectDir
}

fun createSourceFile(
    projectDir: Path,
    sourceSet: String,
    sourceFile: String,
    content: String,
): Path {
    val relativePath = Path.of("src", sourceSet, "scala", sourceFile)
    val file = projectDir.resolve(relativePath)
    file.toFile().parentFile.mkdirs()
    file.writeText(content)
    return file
}

fun createScalafmtConfig(
    projectDir: Path,
    content: String,
): Path {
    val file = projectDir.resolve(".scalafmt.conf")
    file.writeText(
        """
        version = 3.9.9
        runner.dialect = scala3
        $content
        """.trimIndent(),
    )
    return file
}

fun runGradle(
    projectDir: Path,
    vararg arguments: String,
    gradleVersion: String? = null,
): BuildResult {
    val runner = GradleRunner.create()
    runner.forwardOutput()
    runner.withPluginClasspath()
    runner.withArguments(arguments.toList() + "--configuration-cache")
    runner.withProjectDir(projectDir.toFile())

    if (gradleVersion != null) {
        runner.withGradleVersion(gradleVersion)
    }

    val result = runner.build()
    return result
}

fun runGradleWithVersions(
    projectDir: Path,
    arguments: List<String>,
    versions: List<String>,
): Map<String, BuildResult> =
    versions.associateWith { version ->
        runGradle(projectDir, *arguments.toTypedArray(), gradleVersion = version)
    }
