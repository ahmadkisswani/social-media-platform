package com.socialmedia.market.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.socialmedia.market.photo.InMemoryPhotoStore;
import com.socialmedia.market.photo.PhotoStore;
import com.socialmedia.market.security.TestTokens;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * The whole service against real PostgreSQL and Kafka: listings for cars and parts, the photo
 * gallery, contact details, and buyer-seller messaging, through HTTP with real signed tokens.
 */
@SpringBootTest(properties = "outbox.relay.fixed-delay-ms=200")
@AutoConfigureMockMvc
class MarketplaceIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    static {
        POSTGRES.start();
        KAFKA.start();
    }

    private static final AtomicLong USER_IDS = new AtomicLong(1000);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13};

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jwt.public-key-path", TestTokens::publicKeyPath);
    }

    @TestConfiguration
    static class Photos {
        @Bean
        @Primary
        PhotoStore inMemoryPhotoStore() {
            return new InMemoryPhotoStore();
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final ObjectMapper mapper = new ObjectMapper();

    record User(long id, String name) {
        String bearer() {
            return TestTokens.bearer(TestTokens.tokenFor(id, name));
        }
    }

    private static User newUser(String name) {
        long id = USER_IDS.incrementAndGet();
        return new User(id, name + id);
    }

    private MockHttpServletRequestBuilder as(User user, MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, user.bearer());
    }

    private JsonNode json(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        String body = mvc.perform(request).andExpect(status().is(expectedStatus)).andReturn().getResponse().getContentAsString();
        return body.isEmpty() ? null : mapper.readTree(body);
    }

    private static String carJson(String extra) {
        return """
                {"category":"car","kind":"sale","make":"Mazda","model":"MX-5","year":2019,"mileageKm":42000,
                 "price":15000,"currency":"JOD","city":"Amman","description":"Garage kept" %s}""".formatted(extra);
    }

    private long createCar(User seller, String extra) throws Exception {
        return json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON)
                .content(carJson(extra))), 201).get("id").asLong();
    }

    @Test
    void sellerListsACarWithContactDetailsAndItIsPublishedOnce() throws Exception {
        User seller = newUser("omar");
        JsonNode listing = json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON)
                .content(carJson(", \"phone\":\"+962 79-123 4567\", \"whatsapp\":true"))), 201);

        assertThat(listing.get("title").asText()).isEqualTo("2019 Mazda MX-5");
        assertThat(listing.get("phone").asText()).isEqualTo("+962791234567");
        assertThat(listing.get("whatsapp").asBoolean()).isTrue();
        assertThat(listing.get("seller").get("name").asText()).isEqualTo(seller.name());
        assertThat(listing.get("category").asText()).isEqualTo("car");

        long id = listing.get("id").asLong();
        await().atMost(Duration.ofSeconds(60)).until(() -> jdbc.queryForObject(
                "SELECT count(*) FROM outbox_events WHERE aggregate_id = ? AND sent_at IS NOT NULL",
                Integer.class, String.valueOf(seller.id())) == 1);
        String payload = jdbc.queryForObject("SELECT payload FROM outbox_events WHERE aggregate_id = ?",
                String.class, String.valueOf(seller.id()));
        assertThat(mapper.readTree(payload).get("data").get("listingId").asLong()).isEqualTo(id);
        assertThat(payload).doesNotContain("962791234567");
    }

    @Test
    void partsCanBeListedButNotRentedAndBrowseFilters() throws Exception {
        User seller = newUser("lina");
        String wheels = """
                {"category":"part","kind":"sale","title":"BBS 18 inch wheels %s","partType":"wheels","condition":"used",
                 "fitsMake":"BMW","price":900,"currency":"JOD","city":"Irbid"}""".formatted(seller.id());
        json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON).content(wheels)), 201);

        JsonNode rentAPart = json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON)
                .content(wheels.replace("\"sale\"", "\"rent\""))), 400);
        assertThat(rentAPart.get("code").asText()).isEqualTo("listing.rent.carsOnly");

        JsonNode badCurrency = json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON)
                .content(wheels.replace("JOD", "XYZ"))), 400);
        assertThat(badCurrency.get("code").asText()).isEqualTo("listing.currency.invalid");

        JsonNode badPhone = json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON)
                .content(carJson(", \"phone\":\"12-34\""))), 400);
        assertThat(badPhone.get("code").asText()).isEqualTo("listing.phone.invalid");

        JsonNode page = json(as(seller, get("/api/v1/market/listings")
                .param("category", "part").param("partType", "wheels").param("make", "bmw")
                .param("q", "bbs 18 inch wheels " + seller.id())), 200);
        assertThat(page.get("items")).hasSize(1);
        assertThat(page.get("items").get(0).get("partType").asText()).isEqualTo("wheels");
    }

    @Test
    void browsingPagesWithACursorWithoutRepeats() throws Exception {
        User seller = newUser("pager");
        String make = "Pagemake" + seller.id();
        for (int i = 0; i < 23; i++) {
            json(as(seller, post("/api/v1/market/listings").contentType(MediaType.APPLICATION_JSON)
                    .content(carJson("").replace("Mazda", make))), 201);
        }
        List<Long> seen = new ArrayList<>();
        JsonNode first = json(as(seller, get("/api/v1/market/listings").param("make", make)), 200);
        first.get("items").forEach(item -> seen.add(item.get("id").asLong()));
        JsonNode second = json(as(seller, get("/api/v1/market/listings").param("make", make)
                .param("cursor", first.get("nextCursor").asText())), 200);
        second.get("items").forEach(item -> seen.add(item.get("id").asLong()));

        assertThat(first.get("items")).hasSize(20);
        assertThat(second.get("items")).hasSize(3);
        assertThat(second.get("nextCursor").isNull()).isTrue();
        assertThat(seen).doesNotHaveDuplicates().hasSize(23).isSortedAccordingTo((a, b) -> Long.compare(b, a));
    }

    @Test
    void onlyTheSellerCanEditOrCloseAndClosedListingsLeaveTheMarket() throws Exception {
        User seller = newUser("sami");
        User other = newUser("nour");
        long id = createCar(seller, "");

        json(as(other, patch("/api/v1/market/listings/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"price\":1}")), 403);
        json(as(other, post("/api/v1/market/listings/" + id + "/close")), 403);

        JsonNode edited = json(as(seller, patch("/api/v1/market/listings/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"price\":14500,\"phone\":\"0791234567\",\"whatsapp\":true}")), 200);
        assertThat(edited.get("price").asLong()).isEqualTo(14500);
        assertThat(edited.get("whatsapp").asBoolean()).isTrue();

        // Removing the phone switches WhatsApp off with it.
        JsonNode noPhone = json(as(seller, patch("/api/v1/market/listings/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"\"}")), 200);
        assertThat(noPhone.get("phone").isNull()).isTrue();
        assertThat(noPhone.get("whatsapp").asBoolean()).isFalse();

        json(as(seller, post("/api/v1/market/listings/" + id + "/close")), 204);
        mvc.perform(as(other, get("/api/v1/market/listings/" + id))).andExpect(jsonPath("$.status").value("closed"));
        JsonNode closed = json(as(seller, patch("/api/v1/market/listings/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"price\":1}")), 409);
        assertThat(closed.get("code").asText()).isEqualTo("listing.closed");

        JsonNode buyerTries = json(as(other, post("/api/v1/market/listings/" + id + "/messages")
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"still available?\"}")), 409);
        assertThat(buyerTries.get("code").asText()).isEqualTo("listing.closed");
    }

    @Test
    void galleryHoldsUpToEightPhotosAndRefusesOtherFiles() throws Exception {
        User seller = newUser("rami");
        User other = newUser("dana");
        long id = createCar(seller, "");
        String photos = "/api/v1/market/listings/" + id + "/photos";

        MockMultipartFile svg = new MockMultipartFile("file", "car.png", "image/png",
                "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes());
        JsonNode refused = json(as(seller, multipart(photos).file(svg)), 400);
        assertThat(refused.get("code").asText()).isEqualTo("photo.type");

        MockMultipartFile png = new MockMultipartFile("file", "car.png", "image/png", PNG);
        json(as(other, multipart(photos).file(png)), 403);

        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            JsonNode photo = json(as(seller, multipart(photos).file(png)), 201);
            assertThat(photo.get("position").asInt()).isEqualTo(i);
            ids.add(photo.get("id").asText());
        }
        JsonNode ninth = json(as(seller, multipart(photos).file(png)), 409);
        assertThat(ninth.get("code").asText()).isEqualTo("photo.limit");

        // Last photo becomes the cover.
        List<String> reordered = new ArrayList<>(ids.subList(7, 8));
        reordered.addAll(ids.subList(0, 7));
        json(as(seller, put(photos + "/order").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(java.util.Map.of("photoIds", reordered)))), 200);
        JsonNode listing = json(as(other, get("/api/v1/market/listings/" + id)), 200);
        assertThat(listing.get("photos")).hasSize(8);
        assertThat(listing.get("photos").get(0).get("id").asText()).isEqualTo(ids.get(7));

        json(as(seller, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete(photos + "/" + ids.get(0))), 204);
        JsonNode afterDelete = json(as(other, get("/api/v1/market/listings/" + id)), 200);
        assertThat(afterDelete.get("photos")).hasSize(7);
        for (int i = 0; i < 7; i++) {
            assertThat(afterDelete.get("photos").get(i).get("position").asInt()).isEqualTo(i);
        }

        mvc.perform(as(other, get(afterDelete.get("photos").get(0).get("url").asText())))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PNG));
    }

    @Test
    void buyerAndSellerTalkAndOnlyTheyCanSeeTheConversation() throws Exception {
        User seller = newUser("seller");
        User buyer = newUser("buyer");
        User stranger = newUser("stranger");
        long id = createCar(seller, "");

        JsonNode own = json(as(seller, post("/api/v1/market/listings/" + id + "/messages")
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"hi me\"}")), 409);
        assertThat(own.get("code").asText()).isEqualTo("listing.ownListing");

        JsonNode conversation = json(as(buyer, post("/api/v1/market/listings/" + id + "/messages")
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Is it still available?\"}")), 201);
        long conversationId = conversation.get("id").asLong();
        assertThat(conversation.get("myRole").asText()).isEqualTo("buyer");
        assertThat(conversation.get("unread").asBoolean()).isFalse();

        // A second message from the same buyer continues the same conversation.
        JsonNode again = json(as(buyer, post("/api/v1/market/listings/" + id + "/messages")
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Can I see it Friday?\"}")), 201);
        assertThat(again.get("id").asLong()).isEqualTo(conversationId);

        mvc.perform(as(seller, get("/api/v1/market/conversations")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].unread").value(true))
                .andExpect(jsonPath("$[0].myRole").value("seller"))
                .andExpect(jsonPath("$[0].with.name").value(buyer.name()))
                .andExpect(jsonPath("$[0].lastMessage.body").value("Can I see it Friday?"));

        String thread = "/api/v1/market/conversations/" + conversationId + "/messages";
        json(as(stranger, get(thread)), 404);
        json(as(stranger, post(thread).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"hey\"}")), 404);

        JsonNode read = json(as(seller, get(thread)), 200);
        assertThat(read.get("messages")).hasSize(2);
        assertThat(read.get("messages").get(0).get("fromMe").asBoolean()).isFalse();
        mvc.perform(as(seller, get("/api/v1/market/conversations"))).andExpect(jsonPath("$[0].unread").value(false));

        long lastSeen = read.get("messages").get(1).get("id").asLong();
        json(as(seller, post(thread).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Yes, Friday works\"}")), 201);

        mvc.perform(as(buyer, get("/api/v1/market/conversations"))).andExpect(jsonPath("$[0].unread").value(true));
        mvc.perform(as(buyer, get(thread).param("after", String.valueOf(lastSeen))))
                .andExpect(jsonPath("$.messages", hasSize(1)))
                .andExpect(jsonPath("$.messages[0].body").value("Yes, Friday works"))
                .andExpect(jsonPath("$.messages[0].fromMe").value(false));
        mvc.perform(as(buyer, get("/api/v1/market/conversations"))).andExpect(jsonPath("$[0].unread").value(false));

        JsonNode empty = json(as(buyer, post(thread).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"  \"}")), 400);
        assertThat(empty.get("errors").get(0).get("message").asText()).isEqualTo("message.required");
    }

    @Test
    void everythingNeedsASignedInUser() throws Exception {
        mvc.perform(get("/api/v1/market/listings")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"));
        mvc.perform(get("/api/v1/market/listings").header(HttpHeaders.AUTHORIZATION,
                TestTokens.bearer(TestTokens.foreignToken(1)))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/market/listings/999999").header(HttpHeaders.AUTHORIZATION, newUser("x").bearer()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("not_found"));
    }
}
