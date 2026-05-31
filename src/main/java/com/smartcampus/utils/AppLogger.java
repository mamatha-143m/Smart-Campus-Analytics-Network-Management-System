package com.smartcampus.utils;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * AppLogger - writes application events to a rolling log file in /logs directory.
 *
 * @author Smart Campus Team
 */
public class AppLogger {

    private static final String LOG_DIR  = "logs";
    private static final String LOG_FILE = LOG_DIR + "/smartcampus.log";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static AppLogger instance;
    private PrintWriter writer;

    private AppLogger() {
        try {
            Files.createDirectories(Paths.get(LOG_DIR));
            writer = new PrintWriter(new FileWriter(LOG_FILE, true), true);
        } catch (IOException e) {
            System.err.println("Logger init failed: " + e.getMessage());
        }
    }

    public static synchronized AppLogger getInstance() {
        if (instance == null) instance = new AppLogger();
        return instance;
    }

    public void info(String module, String message) {
        log("INFO", module, message);
    }

    public void warn(String module, String message) {
        log("WARN", module, message);
    }

    public void error(String module, String message) {
        log("ERROR", module, message);
    }

    public void error(String module, String message, Throwable t) {
        log("ERROR", module, message + " | Exception: " + t.getMessage());
    }

    private void log(String level, String module, String message) {
        if (writer == null) return;
        String line = String.format("[%s] [%-5s] [%-15s] %s",
                LocalDateTime.now().format(FMT), level, module, message);
        writer.println(line);
        System.out.println(line);
    }

    public void close() {
        if (writer != null) writer.close();
    }
}
