package com.b4j.core;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import java.util.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Node {
    @Builder.Default
    @EqualsAndHashCode.Include
    private final UUID id = UUID.randomUUID();

    private String label;

    @Builder.Default
    private Map<String, Object> properties = new HashMap<>();

    @JsonIgnore
    @Builder.Default
    @ToString.Exclude
    private List<Edge> outgoing = new ArrayList<>();

    @JsonIgnore
    @Builder.Default
    @ToString.Exclude
    private List<Edge> incoming = new ArrayList<>();
}


