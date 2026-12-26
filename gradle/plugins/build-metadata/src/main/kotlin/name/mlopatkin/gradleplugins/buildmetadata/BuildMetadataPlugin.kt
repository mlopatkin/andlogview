/*
 * Copyright 2025 the Andlogview authors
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

package name.mlopatkin.gradleplugins.buildmetadata

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPlugin
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.of
import org.gradle.kotlin.dsl.register

/**
 * Generates a resource with build metadata (revision, version, build date) and adds it to the implementation classpath
 * of the project. The resource lives in its own source set, so changes to it do not affect incremental compilation.
 *
 * @see BuildMetadataExtension
 */
@Suppress("unused")
class BuildMetadataPlugin : Plugin<Project> {
    private val metadataFileName = "build-info.properties"

    override fun apply(project: Project) {
        project.applyThisPlugin()
    }

    private fun Project.applyThisPlugin() {
        apply<JavaPlugin>()

        val metadataExtension = extensions.create<BuildMetadataExtension>("buildMetadata")

        val generateBuildMetadata = tasks.register<GenerateBuildMetadata>("generateBuildMetadata") {
            revision = metadataExtension.revision
            packageName = metadataExtension.packageName
            propertyFile = metadataFileName
            version = metadataExtension.version
            buildTimestamp = providers.of(BuildDateValueSource::class) {}
            // Like annotationProcessor. Note java/main instead of Gradle's usual main/java.
            into = layout.buildDirectory.dir("generated/sources/metadata/java/main")
        }

        // The metadata source set has only resources, so its classes directory is never created. A non-existing
        // directory on the classpath breaks Shadow's minimization, so we add a placeholder source to have the directory
        // created.
        val generateMetadataPlaceholderSource =
            tasks.register<GeneratePlaceholderSource>("generateMetadataPlaceholderSource") {
                packageName = metadataExtension.packageName
                outputDirectory = layout.buildDirectory.dir("generated/sources/metadataPlaceholder/java/main")
            }

        val metadata = extensions.getByType<SourceSetContainer>().create("metadata") {
            java.srcDir(generateMetadataPlaceholderSource)
            resources.srcDir(generateBuildMetadata)
        }

        dependencies.add(JavaPlugin.IMPLEMENTATION_CONFIGURATION_NAME, metadata.output)

        normalization {
            runtimeClasspath {
                ignore("**/$metadataFileName")
            }
        }
    }
}
