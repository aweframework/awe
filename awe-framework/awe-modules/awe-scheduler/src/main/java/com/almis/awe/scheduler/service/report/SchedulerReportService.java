package com.almis.awe.scheduler.service.report;

import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWEUnauthorizedException;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.scheduler.bean.task.Task;
import com.almis.awe.scheduler.bean.task.TaskExecution;
import com.almis.awe.scheduler.enums.ReportType;
import com.almis.awe.scheduler.factory.ReportServiceFactory;
import com.almis.awe.security.authorization.PermissionTargetAuthorizer;
import com.almis.awe.security.authorization.TargetKind;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SchedulerReportService extends ServiceConfig {

  private static final String REPORT_TASK_FINISHED_TARGET = "reportSchedulerTaskFinished";

  /**
   * Execute the report of a task sent by a client: the remote scheduler instance. The client names the maintain target
   * of the report, so the permission of the target is required in every authorization mode (also warn and off)
   *
   * @param task      Task
   * @param execution Task execution
   * @return Service data
   * @throws AWEUnauthorizedException The user has not the permission of the target
   */
  public ServiceData reportTaskFinished(Task task, TaskExecution execution) throws AWEUnauthorizedException {
    if (!getBean(PermissionTargetAuthorizer.class).canLaunch(REPORT_TASK_FINISHED_TARGET, TargetKind.MAINTAIN)) {
      log.warn("Report of a remote task refused: the user has not the permission of {}", REPORT_TASK_FINISHED_TARGET);
      throw new AWEUnauthorizedException(getLocale(AWEUnauthorizedException.TITLE_KEY),
        getLocale(AWEUnauthorizedException.MESSAGE_KEY));
    }
    return execute(task, execution);
  }

  public ServiceData execute(Task task, TaskExecution execution) {

    // Execute report
    ReportServiceFactory
      .getInstance(ReportType.valueOf(task.getReportType()))
      .execute(task, execution);

    // Retrieve service data
    return new ServiceData();
  }
}
