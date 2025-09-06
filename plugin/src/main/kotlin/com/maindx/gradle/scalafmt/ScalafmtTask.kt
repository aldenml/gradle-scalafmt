/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.FileType
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.ChangeType
import org.gradle.work.Incremental
import org.gradle.work.InputChanges
import org.scalafmt.interfaces.Scalafmt
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

@CacheableTask
abstract class ScalafmtTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val cliJars: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val configFile: RegularFileProperty

    @get:InputFiles
    @get:Incremental
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    enum class Mode {
        FORMAT,
        CHECK,
    }

    @get:Input
    abstract val mode: Property<Mode>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun run(inputChanges: InputChanges) {
        val configFilePath = configFile.asFile.get().toPath()

        val sourcePaths = getSourcePaths(inputChanges)
        if (sourcePaths.isEmpty()) {
            logger.debug("No changed Scala source files found - skipping Scalafmt")
            writeOutput("no-sources")
            return
        }

        logger.debug(
            """
            Running ScalafmtTask with:
             - Scalafmt cli jars: ${cliJars.files}
             - Mode: $mode
             - Config file: ${configFile.orNull}
             - Sources: ${sourceFiles.files}
            """.trimIndent(),
        )

        val scalafmtClassLoader = ScalafmtInterfaces.getScalafmtCliClassLoader(cliJars.files)

        val formatter =
            Scalafmt
                .create(scalafmtClassLoader)
                .createSession(configFilePath)

        val unformattedFiles = mutableListOf<Path>()

        sourcePaths.forEach { path ->
            logger.debug("Formatting file: {}", path)

            val code = path.readText()

            val result = formatter.formatOrError(path, code)
            if (result.exception != null) {
                throw GradleException("Error formatting file: $path", result.exception)
            }

            val formattedCode = result.value

            val codeChanged = code != formattedCode

            if (codeChanged) {
                logger.debug("Unformatted file: {}", path)
                unformattedFiles.add(path)

                if (mode.get() == Mode.FORMAT) {
                    path.writeText(formattedCode)
                }
            }
        }

        writeOutput(
            buildString {
                appendLine("mode:${mode.get()}")
                appendLine("config:$configFilePath")
                appendLine("processed_count:${sourcePaths.size}")
                appendLine("unformatted_count:${unformattedFiles.size}")
                unformattedFiles.forEach { appendLine("unformatted_file:$it") }
            },
        )

        if (mode.get() == Mode.CHECK && unformattedFiles.isNotEmpty()) {
            throw ScalafmtException(unformattedFiles)
        }
    }

    private fun writeOutput(content: String) {
        outputFile.asFile.get().writeText(content)
    }

    private fun getSourcePaths(inputChanges: InputChanges): List<Path> =
        if (inputChanges.isIncremental) {
            // only process changed/added scala files
            val changedFiles =
                inputChanges
                    .getFileChanges(sourceFiles)
                    .filter { it.changeType != ChangeType.REMOVED }
                    .filter { it.fileType == FileType.FILE }
                    .filter { it.file.name.endsWith(".scala") }
                    .map { it.file.toPath() }

            if (changedFiles.isNotEmpty()) {
                logger.debug("Processing ${changedFiles.size} changed Scala source file(s)")
            }

            changedFiles
        } else {
            // full rebuild - process all files
            logger.debug("Full rebuild - processing all Scala source files")
            sourceFiles.files.map { it.toPath() }
        }
}
