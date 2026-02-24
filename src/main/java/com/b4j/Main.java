package com.b4j;

import com.b4j.core.Graph;
import com.b4j.core.Node;

import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Graph g = new Graph("student");

        Node alice = g.addNode("Person", Map.of("name", "Alice"));
        Node bob = g.addNode("Person", Map.of("name", "Bob"));

        g.addEdge(alice, bob, "FOLLOWS", null);
    }
}