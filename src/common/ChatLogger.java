package common;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ChatLogger {
    private static final String LOG_DIR = "logs";
    private static final String LOG_FILE = LOG_DIR + "/chat_history.log";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static synchronized void log(String logMessage) {
        try {
            // Ensure the logs directory exists
            File directory = new File(LOG_DIR);
            if (!directory.exists()) {
                directory.mkdirs();
            }

            // Append log message with a date-time stamp
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
                writer.write("[" + LocalDateTime.now().format(FORMATTER) + "] " + logMessage);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("[LOG ERROR] Failed to write to log file: " + e.getMessage());
        }
    }

    public static String timestamp() {
        return "[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "]";
    }
}