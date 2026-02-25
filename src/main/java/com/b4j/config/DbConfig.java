package com.b4j.config;

import lombok.Data;

import java.io.File;

@Data
public class DbConfig {
    private final String dbName;
    private final String basePath;
    private static final String dbDir = ".b4j";
    private final long  walLogSize = 1024 * 1024 * 10;

    public DbConfig(String dbName) {
        this.dbName = dbName;
        this.basePath = dbDir + File.separator + dbName;

        File dir = new File(basePath);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new RuntimeException("Fatal: Could not create database directory at " + basePath);
        }
    }

    public String getMetadataPath() {
        return basePath + File.separator + "metadata.json";
    }

    public String getSnapshotPath() {
        return basePath + File.separator + "snapshot.bin";
    }

    public String getWalPath() {
        return basePath + File.separator + "journal.log";
    }
}
