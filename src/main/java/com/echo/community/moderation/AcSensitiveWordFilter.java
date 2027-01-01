package com.echo.community.moderation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Component
public class AcSensitiveWordFilter implements SensitiveWordFilter {
    private final Node root = new Node();

    public AcSensitiveWordFilter(@Value("${echo.moderation.words:枪支,毒品}") String words) {
        for (String word : words.split(",")) {
            String normalized = word.trim();
            if (!normalized.isEmpty()) {
                insert(normalized);
            }
        }
        buildFailureLinks();
    }

    @Override
    public boolean containsSensitiveWord(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        Node current = root;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            while (current != root && !current.children.containsKey(ch)) {
                current = current.fail;
            }
            current = current.children.getOrDefault(ch, root);
            if (!current.outputs.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private void insert(String word) {
        Node current = root;
        for (char ch : word.toCharArray()) {
            current = current.children.computeIfAbsent(ch, ignored -> new Node());
        }
        current.outputs.add(word);
    }

    private void buildFailureLinks() {
        java.util.ArrayDeque<Node> queue = new java.util.ArrayDeque<>();
        root.fail = root;
        for (Node child : root.children.values()) {
            child.fail = root;
            queue.add(child);
        }
        while (!queue.isEmpty()) {
            Node current = queue.remove();
            for (Map.Entry<Character, Node> entry : current.children.entrySet()) {
                char ch = entry.getKey();
                Node child = entry.getValue();
                Node fallback = current.fail;
                while (fallback != root && !fallback.children.containsKey(ch)) {
                    fallback = fallback.fail;
                }
                child.fail = fallback.children.getOrDefault(ch, root);
                child.outputs.addAll(child.fail.outputs);
                queue.add(child);
            }
        }
    }

    private static final class Node {
        private final Map<Character, Node> children = new HashMap<>();
        private final Set<String> outputs = new HashSet<>();
        private Node fail;
    }
}
