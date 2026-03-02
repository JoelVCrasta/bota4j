package com.b4j.core;

import com.b4j.config.DbConfig;
import com.b4j.storage.StorageEngine;
import com.b4j.storage.snapshot.Snapshot;
import com.b4j.storage.wal.Operation;
import com.b4j.storage.wal.TransactionCommand;
import com.b4j.traverser.Traverser;

import java.util.*;

public class Graph {
    private final Map<UUID, Node> nodes = new HashMap<>();
    private final Map<UUID, Edge> edges = new HashMap<>();
    private final StorageEngine storageEngine;
    private final String dbName;

    public Graph (String dbName) {
        DbConfig config = new DbConfig(dbName);
        this.storageEngine = new StorageEngine(config);
        this.dbName = dbName;

        // if WAL max size is reached then trigger a snapshot
        this.storageEngine.getWal().setSnapshotTrigger(() -> storageEngine.snapshot(nodes, edges));

        // perform a snapshot during the shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("b4j shutting down...");
            storageEngine.snapshotSync(nodes, edges);
            storageEngine.stop();
            System.out.println("b4j stopped");
        }));

        boot();
    }

    /**
     * Load the snapshot from the disk and rehydrate the data.
     * Replay the stored transactions in the WAL
     */
    private void boot() {
        Snapshot snapshot = storageEngine.initialLoad();

        if (snapshot != null) {
            System.out.println("Graph instance " + dbName + " started");
            rehydrate(snapshot);
        } else {
            System.out.println("New graph instance " + dbName + " created");
        }

        storageEngine.getWal().replay(this);
    }

    /**
     * Takes an extracted snapshot and populates the graph's internal state.
     * This reconstructs the pointers between nodes and edges.
     */
    private void rehydrate(Snapshot snapshot) {
        nodes.clear();
        edges.clear();

        if (snapshot.getNodes() != null) {
            for (Node node : snapshot.getNodes()) {
                if (node.getOutgoing() == null) node.setOutgoing(new ArrayList<>());
                if (node.getIncoming() == null) node.setIncoming(new ArrayList<>());
                this.nodes.put(node.getId(), node);
            }
        }

        if (snapshot.getEdges() != null) {
            for (Edge edge : snapshot.getEdges()) {
                Node from = nodes.get(edge.getFromId());
                Node to = nodes.get(edge.getToId());

                if (from != null && to != null) {
                    edge.setFrom(from);
                    edge.setTo(to);
                    edges.put(edge.getId(), edge);

                    from.getOutgoing().add(edge);
                    to.getIncoming().add(edge);
                } else {
                    System.out.println("Warn: Skipping dangling edge: " + edge.getId());
                }
            }
        }

    }

    /**
     * Applies the command from the WAL to the graph object.
     * Checks the command operation and runs the specific operation case.
     */
    public void applyCommand(TransactionCommand cmd) {
        switch (cmd.getOp()) {
            case ADD_NODE -> internalAddNode(cmd.getId(), cmd.getLabel(), (Map<String, Object>) cmd.getValue());
            case ADD_EDGE -> internalAddEdge(cmd.getId(), cmd.getFromId(), cmd.getToId(), cmd.getLabel(), (Map<String, Object>) cmd.getValue());
            case DELETE_NODE -> internalDeleteNode(cmd.getId());
            case DELETE_EDGE -> internalDeleteEdge(cmd.getId());
            case UPDATE_N_PROP -> internalUpdateProperty(cmd.getId(), cmd.getKey(), cmd.getValue(), true);
            case UPDATE_E_PROP -> internalUpdateProperty(cmd.getId(), cmd.getKey(), cmd.getValue(), false);
            case DELETE_N_PROP -> internalDeleteProperty(cmd.getId(), cmd.getKey(), true);
            case DELETE_E_PROP -> internalDeleteProperty(cmd.getId(), cmd.getKey(), false);
        }
    }

    public void snapshot() {
        storageEngine.snapshot(nodes, edges);
    }

    public void stop() {
        storageEngine.stop();
    }

    public Collection<Node> getNodes() {
        return nodes.values();
    }

    public Collection<Edge> getEdges() {
        return edges.values();
    }


    public Node addNode(String label, Map<String, Object> props) {
        Node node = internalAddNode(null, label, props);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.ADD_NODE)
                .id(node.getId())
                .label(label)
                .value(node.getProperties())
                .build()
        );

        return node;
    }

    public Node addNode(String label) {
        return addNode(label, new HashMap<>());
    }

    public boolean deleteNode(UUID id) {
        if (!nodes.containsKey(id)) return false;
        internalDeleteNode(id);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.DELETE_NODE)
                .id(id)
                .build());

        return true;
    }

    public Edge addEdge(Node from, Node to, String type, Map<String, Object> props) {
        if (from == null || to == null) return null;
        Edge edge = internalAddEdge(null, from.getId(), to.getId(), type, props);

        if (edge == null) {
            System.err.println("Failed to create edge: Node references lost in map.");
            return null;
        }

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.ADD_EDGE)
                .id(edge.getId())
                .label(type)
                .fromId(edge.getFromId())
                .toId(edge.getToId())
                .value(props)
                .build());

        return edge;
    }

    public boolean deleteEdge(UUID id) {
        if (!edges.containsKey(id)) return false;
        internalDeleteEdge(id);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.DELETE_EDGE)
                .id(id)
                .build());

        return true;
    }

    public boolean updateNodeProperty(UUID id, String key, Object value) {
        if (!nodes.containsKey(id)) return false;
        internalUpdateProperty(id, key, value, true);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.UPDATE_N_PROP)
                .id(id)
                .key(key)
                .value(value)
                .build());

        return true;
    }

    public boolean deleteNodeProperty(UUID id, String key) {
        if (!nodes.containsKey(id)) return false;
        internalDeleteProperty(id, key, true);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.DELETE_N_PROP)
                .id(id)
                .key(key)
                .build());

        return true;
    }

    public boolean updateEdgeProperty(UUID id, String key, Object value) {
        if (!edges.containsKey(id)) return false;
        internalUpdateProperty(id, key, value, false);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.UPDATE_E_PROP)
                .id(id)
                .key(key)
                .value(value)
                .build());

        return true;
    }

    public boolean deleteEdgeProperty(UUID id, String key) {
        if (!edges.containsKey(id)) return false;
        internalDeleteProperty(id, key, false);

        storageEngine.getWal().log(TransactionCommand.builder()
                .op(Operation.DELETE_E_PROP)
                .id(id)
                .key(key)
                .build());

        return true;
    }

    public Node getNodeById(UUID id) {
        return nodes.get(id);
    }

    public List<Node> getNeighbours(Node node) {
        return node.getOutgoing()
                .stream()
                .map(Edge::getTo)
                .toList();
    }

    public Traverser query() {
        return new Traverser(this, getNodes());
    }


    // INTERNAL METHODS -----------------------------------------------------------------

    private Node internalAddNode(UUID id, String label, Map<String, Object> props) {
        Node.NodeBuilder builder = Node.builder()
                .label(label)
                .properties(props != null ? props : new HashMap<>())
                .outgoing(new ArrayList<>())
                .incoming(new ArrayList<>());

        if (id != null) {
            builder.id(id);
        }

        Node node = builder.build();
        nodes.put(node.getId(), node);
        return node;
    }

    private void internalDeleteNode(UUID id) {
        Node node = nodes.get(id);
        if (node != null) {
            new ArrayList<>(node.getOutgoing()).forEach(e -> internalDeleteEdge(e.getId()));
            new ArrayList<>(node.getIncoming()).forEach(e -> internalDeleteEdge(e.getId()));
            nodes.remove(id);
        }
    }

    private Edge internalAddEdge(UUID id, UUID fromId, UUID toId, String type, Map<String, Object> props) {
        Node from = nodes.get(fromId);
        Node to = nodes.get(toId);

        if (from == null || to == null) return null;

        Edge.EdgeBuilder builder = Edge.builder()
                .fromId(fromId)
                .toId(toId)
                .from(from)
                .to(to)
                .type(type)
                .properties(props != null ? props : new HashMap<>());

        if (id != null) {
            builder.id(id);
        }

        Edge edge = builder.build();
        edges.put(edge.getId(), edge);
        from.getOutgoing().add(edge);
        to.getIncoming().add(edge);
        return edge;
    }

    private void internalDeleteEdge(UUID id) {
        Edge edge = edges.get(id);
        if (edge != null) {
            if (edge.getFrom() != null) edge.getFrom().getOutgoing().remove(edge);
            if (edge.getTo() != null) edge.getTo().getIncoming().remove(edge);
            edges.remove(id);
        }
    }

    private void internalUpdateProperty(UUID id, String key, Object value, boolean isNode) {
        if (isNode) {
            Node n = nodes.get(id);
            if (n != null) n.getProperties().put(key, value);
        } else {
            Edge e = edges.get(id);
            if (e != null) e.getProperties().put(key, value);
        }
    }

    private void internalDeleteProperty(UUID id, String key, boolean isNode) {
        if (isNode) {
            Node n = nodes.get(id);
            if (n != null) n.getProperties().remove(key);
        } else {
            Edge e = edges.get(id);
            if (e != null) e.getProperties().remove(key);
        }
    }
}
