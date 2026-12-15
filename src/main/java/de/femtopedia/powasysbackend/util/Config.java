package de.femtopedia.powasysbackend.util;

import de.femtopedia.database.mysql.MySQL;
import de.femtopedia.powasysbackend.api.Powador;
import de.femtopedia.powasysbackend.api.SerialPort;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record Config(
        MySQL mySQL,
        int restApiPort,
        List<Powador> powadors,
        List<SerialPort> serialPorts,
        StorageType storageType,
        RestApiConfig restApi) {

    public enum StorageType {
        DATABASE,
        REST_API
    }

    public record RestApiConfig(String baseUrl, String bearerToken) {
    }

    public Config() {
        this(new MySQL("<hostname>", "<port>", "<database>", "<username>", "<password>"),
                80,
                List.of(new Powador(1, "Powador 1", "ff0000"), new Powador(2, "Powador 2", "0000ff")),
                List.of(new SerialPort(1, "/dev/ttyUSB0")),
                StorageType.DATABASE,
                new RestApiConfig("<url>", ""));
    }

    public static Config readOrInit(Path jsonFile) throws IOException {
        if (!Files.isRegularFile(jsonFile)) {
            Files.createFile(jsonFile);
            Files.writeString(jsonFile, Util.GSON.toJson(new Config()));
            return null;
        }

        try (BufferedReader br = Files.newBufferedReader(jsonFile)) {
            return Util.GSON.fromJson(br, Config.class);
        }
    }

}
