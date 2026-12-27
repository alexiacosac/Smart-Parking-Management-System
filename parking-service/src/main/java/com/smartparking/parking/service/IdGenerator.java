package com.smartparking.parking.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Short readable ids (L1, S1, ...) backed by database sequences. */
@Component
public class IdGenerator {
    private final JdbcTemplate jdbc;

    public IdGenerator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String nextLocationId() {
        return "L" + jdbc.queryForObject("select nextval('location_seq')", Long.class);
    }

    public String nextSpaceId() {
        return "S" + jdbc.queryForObject("select nextval('space_seq')", Long.class);
    }
}
