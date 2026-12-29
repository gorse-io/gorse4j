package io.gorse.gorse4j;

import java.io.IOException;

/** An HTTP error from Gorse, with the response body as its message. */
public class GorseException extends IOException {
    private static final long serialVersionUID = 1L;

    private final int statusCode;
    private final String requestId;

    public GorseException(int statusCode, String body) {
        this(statusCode, body, "");
    }

    public GorseException(int statusCode, String body, String requestId) {
        super(body);
        this.requestId = requestId;
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getRequestId() {
        return requestId;
    }
}
