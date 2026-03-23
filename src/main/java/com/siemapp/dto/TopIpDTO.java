package com.siemapp.dto;

public class TopIpDTO {
    private String address;
    private long count;

    public TopIpDTO() {}

    public TopIpDTO(String address, long count) {
        this.address = address;
        this.count = count;
    }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}
