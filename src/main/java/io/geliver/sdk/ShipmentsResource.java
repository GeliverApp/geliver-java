package io.geliver.sdk;

import io.geliver.sdk.models.OfferList;
import io.geliver.sdk.models.Shipment;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;

public class ShipmentsResource {
    private final GeliverClient c;
    ShipmentsResource(GeliverClient c) { this.c = c; }

    static void validateAddresses(Map<String, Object> body) {
        for (var side : new String[]{"sender", "recipient"}) {
            Object id = body.get(side + "AddressID");
            boolean hasId = id instanceof String value && !value.isBlank();
            boolean hasAddress = body.get(side + "Address") != null;
            if ((side.equals("recipient") && hasId == hasAddress) || (side.equals("sender") && hasId && hasAddress)) {
                throw new IllegalArgumentException("Provide exactly one of " + side + "AddressID or " + side + "Address");
            }
        }
    }

    public Shipment create(Map<String, Object> body) {
        Map<String,Object> copy = new HashMap<>(body == null ? Map.of() : body);
        validateAddresses(copy);
        Object rv = copy.get("recipientAddress");
        if (rv instanceof Map<?,?> rmap) {
            Object ph = rmap.get("phone");
            if (ph == null || String.valueOf(ph).isBlank()) throw new IllegalArgumentException("recipientAddress.phone is required");
        }
        Object ov = copy.get("order");
        if (ov instanceof Map<?,?> omap) {
            @SuppressWarnings("unchecked") Map<String,Object> m = new HashMap<>((Map<String,Object>)omap);
            if (!m.containsKey("sourceCode") || m.get("sourceCode") == null || String.valueOf(m.get("sourceCode")).isEmpty()) {
                m.put("sourceCode", "SDK");
            }
            copy.put("order", m);
        }
        return c.request("POST", "/shipments", null, copy, Shipment.class);
    }

    public Shipment createTest(Map<String, Object> body) {
        Map<String,Object> copy = new HashMap<>(body);
        Object ov2 = copy.get("order");
        if (ov2 instanceof Map<?,?> omap2) {
            @SuppressWarnings("unchecked") Map<String,Object> m2 = new HashMap<>((Map<String,Object>)omap2);
            if (!m2.containsKey("sourceCode") || m2.get("sourceCode") == null || String.valueOf(m2.get("sourceCode")).isEmpty()) {
                m2.put("sourceCode", "SDK");
            }
            copy.put("order", m2);
        }
        copy.put("test", true);
        // normalize dimension fields to String
        for (var k : new String[]{"length","width","height","weight"}) {
            if (copy.containsKey(k) && copy.get(k) != null) copy.put(k, String.valueOf(copy.get(k)));
        }
        return create(copy);
    }

    public Shipment get(String shipmentId) { return c.request("GET", "/shipments/" + encode(shipmentId), null, null, Shipment.class); }

    /** Poll once per second for up to 60 attempts, returning the completed or first purchasable offers. */
    public OfferList waitForOffers(String shipmentId) throws InterruptedException, TimeoutException {
        return waitForOffers(shipmentId, 60, 1000);
    }

    /** Fetch immediately and pause between attempts while offers are pending. */
    public OfferList waitForOffers(String shipmentId, int maxAttempts, long intervalMillis)
            throws InterruptedException, TimeoutException {
        if (maxAttempts < 1 || intervalMillis < 0) {
            throw new IllegalArgumentException("maxAttempts must be positive and intervalMillis nonnegative");
        }
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            if (attempt > 0) Thread.sleep(intervalMillis);
            OfferList offers = get(shipmentId).getOffers();
            if (offers != null && offers.isReady()) return offers;
        }
        throw new TimeoutException("Timed out waiting for shipment offers");
    }

    public Shipment updatePackage(String shipmentId, Map<String, Object> body) {
        Map<String,Object> copy = new HashMap<>(body);
        for (var k : new String[]{"length","width","height","weight"}) {
            if (copy.containsKey(k) && copy.get(k) != null) copy.put(k, String.valueOf(copy.get(k)));
        }
        return c.request("PATCH", "/shipments/" + encode(shipmentId), null, copy, Shipment.class);
    }

    public Shipment cancel(String shipmentId) { return c.request("DELETE", "/shipments/" + encode(shipmentId), null, null, Shipment.class); }
    public Shipment clone(String shipmentId) { return c.request("POST", "/shipments/" + encode(shipmentId), null, null, Shipment.class); }

    /** Create a return shipment without purchasing the label yet. Use transactions().createReturn to purchase it immediately. */
    public Shipment createReturn(String shipmentId, Map<String, Object> body) {
        Map<String,Object> copy = new HashMap<>(body == null ? Map.of() : body);
        if (Boolean.TRUE.equals(copy.get("willAccept"))) {
            throw new IllegalArgumentException("shipments().createReturn does not support willAccept=true; use transactions().createReturn instead");
        }
        copy.remove("willAccept");
        copy.put("isReturn", true);
        Object count = copy.get("count");
        boolean needsDefault = (count == null);
        if (!needsDefault) {
            if (count instanceof Number n) {
                needsDefault = n.intValue() <= 0;
            } else if (count instanceof String s) {
                try { needsDefault = Integer.parseInt(s) <= 0; } catch (NumberFormatException ignored) { /* keep */ }
            }
        }
        if (needsDefault) copy.put("count", 1);
        return c.request("POST", "/shipments/" + encode(shipmentId), null, copy, Shipment.class);
    }

    public byte[] downloadLabelByUrl(String url) { return c.downloadBytes(url); }
    public String downloadResponsiveLabelByUrl(String url) { return c.downloadString(url); }

    private static String encode(String s) { return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8); }
}
