package com.smartparking.reservation.domain;

import com.smartparking.reservation.service.ConflictException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "parking_session")
public class ParkingSession {
    @Id
    private String id;
    private String userId;
    private String spaceId;
    private String spaceCode;
    private String locationId;
    private String reservationId;
    private Instant entryTime;
    private Instant exitTime;
    private BigDecimal cost;
    @Enumerated(EnumType.STRING)
    private SessionStatus status;
    @Version
    private long version;

    protected ParkingSession() {
    }

    public ParkingSession(String id, String userId, String spaceId, String spaceCode, String locationId,
                          String reservationId, Instant entryTime) {
        this.id = id;
        this.userId = userId;
        this.spaceId = spaceId;
        this.spaceCode = spaceCode;
        this.locationId = locationId;
        this.reservationId = reservationId;
        this.entryTime = entryTime;
        this.status = SessionStatus.ACTIVE;
    }

    /** Records the exit. The cost comes from the location's PricingStrategy in parking-service. */
    public void end(Instant exitTime, BigDecimal cost) {
        require(SessionStatus.ACTIVE, "end");
        this.exitTime = exitTime;
        this.cost = cost;
        this.status = SessionStatus.UNPAID;
    }

    public void complete() {
        require(SessionStatus.UNPAID, "complete");
        this.status = SessionStatus.COMPLETED;
    }

    private void require(SessionStatus expected, String operation) {
        if (status != expected) {
            throw new ConflictException("Session " + id + " is " + status + " - cannot " + operation);
        }
    }

    public Long getDurationMinutes() {
        return exitTime == null ? null : Duration.between(entryTime, exitTime).toMinutes();
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getSpaceId() {
        return spaceId;
    }

    public String getSpaceCode() {
        return spaceCode;
    }

    public String getLocationId() {
        return locationId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public Instant getEntryTime() {
        return entryTime;
    }

    public Instant getExitTime() {
        return exitTime;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public SessionStatus getStatus() {
        return status;
    }
}
