package com.deskpilot.domain;

/** Thrown when a ticket is asked to make a move its lifecycle does not allow. */
public class InvalidTicketStateException extends RuntimeException {

    public InvalidTicketStateException(String message) {
        super(message);
    }
}
