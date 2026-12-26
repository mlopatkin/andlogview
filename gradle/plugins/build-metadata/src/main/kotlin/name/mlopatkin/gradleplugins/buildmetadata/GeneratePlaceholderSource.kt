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

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Generates a placeholder `package-info.java` without annotations. Javac produces no class file for it, but the compile
 * task still runs and creates the classes directory of the source set.
 */
@DisableCachingByDefault(because = "Faster to run than to cache")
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
            |// Generated placeholder, see BuildMetadataPlugin.
            |package $packageName;
            |""".trimMargin()
        )
    }
}
