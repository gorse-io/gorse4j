import io.gorse.gorse4j.*;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GorseTest {

    static final String GORSE_ENDPOINT = "http://127.0.0.1:8088";
    static final String GORSE_API_KEY = "zhenghaoz";

    Gorse client;

    @Before
    public void setUp() {
        client = new Gorse(GORSE_ENDPOINT, GORSE_API_KEY);
    }

    @Test
    public void testUsers() throws IOException {
        User user = new User("1000", new LinkedHashMap<String, String>() {
            {
                put("gender", "M");
                put("occupation", "engineer");
            }
        });
        client.insertUser(user);
        User resp = client.getUser("1000");
        Assert.assertEquals(user, resp);

        Map<String, Object> labels = Map.of("profile", Map.of("keep", "yes", "obsolete", "old"));
        client.updateUser("1000", Map.of("Labels", labels));
        Assert.assertEquals(labels, client.getUser("1000").getLabels());

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("obsolete", null);
        profile.put("new", "value");
        client.updateUser("1000", Map.of("Labels", Map.of("profile", profile)), true);
        resp = client.getUser("1000");
        Assert.assertEquals(Map.of("profile", Map.of("keep", "yes", "new", "value")), resp.getLabels());

        client.deleteUser("1000");
        GorseException exception = Assert.assertThrows(GorseException.class, () -> client.getUser("1000"));
        Assert.assertEquals(404, exception.getStatusCode());
        Assert.assertFalse(exception.getRequestId().isEmpty());
    }

    @Test
    public void testItems() throws IOException {
        Item item = new Item("2000", true, new LinkedHashMap<String, Object>() {
            {
                put("embedding", List.of(0.1, 0.2, 0.3));
            }
        }, List.of("Comedy", "Animation"), "2024-06-01T00:00:00Z", "Minions (2015)");
        client.insertItem(item);
        Item resp = client.getItem("2000");
        Assert.assertEquals(item, resp);

        Map<String, Object> labels = Map.of("profile", Map.of("keep", "yes", "obsolete", "old"));
        client.updateItem("2000", Map.of("Labels", labels));
        Assert.assertEquals(labels, client.getItem("2000").getLabels());

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("obsolete", null);
        profile.put("new", "value");
        client.updateItem("2000", Map.of("Labels", Map.of("profile", profile)), true);
        resp = client.getItem("2000");
        Assert.assertEquals(Map.of("profile", Map.of("keep", "yes", "new", "value")), resp.getLabels());

        client.deleteItem("2000");
        GorseException exception = Assert.assertThrows(GorseException.class, () -> client.getItem("2000"));
        Assert.assertEquals(404, exception.getStatusCode());
        Assert.assertFalse(exception.getRequestId().isEmpty());
    }

    @Test
    public void testSearchItems() throws IOException {
        ItemIterator items = client.searchItems("Toy Story", 3);
        Assert.assertFalse(items.getItems().isEmpty());
        Assert.assertEquals("1", items.getItems().get(0).getItemId());
        Assert.assertEquals("Toy Story (1995)", items.getItems().get(0).getComment());
    }

    @Test
    public void testFeedback() throws IOException {
        client.insertUser(new User("2000", null));

        Feedback fb1 = new Feedback("watch", "2000", "1", 1, "2024-06-01T00:00:00Z");
        Feedback fb2 = new Feedback("watch", "2000", "1060", 2, "2024-06-01T00:00:00Z",
                Map.of("device", "smartphone"), null);
        Feedback fb3 = new Feedback("watch", "2000", "11", 3, "2024-06-01T00:00:00Z");

        client.insertFeedback(List.of(fb1, fb2, fb3));

        List<Feedback> userFeedback = client.listFeedback("2000", "watch");
        Assert.assertEquals(3, userFeedback.size());
        Feedback stored = userFeedback.stream().filter(f -> fb2.getItemId().equals(f.getItemId())).findFirst().orElseThrow();
        Assert.assertEquals(fb2.getLabels(), stored.getLabels());

        client.deleteFeedback("watch", "2000", "1");
        userFeedback = client.listFeedback("2000", "watch");
        Assert.assertEquals(2, userFeedback.size());
    }

    @Test
    public void testRecommend() throws IOException {
        client.insertUser(new User("3000", null));
        List<Score> recommendations = client.getRecommend("3000");
        Assert.assertEquals("315", recommendations.get(0).getId());
        Assert.assertEquals("1432", recommendations.get(1).getId());
        Assert.assertEquals("918", recommendations.get(2).getId());
    }

    @Test
    public void testRecommendMultipleCategories() throws IOException {
        client.insertUser(new User("4000", null));
        RecommendOptions options = RecommendOptions.builder()
                .categories(List.of("Drama", "Comedy"))
                .writeBackType("recommend")
                .writeBackDelay("1h")
                .n(3)
                .offset(0)
                .build();
        List<Score> recommendations = client.getRecommend("4000", options);
        Assert.assertEquals(3, recommendations.size());
        for (Score recommendation : recommendations) {
            Item item = client.getItem(recommendation.getId());
            Assert.assertTrue(item.getCategories().contains("Drama")
                    || item.getCategories().contains("Comedy"));
        }
    }
}
