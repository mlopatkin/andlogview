/*
 * Copyright 2018 Mikhail Lopatkin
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
 * Generates a property file with build metadata.
 */
@DisableCachingByDefault(because = "Faster to run than to cache")
abstract class GenerateBuildMetadata : DefaultTask() {
    @get:Input
    abstract val revision: Property<String>

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val propertyFile: Property<String>

    @get:Input
    abstract val version: Property<String>

    /**
     * The build timestamp in ISO format, e.g. `2025-01-31T23:59:00Z`.
     */
    @get:Input
    abstract val buildTimestamp: Property<String>

    @get:OutputDirectory
    abstract val into: DirectoryProperty

    @TaskAction
    fun generate() {
        val targetDir = into.get().asFile.resolve(packageName.get().replace('.', '/'))
        targetDir.mkdirs()

        targetDir.resolve(propertyFile.get()).writeText(
            """
            |REVISION=${revision.get()}
            |VERSION=${version.get()}
            |BUILD_TIMESTAMP=${buildTimestamp.get()}
            |""".trimMargin(),
            Charsets.ISO_8859_1
        )
    }
}
