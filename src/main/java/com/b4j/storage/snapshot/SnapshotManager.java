package com.b4j.storage.snapshot;

import com.b4j.config.DbConfig;
import com.b4j.core.Edge;
import com.b4j.core.Node;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.smile.databind.SmileMapper;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;

public class SnapshotManager {
    private final File file;
    private final ObjectMapper smileMapper = new SmileMapper();

    public SnapshotManager(DbConfig config) {
        this.file = new File(config.getSnapshotPath());
    }

    public void save(Map<UUID, Node> nodes, Map<UUID, Edge> edges) throws IOException {
        Snapshot snapshot = new Snapshot(nodes.values(), edges.values());
        smileMapper.writeValue(file, snapshot);
    }

    public Snapshot load() throws IOException {
        if(!file.exists()) return null;
        return smileMapper.readValue(file, Snapshot.class);
    }
}
