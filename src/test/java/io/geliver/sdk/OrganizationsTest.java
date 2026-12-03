package io.geliver.sdk;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrganizationsTest {
    @Test
    void getCurrentReadsOrganizationWithOrWithoutDefaultSender() {
        for (String senderId : new String[]{"sender-1", null}) {
            var client = new GeliverClient("test") {
                @Override
                <T> T request(String method, String path, Map<String, ?> query, Object body, Class<T> outClass) {
                    assertEquals("GET", method);
                    assertEquals("/organizations/me", path);
                    assertNull(query);
                    assertNull(body);
                    var data = new HashMap<String, String>();
                    data.put("organizationID", "org-1");
                    data.put("defaultSenderAddressID", senderId);
                    return mapper.convertValue(data, outClass);
                }
            };
            var org = client.organizations().getCurrent();
            assertEquals("org-1", org.getOrganizationID());
            assertEquals(senderId, org.getDefaultSenderAddressID());
        }
    }
}
