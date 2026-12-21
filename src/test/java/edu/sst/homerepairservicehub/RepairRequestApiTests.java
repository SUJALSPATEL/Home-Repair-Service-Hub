package edu.sst.homerepairservicehub;

import com.jayway.jsonpath.JsonPath;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RepairRequestApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerProfileRepository customerProfileRepository;

    @Autowired
    private RepairRequestRepository repairRequestRepository;

    @BeforeEach
    void cleanDatabase() {
        repairRequestRepository.deleteAll();
        customerProfileRepository.deleteAll();
    }

    @Test
    void createListingForExistingOwnerReturns201AndNormalizesTags() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": ["Plumbing", "plumbing ", "EMERGENCY"],
                                  "customerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing", "emergency")))
                .andExpect(jsonPath("$.customerId").value(ownerId));
    }

    @Test
    void createListingWithMissingOwnerReturns404() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": ["plumbing"],
                                  "customerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void findAllAndFindByIdReturnListings() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");
        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\"]", ownerId);

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(listingId));

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags", contains("plumbing")))
                .andExpect(jsonPath("$.customerId").value(ownerId));
    }

    @Test
    void replaceListingKeepsIdAndReplacesAllEditableFields() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");
        long newOwnerId = createProfile("Maya Shah", "maya@example.test", "[\"south-district\"]");
        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\"]", ownerId);

        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken bathroom fan",
                                  "description": "Bathroom fan does not spin",
                                  "tags": ["Electrical", "electrical", "Repair"],
                                  "customerId": %d
                                }
                                """.formatted(newOwnerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Broken bathroom fan"))
                .andExpect(jsonPath("$.description").value("Bathroom fan does not spin"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("electrical", "repair")))
                .andExpect(jsonPath("$.customerId").value(newOwnerId));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void replaceListingWithMissingOwnerReturns404AndKeepsExistingState() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");
        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\"]", ownerId);

        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Broken bathroom fan",
                                  "description": "Bathroom fan does not spin",
                                  "tags": ["electrical"],
                                  "customerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.customerId").value(ownerId));
    }

    @Test
    void patchListingUpdatesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");
        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\"]", ownerId);

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Leaking kitchen sink tap", "description": null, "tags": null, "customerId": null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Leaking kitchen sink tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags", contains("plumbing")))
                .andExpect(jsonPath("$.customerId").value(ownerId));
    }

    @Test
    void searchByTagIsCaseInsensitiveExactMatchAndDistinct() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");
        createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\", \"urgent\"]", ownerId);
        createListing("Broken bathroom fan", "Bathroom fan does not spin", "[\"electrical\"]", ownerId);

        mockMvc.perform(get("/api/listings/search").param("tag", "plumbing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"));

        mockMvc.perform(get("/api/listings/search").param("tag", "PLUMBING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].customerId").value(ownerId));

        mockMvc.perform(get("/api/listings/search").param("tag", "plumb"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/listings/search").param("tag", "unknown-tag"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void findByOwnerIdReturnsOnlyOwnersListingsAndEmptyArrayForOwnerWithoutListings() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");
        long otherOwnerId = createProfile("Maya Shah", "maya@example.test", "[\"south-district\"]");
        createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\"]", ownerId);
        createListing("Broken bathroom fan", "Bathroom fan does not spin", "[\"electrical\"]", otherOwnerId);

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$[0].customerId").value(ownerId));

        long emptyOwnerId = createProfile("No Requests", "norequests@example.test", "[\"west-district\"]");

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptyOwnerId))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 9999))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingListingReturns404() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");

        mockMvc.perform(get("/api/listings/{id}", 9999))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/listings/{id}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": ["plumbing"],
                                  "customerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/listings/{id}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Leaking kitchen tap"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidListingRequestsReturn400() throws Exception {
        long ownerId = createProfile("Sam Patel", "sam@example.test", "[\"north-district\"]");

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "description": "", "tags": [], "customerId": null}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": ["plumbing"],
                                  "customerId": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", "[\"plumbing\"]", ownerId);

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "   "}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": -1}
                                """))
                .andExpect(status().isBadRequest());
    }

    private long createProfile(String name, String email, String tagsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "description": "Customer profile for tests",
                  "tags": %s
                }
                """.formatted(name, email, tagsJson);

        String response = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }

    private long createListing(String title, String description, String tagsJson, long ownerId) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "tags": %s,
                  "customerId": %d
                }
                """.formatted(title, description, tagsJson, ownerId);

        String response = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }
}
