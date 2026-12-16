package de.femtopedia.powasysbackend.service;

import de.femtopedia.powasysbackend.api.DataEntry;
import de.femtopedia.powasysbackend.api.RestartablePathReader;
import de.femtopedia.powasysbackend.api.RestartableReader;
import de.femtopedia.powasysbackend.api.SerialPort;
import de.femtopedia.powasysbackend.api.Storage;
import de.femtopedia.powasysbackend.util.Logger;
import de.femtopedia.powasysbackend.util.Util;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SerialReader {

    private static final Logger LOGGER = Logger.forClass(SerialReader.class);

    private final Storage storage;

    private final List<RestartableReader> readers;
    private final List<Thread> threads;

    private final AtomicBoolean running;

    public SerialReader(Storage storage) {
        this.storage = storage;
        this.readers = new ArrayList<>();
        this.threads = new ArrayList<>();
        this.running = new AtomicBoolean(true);
    }

    public void startListening(SerialPort serialPort) throws IOException {
        startListening(serialPort.powadorId(), serialPort.serialPort());
    }

    private void startListening(int powadorId, String serialPort) throws IOException {
        startListening(powadorId, Path.of(serialPort));
    }

    private void startListening(int powadorId, Path path) throws IOException {
        startListening(powadorId, new RestartablePathReader(path));
    }

    private void startListening(int powadorId, RestartableReader reader) {
        Thread thread = new Thread(() -> {
            while (running.get()) {
                String line = null;

                try {
                    BufferedReader br = reader.getReader();
                    if (!br.ready()) {
                        Thread.sleep(100);
                        continue;
                    }
                    line = br.readLine();
                    if (line == null) throw new IOException("Serial stream closed (EOF)");
                } catch (InterruptedException e) {
                    break; // close() was called
                } catch (Throwable t) {
                    if (!running.get()) break;
                    LOGGER.error("Error when reading serial port, restarting...", t);
                    try {
                        reader.restart();
                    } catch (Exception e) {
                        LOGGER.error("Error when restarting serial reader", e);
                    }
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        break;
                    }
                }

                if (Util.isBlank(line)) {
                    continue;
                }

                DataEntry entry = DataEntry.fromString(powadorId, line.trim());
                if (entry == null) {
                    continue;
                }

                try {
                    storage.store(entry);
                } catch (Exception e) {
                    LOGGER.error("Error when storing data", e);
                }
            }
        }, "serial-reader-" + powadorId);

        thread.start();

        readers.add(reader);
        threads.add(thread);
    }

    public void close() {
        running.set(false);

        threads.forEach(t -> {
            try {
                t.interrupt();
                t.join(10000);
                if (t.isAlive()) {
                    LOGGER.error("Serial reader thread " + t.getName() + " did not stop in time");
                }
            } catch (InterruptedException e) {
                LOGGER.error("Error when stopping serial reader", e);
                Thread.currentThread().interrupt();
            }
        });

        readers.forEach(r -> {
            try {
                r.close();
            } catch (IOException e) {
                LOGGER.error("Error when stopping restartable reader", e);
            }
        });
    }

}
