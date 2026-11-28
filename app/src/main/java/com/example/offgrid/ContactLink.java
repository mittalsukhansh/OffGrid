package com.example.offgrid;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** HTTPS share text with the contact in the fragment, which browsers omit from HTTP requests. */
final class ContactLink {
    private static final String PREFIX = "https://github.com/mittalsukhansh/OffGrid#contact=";

    static String encode(String contact) {
        return PREFIX
                + Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(contact.getBytes(StandardCharsets.UTF_8));
    }

    static String decode(String input) {
        if (input == null || input.length() > 1024) return null;
        String value = input.trim();
        if (!value.startsWith(PREFIX)) return value;
        try {
            String contact =
                    new String(
                            Base64.getUrlDecoder().decode(value.substring(PREFIX.length())),
                            StandardCharsets.UTF_8);
            return contact.startsWith("offgrid5:") ? contact : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
