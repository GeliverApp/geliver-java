package io.geliver.sdk;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AddressesAndOffersTest {
    private HttpServer server;
    private final List<String> bodies = new ArrayList<>();
    private int status = 200;
    private final List<String> requests = new ArrayList<>();

    private GeliverClient client(String... responses) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            int index = requests.size();
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
            byte[] body = responses[Math.min(index, responses.length - 1)].getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (var stream = exchange.getResponseBody()) { stream.write(body); }
        });
        server.start();
        return new GeliverClient("test", "http://127.0.0.1:" + server.getAddress().getPort(), null, 2);
    }

    @AfterEach void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test void failedPurchaseIsNotReplayed() throws Exception {
        status = 503;
        var transactions = client("{}").transactions();
        assertThrows(GeliverApiException.class, () -> transactions.acceptOffer("offer"));
        assertEquals(List.of("POST /transactions"), requests);
    }

    @Test void balanceKeepsDebtAndChecksErrors() throws Exception {
        var orgs = client("""
            {"result":true,"additionalMessage":"Success","data":"150.75","debt":"36.20"}
            """, """
            {"result":false,"message":"Invalid organization"}
            """).organizations();
        var balance = orgs.getBalance("org");
        assertEquals("150.75", balance.get("data"));
        assertEquals("36.20", balance.get("debt"));
        assertThrows(GeliverApiException.class, () -> orgs.getBalance("org"));
    }

    @Test void measurementsAreStringsForAllShipmentRequests() throws Exception {
        var sdk = client("""
            {"result":true,"data":{"id":"s"}}
            """);
        Map<String, Object> request = Map.of("recipientAddressID", "r", "weight", 0.75, "length", 1.25,
            "width", "3.00", "height", 4, "order", Map.of("orderNumber", "123"));
        sdk.shipments().create(request);
        sdk.shipments().createTest(request);
        sdk.shipments().updatePackage("s", request);
        sdk.transactions().create(request);
        assertEquals(4, bodies.size());
        for (String body : bodies) {
            var json = sdk.mapper.readTree(body);
            var shipment = json.has("shipment") ? json.get("shipment") : json;
            assertEquals("0.75", shipment.get("weight").textValue());
            assertEquals("1.25", shipment.get("length").textValue());
            assertEquals("3.00", shipment.get("width").textValue());
            assertEquals("4", shipment.get("height").textValue());
        }
        assertTrue(sdk.mapper.readTree(bodies.get(1)).get("test").asBoolean());
        assertEquals("SDK", sdk.mapper.readTree(bodies.get(0)).at("/order/sourceCode").asText());
    }

    @Test void listsAndDeletesSavedAddresses() throws Exception {
        var addresses = client("""
            {"result":true,"page":2,"data":[{"id":"a","name":"Test","districtID":42}]}
            """, """
            {"result":true,"data":{"id":"a","isActive":false}}
            """, """
            {"result":true,"data":[]}
            """).addresses();
        var page = addresses.list(false, 10, 2);
        assertEquals("Test", page.get(0).getName());
        assertEquals(42, page.get(0).getDistrictID());
        assertTrue(requests.get(0).startsWith("GET /addresses?"));
        assertTrue(requests.get(0).contains("isRecipientAddress=false"));
        assertTrue(requests.get(0).contains("limit=10"));
        assertTrue(requests.get(0).contains("page=2"));
        assertEquals(false, addresses.delete("a/b c").getIsActive());
        assertEquals("DELETE /addresses/a%2Fb%20c", requests.get(1));
        assertTrue(addresses.list().isEmpty());
        assertEquals("GET /addresses", requests.get(2));
    }

    @Test void pollsUntilCheapestEvenWithPartialProgress() throws Exception {
        var shipments = client("""
            {"data":{"id":"s"}}
            """, """
            {"data":{"id":"s","offers":{"percentageCompleted":"50","cheapest":{"id":"offer-1"}}}}
            """).shipments();
        assertEquals("offer-1", shipments.waitForOffers("s", 2, 0).getCheapest().getId());
        assertEquals(List.of("GET /shipments/s", "GET /shipments/s"), requests);
    }

    @Test void completedWithoutOffersIsReady() throws Exception {
        var shipments = client("""
            {"data":{"id":"s","offers":{"percentageCompleted":"100.00"}}}
            """).shipments();
        assertNull(shipments.waitForOffers("s").getCheapest());
        assertEquals(1, requests.size());
    }

    @Test void pendingOffersStopAtAttemptLimit() throws Exception {
        var shipments = client("""
            {"data":{"id":"s","offers":{"percentageCompleted":"99.99999999999999999"}}}
            """).shipments();
        assertThrows(TimeoutException.class, () -> shipments.waitForOffers("s", 2, 0));
        assertEquals(2, requests.size());
    }
}
