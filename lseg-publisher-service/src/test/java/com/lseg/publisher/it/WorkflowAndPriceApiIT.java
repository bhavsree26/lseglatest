package com.lseg.publisher.it;

import com.lseg.publisher.lseg.LsegEmaPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class WorkflowAndPriceApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("lseg")
            .withUsername("lseg")
            .withPassword("lseg");

    @Autowired
    MockMvc mockMvc;

    @MockBean
    LsegEmaPublisher lsegEmaPublisher;

    @BeforeEach
    void setup() throws Exception {
        reset(lsegEmaPublisher);
        doNothing().when(lsegEmaPublisher).publish(any());
    }

    @Test
    void manualPublishEventuallyMarksWorkflowOk() throws Exception {
        String json = """
                {"basketName":"IT-BASKET","bidPrice":1,"askPrice":2,"lastPrice":1.5,"currency":"USD","publishTime":"2025-01-01T00:00:00Z"}
                """;
        mockMvc.perform(post("/api/v1/prices/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isAccepted());

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            String body = mockMvc.perform(get("/api/v1/workflow-status"))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            assertThat(body).contains("IT-BASKET").contains("PUBLISH_OK");
        });
    }
}
