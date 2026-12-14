package ru.autoservice.service;

public final class NotFoundException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;
    public NotFoundException(String message) {
        super(message);
    }
}
