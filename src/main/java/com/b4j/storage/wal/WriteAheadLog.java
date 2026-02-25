package com.b4j.storage.wal;

import com.b4j.config.DbConfig;
import com.b4j.core.Graph;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Setter;

import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class WriteAheadLog {
    private final File logFile;
    private final ObjectMapper mapper = new ObjectMapper();
    private final ExecutorService writerService = Executors.newSingleThreadExecutor();
    private PrintWriter writer;

    @Setter
    private Runnable snapshotTrigger;
    private final long MAX_WAL_LOG_SIZE;

    private final Object writeLock = new Object();
    private final AtomicBoolean isSnapshotting = new AtomicBoolean(false);

    public WriteAheadLog(DbConfig config) {
        this.MAX_WAL_LOG_SIZE = config.getWalLogSize();
        this.logFile = new File(config.getWalPath());
        initLogWriter();
    }

    public void initLogWriter() {
        try {
            this.writer = new PrintWriter(new FileWriter(logFile, true));
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize journal file: ", e);
        }
    }

    public void log(TransactionCommand cmd) {
        if (writerService.isShutdown()) return;

        writerService.submit(() -> {
            synchronized (writeLock) {
                try {

                    String json = mapper.writeValueAsString(cmd);
                    writer.println(json);
                    writer.flush();

                    if (logFile.length() > MAX_WAL_LOG_SIZE && snapshotTrigger != null && isSnapshotting.compareAndSet(false, true)) {
                        snapshotTrigger.run();
                    }
                } catch (Exception e) {
                    System.err.println("Failed to log command: " + e.getMessage());
                }
            }
        });
    }

    public void preSnapshot() {
        synchronized (writeLock) {
            writer.close();
            File oldFile = new File(logFile.getAbsolutePath() + ".old");

            if (oldFile.exists()) {
                oldFile.delete();
            }
            if (logFile.exists()) {
                logFile.renameTo(oldFile);
            }

            initLogWriter();
            isSnapshotting.set(false);
        }
    }

    public void postSnapshot() {
        File oldFile = new File(logFile.getAbsolutePath() + ".old");
        if (oldFile.exists()) {
            oldFile.delete();
        }
    }

    public void replay(Graph graph) {
        File oldFile = new File(logFile.getAbsolutePath() + ".old");

        if (oldFile.exists()) {
            processLog(oldFile, graph);
        }
        if (logFile.exists()) {
            processLog(logFile, graph);
        }
    }

    private void processLog(File file, Graph graph) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                TransactionCommand cmd = mapper.readValue(line, TransactionCommand.class);
                graph.applyCommand(cmd);
            }
        } catch (IOException e) {
            System.err.println("Failed during WAL replay: " + e.getMessage());
        }
    }

    public void stop() {
        writerService.shutdown();
        synchronized (writeLock) {
            if (writer != null) {
                writer.close();
            }
        }
    }
}