package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class DevConnectApiIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    private Long createDeveloperAndReturnId(String name, String email, String phone, String skillsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Backend engineer",
                  "city": "Bengaluru",
                  "yearsOfExperience": 4.5,
                  "gitHubUrl": "https://github.com/%s",
                  "linkedInUrl": "https://linkedin.com/in/%s",
                  "skills": %s
                }
                """.formatted(name, email, phone, name.toLowerCase().replace(" ", ""), name.toLowerCase().replace(" ", ""), skillsJson);

        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        return extractId(result.getResponse().getContentAsString());
    }

    private Long createProjectAndReturnId(String title, Long ownerId, String membersJson) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "A collaborative developer platform",
                  "status": "OPEN",
                  "ownerId": %d,
                  "members": %s
                }
                """.formatted(title, ownerId, membersJson);

        MvcResult result = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        return extractId(result.getResponse().getContentAsString());
    }

    private Long extractId(String json) {
        Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Could not extract id from JSON: " + json);
        }
        return Long.parseLong(matcher.group(1));
    }

    @Test
    void developerCrudSearchAndConflictFlow() throws Exception {
        // 1. Create Developer
        Long devId = createDeveloperAndReturnId(
                "Alice", "alice@example.com", "+919876543210", "[\"Java\", \"Spring Boot\"]");

        // 2. Duplicate email/phone conflict -> 409
        String duplicateBody = """
                {
                  "name": "Alice Clone",
                  "email": "alice@example.com",
                  "phoneNumber": "+919876543210",
                  "bio": "Duplicate",
                  "yearsOfExperience": 2.0
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateBody))
                .andExpect(status().isConflict());

        // 3. Get Developer by ID
        mockMvc.perform(get("/api/v1/developers/{id}", devId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(devId))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.ownedProjects").doesNotExist());

        // 4. Get All Developers
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(devId));

        // 5. PUT full update
        String putBody = """
                {
                  "name": "Alice Updated",
                  "email": "alice.updated@example.com",
                  "phoneNumber": "+919876543211",
                  "bio": "Senior Java Engineer",
                  "city": "Pune",
                  "yearsOfExperience": 6.0,
                  "gitHubUrl": "https://github.com/alice-dev",
                  "linkedInUrl": "https://linkedin.com/in/alice-dev",
                  "skills": ["Java", "PostgreSQL"]
                }
                """;
        mockMvc.perform(put("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(devId))
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.city").value("Pune"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // 6. PATCH partial update (only city & bio; name, email, skills must remain unchanged)
        String patchBody = """
                {
                  "city": "Hyderabad",
                  "bio": "Staff Engineer"
                }
                """;
        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(devId))
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.email").value("alice.updated@example.com"))
                .andExpect(jsonPath("$.city").value("Hyderabad"))
                .andExpect(jsonPath("$.bio").value("Staff Engineer"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // 7. Search matching skill (case-insensitive)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(devId));

        // 8. Search non-matching skill
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 9. Unknown developer ID -> 404
        mockMvc.perform(get("/api/v1/developers/{id}", 99999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void projectCrudSearchRelationshipsAndConflictFlow() throws Exception {
        Long ownerId = createDeveloperAndReturnId(
                "Bob", "bob@example.com", "+919900000001", "[\"Java\", \"Docker\"]");
        Long memberId = createDeveloperAndReturnId(
                "Carol", "carol@example.com", "+919900000002", "[\"React\", \"TypeScript\"]");

        // 1. Unknown ownerId during project creation -> 404
        String unknownOwnerBody = """
                {
                  "title": "Ghost Project",
                  "description": "Should fail",
                  "status": "OPEN",
                  "ownerId": 99999
                }
                """;
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownOwnerBody))
                .andExpect(status().isNotFound());

        // 2. Create project with owner and member
        String membersJson = """
                [
                  { "developerId": %d, "role": "CONTRIBUTOR" }
                ]
                """.formatted(memberId);
        Long projectId = createProjectAndReturnId("DevConnect Core", ownerId, membersJson);

        // 3. Duplicate title for same owner -> 409
        String duplicateProjectBody = """
                {
                  "title": "DevConnect Core",
                  "description": "Duplicate",
                  "ownerId": %d
                }
                """.formatted(ownerId);
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateProjectBody))
                .andExpect(status().isConflict());

        // 4. Get Project by ID (verify bounded owner & member DTOs, no recursion)
        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect Core"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.owner.name").value("Bob"))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(memberId))
                .andExpect(jsonPath("$.members[0].role").value("CONTRIBUTOR"));

        // 5. Get All Projects
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 6. PUT full update
        String putBody = """
                {
                  "title": "DevConnect v2",
                  "description": "Updated description",
                  "status": "IN_PROGRESS",
                  "ownerId": %d
                }
                """.formatted(ownerId);
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect v2"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.members", hasSize(1)));

        // 7. PATCH partial update (only status; title, description, owner, members must remain unchanged)
        String patchBody = """
                {
                  "status": "COMPLETED"
                }
                """;
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect v2"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.members", hasSize(1)));

        // 8. Search projects by skill (owner skill & member skill)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "docker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 9. Get projects by developer ID (both owner and member)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        // 10. Unknown project ID -> 404 & Unknown developer ID -> 404
        mockMvc.perform(get("/api/v1/projects/{id}", 99999L))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", 99999L))
                .andExpect(status().isNotFound());
    }
}

