package com.smartparking.reservation.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_user")
public class User {
    @Id
    private String id;
    private String name;
    private String email;
    private String phone;
    @Enumerated(EnumType.STRING)
    private ChannelType preferredChannel;

    protected User() {
    }

    public User(String id, String name, String email, String phone, ChannelType preferredChannel) {
        this.id = id;
        update(name, email, phone, preferredChannel);
    }

    public void update(String name, String email, String phone, ChannelType preferredChannel) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.preferredChannel = preferredChannel;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public ChannelType getPreferredChannel() {
        return preferredChannel;
    }
}
