package com.b4j.core;

import com.b4j.config.DbConfig;
import com.b4j.storage.Journaler;
import com.b4j.storage.Operation;
import com.b4j.storage.TransactionCommand;

import java.util.*;

public class Graph {
    private final Map<UUID, Node> nodes = new HashMap<>();
    private final Map<UUID, Edge> edges = new HashMap<>();
    private final Journaler journaler;

    public Graph (String dbName) {
        this.journaler = new Journaler(DbConfig.DEFAULT_DB_PATH + dbName);
    }

    public Node addNode(String label, Map<String, Object> props) {
        Node node = Node.builder()
                .label(label)
                .properties(props != null ? props : new HashMap<>())
                .build();

        nodes.put(node.getId(), node);

        journaler.log(TransactionCommand.builder()
                .op(Operation.ADD_NODE)
                .id(node.getId())
                .label(label)
                .value(node.getProperties())
                .build());

        return node;
    }

    public Node addNode(String label) {
        return addNode(label, new HashMap<>());
    }

    public boolean deleteNode(UUID id) {
        Node node = nodes.get(id);
        if (node == null) return false;

        new ArrayList<>(node.getOutgoing()).forEach(edge -> deleteEdge(edge.getId()));
        new ArrayList<>(node.getIncoming()).forEach(edge -> deleteEdge(edge.getId()));

        nodes.remove(id);

        journaler.log(TransactionCommand.builder()
                .op(Operation.DELETE_NODE)
                .id(id)
                .build());

        return true;
    }

    public Edge addEdge(Node from, Node to, String type, Map<String, Object> props) {
        Edge edge = Edge.builder()
                .from(from)
                .to(to)
                .fromId(from.getId())
                .toId(to.getId())
                .type(type)
                .properties(props != null ? props : new HashMap<>())
                .build();

        edges.put(edge.getId(), edge);
        from.getOutgoing().add(edge);
        to.getIncoming().add(edge);

        journaler.log(TransactionCommand.builder()
                .op(Operation.ADD_EDGE)
                .id(edge.getId())
                .label(type)
                .fromId(from.getId())
                .toId(to.getId())
                .value(edge.getProperties())
                .build());

        return edge;
    }

    public boolean deleteEdge(UUID id) {
        Edge edge = edges.get(id);
        if (edge == null) return false;

        Node fromNode = edge.getFrom();
        Node toNode = edge.getTo();

        if (fromNode != null) {
            fromNode.getOutgoing().removeIf(e -> e.getId().equals(id));
        }
        if (toNode != null) {
            toNode.getIncoming().removeIf(e -> e.getId().equals(id));
        }

        edges.remove(id);

        journaler.log(TransactionCommand.builder()
                .op(Operation.DELETE_EDGE)
                .id(id)
                .build());

        return true;
    }

    public boolean updateNodeProperty(UUID id, String key, Object value) {
        Node node = nodes.get(id);
        if (node == null) return false;

        node.getProperties().put(key, value);

        journaler.log(TransactionCommand.builder()
                .op(Operation.UPDATE_N_PROP)
                .id(id)
                .key(key)
                .value(value)
                .build());

        return true;
    }

    public boolean deleteNodeProperty(UUID id, String key) {
        Node node = nodes.get(id);
        if (node == null) return false;

        node.getProperties().remove(key);

        journaler.log(TransactionCommand.builder()
                .op(Operation.DELETE_N_PROP)
                .id(id)
                .key(key)
                .build());

        return true;
    }

    public boolean updateEdgeProperty(UUID id, String key, Object value) {
        Edge edge = edges.get(id);
        if (edge == null) return false;

        edge.getProperties().put(key, value);

        journaler.log(TransactionCommand.builder()
                .op(Operation.UPDATE_E_PROP)
                .id(id)
                .key(key)
                .value(value)
                .build());

        return true;
    }

    public boolean deleteEdgeProperty(UUID id, String key) {
        Edge edge = edges.get(id);
        if (edge == null) return false;

        edge.getProperties().remove(key);

        journaler.log(TransactionCommand.builder()
                .op(Operation.DELETE_E_PROP)
                .id(id)
                .key(key)
                .build());

        return true;
    }

    public List<Node> getNeighbours(Node node) {
        return node.getOutgoing()
                .stream()
                .map(Edge::getTo)
                .toList();
    }
}
