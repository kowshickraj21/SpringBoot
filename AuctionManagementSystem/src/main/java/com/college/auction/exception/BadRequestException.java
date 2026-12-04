package com.college.auction.exception;

// Used for invalid bids and other rule violations
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
