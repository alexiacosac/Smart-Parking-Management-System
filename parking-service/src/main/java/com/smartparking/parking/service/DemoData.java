package com.smartparking.parking.service;

import com.smartparking.parking.domain.ParkingLocation;
import com.smartparking.parking.domain.ParkingLocationRepository;
import com.smartparking.parking.domain.SpaceType;
import com.smartparking.parking.pricing.PricingRule;
import java.time.LocalTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** One location for each pricing strategy, created only when the database is empty. */
@Component
@ConditionalOnProperty("parking.demo-data")
public class DemoData implements CommandLineRunner {
    private final LocationService service;
    private final ParkingLocationRepository locations;

    public DemoData(LocationService service, ParkingLocationRepository locations) {
        this.service = service;
        this.locations = locations;
    }

    @Override
    public void run(String... args) {
        if (locations.count() > 0) {
            return;
        }
        create("Mall Parking", "1 Mall Street", "A", PricingRule.hourly("5.00", 15));
        create("Airport Parking", "2 Airport Road", "B", PricingRule.dailyCap("8.00", "60.00"));
        create("Stadium Parking", "3 Arena Square", "C", PricingRule.flatRate("20.00"));
        create("City Center Parking", "4 Main Square", "D",
                PricingRule.peakOffPeak("10.00", "4.00", LocalTime.of(8, 0), LocalTime.of(18, 0)));
    }

    private void create(String name, String address, String row, PricingRule pricing) {
        ParkingLocation location = service.createLocation(name, address, pricing);
        service.addSpace(location.getId(), row + 1, SpaceType.STANDARD);
        service.addSpace(location.getId(), row + 2, SpaceType.STANDARD);
        service.addSpace(location.getId(), row + 3, SpaceType.ELECTRIC);
        service.addSpace(location.getId(), row + 4, SpaceType.DISABLED);
    }
}
