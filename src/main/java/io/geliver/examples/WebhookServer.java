package io.geliver.examples;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import io.geliver.sdk.Webhooks;
import io.geliver.sdk.models.WebhookUpdateTrackingRequest;
import java.io.IOException;
import java.net.InetSocketAddress;

public final class WebhookServer {
    public static void main(String[] args) throws IOException {
        String secret = System.getenv("GELIVER_WEBHOOK_SECRET");
        if (secret == null || secret.isEmpty()) throw new IllegalStateException("Set GELIVER_WEBHOOK_SECRET");
        var mapper = new ObjectMapper();
        var server = HttpServer.create(new InetSocketAddress(3000), 0);
        server.createContext("/webhooks/geliver", exchange -> {
            try (exchange) {
                if (!exchange.getRequestMethod().equals("POST")) {
                    exchange.getResponseHeaders().set("Allow", "POST");
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                byte[] body = exchange.getRequestBody().readNBytes(1_048_577);
                if (body.length > 1_048_576) {
                    exchange.sendResponseHeaders(413, -1);
                    return;
                }
                // Verify the signed bytes before decoding JSON.
                if (!Webhooks.verify(body, exchange.getRequestHeaders(), secret)) {
                    exchange.sendResponseHeaders(401, -1);
                    return;
                }
                String deliveryId = exchange.getRequestHeaders().getFirst("X-Geliver-Delivery-Id");
                // Insert deliveryId under a unique key and apply the update in one DB transaction.
                // A committed duplicate gets 2xx. Roll back transient failures and return 5xx.
                var event = mapper.readValue(body, WebhookUpdateTrackingRequest.class);
                if ("TRACK_UPDATED".equals(event.getEvent())) {
                    System.out.println("Tracking update: " + deliveryId + " " + event.getShipment().getTrackingNumber());
                }
                exchange.sendResponseHeaders(204, -1);
            }
        });
        server.start();
    }
}
