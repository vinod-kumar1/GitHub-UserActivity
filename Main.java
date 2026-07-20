package org.example;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Scanner;

public class Main {
    // 1. Standardized entry point
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        // 2. Reusing heavy components outside the loop
        ObjectMapper mapper = new ObjectMapper();
        HttpClient client = HttpClient.newHttpClient();

        System.out.println("GitHub Activity Tracker initialized. Type 'exit' to quit.");

        while (true) {
            System.out.print("> ");
            String rawInput = sc.nextLine().trim();
            if (rawInput.isEmpty()) continue;

            String[] input = rawInput.split("\\s+");
            String op = input[0];

            // Added a way to gracefully break the loop
            if (op.equalsIgnoreCase("exit")) {
                System.out.println("Goodbye!");
                break;
            }

            if (op.equals("github-activity") && input.length == 2) {
                String username = input[1];
                try {
                    // 3. Dynamically passing the parsed username variable + adding a User-Agent header (required by GitHub API)
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create("https://api.github.com/users/" + username + "/events"))
                            .header("User-Agent", "Java-HttpClient")
                            .GET()
                            .build();

                    HttpResponse<InputStream> res = client.send(req, HttpResponse.BodyHandlers.ofInputStream());

                    // Quick status check to handle typos / missing users safely
                    if (res.statusCode() != 200) {
                        System.out.println("Error: GitHub user not found or API issue (Status: " + res.statusCode() + ")");
                        continue;
                    }

                    JsonNode node = mapper.readTree(res.body());
                    ArrayList<String> commits = new ArrayList<>();
                    ArrayList<String> issues = new ArrayList<>();
                    ArrayList<String> starred = new ArrayList<>();

                    int size = node.size();
                    for (int i = 0; i < size; i++) {
                        JsonNode n = node.get(i);
                        JsonNode typeNode = n.get("type");

                        if (typeNode != null) {
                            String eventType = typeNode.asString();

                            // Safe parsing based on standard GitHub event shapes

                            if (eventType.equals("PushEvent") && n.has("repo")) {
                                commits.add(n.get("repo").get("name").asString());
                            } else if ((eventType.equals("IssuesEvent") || eventType.equals("PullRequestEvent")) && n.has("payload")) {
                                JsonNode payload = n.get("payload");
                                if (payload.path("repo").isMissingNode()) {
                                    issues.add(n.get("repo").get("name").asString());
                                }
                            } else if (eventType.equals("WatchEvent") && n.has("repo")) { // WatchEvent means starring
                                starred.add(n.get("repo").get("name").asString());
                            }
                        }
                    }

                    if (!commits.isEmpty()) {
                        System.out.println("Pushed " + commits.size() + " commits to " + commits.get(0));
                    }
                    if (!issues.isEmpty()) {
                        System.out.println("Opened a new issue in " + issues.get(0));
                    }
                    if (!starred.isEmpty()) {
                        System.out.println("Starred " + starred.get(0));
                    }

                } catch (Exception err) {
                    System.out.println("An unexpected error occurred: " + err.getMessage());
                }
            } else {
                System.out.println("Invalid Command. Use: github-activity <username>");
            }
        }
        sc.close();
    }

    // 4. Simplified cleaner extraction using .asString()
    public static String getPath(JsonNode node) {
        if (node == null) return "";
        String rawUrl = node.asString();
        return URI.create(rawUrl).getPath();
    }
}