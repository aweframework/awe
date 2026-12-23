package com.almis.awe.test.integration;

import com.almis.awe.component.AwePropagationCleanupFilter;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/**
 * Class used for configure application context for integration test with Spring
 *
 * @author pvidal
 */
@Slf4j
@AutoConfigureMockMvc
@WebAppConfiguration
@SpringBootTest
public abstract class AbstractSpringAppIntegrationTest {

  @Autowired
  public MockMvc mockMvc;

  @Autowired
  public ObjectMapper objectMapper;

  @Autowired
  public WebApplicationContext context;

  @BeforeEach
  public void setup() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
            // As the servlet container does: clears the parameters propagated by each request (#1074)
            .addFilters(context.getBean(AwePropagationCleanupFilter.class))
            .apply(springSecurity())
            .build();
  }
}
