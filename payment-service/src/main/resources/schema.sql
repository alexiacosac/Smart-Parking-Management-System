create sequence if not exists payment_seq;

create table if not exists payment (
    id             varchar(20) primary key,
    session_id     varchar(20) not null,
    amount         numeric(10, 2) not null,
    method         varchar(10) not null,
    status         varchar(10) not null,
    transaction_id varchar(40),
    message        varchar(100),
    created_at     timestamp with time zone not null
);

-- one row per session, locked while a payment is being processed
create table if not exists payment_lock (
    session_id varchar(20) primary key
);
