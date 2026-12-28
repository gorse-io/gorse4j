package io.gorse.gorse4j;

import java.io.IOException;

/** An HTTP error from Gorse, with the response body as its message. */
public class GorseException extends IOException {
    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public GorseException(int statusCode, String body) {
        super(body);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
