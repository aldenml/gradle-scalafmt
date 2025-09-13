# gradle-scalafmt

[![ci](https://github.com/aldenml/gradle-scalafmt/workflows/ci/badge.svg)](https://github.com/aldenml/gradle-scalafmt/actions?query=workflow%3ci)

A Gradle plugin that integrates [Scalafmt](https://scalameta.org/scalafmt/),
a refactoring and linting tool for Scala, into your Gradle build process. This
plugin enables automatic code refactoring, linting, and migration assistance
for Scala 3 projects using Gradle as the build system.

Key Features:

- Automatically integrates with existing Gradle Scala projects.
- Specifically designed for Scala 3 projects.
- Customizable settings through the plugin extension.
- Scalafmt tasks are properly integrated into your build lifecycle.
- Automatically processes all configured Scala source sets.
- Requires Gradle 8.14.3 or later.

## Usage

To use this plugin, add the following to your `build.gradle` file:
```groovy
plugins {
    id 'scala'
    id 'com.maindx.gradle.scalafmt' version '<version>'
}

repositories {
    mavenCentral()
}

scala {
    scalaVersion = "3.3.6" // or later
}
```
if you are using Kotlin DSL:
```kotlin
plugins {
    scala
    application
    id("com.maindx.gradle.scalafmt") version "<version>"
}

repositories {
    mavenCentral()
}

scala {
    scalaVersion = "3.3.6" // or later
}
```

### Scalafmt configuration

Scalafmt won't run any rules unless they are configured, either via configuration
file or command line argument. Check out Scalafmt's [built-in rules](https://scalameta.org/scalafmt/docs/configuration.html).

To configure this plugin via a configuration file, create a file named `.scalafmt.conf`
in the root directory of your project with the rules you want to have enabled:
```hocon
version = 3.9.9    // mandatory
runner.dialect = scala3    // mandatory, see documentation for available dialects

// here are some examples of optional settings
align.preset = more    // For pretty alignment.
maxColumn = 1234
```

You can specify files per projects with different rules.

### Tasks

The following Gradle tasks are created when the plugin is applied:

| Name                       | Description                                                                       |
|:---------------------------|-----------------------------------------------------------------------------------|
| `scalafmt`                 | Run scalafmt on all sources.                                                      |
| `scalafmt<SourceSet>`      | Run scalafmt only for the specific source set.                                    |
| `scalafmtCheck`            | Checks that all sources are compliant with the rules.                             |
| `scalafmtCheck<SourceSet>` | Checks that all sources for the specific source set are compliant with the rules. |

### Extension
The plugin defines the `scalafmt` extension which enables some customizations:

| Property name | Type                  | Description                                                                                                                         |
|:--------------|-----------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| `configFile`  | `RegularFileProperty` | Specify the Scalafmt configuration file, defaults to a `.scalafmt.conf` in the current project directory or root project directory. |

Example:
```groovy
scalafmt {
    configFile = file("other/customcalafmt.conf")
}
```

## Development requirements

`pre-commit`

Use `pip install pre-commit` or equivalent for your environment.
Then run `pre-commit install`. You can manually run it with `pre-commit run --all-files`.

`Java 21`
