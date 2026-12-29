package io.gorse.gorse4j;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class Gorse {

    private final HttpClient client = HttpClient.newHttpClient();
    private final String endpoint;
    private final String apiKey;

    public Gorse(String endpoint, String apiKey) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
    }

    public RowAffected insertUser(User user) throws IOException {
        return this.request("POST", this.endpoint + "/api/user", user, RowAffected.class);
    }

    public RowAffected insertUsers(List<User> users) throws IOException {
        return this.request("POST", this.endpoint + "/api/users", users, RowAffected.class);
    }

    public RowAffected updateUser(String userId, Map<String, ?> patch) throws IOException {
        return updateUser(userId, patch, false);
    }

    public RowAffected updateUser(String userId, Map<String, ?> patch, boolean mergeLabels) throws IOException {
        return request("PATCH", endpoint + "/api/user/" + encodePathSegment(userId)
                + "?mergeLabels=" + mergeLabels, patch, RowAffected.class);
    }

    public User getUser(String userId) throws IOException {
        return this.request("GET", this.endpoint + "/api/user/" + userId, null, User.class);
    }

    public RowAffected deleteUser(String userId) throws IOException {
        return this.request("DELETE", this.endpoint + "/api/user/" + userId, null, RowAffected.class);
    }

    public RowAffected insertItem(Item item) throws IOException {
        return this.request("POST", this.endpoint + "/api/item", item, RowAffected.class);
    }

    public RowAffected insertItems(List<Item> items) throws IOException {
        return this.request("POST", this.endpoint + "/api/items", items, RowAffected.class);
    }

    public RowAffected updateItem(String itemId, Map<String, ?> patch) throws IOException {
        return updateItem(itemId, patch, false);
    }

    public RowAffected updateItem(String itemId, Map<String, ?> patch, boolean mergeLabels) throws IOException {
        return request("PATCH", endpoint + "/api/item/" + encodePathSegment(itemId)
                + "?mergeLabels=" + mergeLabels, patch, RowAffected.class);
    }

    public Item getItem(String itemId) throws IOException {
        return this.request("GET", this.endpoint + "/api/item/" + itemId, null, Item.class);
    }

    public ItemIterator searchItems(String query, int n) throws IOException {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
        return this.request("GET", this.endpoint + "/api/items?q=" + encodedQuery + "&n=" + n, null, ItemIterator.class);
    }

    public RowAffected deleteItem(String itemId) throws IOException {
        return this.request("DELETE", this.endpoint + "/api/item/" + itemId, null, RowAffected.class);
    }

    public RowAffected insertFeedback(List<Feedback> feedbacks) throws IOException {
        return this.request("POST", this.endpoint + "/api/feedback", feedbacks, RowAffected.class);
    }

    public RowAffected deleteFeedback(String feedbackType, String userId, String itemId) throws IOException {
        return this.request("DELETE", this.endpoint + "/api/feedback/" + feedbackType + "/" + userId + "/" + itemId, null, RowAffected.class);
    }

    public List<Feedback> listFeedback(String userId, String feedbackType) throws IOException {
        return List.of(this.request("GET", this.endpoint + "/api/user/" + userId + "/feedback/" + feedbackType, null, Feedback[].class));
    }

    /**
     * Get recommendation with scores for a user.
     * Uses X-API-Version: 2 header to return scores.
     * @param userId User ID
     * @return List of Score objects with item IDs and scores
     * @throws IOException if the request fails
     */
    public List<Score> getRecommend(String userId) throws IOException {
        return List.of(this.requestWithHeaders("GET",
                this.endpoint + "/api/recommend/" + encodePathSegment(userId), null, Score[].class,
                Map.of("X-API-Version", "2")));
    }

    /**
     * Get recommendation with scores for a user.
     * Uses X-API-Version: 2 header to return scores.
     * @param userId User ID
     * @param options Recommendation options
     * @return List of Score objects with item IDs and scores
     * @throws IOException if the request fails
     */
    public List<Score> getRecommend(String userId, RecommendOptions options) throws IOException {
        StringBuilder url = new StringBuilder(this.endpoint)
                .append("/api/recommend/")
                .append(encodePathSegment(userId));
        String separator = "?";
        for (String category : options.getCategories()) {
            separator = appendQueryParameter(url, separator, "category", category);
        }
        if (options.getWriteBackType() != null) {
            separator = appendQueryParameter(url, separator, "write-back-type", options.getWriteBackType());
        }
        if (options.getWriteBackDelay() != null) {
            separator = appendQueryParameter(url, separator, "write-back-delay", options.getWriteBackDelay());
        }
        separator = appendQueryParameter(url, separator, "n", Integer.toString(options.getN()));
        appendQueryParameter(url, separator, "offset", Integer.toString(options.getOffset()));
        return List.of(this.requestWithHeaders("GET", url.toString(), null, Score[].class,
                Map.of("X-API-Version", "2")));
    }

    private static String encodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String appendQueryParameter(StringBuilder url, String separator, String name, String value) {
        url.append(separator)
                .append(name)
                .append('=')
                .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        return "&";
    }

    private <Request, Response> Response request(String method, String url, Request request, Class<Response> responseClass) throws IOException {
        return requestWithHeaders(method, url, request, responseClass, null);
    }

    private <Request, Response> Response requestWithHeaders(String method, String url, Request request, Class<Response> responseClass, Map<String, String> headers) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("X-API-Key", apiKey)
                .header("Content-Type", "application/json")
                .method(method, request == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(mapper.writeValueAsBytes(request)));
        if (headers != null) {
            headers.forEach(builder::header);
        }
        try {
            HttpResponse<byte[]> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new GorseException(response.statusCode(),
                        new String(response.body(), StandardCharsets.UTF_8),
                        response.headers().firstValue("X-Request-ID").orElse(""));
            }
            return mapper.readValue(response.body(), responseClass);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }
}
