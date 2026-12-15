package com.almis.awe.scheduler.service;

import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.scheduler.bean.task.Task;
import com.almis.awe.scheduler.bean.task.TaskExecution;
import com.almis.awe.scheduler.dao.TaskDAO;
import com.almis.awe.scheduler.log.ExecutionLogStore;
import com.almis.awe.scheduler.service.scheduled.MaintainJobService;
import com.almis.awe.service.MaintainService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobDataMap;
import org.quartz.Trigger;
import org.quartz.TriggerKey;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.node.JsonNodeFactory;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

/**
 * Errors of the remote AWE application reach the execution when this is a remote scheduler instance (#1041)
 */
@ExtendWith(MockitoExtension.class)
class MaintainJobServiceRemoteErrorTest {

  @Mock
  private QueryUtil queryUtil;
  @Mock
  private MaintainService maintainService;
  @Mock
  private ExecutionService executionService;
  @Mock
  private TaskDAO taskDAO;
  @Mock
  private ApplicationEventPublisher eventPublisher;
  @Mock
  private RestTemplate restTemplate;
  @Mock
  private ExecutionLogStore executionLogStore;

  private MaintainJobService service;

  @BeforeEach
  void setUp() {
    service = new MaintainJobService(executionService, maintainService, queryUtil, taskDAO, eventPublisher,
      DataListUtil.getMapper(), executionLogStore, Duration.ofSeconds(5), true, URI.create("http://remote-app"),
      false, null, null, restTemplate);
    given(queryUtil.getParameters(isNull(), any(), any())).willReturn(JsonNodeFactory.instance.objectNode());
  }

  @Test
  void theErrorAnsweredByTheRemoteMaintainIsTheResultOfTheJob() throws Exception {
    givenRemoteMaintainFailsWith(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "Bad Request",
      jsonHeaders(), ("{\"type\":\"ERROR\",\"title\":\"AWE_REST\",\"message\":"
        + "\"Ha habido un problema generando el filtro de SQL: (MsgDatTim ge variable(today))\"}")
        .getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));

    ServiceData result = run();

    assertThat(result.getType()).isEqualTo(AnswerType.ERROR);
    assertThat(result.getTitle()).isEqualTo("AWE_REST");
    assertThat(result.getMessage())
      .isEqualTo("Ha habido un problema generando el filtro de SQL: (MsgDatTim ge variable(today))");
  }

  @Test
  void aRemoteErrorWithoutAnAweAnswerKeepsTheHttpStatus() throws Exception {
    givenRemoteMaintainFailsWith(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found",
      new HttpHeaders(), "<html>not found</html>".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));

    ServiceData result = run();

    assertThat(result.getType()).isEqualTo(AnswerType.ERROR);
    assertThat(result.getMessage()).contains("404");
  }

  @Test
  void anUnreachableRemoteApplicationIsTheResultOfTheJob() throws Exception {
    givenRemoteMaintainFailsWith(new ResourceAccessException("I/O error on POST request: Connection refused"));

    ServiceData result = run();

    assertThat(result.getType()).isEqualTo(AnswerType.ERROR);
    assertThat(result.getMessage()).isEqualTo("I/O error on POST request: Connection refused");
  }

  private void givenRemoteMaintainFailsWith(RuntimeException error) {
    given(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(ServiceData.class), anyString()))
      .willThrow(error);
  }

  private HttpHeaders jsonHeaders() {
    HttpHeaders headers = new HttpHeaders();
    headers.add(HttpHeaders.CONTENT_TYPE, "application/json");
    return headers;
  }

  private ServiceData run() throws Exception {
    Trigger trigger = mock(Trigger.class);
    given(trigger.getKey()).willReturn(new TriggerKey("SCHEDULED_TASK.32"));
    return service.executeJob(new Task().setTaskId(1).setAction("notifyBellAndMail").setTrigger(trigger)
        .setParameterList(List.of()), new TaskExecution().setTaskId(1).setExecutionId(2), new JobDataMap())
      .get();
  }
}
