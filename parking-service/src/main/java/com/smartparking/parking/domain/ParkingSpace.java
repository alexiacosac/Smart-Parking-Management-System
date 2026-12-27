package com.smartparking.parking.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.smartparking.parking.state.AvailableState;
import com.smartparking.parking.state.ParkingSpaceState;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;

/** Context of the State pattern. Only the status is stored; the state object is rebuilt on load. */
@Entity
@Table(name = "parking_space")
public class ParkingSpace {
    @Id
    private String id;
    private String code;
    @Enumerated(EnumType.STRING)
    private SpaceType type;
    @Enumerated(EnumType.STRING)
    private SpaceStatus status;
    /** Id of the reservation or session that currently holds the space; null when nobody does. */
    private String holder;
    @ManyToOne(fetch = FetchType.LAZY)
    private ParkingLocation location;
    /** Optimistic locking: of two simultaneous reservations only one can be saved. */
    @Version
    private long version;
    @Transient
    private ParkingSpaceState state;

    protected ParkingSpace() {
    }

    public ParkingSpace(String id, String code, SpaceType type, ParkingLocation location) {
        this.id = id;
        this.code = code;
        this.type = type;
        this.location = location;
        changeState(new AvailableState());
    }

    @PostLoad
    void restoreState() {
        state = ParkingSpaceState.of(status);
    }

    public void reserve() {
        state.reserve(this);
    }

    public void occupy() {
        state.occupy(this);
    }

    public void release() {
        state.release(this);
        holder = null;
    }

    public void markOutOfService() {
        state.markOutOfService(this);
    }

    public void changeState(ParkingSpaceState next) {
        state = next;
        status = next.status();
    }

    public void configure(String code, SpaceType type) {
        this.code = code;
        this.type = type;
    }

    public void heldBy(String holder) {
        this.holder = holder;
    }

    public boolean isHeldBy(String candidate) {
        return candidate != null && candidate.equals(holder);
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public SpaceType getType() {
        return type;
    }

    public SpaceStatus getStatus() {
        return status;
    }

    @JsonIgnore
    public ParkingLocation getLocation() {
        return location;
    }
}
