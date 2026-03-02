package com.b4j.core;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Edge {
    @Builder.Default
    @EqualsAndHashCode.Include
    private final UUID id = UUID.randomUUID();

    private String type;
    private UUID fromId;
    private UUID toId;

    @JsonIgnore
    @ToString.Exclude
    private Node from;
    @JsonIgnore
    @ToString.Exclude
    private Node to;

    @Builder.Default
    private Map<String, Object> properties = new HashMap<>();
}
