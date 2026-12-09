package io.geliver.sdk;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WebhooksTest {
    @Test
    void verifiesBackendVectorAndTimeWindow() {
        var body = "{\"x\":1}".getBytes(StandardCharsets.UTF_8);
        var headers = new HashMap<>(Map.of(
            "x-geliver-timestamp", List.of("1700000000"),
            "X-Geliver-Delivery-Id", List.of("delivery"),
            "X-Geliver-Signature", List.of("v1=6ba2ba74a63da70c48428ef13db428c27dbf0d07119b151d8b63612e5261ad65")));
        long now = 1700000000;
        for (int delta : new int[]{-301, -300, 0, 300, 301}) {
            assertEquals(Math.abs(delta) <= 300, Webhooks.verifyAt(body, headers, "secret", now + delta));
        }
        assertFalse(Webhooks.verifyAt(new byte[0], headers, "secret", now));
        assertFalse(Webhooks.verifyAt(body, headers, "wrong", now));
        assertFalse(Webhooks.verifyAt(body, Map.of(), "secret", now));
        var changed = new HashMap<>(headers);
        changed.put("X-Geliver-Delivery-Id", List.of("other"));
        assertFalse(Webhooks.verifyAt(body, changed, "secret", now));
        for (String value : new String[]{"v2=" + "0".repeat(64), "v1=" + "z".repeat(64)}) {
            headers.put("X-Geliver-Signature", List.of(value));
            assertFalse(Webhooks.verifyAt(body, headers, "secret", now));
        }
    }

    @Test
    void signedTestSendsSubscriptionId() {
        var client = new GeliverClient("test") {
            @Override
            <T> T request(String method, String path, Map<String, ?> query, Object body, Class<T> outClass) {
                assertEquals("PUT", method);
                assertEquals("/webhook", path);
                assertEquals(Map.of("id", "hook-1"), body);
                return null;
            }
        };
        client.webhooks().testById("hook-1");
    }
}
