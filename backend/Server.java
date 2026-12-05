import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class Server {

    private static final Map<Integer, SessionData> sessions = new HashMap<>();
    private static final AtomicInteger sessionCounter = new AtomicInteger(1);
    private static final HttpClient httpClient = HttpClient.newHttpClient();

    static class SessionData {
        String code;
        String error;
        int hintLevel = 1;
        StringBuilder history = new StringBuilder();
    }

    public static void main(String[] args) throws IOException {
        String portEnv = System.getenv("PORT");
        int port = (portEnv != null && !portEnv.isBlank()) ? Integer.parseInt(portEnv) : 8080;

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> serveFrontendFile(exchange));
        server.createContext("/api/start", exchange -> handleStart(exchange));
        server.createContext("/api/reply", exchange -> handleReply(exchange));

        server.setExecutor(null);
        System.out.println("ThinkCode server running at http://localhost:8080");
        server.start();
    }

    private static void serveFrontendFile(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if ("/".equals(path)) path = "/index.html";
        Path filePath = Paths.get("../frontend" + path).normalize();

        if (Files.exists(filePath) && !Files.isDirectory(filePath)) {
            byte[] bytes = Files.readAllBytes(filePath);
            String contentType = "text/html; charset=UTF-8";
            if (path.endsWith(".css")) contentType = "text/css; charset=UTF-8";
            if (path.endsWith(".js")) contentType = "application/javascript; charset=UTF-8";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } else {
            String notFound = "File not found";
            exchange.sendResponseHeaders(404, notFound.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(notFound.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private static void handleStart(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        String body = readBody(exchange.getRequestBody());
        String code = extractJsonValue(body, "code");
        String error = extractJsonValue(body, "error");

        int id = sessionCounter.getAndIncrement();
        SessionData session = new SessionData();
        session.code = code;
        session.error = error;
        session.history.append("Student code:\n").append(code).append("\nError: ").append(error).append("\n");
        sessions.put(id, session);

        String question = askGeminiTutor(session);
        session.history.append("Tutor: ").append(question).append("\n");

        sendJson(exchange, "{\"sessionId\":" + id + ",\"question\":\"" + escapeJson(question) + "\"}");
    }

    private static void handleReply(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        String body = readBody(exchange.getRequestBody());
        int sessionId = Integer.parseInt(extractJsonValue(body, "sessionId"));
        String reply = extractJsonValue(body, "reply");

        SessionData session = sessions.get(sessionId);
        if (session == null) {
            sendJson(exchange, "{\"question\":\"Session not found. Please click Start Debugging again.\"}");
            return;
        }

        session.hintLevel++;
        session.history.append("Student: ").append(reply).append("\n");

        String question = askGeminiTutor(session);
        session.history.append("Tutor: ").append(question).append("\n");

        sendJson(exchange, "{\"question\":\"" + escapeJson(question) + "\"}");
    }

    private static String askGeminiTutor(SessionData session) {
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            return "API key missing! Set GEMINI_API_KEY in your terminal and restart the server.";
        }

        String prompt =
            "You are ThinkCode, a strict Socratic debugging tutor for a beginner student.\n" +
            "RULES:\n" +
            "1. Ask ONLY ONE short, simple guiding question at a time.\n" +
            "2. Current hint level is " + session.hintLevel + " (1 = gentle observation, 2 = concept hint, 3+ = closer direction).\n" +
            "3. STRICT MODE: NEVER write the full corrected code or directly give the fix.\n" +
            "4. If the student found and fixed the bug, congratulate them and briefly name the concept they learned.\n\n" +
            "CONVERSATION SO FAR:\n" + session.history.toString();

        String requestBody = "{\"contents\":[{\"parts\":[{\"text\":\"" + escapeJson(prompt) + "\"}]}]}";

        int maxAttempts = 2; // 1 initial try + 1 retry on temporary 503
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent"))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 503 && attempt < maxAttempts) {
                    System.out.println("Temporary 503 from Gemini. Retrying once in 1.5s...");
                    Thread.sleep(1500);
                    continue;
                }

                if (response.statusCode() != 200) {
                    System.out.println("Gemini API error (" + response.statusCode() + "): " + response.body());
                    return "AI helper had a hiccup (code " + response.statusCode() + "). Try again in a moment!";
                }

                String text = extractJsonValue(response.body(), "text");
                return text.isBlank() ? "Look at the line where the error happens—what value do you expect there?" : text;
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return "Request was interrupted while waiting to retry.";
            } catch (Exception e) {
                e.printStackTrace();
                return "Could not connect to Gemini right now. Check your internet or API key.";
            }
        }

        return "AI helper is busy right now. Please try again in a few seconds.";
    }

    private static String readBody(InputStream is) throws IOException {
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void sendJson(HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String extractJsonValue(String json, String key) {
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search);
        if (idx == -1) return "";
        int colon = json.indexOf(":", idx + search.length());
        if (colon == -1) return "";
        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length()) return "";

        if (json.charAt(start) == '"') {
            int end = start + 1;
            StringBuilder sb = new StringBuilder();
            while (end < json.length()) {
                char c = json.charAt(end);
                if (c == '\\' && end + 1 < json.length()) {
                    char next = json.charAt(end + 1);
                    if (next == 'n') sb.append('\n');
                    else if (next == 'r') sb.append('\r');
                    else if (next == 't') sb.append('\t');
                    else sb.append(next);
                    end += 2;
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                    end++;
                }
            }
            return sb.toString();
        } else {
            int end = start;
            while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
                end++;
            }
            return json.substring(start, end);
        }
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r");
    }
}