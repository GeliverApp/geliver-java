package io.geliver.sdk;

import com.fasterxml.jackson.core.type.TypeReference;
import io.geliver.sdk.models.Address;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddressesResource {
    private final GeliverClient c;
    AddressesResource(GeliverClient c) { this.c = c; }

    /** List saved addresses using the API's default filters and pagination. */
    public List<Address> list() {
        return list(null, null, null);
    }

    /** List one page of addresses, optionally filtering senders or recipients. */
    public List<Address> list(Boolean isRecipientAddress, Integer limit, Integer page) {
        var query = new HashMap<String, Object>();
        query.put("isRecipientAddress", isRecipientAddress);
        query.put("limit", limit);
        query.put("page", page);
        return c.request("GET", "/addresses", query, null, new TypeReference<List<Address>>() {});
    }

    /** Delete a saved address and return its details. */
    public Address delete(String addressId) {
        String id = URLEncoder.encode(addressId, StandardCharsets.UTF_8).replace("+", "%20");
        return c.request("DELETE", "/addresses/" + id, null, null, Address.class);
    }

    public Map<String, Object> create(Map<String, Object> body) {
        return c.request("POST", "/addresses", null, body, Map.class);
    }

    public Map<String, Object> createSender(Map<String, Object> body) {
        Map<String, Object> copy = new HashMap<>(body);
        Object zip = copy.get("zip");
        if (zip == null || String.valueOf(zip).isBlank()) {
            throw new IllegalArgumentException("zip is required for sender addresses");
        }
        copy.put("isRecipientAddress", false);
        return create(copy);
    }

    public Map<String, Object> createRecipient(Map<String, Object> body) {
        Map<String, Object> copy = new HashMap<>(body);
        Object ph = copy.get("phone");
        if (ph == null || String.valueOf(ph).isBlank()) {
            throw new IllegalArgumentException("phone is required for recipient addresses");
        }
        copy.put("isRecipientAddress", true);
        return create(copy);
    }
}
