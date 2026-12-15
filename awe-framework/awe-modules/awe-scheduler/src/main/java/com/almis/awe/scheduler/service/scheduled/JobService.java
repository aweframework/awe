package com.almis.awe.scheduler.service.scheduled;

import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.model.util.data.TimeUtil;
import com.almis.awe.scheduler.bean.event.SchedulerTaskStartedEvent;
import com.almis.awe.scheduler.bean.task.Task;
import com.almis.awe.scheduler.bean.task.TaskExecution;
import com.almis.awe.scheduler.constant.TaskConstants;
import com.almis.awe.scheduler.dao.TaskDAO;
import com.almis.awe.scheduler.enums.ExecutionLogOrigin;
import com.almis.awe.scheduler.enums.TaskStatus;
import com.almis.awe.scheduler.job.scheduled.SchedulerJob;
import com.almis.awe.scheduler.log.ExecutionKey;
import com.almis.awe.scheduler.log.ExecutionLogStore;
import com.almis.awe.scheduler.service.ExecutionService;
import com.almis.awe.scheduler.util.SchedulerDeferred;
import com.almis.awe.service.MaintainService;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Future;

/**
 * <h2>Job Service Class</h2>
 * <p>
 * Used to launch a maintain process as a scheduled batch
 * </p>
 * @author pvidal
 */
@Slf4j
@Getter
public abstract class JobService extends ServiceConfig {

  // Autowired services
  private final ExecutionService executionService;
  private final MaintainService maintainService;
  private final QueryUtil queryUtil;
  private final TaskDAO taskDAO;
  private final ApplicationEventPublisher eventPublisher;
  private final ExecutionLogStore executionLogStore;
  private final Duration defaultTimeout;
  // Timeout of a deferred execution whose task has none (awe.scheduler.deferred.default-timeout)
  @Setter
  private Duration deferredDefaultTimeout = Duration.ofHours(24);

  // Locales
  private static final String SCHEDULER_MESSAGE_STOPPED_BY_USER = "SCHEDULER_MESSAGE_STOPPED_BY_USER";
  private static final String SCHEDULER_ERROR_MESSAGE_TIMEOUT = "SCHEDULER_ERROR_MESSAGE_TIMEOUT";
  private static final String SCHEDULER_EXECUTION_LOG_COMPLETED = "SCHEDULER_EXECUTION_LOG_COMPLETED";
  private static final String SCHEDULER_EXECUTION_LOG_COMPLETED_ABNORMALLY = "SCHEDULER_EXECUTION_LOG_COMPLETED_ABNORMALLY";

  /**
   * Job service constructor
   * @param executionService Execution service
   * @param maintainService Maintain service
   * @param queryUtil QueryUtil service
   * @param taskDAO Task DAO
   * @param eventPublisher Event publisher
   * @param executionLogStore Active execution log store, completed at the end of every execution
   * @param defaultTimeout Task timeout
   */
  protected JobService(ExecutionService executionService, MaintainService maintainService, QueryUtil queryUtil, TaskDAO taskDAO,
                       ApplicationEventPublisher eventPublisher, ExecutionLogStore executionLogStore, Duration defaultTimeout) {
    this.executionService = executionService;
    this.maintainService = maintainService;
    this.queryUtil = queryUtil;
    this.taskDAO = taskDAO;
    this.eventPublisher = eventPublisher;
    this.executionLogStore = executionLogStore;
    this.defaultTimeout = defaultTimeout;
  }

  /**
   * Execute job
   *
   * @param task Task
   * @param execution Task execution
   * @param dataMap Job data map
   * @return Future job result
   * @throws InterruptedException Error job
   */
  public abstract Future<ServiceData> executeJob(Task task, TaskExecution execution, JobDataMap dataMap) throws InterruptedException;

  /**
   * Start logging execution
   *
   * @param execution Execution to log
   */
  void startLogging(TaskExecution execution) {
    MDC.put(TaskConstants.LOG_BY_TASK_EXECUTION, execution.getKey());
    MDC.put(TaskConstants.EXECUTION, execution.getKey());
    MDC.put(TaskConstants.EXECUTION_LOG_ORIGIN, ExecutionLogOrigin.SCHEDULER.code());
  }

