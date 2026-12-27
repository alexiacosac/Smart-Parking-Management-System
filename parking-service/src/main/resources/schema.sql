create sequence if not exists location_seq;
create sequence if not exists space_seq;

create table if not exists parking_location (
    id            varchar(20) primary key,
    name          varchar(100) not null,
    address       varchar(200) not null,
    pricing_type  varchar(20) not null,
    hourly_rate   numeric(10, 2),
    flat_fee      numeric(10, 2),
    peak_rate     numeric(10, 2),
    off_peak_rate numeric(10, 2),
    peak_start    time,
    peak_end      time,
    daily_cap     numeric(10, 2),
    free_minutes  integer
);

create table if not exists parking_space (
    id          varchar(20) primary key,
    location_id varchar(20) not null references parking_location (id),
    code        varchar(20) not null,
    type        varchar(20) not null,
    status      varchar(20) not null,
    holder      varchar(20),
    version     bigint not null,
    unique (location_id, code)
);
