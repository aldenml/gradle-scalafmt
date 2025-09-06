/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.gradle.api.Project
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty

open class ScalafmtExtension(
    project: Project,
) {
    val configFile: RegularFileProperty = project.objects.fileProperty()

    init {
        configFile.convention(locateConfigFile(project) ?: locateConfigFile(project.rootProject))
    }

    private fun locateConfigFile(project: Project): RegularFile? {
        val configFile = project.layout.projectDirectory.file(DEFAULT_CONFIG_FILE)
        val file = configFile.asFile
        return if (file.exists() && file.isFile()) configFile else null
    }

    companion object {
        const val DEFAULT_CONFIG_FILE: String = ".scalafmt.conf"
    }
}
