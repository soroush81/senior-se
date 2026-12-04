package com.ega.platform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ega.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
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
    void clientSideRoutesForwardToSpa() throws Exception {
        mvc.perform(get("/lessons/some-lesson"))
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void unknownApiPathsAreNotForwardedToSpa() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound());
    }
}
