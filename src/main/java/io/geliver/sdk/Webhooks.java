package io.geliver.sdk;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class Webhooks {
    private Webhooks() {}

    /** Authenticate the original request bytes before deserializing JSON. */
    public static boolean verify(byte[] body, Map<String, List<String>> headers, String secret) {
        return verifyAt(body, headers, secret, Instant.now().getEpochSecond());
    }

    static boolean verifyAt(byte[] body, Map<String, List<String>> headers, String secret, long now) {
        if (secret == null || secret.isEmpty()) return false;
        var values = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
        for (var header : headers.entrySet()) {
            String key = header.getKey();
            if ("X-Geliver-Timestamp".equalsIgnoreCase(key) || "X-Geliver-Delivery-Id".equalsIgnoreCase(key)
                    || "X-Geliver-Signature".equalsIgnoreCase(key)) {
                var entries = header.getValue();
                if (entries.size() != 1 || values.put(key, entries.get(0)) != null) return false;
            }
        }
        String timestamp = values.get("X-Geliver-Timestamp");
        String id = values.get("X-Geliver-Delivery-Id");
        String signature = values.get("X-Geliver-Signature");
        if (timestamp == null || !timestamp.matches("[+-]?[0-9]+") || id == null || id.isEmpty() || signature == null ||
                signature.length() != 67 || !signature.startsWith("v1=")) return false;
        try {
            long seconds = Long.parseLong(timestamp);
            if (seconds < now - 300 || seconds > now + 300) return false;
            byte[] received = HexFormat.of().parseHex(signature, 3, signature.length());
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((timestamp + "." + id + ".").getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(mac.doFinal(body), received);
        } catch (IllegalArgumentException ex) {
            return false;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 is unavailable", ex);
        }
    }
}
