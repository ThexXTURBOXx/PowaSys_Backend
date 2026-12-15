package de.femtopedia.powasysbackend.api;

import de.femtopedia.powasysbackend.util.Logger;
import de.femtopedia.powasysbackend.util.Util;
import java.io.IOException;
import java.io.Reader;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
public abstract class CopyOnWriteStorage extends ContinuouslyPushedStorage {

    private static final Logger LOGGER = Logger.forClass(CopyOnWriteStorage.class);

    private final List<CachedEntry> queue = new CopyOnWriteArrayList<>();

    protected abstract void pushChanges();

    protected enum QueueEntryResult {
        HANDLED,
        RETRY,
        STOP
    }

    @Override
    public List<CachedEntry> getQueue() {
        return List.copyOf(queue);
    }

    protected final void processQueue(Function<CachedEntry, QueueEntryResult> handler) {
        for (CachedEntry entry : queue) {
            QueueEntryResult result = handler.apply(entry);
            if (result == QueueEntryResult.HANDLED) {
                queue.remove(entry);
            } else if (result == QueueEntryResult.STOP) {
                break;
            }
        }
    }

    @Override
    public void store(DataEntry dataEntry) {
        queue.add(new CachedEntry(OffsetDateTime.now(), dataEntry));
    }

    @Override
    protected void applyChanges() {
        pushChanges();
        persistQueue();
    }

    private void persistQueue() {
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
    public void loadQueue(Reader reader) {
        List<CachedEntry> queue = Util.GSON.fromJson(reader, CachedEntry.CACHED_ENTRY_LIST_TYPE);
        if (queue != null) {
            this.queue.addAll(queue);
        }
    }

    @Override
    public void dumpQueue(Appendable writer) {
        Util.GSON.toJson(queue, writer);
    }

}
