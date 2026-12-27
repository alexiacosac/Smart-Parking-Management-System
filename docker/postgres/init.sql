-- One PostgreSQL container, but each service has its own database and its own user.
create user parking with password 'parking';
create user reservation with password 'reservation';
create user payment with password 'payment';
create database parking_db owner parking;
create database reservation_db owner reservation;
create database payment_db owner payment;
revoke connect on database parking_db from public;
revoke connect on database reservation_db from public;
revoke connect on database payment_db from public;
