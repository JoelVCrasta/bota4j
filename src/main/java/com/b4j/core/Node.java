package com.b4j.core;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.ToString;

import java.util.*;

@Data
@Builder
@AllArgsConstructor
public class Node {
    @Builder.Default
    private final UUID id = UUID.randomUUID();

    private String label;

    @Builder.Default
    private Map<String, Object> properties = new HashMap<>();

    @Builder.Default
    @ToString.Exclude
    private List<Edge> outgoing = new ArrayList<>();

    @Builder.Default
    @ToString.Exclude
    private List<Edge> incoming = new ArrayList<>();
}


