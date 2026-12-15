package de.femtopedia.powasysbackend.api;

import de.femtopedia.powasysbackend.util.Logger;
import de.femtopedia.powasysbackend.util.Util;
import java.io.IOException;
import java.io.Reader;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public abstract class CopyOnWriteStorage extends ContinuouslyPushedStorage {

    private static final Logger LOGGER = Logger.forClass(CopyOnWriteStorage.class);

    private volatile boolean queueWasEmpty = false;

    private final List<CachedEntry> queue = new CopyOnWriteArrayList<>();

    public abstract void pushChanges();

    @Override
    public void store(DataEntry dataEntry) {
        queue.add(new CachedEntry(OffsetDateTime.now(), dataEntry));
    }

    @Override
    public void applyChanges() {
        pushChanges();
        persistQueue();
    }

    public void persistQueue() {
        try {
            dumpQueue();
        } catch (IOException e) {
            LOGGER.error("Error dumping queue", e);
        }
    }

    @Override
    public void clearQueue() {
        queue.clear();
    }

    @Override
    public boolean isQueueEmpty() {
        return queue.isEmpty();
    }

    @Override
    public void setQueueWasEmpty(boolean queueWasEmpty) {
        this.queueWasEmpty = queueWasEmpty;
    }

    @Override
    public boolean wasQueueEmpty() {
        return queueWasEmpty;
    }

    @Override
    public void loadQueue(Reader reader) {
        List<CachedEntry> queue = Util.GSON.fromJson(reader, CachedEntry.CACHED_ENTRY_LIST_TYPE);
        if (queue != null && queue.isEmpty()) {
            this.queue.addAll(queue);
        }
    }

    @Override
    public void dumpQueue(Appendable writer) {
        Util.GSON.toJson(queue, writer);
    }

}
