package de.femtopedia.powasysbackend.api;

public abstract class DefaultCachedStorage implements CachedStorage {

    private volatile boolean queueWasEmpty = false;

    @Override
    public void setQueueWasEmpty(boolean queueWasEmpty) {
        this.queueWasEmpty = queueWasEmpty;
    }

    @Override
    public boolean wasQueueEmpty() {
        return queueWasEmpty;
    }

}
