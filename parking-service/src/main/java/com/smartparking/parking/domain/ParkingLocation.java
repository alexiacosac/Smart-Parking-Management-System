package com.smartparking.parking.domain;

import com.smartparking.parking.pricing.PricingRule;
import com.smartparking.parking.pricing.PricingStrategy;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Context of the Strategy pattern: every location has its own pricing strategy. */
@Entity
@Table(name = "parking_location")
public class ParkingLocation {
    @Id
    private String id;
    private String name;
    private String address;
    @Embedded
    private PricingRule pricing;
    @OneToMany(mappedBy = "location", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("code")
    private List<ParkingSpace> spaces = new ArrayList<>();

    protected ParkingLocation() {
    }

    public ParkingLocation(String id, String name, String address, PricingRule pricing) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.pricing = pricing;
    }

    public PricingStrategy getPricingStrategy(ZoneId zone) {
        return pricing.toStrategy(zone);
    }

    public long countByStatus(SpaceStatus status) {
        return spaces.stream().filter(s -> s.getStatus() == status).count();
    }

    public void update(String name, String address) {
        this.name = name;
        this.address = address;
    }

    public void setPricing(PricingRule pricing) {
        this.pricing = pricing;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public PricingRule getPricing() {
        return pricing;
    }

    public List<ParkingSpace> getSpaces() {
        return spaces;
    }
}
