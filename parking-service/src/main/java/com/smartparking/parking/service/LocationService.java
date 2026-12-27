package com.smartparking.parking.service;

import com.smartparking.parking.domain.ParkingLocation;
import com.smartparking.parking.domain.ParkingLocationRepository;
import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.ParkingSpaceRepository;
import com.smartparking.parking.domain.SpaceStatus;
import com.smartparking.parking.domain.SpaceType;
import com.smartparking.parking.event.ParkingEventPublisher;
import com.smartparking.parking.event.SpaceStatusChangedEvent;
import com.smartparking.parking.pricing.PricingRule;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class LocationService {
    private final ParkingLocationRepository locations;
    private final ParkingSpaceRepository spaces;
    private final ParkingEventPublisher publisher;
    private final TransactionTemplate transaction;
    private final IdGenerator ids;
    private final ZoneId zone;

    public LocationService(ParkingLocationRepository locations, ParkingSpaceRepository spaces,
                           ParkingEventPublisher publisher, TransactionTemplate transaction, IdGenerator ids,
                           @Value("${parking.time-zone}") ZoneId zone) {
        this.locations = locations;
        this.spaces = spaces;
        this.publisher = publisher;
        this.transaction = transaction;
        this.ids = ids;
        this.zone = zone;
    }

    // ----- locations and pricing (admin)

    public List<ParkingLocation> findAll() {
        return locations.findAllWithSpaces();
    }

    public ParkingLocation getLocation(String id) {
        return locations.findWithSpaces(id)
                .orElseThrow(() -> new NotFoundException("Location " + id + " not found"));
    }

    @Transactional
    public ParkingLocation createLocation(String name, String address, PricingRule pricing) {
        pricing.toStrategy(zone); // rejects an incomplete rule
        return locations.save(new ParkingLocation(ids.nextLocationId(), name, address, pricing));
    }

    @Transactional
    public ParkingLocation updateLocation(String id, String name, String address) {
        ParkingLocation location = getLocation(id);
        location.update(name, address);
        return location;
    }

    @Transactional
    public ParkingLocation changePricing(String id, PricingRule pricing) {
        pricing.toStrategy(zone);
        ParkingLocation location = getLocation(id);
        location.setPricing(pricing);
        return location;
    }

    @Transactional
    public void deleteLocation(String id) {
        ParkingLocation location = getLocation(id);
        if (location.countByStatus(SpaceStatus.RESERVED) + location.countByStatus(SpaceStatus.OCCUPIED) > 0) {
            throw new ConflictException("Location " + id + " has reserved or occupied spaces - cannot delete");
        }
        locations.delete(location);
    }

    public BigDecimal calculateCost(String locationId, Instant entryTime, Instant exitTime) {
        if (exitTime.isBefore(entryTime)) {
            throw new IllegalArgumentException("exitTime cannot be before entryTime");
        }
        return getLocation(locationId).getPricingStrategy(zone).calculateCost(entryTime, exitTime);
    }

    // ----- spaces (admin)

    @Transactional
    public ParkingSpace addSpace(String locationId, String code, SpaceType type) {
        ParkingLocation location = getLocation(locationId);
        requireFreeCode(locationId, code);
        return spaces.save(new ParkingSpace(ids.nextSpaceId(), code, type, location));
    }

    @Transactional
    public ParkingSpace updateSpace(String locationId, String spaceId, String code, SpaceType type) {
        ParkingSpace space = getSpaceOf(locationId, spaceId);
        if (!space.getCode().equals(code)) {
            requireFreeCode(locationId, code);
        }
        space.configure(code, type);
        return space;
    }

    @Transactional
    public void removeSpace(String locationId, String spaceId) {
        ParkingSpace space = getSpaceOf(locationId, spaceId);
        if (space.getStatus() == SpaceStatus.RESERVED || space.getStatus() == SpaceStatus.OCCUPIED) {
            throw new ConflictException("Space " + space.getCode() + " is " + space.getStatus() + " - cannot remove");
        }
        spaces.delete(space);
    }

    public ParkingSpace markOutOfService(String locationId, String spaceId) {
        getSpaceOf(locationId, spaceId);
        return changeStatus(spaceId, ParkingSpace::markOutOfService);
    }

    public ParkingSpace returnToService(String locationId, String spaceId) {
        getSpaceOf(locationId, spaceId);
        return changeStatus(spaceId, space -> {
            if (space.getStatus() != SpaceStatus.OUT_OF_SERVICE) {
                throw new ConflictException("Space " + space.getCode() + " is not out of service");
            }
            space.release();
        });
    }

    // ----- space lifecycle (called by reservation-service)
    // "holder" is the id of the reservation or session. It makes the calls safe to repeat after a
    // timeout, and stops a late release from freeing a space that already belongs to someone else.

    public ParkingSpace reserveSpace(String spaceId, String reservationId) {
        return changeStatus(spaceId, space -> {
            if (space.isHeldBy(reservationId)) {
                return;
            }
            space.reserve();
            space.heldBy(reservationId);
        });
    }

    /** reservationId may be null when the driver arrives without a reservation. */
    public ParkingSpace occupySpace(String spaceId, String sessionId, String reservationId) {
        return changeStatus(spaceId, space -> {
            if (space.isHeldBy(sessionId)) {
                return;
            }
            if (space.getStatus() == SpaceStatus.RESERVED && !space.isHeldBy(reservationId)) {
                throw new ConflictException("Space " + space.getCode() + " is RESERVED by another driver");
            }
            space.occupy();
            space.heldBy(sessionId);
        });
    }

    public ParkingSpace releaseSpace(String spaceId, String holder) {
        return changeStatus(spaceId, space -> {
            if (space.isHeldBy(holder)) {
                space.release();
            }
        });
    }

    public ParkingSpace getSpace(String id) {
        return spaces.findWithLocation(id)
                .orElseThrow(() -> new NotFoundException("Space " + id + " not found"));
    }

    /** Changes the state in one transaction and publishes the event only after it was committed. */
    private ParkingSpace changeStatus(String spaceId, Consumer<ParkingSpace> change) {
        SpaceStatus[] before = new SpaceStatus[1];
        ParkingSpace space = transaction.execute(tx -> {
            ParkingSpace loaded = getSpace(spaceId);
            before[0] = loaded.getStatus();
            change.accept(loaded);
            return loaded;
        });
        if (space.getStatus() != before[0]) {
            publisher.publish(SpaceStatusChangedEvent.of(space, before[0]));
        }
        return space;
    }

    private ParkingSpace getSpaceOf(String locationId, String spaceId) {
        ParkingSpace space = getSpace(spaceId);
        if (!space.getLocation().getId().equals(locationId)) {
            throw new NotFoundException("Space " + spaceId + " not found in location " + locationId);
        }
        return space;
    }

    private void requireFreeCode(String locationId, String code) {
        if (spaces.existsByLocationIdAndCode(locationId, code)) {
            throw new ConflictException("Location " + locationId + " already has a space " + code);
        }
    }
}
