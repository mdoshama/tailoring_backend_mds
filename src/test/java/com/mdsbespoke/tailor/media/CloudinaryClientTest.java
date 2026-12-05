package com.mdsbespoke.tailor.media;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CloudinaryClientTest {

    /** The worked example from Cloudinary's own documentation on signing requests. */
    @Test
    void signsLikeCloudinarysDocumentedExample() {
        String signature = CloudinaryClient.sign(
                Map.of("timestamp", "1315060510", "public_id", "sample_image", "eager", "w_400,h_300,c_pad|w_260,h_200,c_crop"),
                "abcd");
        assertEquals("bfd09f95f331f558cbd1320e67aa8d488770583e", signature);
    }
}
