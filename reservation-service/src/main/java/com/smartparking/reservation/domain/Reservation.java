package com.smartparking.reservation.domain;

import com.smartparking.reservation.service.ConflictException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/** ACTIVE can become EXPIRED, CANCELLED or COMPLETED. Those three are final. */
@Entity
@Table(name = "reservation")
public class Reservation {
    @Id
    private String id;
    private String userId;
    private String spaceId;
    private String spaceCode;
    private String locationId;
    private Instant createdAt;
    private Instant expiresAt;
    @Enumerated(EnumType.STRING)
    private ReservationStatus status;
    @Version
    private long version;

    protected Reservation() {
    }

    public Reservation(String id, String userId, String spaceId, String spaceCode, String locationId,
                       Instant createdAt, Instant expiresAt) {
        this.id = id;
        this.userId = userId;
        this.spaceId = spaceId;
        this.spaceCode = spaceCode;
        this.locationId = locationId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.status = ReservationStatus.ACTIVE;
    }

    public void cancel() {
        moveTo(ReservationStatus.CANCELLED, "cancel");
    }

    public void expire() {
        moveTo(ReservationStatus.EXPIRED, "expire");
    }

    /** The driver arrived and the parking session started. */
    public void complete() {
        moveTo(ReservationStatus.COMPLETED, "complete");
    }

    public void requireActive(String operation) {
        if (status != ReservationStatus.ACTIVE) {
            throw new ConflictException("Reservation " + id + " is " + status + " - cannot " + operation);
        }
    }

    private void moveTo(ReservationStatus next, String operation) {
        requireActive(operation);
        status = next;
    }

    public boolean isOverdue(Instant now) {
        return !now.isBefore(expiresAt);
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public ReservationStatus getStatus() {
        return status;
    }
}
