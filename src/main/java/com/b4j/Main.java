package com.b4j;

import com.b4j.core.Graph;
import com.b4j.core.Node;

import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Graph g = new Graph("student");

        System.out.println("Starting bulk load to trigger WAL rotation...");

        for (int i = 0; i < 100000; i++) {
            Node n = g.addNode("TestNode", Map.of(
                    "index", i,
                    "payload", "some_random_long_string_to_fill_up_bytes_" + i
            ));

            if (i % 1000 == 0) {
                System.out.println("Inserted " + i + " nodes...");
            }

            // try { Thread.sleep(1); } catch (InterruptedException e) {}
        }

        System.out.println("Bulk load finished. Current nodes in memory: " + g.getNodes().size());


        try { Thread.sleep(2000); } catch (InterruptedException e) {}

        System.out.println("Stopping graph...");
        g.stop();
        System.out.println("Test complete.");

//        Graph g = new Graph("student");
//
//        if (g.getNodes().isEmpty()) {
//            System.out.println("Graph is empty, adding initial data...");
//
//            Node alice = g.addNode("Person", Map.of("name", "Alice"));
//            Node bob = g.addNode("Person", Map.of("name", "Bob"));
//            g.addEdge(alice, bob, "FOLLOWS", null);
//        }
//
//        System.out.println("\n--- Current Graph Contents ---");
//
//        System.out.println("Nodes (" + g.getNodes().size() + "):");
//        g.getNodes().forEach(node -> {
//            System.out.println("  ID: " + node.getId() + " | Label: " + node.getLabel() + " | Props: " + node.getProperties());
//        });
//
//        System.out.println("\nEdges (" + g.getEdges().size() + "):");
//        g.getEdges().forEach(edge -> {
//            System.out.println("  " + edge.getFrom().getProperties().get("name") +
//                    " --[" + edge.getType() + "]--> " +
//                    edge.getTo().getProperties().get("name"));
//        });
//
//        System.out.println("------------------------------\n");
//
//        g.stop();
    }
}