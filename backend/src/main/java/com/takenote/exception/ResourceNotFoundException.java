package com.takenote.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, Long id) {
        if (id == null) {
            return new ResourceNotFoundException(resource + " not found");
        }
        return new ResourceNotFoundException(resource + " not found with id: " + id);
    }
}
