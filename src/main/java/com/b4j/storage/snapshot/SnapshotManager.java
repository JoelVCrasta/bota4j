package com.b4j.storage.snapshot;

import com.b4j.core.Edge;
import com.b4j.core.Node;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.smile.databind.SmileMapper;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;

public class SnapshotManager {
    private final ObjectMapper smileMapper = new SmileMapper();

    public void save(Map<UUID, Node> nodes, Map<UUID, Edge> edges, File file) throws IOException {
        GraphSnapshot gs = new GraphSnapshot(nodes.values(), edges.values());
        smileMapper.writeValue(file, gs);
    }

    public GraphSnapshot load(File file) throws IOException {
        if(!file.exists()) return null;
        return smileMapper.readValue(file, GraphSnapshot.class);
    }
}
