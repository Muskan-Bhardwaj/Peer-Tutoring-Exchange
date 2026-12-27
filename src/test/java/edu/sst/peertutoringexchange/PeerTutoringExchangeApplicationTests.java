package edu.sst.peertutoringexchange;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1")
class PeerTutoringExchangeApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutorProfileRepository profileRepository;

    @Autowired
    private TutoringOfferRepository offerRepository;

    @BeforeEach
    void cleanDatabase() {
        offerRepository.deleteAll();
        profileRepository.deleteAll();
    }

    private long createProfile(String name, String email, String bio, String tagsJson) throws Exception {
        String body = """
                {"name":"%s","email":"%s","bio":"%s","tags":%s}
                """.formatted(name, email, bio, tagsJson);
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    private long createListing(String title, String description, String tagsJson, long tutorId) throws Exception {
        String body = """
                {"title":"%s","description":"%s","tags":%s,"tutorId":%d}
                """.formatted(title, description, tagsJson, tutorId);
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    @Test
    void profileAndListingCrudWithTrimmingAndPatchRules() throws Exception {
        long profileId = createProfile("  Asha Rao  ", "  asha@example.test  ",
                "  Teaches Java to beginners  ", "[\"  java  \", \"spring\"]");

        mockMvc.perform(get("/api/profiles/" + profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.bio").value("Teaches Java to beginners"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "spring")));

        long listingId = createListing("  Java basics  ", "  Lists and maps practice  ",
                "[\"  java  \"]", profileId);

        mockMvc.perform(get("/api/listings/" + listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java basics"))
                .andExpect(jsonPath("$.description").value("Lists and maps practice"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java")))
                .andExpect(jsonPath("$.tutorId").value(profileId));

        // Empty PATCH is a valid no-op
        mockMvc.perform(patch("/api/profiles/" + profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "spring")));

        mockMvc.perform(patch("/api/listings/" + listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java basics"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java")));

        // Partial PATCH updates supplied field and clears tags with []
        mockMvc.perform(patch("/api/profiles/" + profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"  Java mentor  \",\"tags\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.bio").value("Java mentor"))
                .andExpect(jsonPath("$.tags", hasSize(0)));

        mockMvc.perform(patch("/api/listings/" + listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  Java collections  \",\"tags\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java collections"))
                .andExpect(jsonPath("$.description").value("Lists and maps practice"))
                .andExpect(jsonPath("$.tags", hasSize(0)));

        // Replace with same email succeeds
        mockMvc.perform(put("/api/profiles/" + profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha Updated\",\"email\":\"asha@example.test\",\"bio\":\"Updated Java bio\",\"tags\":[\"java\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.name").value("Asha Updated"));

        mockMvc.perform(put("/api/listings/" + listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated title\",\"description\":\"Updated listing desc\",\"tags\":[\"java\"],\"tutorId\":" + profileId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Updated title"));
    }

    @Test
    void invalidPostAndPutBodiesReturn400WithFieldErrors() throws Exception {
        long profileId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long listingId = createListing("Java basics", "Lists and maps practice", "[\"java\"]", profileId);

        String longName = "a".repeat(101);
        String longBio = "b".repeat(1001);
        String longEmail = "a".repeat(244) + "@example.com";
        String longTag = "t".repeat(41);
        String elevenTags = "[\"t1\",\"t2\",\"t3\",\"t4\",\"t5\",\"t6\",\"t7\",\"t8\",\"t9\",\"t10\",\"t11\"]";

        // Too short after trimming
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  a  \",\"email\":\"not-an-email\",\"bio\":\"  abcd  \",\"tags\":[\"  \"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", hasKey("name")))
                .andExpect(jsonPath("$.errors", hasKey("email")))
                .andExpect(jsonPath("$.errors", hasKey("bio")));

        // Too long values and 11 tags
        String invalidProfile = """
                {"name":"%s","email":"%s","bio":"%s","tags":%s}
                """.formatted(longName, longEmail, longBio, elevenTags);
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProfile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("name")))
                .andExpect(jsonPath("$.errors", hasKey("email")))
                .andExpect(jsonPath("$.errors", hasKey("bio")))
                .andExpect(jsonPath("$.errors", hasKey("tags")));

        // Null tags array and tag > 40 chars
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob Lee\",\"email\":\"bob@example.test\",\"bio\":\"Valid bio here\",\"tags\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tags")));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob Lee\",\"email\":\"bob@example.test\",\"bio\":\"Valid bio here\",\"tags\":[\"  " + longTag + "  \"]}"))
                .andExpect(status().isBadRequest());

        // Null element inside tags array
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob Lee\",\"email\":\"bob@example.test\",\"bio\":\"Valid bio here\",\"tags\":[null]}"))
                .andExpect(status().isBadRequest());

        // Invalid listing create and replace (leaves existing data unchanged)
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\" a \",\"description\":\" ab \",\"tags\":[\"java\"],\"tutorId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("title")))
                .andExpect(jsonPath("$.errors", hasKey("description")))
                .andExpect(jsonPath("$.errors", hasKey("tutorId")));

        mockMvc.perform(put("/api/listings/" + listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"description\":\"short\",\"tags\":null,\"tutorId\":-1}"))
                .andExpect(status().isBadRequest());

        // Verify original data unchanged
        mockMvc.perform(get("/api/listings/" + listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java basics"))
                .andExpect(jsonPath("$.description").value("Lists and maps practice"));
    }

    @Test
    void patchRejectsExplicitNullAndInvalidValuesWithoutChangingData() throws Exception {
        long profileId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long listingId = createListing("Java basics", "Lists and maps practice", "[\"java\"]", profileId);

        mockMvc.perform(patch("/api/profiles/" + profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null,\"email\":null,\"bio\":null,\"tags\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.bio").exists())
                .andExpect(jsonPath("$.errors.tags").exists());

        mockMvc.perform(patch("/api/profiles/" + profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("email")));

        mockMvc.perform(patch("/api/listings/" + listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":null,\"description\":null,\"tags\":null,\"tutorId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.tags").exists())
                .andExpect(jsonPath("$.errors.tutorId").exists());

        mockMvc.perform(patch("/api/listings/" + listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tutorId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasKey("tutorId")));

        // Verify stored data remained intact
        mockMvc.perform(get("/api/profiles/" + profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("asha@example.test"));

        mockMvc.perform(get("/api/listings/" + listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java basics"))
                .andExpect(jsonPath("$.tutorId").value(profileId));
    }

    @Test
    void duplicateEmailReturns409AndLeavesDataUnchanged() throws Exception {
        long firstId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long secondId = createProfile("Ravi Kumar", "ravi@example.test", "Teaches Spring Boot basics", "[\"spring\"]");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Other Person\",\"email\":\"ASHA@EXAMPLE.TEST\",\"bio\":\"Another valid bio\",\"tags\":[\"java\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isMap());

        mockMvc.perform(put("/api/profiles/" + secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ravi Updated\",\"email\":\"ASHA@EXAMPLE.TEST\",\"bio\":\"Updated Spring bio\",\"tags\":[\"spring\"]}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/" + secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"asha@example.test\"}"))
                .andExpect(status().isConflict());

        // Patching with own email in different case succeeds
        mockMvc.perform(patch("/api/profiles/" + firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ASHA@EXAMPLE.TEST\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/profiles/" + secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ravi Kumar"))
                .andExpect(jsonPath("$.email").value("ravi@example.test"));
    }

    @Test
    void paginationSearchSortingEmptyAndOutOfRangeResults() throws Exception {
        // Empty collection response
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        long p1 = createProfile("Tutor One", "t1@example.test", "Teaches Java core topics", "[\"java\", \"Java\"]");
        long p2 = createProfile("Tutor Two", "t2@example.test", "Teaches Java and SQL", "[\"java\", \"sql\"]");
        long p3 = createProfile("Tutor Three", "t3@example.test", "Teaches Python basics", "[\"python\"]");

        long l1 = createListing("Offer One", "First Java tutoring session", "[\"java\", \"Java\"]", p1);
        long l2 = createListing("Offer Two", "Second Java tutoring session", "[\"java\"]", p1);
        long l3 = createListing("Offer Three", "Third Python tutoring session", "[\"python\"]", p2);

        // GET /api/profiles paged and sorted by ID ascending
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.content[1].id").value(p2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Out-of-range page returns 200 with empty content and accurate totals
        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        // GET /api/profiles/search distinct count with padded/case-insensitive tag
        mockMvc.perform(get("/api/profiles/search").param("tag", "  JAVA  ").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // GET /api/listings paged
        mockMvc.perform(get("/api/listings").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(l3))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // GET /api/listings/search distinct count
        mockMvc.perform(get("/api/listings/search").param("tag", "java").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(l1))
                .andExpect(jsonPath("$.content[1].id").value(l2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // GET /api/listings/by-owner/{ownerId}
        mockMvc.perform(get("/api/listings/by-owner/" + p1).param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(l1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        // Existing owner with no listings returns empty page (200)
        mockMvc.perform(get("/api/listings/by-owner/" + p3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void invalidParametersMissingResourcesMalformedAndFrameworkErrors() throws Exception {
        // Invalid IDs and paging parameters
        mockMvc.perform(get("/api/profiles/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/abc")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles").param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles").param("size", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles").param("size", "101")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles").param("page", "abc")).andExpect(status().isBadRequest());

        // Search tag validation
        mockMvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", "   ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "t".repeat(41))).andExpect(status().isBadRequest());

        // Malformed JSON
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isMap());

        // Missing resources return 404
        mockMvc.perform(get("/api/profiles/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/listings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Java basics\",\"description\":\"Valid description\",\"tags\":[\"java\"],\"tutorId\":999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Framework HTTP errors preserved
        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }
}
