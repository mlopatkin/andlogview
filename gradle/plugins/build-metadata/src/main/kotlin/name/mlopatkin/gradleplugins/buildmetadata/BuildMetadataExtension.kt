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

import org.gradle.api.provider.Property

/**
 * Primary configuration of the plugin. Available with `buildMetadata` extension on the Project.
 */
interface BuildMetadataExtension {
    /**
     * The VCS revision the project is built from.
     */
    val revision: Property<String>

    /**
     * The package to put the generated metadata resource into.
     */
    val packageName: Property<String>

    /**
     * The version of the project.
     */
    val version: Property<String>
}
