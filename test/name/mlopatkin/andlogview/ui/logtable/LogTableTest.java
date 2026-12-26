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

package name.mlopatkin.andlogview.ui.logtable;

import static name.mlopatkin.andlogview.logmodel.LogRecordUtils.logRecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import name.mlopatkin.andlogview.base.concurrent.TestSequentialExecutor;
import name.mlopatkin.andlogview.logmodel.LogModel;
import name.mlopatkin.andlogview.logmodel.LogRecord;
import name.mlopatkin.andlogview.logmodel.TestDataSource;
import name.mlopatkin.andlogview.ui.themes.ThemeColors;
import name.mlopatkin.andlogview.utils.events.Observable;
import name.mlopatkin.andlogview.utils.events.Subject;

import com.google.common.util.concurrent.MoreExecutors;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JTable;

class LogTableTest {
    private static final String SHOWN = "shown";
    private static final String HIDDEN = "hidden";

    @Test
    void appendedRecordsAreFiltered() throws Exception {
        assertThat(displayedMessagesAfterAdding(
                record(SHOWN, "first", "10:00:10.000"),
                record(HIDDEN, "second", "10:00:20.000"),
                record(SHOWN, "third", "10:00:30.000")
        )).containsExactly("first", "third");
    }

    // https://github.com/mlopatkin/andlogview/issues/539
    @Test
    void hiddenRecordMergedBetweenShownOnesIsNotDisplayed() throws Exception {
        assertThat(displayedMessagesAfterAdding(
                record(SHOWN, "first", "10:00:10.000"),
                record(SHOWN, "last", "10:00:30.000"),
                record(HIDDEN, "merged", "10:00:20.000")
        )).containsExactly("first", "last");
    }

    // https://github.com/mlopatkin/andlogview/issues/539
    @Test
    void shownRecordMergedBeforeHiddenOneIsDisplayed() throws Exception {
        assertThat(displayedMessagesAfterAdding(
                record(SHOWN, "first", "10:00:10.000"),
                record(HIDDEN, "last", "10:00:30.000"),
                record(SHOWN, "merged", "10:00:20.000")
        )).containsExactly("first", "merged");
    }

    private static LogRecord record(String tag, String message, String time) {
        return logRecord(message).withTag(tag).withTime("01-01 " + time).build();
    }

    /**
     * Adds records to the model of the table one by one, so each one is merged and notified about separately. Returns
     * the messages of the rows that the table displays afterward.
     */
    private static List<String> displayedMessagesAfterAdding(LogRecord... records) throws Exception {
        var messages = new ArrayList<String>();
        EventQueue.invokeAndWait(() -> {
            var dataSource = new TestDataSource();

            var tableModel = new LogRecordTableModel();
            // The direct executor disables batching.
            tableModel.setLogModel(LogModel.fromDataSource(dataSource,
                    new TestSequentialExecutor(MoreExecutors.directExecutor())));
            JTable table = LogTable.create(mock(ThemeColors.class), tableModel, new ShownTagFilter());

            for (LogRecord record : records) {
                dataSource.pushRecord(record);
            }

            for (int row = 0; row < table.getRowCount(); ++row) {
                messages.add(tableModel.getRowData(table.convertRowIndexToModel(row)).getMessage());
            }
        });
        return messages;
    }

    private static class ShownTagFilter implements LogModelFilter {
        private final Subject<Observer> observers = new Subject<>();

        @Override
        public boolean shouldShowRecord(LogRecord record) {
            return SHOWN.equals(record.getTag());
        }

        @Override
        public @Nullable Color getHighlightColor(LogRecord record) {
            return null;
        }

        @Override
        public Observable<Observer> asObservable() {
            return observers.asObservable();
        }
    }
}
