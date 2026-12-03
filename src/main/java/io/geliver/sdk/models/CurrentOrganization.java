package io.geliver.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Organization and default sender address IDs associated with an API token. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CurrentOrganization {
    private String organizationID;
    private String defaultSenderAddressID;

    public String getOrganizationID() { return organizationID; }
    public void setOrganizationID(String organizationID) { this.organizationID = organizationID; }
    /** Returns null when the organization has no default sender address. */
    public String getDefaultSenderAddressID() { return defaultSenderAddressID; }
    public void setDefaultSenderAddressID(String defaultSenderAddressID) { this.defaultSenderAddressID = defaultSenderAddressID; }
}
