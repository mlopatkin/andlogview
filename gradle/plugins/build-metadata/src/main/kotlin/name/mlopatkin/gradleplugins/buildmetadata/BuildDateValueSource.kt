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

import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Provides the current time in ISO format, truncated to minutes.
 */
internal abstract class BuildDateValueSource : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String {
        val buildTime = Instant.now().truncatedTo(ChronoUnit.MINUTES)
        return DateTimeFormatter.ISO_INSTANT.format(buildTime)
    }
}
