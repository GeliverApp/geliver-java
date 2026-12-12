package io.geliver.sdk;

import io.geliver.sdk.models.CurrentOrganization;
import java.util.Map;

public class OrganizationsResource {
    private final GeliverClient c;
    OrganizationsResource(GeliverClient c) { this.c = c; }

    /** Get the organization and default sender address IDs for this API token. */
    public CurrentOrganization getCurrent() {
        return c.request("GET", "/organizations/me", null, null, CurrentOrganization.class);
    }

    public Map<String,Object> getBalance(String organizationId) {
        return c.request("GET", "/organizations/" + encode(organizationId) + "/balance", null, null, Map.class, false);
    }
    private static String encode(String s) { return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8); }
}

