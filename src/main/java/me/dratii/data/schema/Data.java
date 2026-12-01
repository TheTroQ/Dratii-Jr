package me.dratii.data.schema;

import com.google.gson.annotations.Expose;

import java.util.Objects;

public class Data {
    @Expose
    public String owner;
    @Expose
    public String status;
    @Expose
    public String number;
    @Expose
    public Carriers carrier;
    @Expose
    public String friendlyName;

    public Data(String owner, String status, String number, Carriers carrier,String friendlyName) {
        this.carrier = carrier;
        this.number = number;
        this.owner = owner;
        this.status = status;
        this.friendlyName = friendlyName;
    }

    /** A package is identified by who tracks it, its number and its carrier. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Data other)) {
            return false;
        }
        return Objects.equals(owner, other.owner)
                && Objects.equals(number, other.number)
                && carrier == other.carrier;
    }

    @Override
    public int hashCode() {
        return Objects.hash(owner, number, carrier);
    }
}