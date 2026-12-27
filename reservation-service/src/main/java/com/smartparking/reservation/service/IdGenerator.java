package com.smartparking.reservation.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Short readable ids (U1, R1, P1, ...) backed by database sequences. */
@Component
public class IdGenerator {
    private final JdbcTemplate jdbc;

    public IdGenerator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String nextUserId() {
        return "U" + jdbc.queryForObject("select nextval('user_seq')", Long.class);
    }

    public String nextReservationId() {
        return "R" + jdbc.queryForObject("select nextval('reservation_seq')", Long.class);
    }

    public String nextSessionId() {
        return "P" + jdbc.queryForObject("select nextval('session_seq')", Long.class);
    }
}
