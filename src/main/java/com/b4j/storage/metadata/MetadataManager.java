package com.b4j.storage.metadata;

import com.b4j.config.DbConfig;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;

public class MetadataManager {
    private final File file;
    private final ObjectMapper mapper = new ObjectMapper();

    public MetadataManager(DbConfig config) {
        this.file = new File(config.getMetadataPath());
    }

    public void save(Metadata metadata) throws IOException {
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, metadata);
    }

    public Metadata load() throws IOException {
        if(!file.exists()) return null;
        return mapper.readValue(file, Metadata.class);
    }
}
