package example;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class InfraiClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private final String key;
    private final String baseUrl;

    public InfraiClient(String key, String baseUrl) {
        this.key = key;
        this.baseUrl = baseUrl;
    }

    public String get(String path) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .header("Authorization", "Bearer " + key)
                    .header("Accept", "application/json")
                    .GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            if (body.contains("\"ok\":false")) {
                throw new InfraiException(errorCode(body), body, response.statusCode());
            }
            if (response.statusCode() == 429) {
                Thread.sleep(retryDelay(response, attempt));
                continue;
            }
            if (response.statusCode() >= 500) {
                throw new IOException("Infrai transport status " + response.statusCode());
            }
            return body;
        }
        throw new IOException("Infrai request retry limit reached");
    }

    private static long retryDelay(HttpResponse<String> response, int attempt) {
        return response.headers().firstValue("Retry-After")
                .map(value -> Long.parseLong(value) * 1000L)
                .orElse(250L * (1L << attempt));
    }

    private static String errorCode(String body) {
        int start = body.indexOf("\"code\":\"");
        if (start < 0) return "INFRAI_ERROR";
        start += 9;
        int end = body.indexOf('"', start);
        return end < 0 ? "INFRAI_ERROR" : body.substring(start, end);
    }

    public static final class InfraiException extends IOException {
        public final String code;
        public final int status;

        public InfraiException(String code, String detail, int status) {
            super(code + " (HTTP " + status + "): " + detail);
            this.code = code;
            this.status = status;
        }
    }
}
