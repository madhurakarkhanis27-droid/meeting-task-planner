package com.meetingtaskpanner_backend.exception;

public class MeetingValidationException extends RuntimeException {
    public MeetingValidationException(String message) {
        super(message);
    }
}
