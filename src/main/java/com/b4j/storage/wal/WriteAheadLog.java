package com.b4j.storage.wal;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WriteAheadLog {
    private final File logFile;
    private final ObjectMapper mapper = new ObjectMapper();
    private final ExecutorService writerService = Executors.newSingleThreadExecutor();
    private final PrintWriter writer;


    public WriteAheadLog(String dirPath) {
        File dir = new File(dirPath);
        if (!dir.exists()) dir.mkdirs();

        this.logFile = new File(dir, "journal.log");
        try {
            this.writer = new PrintWriter(new FileWriter(logFile, true));
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize journal file: ", e);
        }
    }

    public void log(TransactionCommand cmd) {
        writerService.submit(() -> {
            try {
                String json = mapper.writeValueAsString(cmd);
                writer.println(json);
                writer.flush();
            } catch (Exception e) {
                System.err.println("Failed to log command: " + e.getMessage());
            }
        });
    }

    public void close() {
        writerService.shutdown();
        writer.close();
    }
}
