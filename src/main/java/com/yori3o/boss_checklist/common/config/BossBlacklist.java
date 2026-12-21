package com.yori3o.boss_checklist.common.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Persistent exclusions; does not delete definitions, translations or player progress. */
public final class BossBlacklist {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path path;
    private Set<String> ids = Set.of();

    public BossBlacklist(Path path) { this.path = path; }

    public synchronized void load() throws IOException {
        Set<String> loaded = new LinkedHashSet<>();
        if (Files.exists(path)) {
            try (var reader = Files.newBufferedReader(path)) {
                List<String> entries = GSON.fromJson(reader, TypeToken.getParameterized(List.class, String.class).getType());
                if (entries != null) for (String id : entries) {
                    if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) {
                        throw new IOException("Invalid boss blacklist id: " + id);
                    }
                    loaded.add(id);
                }
            }
        }
        ids = Set.copyOf(loaded);
    }

    public synchronized boolean contains(String id) { return ids.contains(id); }

    public synchronized void add(String id) throws IOException {
        if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9/._-]+")) {
            throw new IllegalArgumentException("Invalid boss id: " + id);
        }
        load();
        Set<String> updated = new LinkedHashSet<>(ids);
        updated.add(id);
        Files.createDirectories(path.getParent());
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try (var writer = Files.newBufferedWriter(temporary)) {
            GSON.toJson(updated.stream().sorted().toList(), writer);
        }
        try {
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        }
        ids = Set.copyOf(updated);
    }
}
