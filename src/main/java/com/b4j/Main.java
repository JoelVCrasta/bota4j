package com.b4j;

import com.b4j.core.Graph;
import com.b4j.core.Node;
import com.b4j.traverser.P;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Graph g = new Graph("school");

        Map<String, Object> aliceProps = new HashMap<>();
        aliceProps.put("name", "Alice");
        aliceProps.put("index", 1);
        Node alice = g.addNode("Student", aliceProps);

        Map<String, Object> bobProps = new HashMap<>();
        bobProps.put("name", "Bob");
        bobProps.put("index", 2);
        Node bob = g.addNode("Student", bobProps);

        Map<String, Object> csProps = new HashMap<>();
        csProps.put("name", "Computer Science");
        Node course = g.addNode("Course", csProps);

        g.addEdge(alice, bob, "FRIEND", new HashMap<>());
        g.addEdge(bob, course, "ENROLLED_IN", new HashMap<>());

        System.out.println("\nTesting Traversal (Alice -> Friends -> Courses):");
        List<Node> enrolledCourses = g.query()
                .from(alice)
                .via("FRIEND")
                .via("ENROLLED_IN")
                .execute();

        enrolledCourses.forEach(n ->
                System.out.println("Found Course: " + n.getProperties().get("name")));


        System.out.println("\nTesting BFS Pathfinding (Alice to CS Course):");
        List<Node> path = g.query().from(alice)
                .findPath(P.eq("name", "Computer Science"), 5);

        if (!path.isEmpty()) {
            System.out.println("Path Found! Length: " + (path.size() - 1));
            StringBuilder route = new StringBuilder();
            for (Node n : path) {
                route.append(n.getProperties().get("name")).append(" (").append(n.getLabel()).append(") -> ");
            }
            System.out.println(route.substring(0, route.length() - 4));
        } else {
            System.out.println("No path found.");
        }

        System.out.println("\nTesting Property Filter (All students with index > 0):");
        int count = g.query()
                .node("Student", P.gt("index", 0))
                .execute()
                .size();
        System.out.println("Result count: " + count);
    }
}
