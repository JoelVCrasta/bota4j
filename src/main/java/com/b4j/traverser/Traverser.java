package com.b4j.traverser;

import com.b4j.core.Edge;
import com.b4j.core.Graph;
import com.b4j.core.Node;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class Traverser {
    private Graph graph;
    private Set<Node> currNodes;

    public Traverser(Graph graph, Collection<Node> startingNodes) {
        this.graph = graph;
        this.currNodes = new HashSet<>(startingNodes);
    }

    public Traverser node(String label, Predicate<Node> filter) {
        if (currNodes.isEmpty()) return this;

        this.currNodes = currNodes.stream()
                .filter(n -> label == null || n.getLabel().equals(label))
                .filter(n -> filter == null || filter.test(n))
                .collect(Collectors.toSet());

        return this;
    }

    public Traverser node(String label) {
        return via(label, null);
    }

    public Traverser via(String type, Predicate<Edge> filter) {
        if (currNodes.isEmpty()) return this;

        this.currNodes = currNodes.stream()
                .flatMap(node -> node.getOutgoing().stream())
                .filter(edge -> type == null || edge.getType().equals(type))
                .filter(edge -> filter == null || filter.test(edge))
                .map(Edge::getTo)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return this;
    }

    public Traverser via(String edgeType) {
        return via(edgeType, null);
    }

    public Traverser from(Node node) {
        return new Traverser(this.graph, Collections.singletonList(node));
    }

    public Traverser from(UUID id) {
        Node node = graph.getNodeById(id);
        return new Traverser(this.graph, Collections.singletonList(node));

    }

    public List<Node> findPath(Predicate<Node> criteria, int maxDepth) {
        if (currNodes == null) return Collections.emptyList();

        Node startNode = currNodes.iterator().next();

        Queue<Node> queue = new LinkedList<>();
        Map<Node, Node> cameFrom = new HashMap<>();
        Map<Node, Integer> visited = new HashMap<>();

        queue.add(startNode);
        cameFrom.put(startNode, null);
        visited.put(startNode, 0);

        while(!queue.isEmpty()) {
            Node curr = queue.poll();
            int distance = visited.get(curr);

            if (criteria.test(curr)) {
                return reconstructPath(cameFrom, curr);
            }

            if (distance >= maxDepth) {
                continue;
            }

            for (Node neighbour : graph.getNeighbours(curr)) {
                if (neighbour != null && !visited.containsKey(neighbour)) {
                    visited.put(neighbour, distance + 1);
                    cameFrom.put(neighbour, curr);
                    queue.add(neighbour);
                }
            }

        }

        return Collections.emptyList();
    }

    private List<Node> reconstructPath(Map<Node, Node> cameFrom, Node target) {
        LinkedList<Node> path = new LinkedList<>();
        Node step = target;
        while (step != null) {
            path.addFirst(step);
            step = cameFrom.get(step);
        }

        return path;
    }

    public List<Node> execute() {
        return new ArrayList<>(currNodes);
    }
}
