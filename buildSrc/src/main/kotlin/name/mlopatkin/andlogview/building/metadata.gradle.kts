/*
 * Copyright 2023 the Andlogview authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package name.mlopatkin.andlogview.building

import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

plugins {
    java
}

interface BuildMetadataExtension {
    val revision: Property<String>
    val packageName: Property<String>
    val version: Property<String>
}


val metadataExtension = extensions.create<BuildMetadataExtension>("buildMetadata")

abstract class BuildDateValueSource : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String {
        val buildTime = Instant.now().truncatedTo(ChronoUnit.MINUTES)
        return DateTimeFormatter.ISO_INSTANT.format(buildTime)
    }
}

val generateBuildMetadata by tasks.registering(GenerateBuildMetadata::class) {
    revision = metadataExtension.revision
    packageName = metadataExtension.packageName
    propertyFile = "build-info.properties"
    version = metadataExtension.version
    buildTimestamp = providers.of(BuildDateValueSource::class) {}
    // Like annotationProcessor. Note java/main instead of Gradle's usual main/java.
    into = layout.buildDirectory.dir("generated/sources/metadata/java/main")
}

/**
 * Generates a placeholder `package-info.java` without annotations. Javac produces no class file for it, but the compile
 * task still runs and creates the classes directory of the source set.
 */
@CacheableTask
abstract class GeneratePlaceholderSource : DefaultTask() {
    @get:Input
    abstract val packageName: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val packageName = packageName.get()
        val outputDir = outputDirectory.get().asFile
        outputDir.deleteRecursively()
        val packageDir = outputDir.resolve(packageName.replace('.', '/'))
        packageDir.mkdirs()
        packageDir.resolve("package-info.java").writeText(
            """
            |// Generated placeholder, see metadata.gradle.kts.
            |package $packageName;
            |""".trimMargin()
        )
    }
}

// The metadata source set has only resources, so its classes directory is never created. A non-existing directory on
// the classpath breaks Shadow's minimization, so we add a placeholder source to have the directory created.
val generateMetadataPlaceholderSource = tasks.register<GeneratePlaceholderSource>("generateMetadataPlaceholderSource") {
    packageName = metadataExtension.packageName
    outputDirectory = layout.buildDirectory.dir("generated/sources/metadataPlaceholder/java/main")
}

val metadata by sourceSets.creating {
    java {
        srcDir(generateMetadataPlaceholderSource)
        resources.srcDir(generateBuildMetadata)
    }
}

dependencies {
    implementation(metadata.output)
}

normalization {
    runtimeClasspath {
        ignore("**/build-info.properties")
    }
}
