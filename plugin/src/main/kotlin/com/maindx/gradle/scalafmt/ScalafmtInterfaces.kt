/*
 * Copyright (C) 2025, Alden Torres
 */

package com.maindx.gradle.scalafmt

import org.scalafmt.interfaces.ScalafmtClassLoader
import java.io.File
import java.net.URLClassLoader
import java.util.Properties

object ScalafmtInterfaces {
    val scalafmtProperties: Properties by lazy {
        val props = Properties()
        ScalafmtInterfaces::class.java.classLoader.getResourceAsStream("scalafmt.properties")?.use {
            props.load(it)
        }
        props
    }

    fun getVersion(): String = scalafmtProperties.getProperty("version") ?: "unknown"

    fun getScalafmtDynamicArtifact(): String = "org.scalameta:scalafmt-dynamic_2.13:${getVersion()}"

    private val scalafmtClassLoader by lazy { ScalafmtClassLoader(javaClass.classLoader) }

    fun getScalafmtCliClassLoader(jarFiles: Set<File>): ClassLoader {
        val urls = jarFiles.map { it.toURI().toURL() }.toTypedArray()
        return URLClassLoader(urls, scalafmtClassLoader)
    }
}
