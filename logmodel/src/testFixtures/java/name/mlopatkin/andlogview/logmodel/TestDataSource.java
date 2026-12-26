/*
 * Copyright 2026 the Andlogview authors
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

package name.mlopatkin.andlogview.logmodel;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Test implementation of {@link DataSource}.
 */
@NullMarked
public class TestDataSource implements DataSource {
    private RecordListener<LogRecord> recordListener = new RecordListener<>() {
        @Override
        public void addRecord(LogRecord record) {}

        @Override
        public void setRecords(List<LogRecord> records) {}
    };

    private final Set<Field<?>> availableFields = Set.of(Field.MESSAGE);

    /**
     * Sends the record to the registered listener.
     *
     * @param record the record to send
     */
    public void pushRecord(LogRecord record) {
        recordListener.addRecord(record);
    }

    @Override
    public void setLogRecordListener(RecordListener<LogRecord> listener) {
        recordListener = listener;
    }

    @Override
    public @Nullable Map<Integer, String> getPidToProcessConverter() {
        return null;
    }

    @Override
    public void close() {}

    @Override
    public EnumSet<LogRecord.Buffer> getAvailableBuffers() {
        return EnumSet.noneOf(LogRecord.Buffer.class);
    }

    @Override
    public Set<Field<?>> getAvailableFields() {
        return availableFields;
    }

    @Override
    public boolean reset() {
        return false;
    }

    @Override
    public SourceMetadata getMetadata() {
        return () -> List.of(new SourceMetadataItem("test", "test"));
    }
}
