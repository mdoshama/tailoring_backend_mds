package com.mdsbespoke.tailor.media;

/** Raised when an upload is not an acceptable picture. The message is safe to show to staff. */
public class InvalidImageException extends RuntimeException {

    public InvalidImageException(String message) {
        super(message);
    }
}
