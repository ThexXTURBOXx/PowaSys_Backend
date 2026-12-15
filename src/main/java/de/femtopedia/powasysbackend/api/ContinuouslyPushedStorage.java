package de.femtopedia.powasysbackend.api;

import java.util.Timer;
import java.util.TimerTask;

public abstract class ContinuouslyPushedStorage extends DefaultCachedStorage {

    private final Timer timer = new Timer();

    private final TimerTask applyTask = new TimerTask() {
        @Override
        public void run() {
            applyChanges();
        }
    };

    {
        timer.schedule(applyTask, 10000, 10000);
    }

    protected abstract void applyChanges();

    @Override
    public void close() throws Exception {
        applyTask.cancel();
        timer.cancel();
    }

}
