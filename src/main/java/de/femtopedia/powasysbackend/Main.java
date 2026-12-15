package de.femtopedia.powasysbackend;

import de.femtopedia.powasysbackend.api.CachedStorage;
import de.femtopedia.powasysbackend.api.SerialPort;
import de.femtopedia.powasysbackend.api.Storage;
import de.femtopedia.powasysbackend.service.DatabaseStorage;
import de.femtopedia.powasysbackend.service.REPL;
import de.femtopedia.powasysbackend.service.RestApiExposer;
import de.femtopedia.powasysbackend.service.RestApiStorage;
import de.femtopedia.powasysbackend.service.SerialReader;
import de.femtopedia.powasysbackend.util.Config;
import de.femtopedia.powasysbackend.util.Logger;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.sql.SQLException;

public final class Main {

    private static final String VERSION = Main.class.getPackage().getImplementationVersion();

    private static final boolean IS_DEV_ENV = VERSION == null;

    private static final Logger LOGGER = Logger.forClass(Main.class);

    private static Config config;

    private static Storage storage;

    private static RestApiExposer restApiExposer;

    private static SerialReader serialReader;

    private static REPL repl;

    static void main() {
        if (!init()) {
            System.err.println("Error occurred when initializing PowaSys Backend! Stopping...");
            shutdown();
            return;
        }

        loop();

        shutdown();
    }

    private static boolean init() {
        LOGGER.info("Initializing PowaSys Backend " + (IS_DEV_ENV ? "DEV" : VERSION) + "...");

        try {
            config = Config.readOrInit(Path.of("config.json"));
        } catch (IOException e) {
            LOGGER.error("Error initializing configuration", e);
            return false;
        }

        if (config == null) {
            LOGGER.error("There was a problem with your configuration file");
            return false;
        }

        Config.StorageType storageType =
                config.storageType() == null ? Config.StorageType.DATABASE : config.storageType();
        if (storageType == Config.StorageType.REST_API) {
            if (config.restApi() == null) {
                LOGGER.error("REST API storage selected, but no REST API configuration was provided");
                return false;
            }
            try {
                storage = new RestApiStorage(config.restApi());
            } catch (IllegalArgumentException e) {
                LOGGER.error("Invalid REST API storage configuration", e);
                return false;
            }
        } else {
            try {
                storage = new DatabaseStorage(config.mySQL());
            } catch (SQLException | ClassNotFoundException e) {
                LOGGER.error("Error initializing storage", e);
                return false;
            }
        }

        if (storage instanceof CachedStorage cs) {
            try {
                cs.loadQueue();
            } catch (IOException e) {
                LOGGER.error("Error reading queue file", e);
            }
        }

        int restAPIPort = config.restApiPort();
        if (restAPIPort > 0)
            restApiExposer = new RestApiExposer(storage, config.powadors()).start(restAPIPort);

        serialReader = new SerialReader(storage);

        for (SerialPort serialPort : config.serialPorts()) {
            try {
                serialReader.startListening(serialPort);
            } catch (IOException e) {
                LOGGER.error("Error initializing serial reader", e);
                return false;
            }
        }

        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in));
        repl = new REPL(stdin, storage, IS_DEV_ENV);

        return true;
    }

    private static void loop() {
        try {
            repl.startREPL();
        } catch (IOException e) {
            LOGGER.error("Error initializing REPL", e);
        }
    }

    private static void shutdown() {
        if (serialReader != null) {
            try {
                serialReader.close();
            } catch (Exception e) {
                LOGGER.error("Error shutting down serial reader", e);
            }
        }

        if (restApiExposer != null) {
            try {
                restApiExposer.close();
            } catch (Exception e) {
                LOGGER.error("Error shutting down Rest API", e);
            }
        }

        if (storage != null) {
            try {
                storage.close();
            } catch (Exception e) {
                LOGGER.error("Error shutting down storage", e);
            }

            if (storage instanceof CachedStorage cs) {
                try {
                    cs.dumpQueue();
                } catch (IOException e) {
                    LOGGER.error("Error dumping queue", e);
                }
            }
        }
    }

    private Main() {
        throw new UnsupportedOperationException();
    }

}
