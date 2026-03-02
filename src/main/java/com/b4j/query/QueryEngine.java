package com.b4j.query;

import com.b4j.core.Edge;
import com.b4j.core.Graph;
import com.b4j.core.Node;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

public class QueryEngine {
    private Graph graph;
    private final Set<String> KEYWORDS = Set.of("CREATE", "DELETE", "NODE", "EDGE", "PROPS", "FROM", "TO");

    public QueryEngine(Graph graph) {
        this.graph = graph;
    }

    public Object execute(String input) {
        Deque<String> tokens = new LinkedList<>(Arrays.asList(input.trim().split("\\s+")));

        if (tokens.isEmpty()) return "No query provided.";

        String command = tokens.poll().toUpperCase();

        try {
            return switch (command) {
                case "CREATE" -> handleCreate(tokens);
                case "DELETE" -> handleDelete(tokens);
                default -> "Unknown query '" + command + "'";
            };
        } catch (NoSuchElementException e) {
            return "Error: Incomplete syntax. " + e.getMessage();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String handleCreate(Deque<String> tokens) {
        String target = !tokens.isEmpty() ? tokens.poll().toUpperCase() : null;
        if (target == null) return "Target cannot be null";

        if (target.equals("NODE")) {
            return handleCreateNode(tokens);
        } else if (target.equals("EDGE")) {
            return  handleCreateEdge(tokens);
        }

        return "Invalid target" + target;
    }

    private String handleCreateNode(Deque<String> tokens) {
        Map<String, Object> props = new HashMap<>();

        String label = tokens.poll();
        if (label == null) return "LABEL cannot be null";
        if (isKeyword(label)) return label + " is a keyword and cannot be used.";

        while (!tokens.isEmpty()) {
            String token = tokens.poll();

            if (token.equalsIgnoreCase("PROPS")) {
                if (tokens.isEmpty()) return "PROPS keyword found but no properties provided.";

                String remainingJson = String.join(" ", tokens);
                tokens.clear();

                try {
                    props = parseProps(remainingJson);
                } catch (IllegalArgumentException e) {
                    return e.getMessage();
                }
            } else {
                return "Unexpected token " + token;
            }
        }

        Node n = graph.addNode(label, props);
        return "Created NODE " + n.getId();
    }

    private String handleCreateEdge(Deque<String> tokens) {
        Map<String, Object> props = new HashMap<>();
        String type = tokens.poll();

        if (type == null) return "Error: TYPE cannot be null";
        if (isKeyword(type)) return type + " is a keyword and cannot be used as a Type.";

        UUID fromId = null;
        UUID toId = null;

        while (!tokens.isEmpty()) {
            String token = tokens.poll();

            if (token.equalsIgnoreCase("FROM")) {
                if (tokens.isEmpty()) return "FROM keyword found but no UUID provided.";
                fromId = UUID.fromString(tokens.poll());
            } else if (token.equalsIgnoreCase("TO")) {
                if (tokens.isEmpty()) return "TO keyword found but no UUID provided.";
                toId = UUID.fromString(tokens.poll());
            } else if (token.equalsIgnoreCase("PROPS")) {
                if (tokens.isEmpty()) return "PROPS keyword found but no properties provided.";

                String remainingJson = String.join(" ", tokens);
                tokens.clear();

                try {
                    props = parseProps(remainingJson);
                } catch (IllegalArgumentException e) {
                    return e.getMessage();
                }
            } else {
                return "Unexpected token " + token;
            }
        }

        if (fromId == null || toId == null) {
            return "Both FROM and TO nodes must be specified.";
        }

        Node fromNode = graph.getNodeById(fromId);
        Node toNode = graph.getNodeById(toId);

        if (fromNode == null) return "FROM node (" + fromId + ") does not exist.";
        if (toNode == null) return "TO node (" + toId + ") does not exist.";

        Edge e = graph.addEdge(fromNode, toNode, type, props);
        return "Created EDGE " + e.getId();
    }

    private String handleDelete(Deque<String> tokens) {
        String target = !tokens.isEmpty() ? tokens.poll().toUpperCase() : null;
        if (target == null) return "Target cannot be null";

        String idString = !tokens.isEmpty() ? tokens.poll() : null;
        if (idString == null) return "ID cannot be null";

        UUID id = UUID.fromString(idString);

        if (target.equals("NODE")) {
            return handleDeleteNode(id);
        } else if (target.equals("EDGE")) {
            return  handleDeleteEdge(id);
        }

        return "Invalid target" + target;
    }

    private String handleDeleteNode(UUID id) {
        boolean success = graph.deleteNode(id);
        return success ? "Node deleted." : "Node " + id + " not found";
    }

    private String handleDeleteEdge(UUID id) {
        boolean success = graph.deleteEdge(id);
        return success ? "Edge deleted." : "Edge " + id + " not found.";
    }


    // Helpers ---------------------------------------

    private Map<String, Object> parseProps(String propString) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.readValue(propString, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid property format " + e.getMessage());
        }
    }

    public boolean isKeyword(String word) {
        if (word == null) return false;
        return KEYWORDS.contains(word.toUpperCase());
    }
}

