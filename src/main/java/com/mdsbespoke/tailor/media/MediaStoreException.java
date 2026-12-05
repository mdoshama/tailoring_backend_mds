package com.mdsbespoke.tailor.media;

/** The photo store (Cloudinary) could not be reached or refused a photo. Details are in the server log. */
public class MediaStoreException extends RuntimeException {

    public MediaStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
