package io.geliver.sdk.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A saved sender or recipient address returned by the API. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Address {
    private String id;
    private String name;
    private String shortName;
    private String email;
    private String phone;
    private String address1;
    private String address2;
    private String countryCode;
    private String countryName;
    private String cityCode;
    private String cityName;
    private String districtName;
    private String zip;
    private Integer districtID;
    private City city;
    private District district;
    private Boolean isRecipientAddress;
    private Boolean isActive;

    public String getId() { return id; }
    public String getName() { return name; }
    public String getShortName() { return shortName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress1() { return address1; }
    public String getAddress2() { return address2; }
    public String getCountryCode() { return countryCode; }
    public String getCountryName() { return countryName; }
    public String getCityCode() { return cityCode; }
    public String getCityName() { return cityName; }
    public String getDistrictName() { return districtName; }
    public String getZip() { return zip; }
    public Integer getDistrictID() { return districtID; }
    public City getCity() { return city; }
    public District getDistrict() { return district; }
    public Boolean getIsRecipientAddress() { return isRecipientAddress; }
    public Boolean getIsActive() { return isActive; }
}
