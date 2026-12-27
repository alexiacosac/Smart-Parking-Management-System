create sequence if not exists user_seq;
create sequence if not exists reservation_seq;
create sequence if not exists session_seq;

create table if not exists app_user (
    id                varchar(20) primary key,
    name              varchar(100) not null,
    email             varchar(100) not null,
    phone             varchar(20) not null,
    preferred_channel varchar(10) not null
);

-- space_id and location_id point to parking-service, so they cannot be foreign keys
create table if not exists reservation (
    id          varchar(20) primary key,
    user_id     varchar(20) not null references app_user (id),
    space_id    varchar(20) not null,
    space_code  varchar(20) not null,
    location_id varchar(20) not null,
    created_at  timestamp with time zone not null,
    expires_at  timestamp with time zone not null,
    status      varchar(20) not null,
    version     bigint not null
);

create table if not exists parking_session (
    id             varchar(20) primary key,
    user_id        varchar(20) not null references app_user (id),
    space_id       varchar(20) not null,
    space_code     varchar(20) not null,
    location_id    varchar(20) not null,
    reservation_id varchar(20) references reservation (id),
    entry_time     timestamp with time zone not null,
    exit_time      timestamp with time zone,
    cost           numeric(10, 2),
    status         varchar(20) not null,
    version        bigint not null
);
