package com.insurance.claims.claim;

public class InvalidOfficerException extends RuntimeException {

    public InvalidOfficerException(String officerId) {
        super("Invalid claims officer: " + officerId);
    }
}
