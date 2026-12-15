package de.femtopedia.powasysbackend.api;

import java.io.BufferedReader;
import java.io.IOException;
import lombok.Getter;

@Getter
public abstract class RestartableReader implements AutoCloseable {

    private BufferedReader reader;

    protected RestartableReader(BufferedReader reader) {
        this.reader = reader;
    }

    protected void setReader(BufferedReader reader) {
        this.reader = reader;
    }

    public abstract void restart() throws IOException;

    @Override
    public void close() throws IOException {
        reader.close();
    }

}
