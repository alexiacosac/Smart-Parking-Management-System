package com.smartparking.reservation.client;

public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String service, Throwable cause) {
        super(service + " is not available, please try again", cause);
    }
}
