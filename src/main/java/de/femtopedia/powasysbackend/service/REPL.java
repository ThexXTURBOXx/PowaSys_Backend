package de.femtopedia.powasysbackend.service;

import de.femtopedia.powasysbackend.api.CachedStorage;
import de.femtopedia.powasysbackend.api.DataEntry;
import de.femtopedia.powasysbackend.api.Storage;
import de.femtopedia.powasysbackend.util.Logger;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Locale;

/**
 * Utility class for managing the user interaction.
 */
public final class REPL {

    private static final Logger LOGGER = Logger.forClass(REPL.class);

    private final BufferedReader reader;

    private final Storage storage;

    private final boolean dev;

    public REPL(BufferedReader reader, Storage storage, boolean dev) {
        this.reader = reader;
        this.storage = storage;
        this.dev = dev;
    }

    /**
     * Initializes and starts the REPL Shell and waits for user input to
     * process.
     *
     * @throws IOException If some input/output error occurs.
     */
    public void startREPL() throws IOException {
        boolean quit = false;

        while (!quit) {
            String input = reader.readLine();

            if (input == null) {
                break;
            }

            if (!input.isBlank()) {
                quit = execute(input.toLowerCase(Locale.ROOT));
            }
        }
    }

    /**
     * Parses the given tokens and executes their corresponding command and
     * returns whether the REPL should exit.
     *
     * @param input The command.
     * @return {@code true} iff the program should shut down, {@code false}
     * otherwise.
     */
    private boolean execute(String input) {
        switch (input) {
            case "a":
            case "add":
                addDebugData();
                break;
            case "c":
            case "clear":
                clearQueue();
                break;
            case "p":
            case "print":
                printQueue();
                break;
            case "h":
            case "help":
                printHelp();
                break;
            case "q":
            case "quit":
                return true;
            default:
                System.err.println(ERR_CMD_NOT_EXISTS);
                break;
        }
        return false;
    }

    /**
     * Stores debug data in the database.
     */
    private void addDebugData() {
        if (!dev) {
            System.err.println(ERR_ONLY_DEV_CMD);
            return;
        }

        try {
            storage.store(new DataEntry(3, "", "", 4, 45.3, 54.2, 43, 54.6, 89.5, 10, 36));
        } catch (Throwable t) {
            LOGGER.error("Could not store debug data entry!", t);
        }
    }

    /**
     * Clears the current MySQL queue.
     */
    private void clearQueue() {
        if (storage instanceof CachedStorage cs) {
            cs.clearQueue();
        }
    }

    /**
     * Prints the current MySQL queue.
     */
    private void printQueue() {
        if (storage instanceof CachedStorage cs) {
            System.out.println("[");
            cs.getQueue().forEach(e -> System.out.println("  " + e));
            System.out.println("]");
        } else {
            System.out.println("[]");
        }
    }

    /**
     * Prints a helping text to show the correct usage of this program.
     */
    private void printHelp() {
        // Format for OS-independent line breaks.
        System.out.printf(INFO_HELP_TEXT);
    }

    private static final String ERR_CMD_NOT_EXISTS =
            "Command doesn't exist! For more info, type HELP.";

    private static final String ERR_ONLY_DEV_CMD = "This command is only available in a Dev Environment!";

    private static final String INFO_HELP_TEXT = """
            HELP      Prints this text.
            CLEAR     Clears the current queue.
            PRINT     Prints the current queue.
            QUIT      Quits this software.
            
            Summary:
            This program provides useful commands for debugging
            the PowaSys Backend software.
            """;

}
