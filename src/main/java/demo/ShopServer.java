package demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * Small demo shop (static UI + JSON API) used as the system under test.
 * Started in-process by the test suite on a random free port, so tests need no external site.
 */
public final class ShopServer implements AutoCloseable {

    public record Product(int id, String name, int priceCents) {}

    static final List<Product> PRODUCTS = List.of(
            new Product(1, "Mechanical Keyboard", 4999),
            new Product(2, "USB-C Hub", 2599),
            new Product(3, "Noise Cancelling Headphones", 12999),
            new Product(4, "Webcam 1080p", 3999));

    private static final Map<String, String> USERS = Map.of(
            "standard_user", "secret_pass",
            "locked_user", "secret_pass");
    private static final int MAX_QTY = 10;

    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, Map<Integer, Integer>> carts = new ConcurrentHashMap<>();
    private final HttpServer server;

    public ShopServer(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.createContext("/api/login", this::login);
        server.createContext("/api/products", this::products);
        server.createContext("/api/cart", this::cart);
        server.createContext("/", this::staticFile);
    }

    public ShopServer start() {
        server.start();
        return this;
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        System.out.println("Demo shop on " + new ShopServer(port).start().baseUrl());
    }

    // ---- handlers -----------------------------------------------------------------

    private void login(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            send(ex, 405, Map.of("error", "method not allowed"));
            return;
        }
        JsonNode body = readJson(ex);
        if (body == null || !body.hasNonNull("username") || !body.hasNonNull("password")) {
            send(ex, 400, Map.of("error", "username and password are required"));
            return;
        }
        String user = body.get("username").asText();
        String pass = body.get("password").asText();
        if (!pass.equals(USERS.get(user))) {
            send(ex, 401, Map.of("error", "Invalid username or password"));
            return;
        }
        if (user.equals("locked_user")) {
            send(ex, 403, Map.of("error", "This account is locked"));
            return;
        }
        String token = UUID.randomUUID().toString();
        carts.put(token, new ConcurrentHashMap<>());
        send(ex, 200, Map.of("token", token));
    }

    private void products(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("GET")) {
            send(ex, 405, Map.of("error", "method not allowed"));
            return;
        }
        send(ex, 200, PRODUCTS);
    }

    private void cart(HttpExchange ex) throws IOException {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        String token = auth != null && auth.startsWith("Bearer ") ? auth.substring(7) : null;
        Map<Integer, Integer> cart = token == null ? null : carts.get(token);
        if (cart == null) {
            send(ex, 401, Map.of("error", "missing or invalid token"));
            return;
        }
        String path = ex.getRequestURI().getPath();
        switch (ex.getRequestMethod()) {
            case "GET" -> send(ex, 200, view(cart));
            case "POST" -> {
                JsonNode body = readJson(ex);
                if (body == null || !body.has("productId") || !body.has("qty")
                        || !body.get("productId").canConvertToInt() || !body.get("qty").canConvertToInt()) {
                    send(ex, 400, Map.of("error", "productId and qty must be integers"));
                    return;
                }
                int id = body.get("productId").asInt();
                int qty = body.get("qty").asInt();
                if (find(id) == null) {
                    send(ex, 404, Map.of("error", "unknown product " + id));
                    return;
                }
                int newQty = cart.getOrDefault(id, 0) + qty;
                if (qty < 1 || newQty > MAX_QTY) {
                    send(ex, 400, Map.of("error", "qty must be 1.." + MAX_QTY + " per product"));
                    return;
                }
                cart.put(id, newQty);
                send(ex, 201, view(cart));
            }
            case "DELETE" -> {
                String rest = path.substring("/api/cart".length());
                if (rest.isEmpty() || rest.equals("/")) {
                    cart.clear();
                } else {
                    try {
                        cart.remove(Integer.parseInt(rest.substring(1)));
                    } catch (NumberFormatException e) {
                        send(ex, 400, Map.of("error", "bad product id"));
                        return;
                    }
                }
                ex.sendResponseHeaders(204, -1);
                ex.close();
            }
            default -> send(ex, 405, Map.of("error", "method not allowed"));
        }
    }

    private void staticFile(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }
        if (path.contains("..")) {
            send(ex, 400, Map.of("error", "bad path"));
            return;
        }
        try (InputStream in = ShopServer.class.getResourceAsStream("/static" + path)) {
            if (in == null) {
                send(ex, 404, Map.of("error", "not found"));
                return;
            }
            byte[] bytes = in.readAllBytes();
            String type = path.endsWith(".js") ? "text/javascript" : path.endsWith(".css") ? "text/css" : "text/html";
            ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = ex.getResponseBody()) {
                out.write(bytes);
            }
        }
    }

    // ---- helpers ------------------------------------------------------------------

    private Map<String, Object> view(Map<Integer, Integer> cart) {
        List<Map<String, Object>> items = new ArrayList<>();
        int total = 0;
        for (Product p : PRODUCTS) {
            Integer qty = cart.get(p.id());
            if (qty == null) {
                continue;
            }
            int line = qty * p.priceCents();
            total += line;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.id());
            item.put("name", p.name());
            item.put("qty", qty);
            item.put("lineTotalCents", line);
            items.add(item);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", items);
        out.put("totalCents", total);
        return out;
    }

    private static Product find(int id) {
        return PRODUCTS.stream().filter(p -> p.id() == id).findFirst().orElse(null);
    }

    private JsonNode readJson(HttpExchange ex) {
        try (InputStream in = ex.getRequestBody()) {
            return json.readTree(in);
        } catch (IOException e) {
            return null;
        }
    }

    private void send(HttpExchange ex, int status, Object body) throws IOException {
        byte[] bytes = json.writeValueAsBytes(body);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