  /**
   * Clear the MDC discriminator of the execution log without signalling completion
   */
  void releaseLogging() {
    MDC.remove(TaskConstants.EXECUTION);
    MDC.remove(TaskConstants.LOG_BY_TASK_EXECUTION);
    MDC.remove(TaskConstants.EXECUTION_LOG_ORIGIN);
  }

  /**
   * End logging execution: clear the MDC discriminator first, so the completion signal itself is
   * never captured by either store, then signal completion to the active execution log store
   * exactly once (a no-op for {@code FileExecutionLogStore}). Skips the completion signal when the
   * execution carries no task id or execution id, so this hook can never fail the job.
   *
   * @param execution Execution that finished
   */
  void endLogging(TaskExecution execution) {
    releaseLogging();
    if (execution.getTaskId() == null || execution.getExecutionId() == null) {
      return;
    }
    executionLogStore.complete(new ExecutionKey(execution.getTaskId(), execution.getExecutionId()), ExecutionLogOrigin.SCHEDULER);
  }

  /**
   * Log a completion summary line for the job body, inside the execution's MDC window, immediately
   * before {@link #endLogging(TaskExecution)} clears it. Reports the outcome as known on the job
   * thread; the execution grid remains the authoritative {@code TaskStatus} for anything decided
   * later on the Quartz thread (timeout, cancellation).
   *
   * @param execution Execution that finished
   * @param result    Job body result, or {@code null} when the job body exited through an
   *                  unexpected exception that skipped the normal completion path
   */
  protected void logExecutionSummary(TaskExecution execution, ServiceData result) {
    try {
      int elapsedMs = (int) (System.currentTimeMillis() - execution.getInitialDate().getTime());
      if (result == null) {
        log.info(getLocale(SCHEDULER_EXECUTION_LOG_COMPLETED_ABNORMALLY, TimeUtil.formatTime(elapsedMs, elapsedMs < 1000)));
        return;
      }
      log.info(getLocale(SCHEDULER_EXECUTION_LOG_COMPLETED,
        String.valueOf(result.getType()), TimeUtil.formatTime(elapsedMs, elapsedMs < 1000),
        result.getMessage() == null ? "" : result.getMessage()));
    } catch (RuntimeException exc) {
      log.debug("[SCHEDULER][EXECUTION_LOG] Could not render the execution summary line", exc);
    }
  }

  public TaskExecution startTask(Task task) throws AWException {
    // Mark tasks as started
    TaskExecution execution = taskDAO.startTask(task);

    // Announce the started task once its execution is stored, so the task screen reloads executions that include it.
    // The announcement only refreshes screens: a failing listener must not stop the task
    try {
      eventPublisher.publishEvent(new SchedulerTaskStartedEvent(this, task));
    } catch (RuntimeException exc) {
      log.warn("[SCHEDULER] Could not announce the start of task {}", task.getTaskId(), exc);
    }

    // Start task progress
    startProgressThread(execution, taskDAO.getAverageTime(task.getTaskId()));

    // Return task execution
    return execution;
  }

  /**
   * Start timeout thread
   *
   * @param execution Task execution
   * @param timeout Task timeout
   * @param process Future task thread
   */
  private void startTimeoutThread(TaskExecution execution, long timeout, Future<ServiceData> process) {
    executionService.startTimeoutJob(execution, timeout, process);
    log.debug("[SCHEDULER][TIMEOUT] The timeout thread has been started {}.{}", execution.getTaskId(), execution.getExecutionId());
  }

  /**
   * Start progress thread
   *
   * @param execution Task execution
   * @param averageTime Average time
   */
  private void startProgressThread(TaskExecution execution, Integer averageTime) {
    executionService.startProgressJob(execution, averageTime);
    log.debug("[SCHEDULER][PROGRESS] The progress task has been started {}.{}", execution.getTaskId(), execution.getExecutionId());
  }

