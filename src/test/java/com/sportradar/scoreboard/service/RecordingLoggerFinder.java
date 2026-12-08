package com.sportradar.scoreboard.service;

import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Test-only {@link System.LoggerFinder} that records each log call of every logger.
 */
public final class RecordingLoggerFinder extends System.LoggerFinder {

    static final List<LogRecord> RECORDS = new CopyOnWriteArrayList<>();

    @Override
    public System.Logger getLogger(String name, Module module) {
        return new RecordingLogger(name);
    }

    record LogRecord(String logger, System.Logger.Level level, String message) {
    }

    private record RecordingLogger(String name) implements System.Logger {

        @Override
        public String getName() {
            return name;
        }

        @Override
        public boolean isLoggable(Level level) {
            return true;
        }

        @Override
        public void log(Level level, ResourceBundle bundle, String msg, Throwable thrown) {
            RECORDS.add(new LogRecord(name, level, msg));
        }

        @Override
        public void log(Level level, ResourceBundle bundle, String format, Object... params) {
            RECORDS.add(new LogRecord(name, level, MessageFormat.format(format, params)));
        }
    }
}
