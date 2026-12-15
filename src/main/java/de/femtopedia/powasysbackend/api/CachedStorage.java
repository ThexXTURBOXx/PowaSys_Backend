package de.femtopedia.powasysbackend.api;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public interface CachedStorage extends Storage {

    List<CachedEntry> getQueue();

    void clearQueue();

    boolean isQueueEmpty();

    void setQueueWasEmpty(boolean queueWasEmpty);

    boolean wasQueueEmpty();

    default void loadQueue() throws IOException {
        createQueueFile();
        try (BufferedReader br = Files.newBufferedReader(queueFile())) {
            loadQueue(br);
        }
    }

    void loadQueue(Reader reader);

    default void dumpQueue() throws IOException {
        if (isQueueEmpty() && wasQueueEmpty()) return;
        setQueueWasEmpty(isQueueEmpty());
        createQueueFile();
        try (BufferedWriter bw = Files.newBufferedWriter(queueFile())) {
            dumpQueue(bw);
        }
    }

    void dumpQueue(Appendable writer);

    default void createQueueFile() throws IOException {
        Path queueFile = queueFile();
        if (!Files.isRegularFile(queueFile)) {
            Files.createFile(queueFile);
        }
    }

    default Path queueFile() {
        return Path.of("queue.json");
    }

}