  /**
   * Get timeout value
   *
   * @param task Task
   * @return timeout of task or default timeout
   */
  protected Integer getTimeout(Task task) {
    Integer timeout = Math.toIntExact(defaultTimeout.getSeconds());
    if (task.getExecutionTimeout() != null) {
      timeout = task.getExecutionTimeout();
    }
    return timeout;
  }

  /**
   * Start batch process
   *
   * @return Batch status
   */
  public ServiceData launchBatch(SchedulerJob job, Future<ServiceData> process) throws AWException {
    ServiceData serviceData = new ServiceData();
    TaskStatus status;
    boolean deferred = false;

    // Start task timeout
    startTimeoutThread(job.getExecution(), getTimeout(job.getTask()), process);

    // Get current date in milliseconds and in Date formats
    try {
      // Launch process
      serviceData = process.get();

      if (SchedulerDeferred.isDeferred(serviceData)) {
        // Accepted: the execution stays running until it is completed (or its due date passes)
        deferExecution(job, serviceData);
        deferred = true;
      } else {
        // Initialize job status
        switch (serviceData.getType()) {
          case WARNING:
            status = TaskStatus.JOB_WARNING;
            break;
          case ERROR:
            status = TaskStatus.JOB_ERROR;
            break;
          case INFO:
            status = TaskStatus.JOB_INFO;
            break;
          default:
            status = TaskStatus.JOB_OK;
        }

        job.getTask().setStatus(status);
        job.getExecution().setDescription(serviceData.getMessage());
      }
    } catch (CancellationException | InterruptedException exc) {
      if (job.isStopped()) {
        job.getTask().setStatus(TaskStatus.JOB_STOPPED);
        job.getExecution().setDescription(getLocale(SCHEDULER_MESSAGE_STOPPED_BY_USER));
      } else {
        job.getTask().setStatus(TaskStatus.JOB_INTERRUPTED);
        job.getExecution().setDescription(getLocale(SCHEDULER_ERROR_MESSAGE_TIMEOUT, TimeUtil.formatTime(getTimeout(job.getTask()) * 1000, false)));
      }
      // A timeout cancels the process, not this thread: restore the flag only for a real interruption
      if (exc instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
    } catch (Exception exc) {
      job.getTask().setStatus(TaskStatus.JOB_ERROR);
      job.getTask().getReport().setReportMessage(exc.getMessage());
      job.getExecution().setDescription(serviceData.getMessage());
      log.error("[SCHEDULER][TASK_QUERY {}] Error on batch, process {}", job.getTask().getTrigger().getKey(), job.getTask().getAction(), exc);
      throw new AWException(exc.toString(), exc);
    } finally {
      // Interrupt timer
      executionService.interruptExecutionJobs(job.getExecution());

      if (!deferred) {
        // End task
        job.setExecution(taskDAO.endTask(job.getTask(), job.getExecution()));

        // Send report
        executionService.startReportJob(job.getTask(), job.getExecution());
      }
    }
    return serviceData;
  }

  /**
   * Keep the execution running after a deferred answer: store its reference and due date, and its description
   *
   * @param job    Job
   * @param answer Deferred answer
   * @throws AWException Error storing the deferred state
   */
  private void deferExecution(SchedulerJob job, ServiceData answer) throws AWException {
    Task task = job.getTask();
    TaskExecution execution = job.getExecution();
    Instant start = execution.getInitialDate() == null ? Instant.now() : execution.getInitialDate().toInstant();
    long timeout = task.getExecutionTimeout() != null ? task.getExecutionTimeout()
      : deferredDefaultTimeout.getSeconds();
    taskDAO.insertDeferredExecution(task.getTaskId(), execution.getExecutionId(),
      SchedulerDeferred.externalReference(answer), start.plusSeconds(timeout));
    taskDAO.changeStatus(task, execution, TaskStatus.JOB_RUNNING, SchedulerDeferred.description(answer));
    log.info("[SCHEDULER] Execution {} accepted, it finishes later", execution.getKey());
  }
}
