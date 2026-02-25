package com.b4j.storage;

import com.b4j.config.DbConfig;
import com.b4j.core.Edge;
import com.b4j.core.Node;
import com.b4j.storage.metadata.Metadata;
import com.b4j.storage.metadata.MetadataManager;
import com.b4j.storage.snapshot.Snapshot;
import com.b4j.storage.snapshot.SnapshotManager;
import com.b4j.storage.wal.WriteAheadLog;
import lombok.Data;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * The storage engine for all b4j operations.
 * Coordinates Metadata, Binary Snapshots, and the Write-Ahead Log.
 */
@Data
public class StorageEngine {
    private final MetadataManager metadataManager;
    private final SnapshotManager snapshotManager;
    private final WriteAheadLog wal;
    private final String dbName;

    // for async checkpoint operation
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    // background service for saving tasks
    private final ExecutorService asyncService = Executors.newSingleThreadExecutor();

    private final AtomicBoolean isSnapshotting = new AtomicBoolean(false);

    public StorageEngine(DbConfig config) {
        this.metadataManager = new MetadataManager(config);
        this.snapshotManager = new SnapshotManager(config);
        this.wal = new WriteAheadLog(config);
        this.dbName = config.getDbName();
    }

    /**
     * Load the existing database snapshot state.
     * Returns null if it's a new database.
     */
    public Snapshot initialLoad() {
        try {
            Metadata metadata = metadataManager.load();
            if (metadata == null) {
                return null;    // new database
            }

            return snapshotManager.load();
        } catch (IOException e) {
            System.err.println("Warn: Could not load the initial state :" + e.getMessage());
            return null;
        }
    }

    private Runnable createSaveTask(Map<UUID, Node> nodes, Map<UUID, Edge> edges) {
        return () -> {
            wal.preSnapshot();

            try {
                snapshotManager.save(nodes, edges);

                Metadata metadata = new Metadata();
                metadata.setDatabaseName(dbName);
                metadata.setNodeCount(nodes.size());
                metadata.setEdgeCount(edges.size());
                metadata.setLastSnapshot(System.currentTimeMillis());
                metadataManager.save(metadata);

                wal.postSnapshot();
                System.out.println("Snapshot saved");
            } catch (IOException e) {
                System.err.println("Error: Snapshot failed: " + e.getMessage());
            }
        };
    }

    public void snapshotSync(Map<UUID, Node> nodes, Map<UUID, Edge> edges) {
        lock.writeLock().lock();
        try {
            Runnable saveTask = createSaveTask(nodes, edges);
            saveTask.run();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void snapshot(Map<UUID, Node> nodes, Map<UUID, Edge> edges) {
        if (asyncService.isShutdown()) return;

        if (isSnapshotting.compareAndSet(false, true)) {
            Map<UUID, Node> nodesCopy;
            Map<UUID, Edge> edgesCopy;

            lock.readLock().lock();
            try {
                nodesCopy = new HashMap<>(nodes);
                edgesCopy = new HashMap<>(edges);
            } finally {
                lock.readLock().unlock();
            }

            asyncService.submit(() -> {
                try {
                    createSaveTask(nodesCopy, edgesCopy).run();
                } finally {
                    isSnapshotting.set(false);
                }
            });
        }
    }

    public void stop() {
        wal.stop();
        asyncService.shutdown();

        try {
            if (!asyncService.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
                System.err.println("Warn: Storage Engine did not shut down in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
