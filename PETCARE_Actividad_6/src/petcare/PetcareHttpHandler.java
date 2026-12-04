package petcare;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PetcareHttpHandler implements HttpHandler {
    private final PetcareService service;

    public PetcareHttpHandler(PetcareService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if (method.equals("GET") && path.equals("/")) {
                sendFile(exchange, "index.html", "text/html; charset=UTF-8");
            } else if (method.equals("GET") && path.equals("/styles.css")) {
                sendFile(exchange, "styles.css", "text/css; charset=UTF-8");
            } else if (method.equals("GET") && path.equals("/app.js")) {
                sendFile(exchange, "app.js", "application/javascript; charset=UTF-8");
            } else if (method.equals("GET") && path.equals("/api/providers")) {
                Map<String, String> q = query(exchange);
                sendJson(exchange, 200, providersJson(service.searchProviders(
                        q.getOrDefault("type", ""), q.getOrDefault("q", ""))));
            } else if (method.equals("GET") && path.equals("/api/admin/providers")) {
                sendJson(exchange, 200, providersJson(service.allProvidersForAdmin()));
            } else if (method.equals("GET") && path.equals("/api/requests")) {
                Map<String, String> q = query(exchange);
                sendJson(exchange, 200, requestsJson(
                        service.requestsForOwner(q.getOrDefault("owner", ""))));
            } else if (method.equals("GET") && path.equals("/api/admin/requests")) {
                sendJson(exchange, 200, requestsJson(service.allRequests()));
            } else if (method.equals("POST") && path.equals("/api/requests")) {
                Map<String, String> form = body(exchange);
                ServiceRequest request = service.createRequest(
                        form.get("owner"), form.get("petName"),
                        parseProviderId(form.get("providerId")),
                        parseDate(form.get("date")),
                        form.get("timeSlot"));
                sendJson(exchange, 201, requestJson(request));
            } else if (method.equals("POST") && path.matches("/api/requests/\\d+/status")) {
                int id = Integer.parseInt(path.split("/")[3]);
                ServiceRequest request = service.updateRequestStatus(
                        id, body(exchange).get("status"));
                sendJson(exchange, 200, requestJson(request));
            } else if (method.equals("POST") && path.matches("/api/providers/\\d+/action")) {
                int id = Integer.parseInt(path.split("/")[3]);
                Provider provider = service.updateProviderStatus(
                        id, body(exchange).get("action"));
                sendJson(exchange, 200, providerJson(provider));
            } else {
                sendJson(exchange, 404, "{\"error\":\"Recurso no encontrado.\"}");
            }
        } catch (IllegalArgumentException | java.time.DateTimeException ex) {
            sendJson(exchange, 400, "{\"error\":\"" + escape(ex.getMessage()) + "\"}");
        } catch (Exception ex) {
            sendJson(exchange, 500, "{\"error\":\"Ocurrió un error interno.\"}");
        }
    }

    /** Convierte el texto recibido en fecha; devuelve null si viene vacío para que el servicio lo valide. */
    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("La fecha no tiene un formato válido (AAAA-MM-DD).");
        }
    }

    /** Convierte el identificador del proveedor; 0 indica "no seleccionado". */
    private int parseProviderId(String raw) {
        if (raw == null || raw.isBlank()) return 0;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Seleccione un proveedor válido.");
        }
    }

    private void sendFile(HttpExchange ex, String name, String contentType) throws IOException {
        Path path = Path.of("web", name);
        byte[] data = Files.readAllBytes(path);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, data.length);
        ex.getResponseBody().write(data);
        ex.close();
    }

    private Map<String, String> query(HttpExchange ex) {
        return parseForm(ex.getRequestURI().getRawQuery());
    }

    private Map<String, String> body(HttpExchange ex) throws IOException {
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseForm(raw);
    }

    private Map<String, String> parseForm(String raw) {
        Map<String, String> values = new HashMap<>();
        if (raw == null || raw.isBlank()) return values;
        for (String pair : raw.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = decode(parts[0]);
            String value = parts.length > 1 ? decode(parts[1]) : "";
            values.put(key, value);
        }
        return values;
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, data.length);
        ex.getResponseBody().write(data);
        ex.close();
    }

    private String providersJson(List<Provider> providers) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < providers.size(); i++) {
            if (i > 0) out.append(",");
            out.append(providerJson(providers.get(i)));
        }
        return out.append("]").toString();
    }

    private String providerJson(Provider p) {
        return "{\"id\":" + p.getId()
                + ",\"name\":\"" + escape(p.getName())
                + "\",\"serviceType\":\"" + escape(p.getServiceType())
                + "\",\"location\":\"" + escape(p.getLocation())
                + "\",\"price\":" + p.getPrice()
                + ",\"schedule\":\"" + escape(p.getSchedule())
                + "\",\"rating\":" + p.getRating()
                + ",\"status\":\"" + p.getStatus() + "\"}";
    }

    private String requestsJson(List<ServiceRequest> requests) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < requests.size(); i++) {
            if (i > 0) out.append(",");
            out.append(requestJson(requests.get(i)));
        }
        return out.append("]").toString();
    }

    private String requestJson(ServiceRequest r) {
        return "{\"id\":" + r.getId()
                + ",\"owner\":\"" + escape(r.getOwner())
                + "\",\"petName\":\"" + escape(r.getPetName())
                + "\",\"serviceType\":\"" + escape(r.getServiceType())
                + "\",\"providerId\":" + r.getProviderId()
                + ",\"providerName\":\"" + escape(r.getProviderName())
                + "\",\"date\":\"" + r.getDate().format(DateTimeFormatter.ISO_DATE)
                + "\",\"timeSlot\":\"" + escape(r.getTimeSlot())
                + "\",\"status\":\"" + r.getStatus() + "\"}";
    }

    private String escape(String value) {
        if (value == null) return "";
        StringBuilder out = new StringBuilder();
        for (char c : value.toCharArray()) {
            switch (c) {
                case '\\' -> out.append("\\\\");
                case '"' -> out.append("\\\"");
                case '\n', '\r', '\t' -> out.append(' ');
                default -> {
                    if (c < 0x20) out.append(' ');
                    else out.append(c);
                }
            }
        }
        return out.toString();
    }
}
