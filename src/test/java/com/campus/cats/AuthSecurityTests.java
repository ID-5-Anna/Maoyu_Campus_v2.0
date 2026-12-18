package com.campus.cats;

import com.campus.cats.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityTests {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired com.campus.cats.repository.CatPhotoRepository photos;
    @Autowired org.springframework.web.context.WebApplicationContext context;
    @org.junit.jupiter.api.BeforeEach
    void configureSecurity() {
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
            .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
    }
    private static final String PROFILE = "{\"name\":\"权限测试猫\",\"locationName\":\"测试地点\"}";

    @Test void anonymousCannotEnterOrReadProfiles() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login.html"));
        mvc.perform(get("/api/cats")).andExpect(status().isUnauthorized());
        mvc.perform(get("/login.html")).andExpect(status().isOk());
    }

    @Test void registrationUsesHashesAndLoginPersistsSession() throws Exception {
        String name = "test_" + System.nanoTime();
        mvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json")
            .content("{\"username\":\"" + name + "\",\"password\":\"test-pass-123\"}")).andExpect(status().isCreated());
        var saved = users.findByUsernameIgnoreCase(name).orElseThrow();
        assertEquals("USER", saved.getRole());
        assertNotEquals("test-pass-123", saved.getPasswordHash());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json")
            .content("{\"username\":\"" + name.toUpperCase() + "\",\"password\":\"test-pass-123\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json")
            .content("{\"username\":\"anna\",\"password\":\"test-pass-123\"}")).andExpect(status().isConflict());
        var result = mvc.perform(post("/api/auth/login").with(csrf()).param("username", name).param("password", "test-pass-123"))
            .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.authenticated").value(true)).andExpect(jsonPath("$.admin").value(false));
        mvc.perform(post("/api/auth/logout").with(csrf()).session(session)).andExpect(status().isNoContent());
        mvc.perform(get("/api/cats")).andExpect(status().isUnauthorized());
    }

    @Test @WithMockUser(roles = "USER")
    void ordinaryUsersCanReadAndLikeButCannotChangeProfiles() throws Exception {
        mvc.perform(get("/api/cats")).andExpect(status().isOk());
        mvc.perform(post("/api/cats").with(csrf()).contentType("application/json").content(PROFILE)).andExpect(status().isForbidden());
        mvc.perform(put("/api/cats/1").with(csrf()).contentType("application/json").content(PROFILE)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/cats/1").with(csrf())).andExpect(status().isForbidden());
        // A missing cat returns 404 after authorization, instead of a permissions error.
        mvc.perform(post("/api/cats/9223372036854775807/like").with(csrf())).andExpect(status().isNotFound());
    }

    @Test @WithMockUser(username = "Anna", roles = "ADMIN")
    void adminCanCreateEditDeleteAndCsrfIsRequired() throws Exception {
        mvc.perform(post("/api/cats").contentType("application/json").content(PROFILE)).andExpect(status().isForbidden());
        var result = mvc.perform(post("/api/cats").with(csrf()).contentType("application/json").content(PROFILE))
            .andExpect(status().isCreated()).andReturn();
        var json = new com.fasterxml.jackson.databind.ObjectMapper().readTree(result.getResponse().getContentAsString());
        long id = json.get("id").asLong();
        mvc.perform(put("/api/cats/" + id).with(csrf()).contentType("application/json").content(PROFILE)).andExpect(status().isOk());
        mvc.perform(delete("/api/cats/" + id).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/cats/" + id)).andExpect(status().isNotFound());
    }
    @Test @WithMockUser(roles = "USER")
    void ordinaryUserCannotDeletePhoto() throws Exception {
        var photo = photos.saveAndFlush(new com.campus.cats.entity.CatPhoto(null, "/external-test.jpg", "权限测试"));
        mvc.perform(delete("/api/photos/" + photo.getId()).with(csrf())).andExpect(status().isForbidden());
        assertTrue(photos.existsById(photo.getId()));
    }

    @Test @WithMockUser(username = "Anna", roles = "ADMIN")
    void adminCanDeletePhotoAndItDisappearsFromDatabase() throws Exception {
        var photo = photos.saveAndFlush(new com.campus.cats.entity.CatPhoto(null, "/external-test.jpg", "删除测试"));
        mvc.perform(delete("/api/photos/" + photo.getId()).with(csrf())).andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
        assertFalse(photos.existsById(photo.getId()));
        mvc.perform(delete("/api/photos/" + photo.getId()).with(csrf())).andExpect(status().isNotFound());
    }

}
