import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * A tiny Java JSON-RPC block sync example.
 *
 * It sequentially fetches block headers from an Ethereum RPC endpoint and prints progress.
 */
public class EthRpcSync {
    private final HttpClient http;
    private final URI endpoint;

    public EthRpcSync(String rpcUrl) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.endpoint = URI.create(rpcUrl);
    }

    public static void main(String[] args) throws Exception {
        String rpc = args.length > 0 ? args[0] : "http://127.0.0.1:8545";
        EthRpcSync sync = new EthRpcSync(rpc);
        sync.syncLoop();
    }

    public void syncLoop() throws Exception {
        long current = 0;
        while (true) {
            long latest = hexToLong(callHexResult("eth_blockNumber", "[]"));
            if (current == 0) {
                current = latest;
                System.out.println("Starting from latest block: " + current);
            }
            while (current <= latest) {
                String blockHex = "\"0x" + Long.toHexString(current) + "\"";
                String payload = "[" + blockHex + ",false]";
                String raw = callRaw("eth_getBlockByNumber", payload);
                if (raw.contains("\"result\":null")) {
                    break;
                }
                BlockHeader h = BlockHeader.fromJson(raw);
                System.out.printf("synced #%d hash=%s parent=%s ts=%d%n", h.number, h.hash, h.parentHash, h.timestamp);
                current++;
            }
            Thread.sleep(2000);
        }
    }

    private String callHexResult(String method, String paramsJson) throws IOException, InterruptedException {
        String raw = callRaw(method, paramsJson);
        return extractJsonString(raw, "result");
    }

    private String callRaw(String method, String paramsJson) throws IOException, InterruptedException {
        String body = "{"
                + "\"jsonrpc\":\"2.0\","
                + "\"id\":1,"
                + "\"method\":\"" + method + "\","
                + "\"params\":" + paramsJson
                + "}";
        HttpRequest req = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IOException("unexpected HTTP status " + resp.statusCode() + ": " + resp.body());
        }
        String raw = resp.body();
        if (raw.contains("\"error\"")) {
            throw new IOException("RPC error: " + raw);
        }
        return raw;
    }

    private static String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) {
            throw new IllegalArgumentException("key not found: " + key + " in " + json);
        }
        start += marker.length();
        int end = json.indexOf('"', start);
        if (end < 0) {
            throw new IllegalArgumentException("unterminated string for key: " + key + " in " + json);
        }
        return json.substring(start, end);
    }

    private static long hexToLong(String hex) {
        if (hex == null || !hex.startsWith("0x")) {
            throw new IllegalArgumentException("invalid hex quantity: " + hex);
        }
        return Long.parseUnsignedLong(hex.substring(2), 16);
    }

    private static final class BlockHeader {
        final long number;
        final String hash;
        final String parentHash;
        final long timestamp;

        BlockHeader(long number, String hash, String parentHash, long timestamp) {
            this.number = number;
            this.hash = hash;
            this.parentHash = parentHash;
            this.timestamp = timestamp;
        }

        static BlockHeader fromJson(String json) {
            long number = hexToLong(extractResultField(json, "number"));
            String hash = extractResultField(json, "hash");
            String parentHash = extractResultField(json, "parentHash");
            long timestamp = hexToLong(extractResultField(json, "timestamp"));
            return new BlockHeader(number, hash, parentHash, timestamp);
        }

        private static String extractResultField(String json, String field) {
            String resultMarker = "\"result\":{";
            int from = json.indexOf(resultMarker);
            if (from < 0) {
                throw new IllegalArgumentException("result object not found: " + json);
            }
            String marker = "\"" + field + "\":\"";
            int start = json.indexOf(marker, from);
            if (start < 0) {
                throw new IllegalArgumentException("field not found: " + field + " in " + json);
            }
            start += marker.length();
            int end = json.indexOf('"', start);
            if (end < 0) {
                throw new IllegalArgumentException("unterminated field: " + field + " in " + json);
            }
            return json.substring(start, end);
        }
    }
}
