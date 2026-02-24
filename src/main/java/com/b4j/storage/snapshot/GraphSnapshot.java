package com.b4j.storage.snapshot;

import com.b4j.core.Edge;
import com.b4j.core.Node;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GraphSnapshot {
    private Collection<Node> nodes;
    private Collection<Edge> edges;
}
