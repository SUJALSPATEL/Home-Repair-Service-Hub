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
class CustomerProfileApiTests {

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
    void createProfileReturns201AndNormalizesFieldsAndTags() throws Exception {
        String body = """
                {
                  "name": "Sam Patel",
                  "email": "SAM@Example.Test",
                  "description": "Customer in North District",
                  "tags": ["Plumbing", "plumbing ", "ELECTRICAL"]
                }
                """;

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in North District"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing", "electrical")));
    }

    @Test
    void findAllAndFindByIdReturnProfiles() throws Exception {
        long firstId = createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");
        createProfile("Maya Shah", "maya@example.test", "Customer in South District", "[\"south-district\"]");

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/profiles/{id}", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.tags", contains("north-district")));
    }

    @Test
    void replaceProfileKeepsIdAndReplacesAllEditableFields() throws Exception {
        long id = createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");

        String body = """
                {
                  "name": "Samir Patel",
                  "email": "samir@example.test",
                  "description": "Customer in West District",
                  "tags": ["West-District", "west-district", "Urgent"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Samir Patel"))
                .andExpect(jsonPath("$.email").value("samir@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in West District"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("west-district", "urgent")));

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void patchProfileUpdatesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        long id = createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Samir Patel", "email": null, "description": null, "tags": null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Samir Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in North District"))
                .andExpect(jsonPath("$.tags", contains("north-district")));
    }

    @Test
    void searchByTagIsCaseInsensitiveExactMatchAndDistinct() throws Exception {
        createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\", \"urgent\"]");
        createProfile("Maya Shah", "maya@example.test", "Customer in South District", "[\"south-district\"]");

        mockMvc.perform(get("/api/profiles/search").param("tag", "north-district"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Sam Patel"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "NORTH-DISTRICT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("sam@example.test"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "north"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "unknown-tag"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void duplicateEmailIsRejectedRegardlessOfCase() throws Exception {
        createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");
        long otherId = createProfile("Maya Shah", "maya@example.test", "Customer in South District", "[\"south-district\"]");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate User",
                                  "email": "SAM@EXAMPLE.TEST",
                                  "description": "Duplicate email attempt",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", otherId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "Sam@Example.Test"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/profiles/{id}", otherId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Maya Shah",
                                  "email": "SAM@EXAMPLE.TEST",
                                  "description": "Customer in South District",
                                  "tags": ["south-district"]
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void profileCanKeepItsOwnEmailInDifferentCaseOnUpdate() throws Exception {
        long id = createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "SAM@EXAMPLE.TEST"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sam@example.test"));
    }

    @Test
    void missingProfileReturns404() throws Exception {
        mockMvc.perform(get("/api/profiles/{id}", 9999))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/profiles/{id}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nobody",
                                  "email": "nobody@example.test",
                                  "description": "Missing profile",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/profiles/{id}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Nobody"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidProfileRequestsReturn400() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "email": "not-an-email", "description": "", "tags": []}
                                """))
                .andExpect(status().isBadRequest());

        long id = createProfile("Sam Patel", "sam@example.test", "Customer in North District", "[\"north-district\"]");

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   "}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tags": []}
                                """))
                .andExpect(status().isBadRequest());
    }

    private long createProfile(String name, String email, String description, String tagsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "description": "%s",
                  "tags": %s
                }
                """.formatted(name, email, description, tagsJson);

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
}
