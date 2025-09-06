/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.plugins.scala.ScalaPlugin
import org.gradle.api.plugins.scala.ScalaPluginExtension
import org.gradle.api.tasks.ScalaSourceDirectorySet
import org.gradle.api.tasks.SourceSetContainer
import java.io.File
import kotlin.io.path.Path
import kotlin.io.path.name
import kotlin.io.path.pathString

class ScalafmtPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        if (isScalaPluginPresent(project)) {
            val extension = project.extensions.create(EXTENSION, ScalafmtExtension::class.java, project)

            project.afterEvaluate {
                if (isScala3(project)) {
                    configureTasks(project, extension)
                } else {
                    throw GradleException("The 'com.maindx.gradle.scalafmt' plugin only supports Scala 3 projects.")
                }
            }
        } else {
            throw GradleException("The 'com.maindx.gradle.scalafmt' plugin requires the 'scala' plugin to be applied.")
        }
    }

    private fun configureTasks(
        project: Project,
        extension: ScalafmtExtension,
    ) {
        val formatTask =
            project.tasks.register(FORMAT_TASK) { task ->
                task.group = TASK_GROUP
                task.description = "Run scalafmt on all sources."
            }

        val checkTask =
            project.tasks.register(CHECK_TASK) { task ->
                task.group = TASK_GROUP
                task.description = "Run scalafmt and fail if produces a diff or a format error."
            }

        project.tasks.named("check").configure {
            it.dependsOn(checkTask)
        }

        val sourceSets = project.extensions.getByType(SourceSetContainer::class.java)
        sourceSets.forEach { sourceSet ->
            val scalaSourceSet = sourceSet.extensions.findByType(ScalaSourceDirectorySet::class.java)

            val cliJars = findCliJars(project)

            if (scalaSourceSet != null) {
                configureScalafmtTaskForSourceSet(
                    project,
                    sourceSet.name,
                    scalaSourceSet,
                    ScalafmtTask.Mode.FORMAT,
                    formatTask.get(),
                    cliJars,
                    extension,
                )
                configureScalafmtTaskForSourceSet(
                    project,
                    sourceSet.name,
                    scalaSourceSet,
                    ScalafmtTask.Mode.CHECK,
                    checkTask.get(),
                    cliJars,
                    extension,
                )
            } else {
                throw GradleException("No scala source directory set found for source set '${sourceSet.name}'")
            }
        }
    }

    @Suppress("LongParameterList")
    private fun configureScalafmtTaskForSourceSet(
        project: Project,
        sourceSetName: String,
        scalaSourceSet: ScalaSourceDirectorySet,
        mode: ScalafmtTask.Mode,
        parentTask: Task,
        cliJars: Set<File>,
        extension: ScalafmtExtension,
    ) {
        val scalafmtTaskName = parentTask.name + sourceSetName.capitalize()
        val scalafmtTask =
            project.tasks.register(scalafmtTaskName, ScalafmtTask::class.java) { task ->
                task.group = parentTask.group
                task.description = "${parentTask.description} in '$sourceSetName'"

                task.cliJars.from(cliJars)
                task.configFile.set(extension.configFile)

                task.sourceFiles.from(scalaSourceSet)
                task.outputFile.set(
                    project.layout.buildDirectory.file(
                        Path("scalafmt", "$scalafmtTaskName-state.txt").pathString,
                    ),
                )

                task.mode.set(mode)
            }

        parentTask.dependsOn(scalafmtTask)
    }

    private fun isScalaPluginPresent(project: Project) = project.plugins.hasPlugin(ScalaPlugin::class.java)

    private fun getScalaVersion(project: Project): String? =
        project.extensions
            .findByType(ScalaPluginExtension::class.java)
            ?.scalaVersion
            ?.orNull

    private fun isScala3(project: Project): Boolean {
        val scalaVersion = getScalaVersion(project)

        return scalaVersion?.startsWith("3.") ?: false
    }

    private fun findCliJars(project: Project): Set<File> {
        val cliDependency = project.dependencies.create(ScalafmtInterfaces.getScalafmtDynamicArtifact())
        val cliConfiguration = project.configurations.detachedConfiguration(cliDependency)

        return cliConfiguration.files
    }

    companion object {
        const val EXTENSION = "scalafmt"
        const val TASK_GROUP = "scalafmt"
        const val FORMAT_TASK = "scalafmt"
        const val CHECK_TASK = "scalafmtCheck"

        private fun String.capitalize() = replaceFirstChar { it.titlecase() }
    }
}
