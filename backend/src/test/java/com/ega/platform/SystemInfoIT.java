package com.ega.platform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ega.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class SystemInfoIT {

    @Autowired
    MockMvc mvc;

    @Test
    void healthIsUpWithRealDatabaseAndMigrations() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void systemInfoReportsDefaultZoneAndNoAiProvider() throws Exception {
        mvc.perform(get("/api/v1/system/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultTimezone").value("Europe/Amsterdam"))
                .andExpect(jsonPath("$.aiProvider").value("none"));
    }

    @Test
    void clientSideRoutesServeSpaIndex() throws Exception {
        mvc.perform(get("/lessons/some-lesson"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("spa-index-marker")));
        // "/" is Spring Boot's welcome page: a forward to index.html (MockMvc does not follow forwards).
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
    }

    @Test
    void staticAssetsAreServedWithTheirOwnContentType() throws Exception {
        mvc.perform(get("/assets/app-test.css"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/css"));
    }

    @Test
    void missingAssetsAre404NotIndexHtml() throws Exception {
        mvc.perform(get("/assets/missing-file.js"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownApiPathsNeedLoginFirst() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void unknownApiPathsAreNotForwardedToSpa() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound());
    }
}
