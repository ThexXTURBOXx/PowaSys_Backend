package de.femtopedia.powasysbackend.service;

import de.femtopedia.powasysbackend.api.CopyOnWriteStorage;
import de.femtopedia.powasysbackend.api.DataEntries;
import de.femtopedia.powasysbackend.api.DataEntry;
import de.femtopedia.powasysbackend.util.Config;
import de.femtopedia.powasysbackend.util.Logger;
import de.femtopedia.powasysbackend.util.Util;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.jspecify.annotations.NonNull;

public class RestApiStorage extends CopyOnWriteStorage {

    private static final Logger LOGGER = Logger.forClass(RestApiStorage.class);

    private static final DateTimeFormatter API_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final URI insertEndpoint;

    private final String bearerToken;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public RestApiStorage(Config.RestApiConfig config) {
        this(config.baseUrl(), config.bearerToken());
    }

    private RestApiStorage(String baseUrl, String bearerToken) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("REST API URL must not be blank");
        }
        try {
            String baseUrlString = getBaseUrlString(baseUrl);
            this.insertEndpoint = new URI(baseUrlString + "/insert/");
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid REST API URL", e);
        }
        if (bearerToken == null || bearerToken.isBlank()) {
            throw new IllegalArgumentException("REST API bearer token must not be blank");
        }
        this.bearerToken = bearerToken;
    }

    @NonNull
    private static String getBaseUrlString(String baseUrl) throws URISyntaxException {
        URI baseUri = new URI(baseUrl);
        if (!baseUri.isAbsolute()
            || !("http".equalsIgnoreCase(baseUri.getScheme())
                 || "https".equalsIgnoreCase(baseUri.getScheme()))
            || baseUri.getHost() == null
            || baseUri.getQuery() != null
            || baseUri.getFragment() != null) {
            throw new IllegalArgumentException("REST API URL must be an absolute HTTP(S) URL " +
                                               "without query or fragment");
        }
        String baseUrlString = baseUri.toASCIIString();
        while (baseUrlString.endsWith("/")) {
            baseUrlString = baseUrlString.substring(0, baseUrlString.length() - 1);
        }
        return baseUrlString;
    }

    @Override
    public DataEntry getEntry(int id) {
        return null; // TODO
    }

    @Override
    public DataEntries getLast24h(double minDiv) {
        return null; // TODO
    }

    @Override
    protected void pushChanges() {
        processQueue(entry -> {
            String body = Util.GSON.toJson(Map.of(
                    "time", entry.from().format(API_DATE_TIME),
                    "powadorId", entry.entry().powadorId(),
                    "state", entry.entry().state(),
                    "genVoltage", entry.entry().genVoltage(),
                    "genCurrent", entry.entry().genCurrent(),
                    "genPower", entry.entry().genPower(),
                    "netVoltage", entry.entry().netVoltage(),
                    "netCurrent", entry.entry().netCurrent(),
                    "netPower", entry.entry().netPower(),
                    "temperature", entry.entry().temperature()
            ));

            HttpRequest request = HttpRequest.newBuilder(insertEndpoint)
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + bearerToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            try {
                HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return QueueEntryResult.HANDLED;
                } else {
                    LOGGER.error("REST insert failed with HTTP status " + response.statusCode() +
                                 "; retaining entry in queue");
                    return QueueEntryResult.RETRY;
                }
            } catch (IOException e) {
                LOGGER.error("Could not send entry to REST API; retaining entry in queue", e);
                return QueueEntryResult.STOP;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOGGER.error("Interrupted while sending entry to REST API; retaining entry in queue", e);
                return QueueEntryResult.STOP;
            }
        });
    }

}
