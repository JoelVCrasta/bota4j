package com.b4j.storage.metadata;

import lombok.Data;

@Data
public class Metadata {
    private String version = "1.0";
    private String databaseName;
    private int nodeCount;
    private int edgeCount;
    private long lastSnapshot;
}
