package com.b4j.core;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.ToString;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class Edge {
    @Builder.Default
    private final UUID id = UUID.randomUUID();

    private String type;
    private UUID fromId;
    private UUID toId;

    @ToString.Exclude
    private transient Node from;
    @ToString.Exclude
    private transient Node to;

    @Builder.Default
    private Map<String, Object> properties = new HashMap<>();
}
