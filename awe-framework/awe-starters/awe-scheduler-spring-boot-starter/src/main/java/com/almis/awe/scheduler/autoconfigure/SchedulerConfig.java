package com.almis.awe.scheduler.autoconfigure;

import com.almis.awe.model.component.PrototypeRequestBeanHolder;
import com.almis.awe.model.tracker.AweConnectionTracker;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.model.util.web.MessageConverterUtil;
import com.almis.awe.scheduler.autoconfigure.config.SchedulerConfigProperties;
import com.almis.awe.scheduler.controller.WebhookController;
import com.almis.awe.scheduler.dao.*;
import com.almis.awe.scheduler.executor.CommandExecutorResolver;
import com.almis.awe.scheduler.executor.CommandStreamLogger;
import com.almis.awe.scheduler.executor.LocalCommandExecutor;
import com.almis.awe.scheduler.executor.SshCommandExecutor;
import com.almis.awe.scheduler.factory.ReportServiceFactory;
import com.almis.awe.scheduler.feign.RemoteScheduler;
import com.almis.awe.scheduler.filechecker.FTPFileChecker;
import com.almis.awe.scheduler.filechecker.FileChecker;
import com.almis.awe.scheduler.filechecker.FileClient;
import com.almis.awe.scheduler.filechecker.FolderFileChecker;
import com.almis.awe.scheduler.filechecker.SftpFileChecker;
import com.almis.awe.scheduler.job.execution.ProgressJob;
import com.almis.awe.scheduler.job.execution.TimeoutJob;
import com.almis.awe.scheduler.job.scheduled.CommandJob;
import com.almis.awe.scheduler.job.scheduled.MaintainJob;
import com.almis.awe.scheduler.listener.SchedulerEventListener;
import com.almis.awe.scheduler.listener.SchedulerJobListener;
import com.almis.awe.scheduler.listener.SchedulerTriggerListener;
import com.almis.awe.scheduler.log.ExecutionLogStore;
import com.almis.awe.scheduler.service.DeferredCancellationNotifier;
import com.almis.awe.scheduler.service.DeferredExecutionWatcher;
import com.almis.awe.scheduler.service.ExecutionService;
import com.almis.awe.scheduler.service.RemoteSchedulerService;
import com.almis.awe.scheduler.service.SchedulerExecutionCompletionService;
import com.almis.awe.scheduler.service.SchedulerService;
import com.almis.awe.scheduler.service.ServerConnectionService;
import com.almis.awe.scheduler.service.TaskService;
import com.almis.awe.scheduler.service.report.*;
import com.almis.awe.scheduler.service.scheduled.CommandJobService;
import com.almis.awe.scheduler.service.scheduled.MaintainJobService;
import com.almis.awe.scheduler.webhook.WebhookHookService;
import com.almis.awe.scheduler.webhook.WebhookInboxRepository;
import com.almis.awe.scheduler.webhook.WebhookProcessor;
import com.almis.awe.scheduler.webhook.WebhookSignatureVerifier;
import com.almis.awe.service.BroadcastService;
import com.almis.awe.service.MaintainService;
import com.almis.awe.service.QueryService;
import org.apache.commons.net.ftp.FTPClient;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

/**
 * Scheduler module configuration
 */
@Configuration
@EnableFeignClients(clients = {RemoteScheduler.class})
@EnableConfigurationProperties({SchedulerConfigProperties.class})
public class SchedulerConfig {

  private final SchedulerConfigProperties schedulerConfigProperties;

  public SchedulerConfig(SchedulerConfigProperties schedulerConfigProperties) {
    this.schedulerConfigProperties = schedulerConfigProperties;
  }

  /**
   * Define Scheduler
   *
   * @return Scheduler
   */
  @Bean
  public Scheduler scheduler(SchedulerFactoryBean factory) {
    return factory.getScheduler();
  }

  /**
   * Define RestTemplate
   *
   * <p>XML converters are stripped so a body sent without an explicit content type is never
   * serialised as XML, whatever the classpath happens to offer (aweframework/awe#742).</p>
   *
   * @return rest template
   */
  @Bean
  @ConditionalOnMissingBean
  public RestTemplate restTemplate() {
    return MessageConverterUtil.withoutXmlConverters(new RestTemplate());
  }

  /**
   * Client of the maintains of the application (remote scheduler): the rest template bean, whichever starter declares
   * it, with its own converters on the AWE mapper and without XML. The application writes enum names (the AWE wire
   * format), while a plain Jackson 3 rest template reads enums through {@code toString()}. The bean is not changed
   *
   * @param restTemplate Rest template bean (its request factory, error handler and URI handler are kept)
   * @param mapper       AWE JSON mapper
   * @return client of the maintains of the application
   */
  static RestTemplate maintainClient(RestTemplate restTemplate, ObjectMapper mapper) {
    RestTemplate client = new RestTemplate(restTemplate.getRequestFactory());
    client.setErrorHandler(restTemplate.getErrorHandler());
    client.setUriTemplateHandler(restTemplate.getUriTemplateHandler());
    return MessageConverterUtil.withJsonMapper(MessageConverterUtil.withoutXmlConverters(client), mapper);
  }

  /**
   * Define Runtime
   *
   * @return Runtime
   */
  @Bean
  public Runtime runtime() {
    return Runtime.getRuntime();
  }

  /**
   * Define FTP Client
   *
   * @return FTP Client
   */
  @Bean
  @Scope("prototype")
  public FTPClient ftpClient() {
    return new FTPClient(); // NOSONAR java:S5332 FTP is a server type that the administrator chooses
  }

  /**
   * Define FileClient
   *
   * @return FileClient
   */
  @Bean
  @Scope("prototype")
  public FileClient fileClient() {
    return new FileClient();
  }

  /**
   * Define Scheduler service
   *
   * @return Scheduler service
   */
  @Bean
  public SchedulerService schedulerService(TaskDAO taskDAO, SchedulerDAO schedulerDAO, CalendarDAO calendarDAO,
                                           SchedulerExecutionCompletionService completionService) {
    return new SchedulerService(taskDAO, schedulerDAO, calendarDAO, completionService,
      schedulerConfigProperties.isRemoteEnabled(), schedulerConfigProperties.isSchedulerInstance());
  }

  /**
   * Define the service that completes the deferred executions
   *
   * @return Completion service
   */
  // The two execution log stores are alternatives of awe.scheduler.execution-log-store: only one bean exists
  @SuppressWarnings("java:S9352")
  @Bean
  public SchedulerExecutionCompletionService schedulerExecutionCompletionService(
    TaskDAO taskDAO, ExecutionService executionService, ExecutionLogStore executionLogStore,
    ApplicationEventPublisher eventPublisher, DeferredCancellationNotifier cancellationNotifier) {
    return new SchedulerExecutionCompletionService(taskDAO, executionService, executionLogStore, eventPublisher,
      cancellationNotifier, schedulerConfigProperties.getDeferred().getDefaultTimeout());
  }

  /**
   * Define the notice to the external system of a cancelled deferred execution
   *
   * @return Cancellation notifier
   */
  @Bean
  public DeferredCancellationNotifier deferredCancellationNotifier(TaskDAO taskDAO,
                                                                   MaintainJobService maintainJobService) {
    return new DeferredCancellationNotifier(taskDAO, maintainJobService);
  }

  /**
   * Define the persistence of the webhook hooks and of their inbox
   *
   * @return Webhook inbox repository
   */
  @Bean
  public WebhookInboxRepository webhookInboxRepository(QueryService queryService, MaintainService maintainService,
                                                       QueryUtil queryUtil) {
    return new WebhookInboxRepository(queryService, maintainService, queryUtil);
  }

  /**
   * Define the services of the hook that the task form defines
   *
   * @return Webhook hook service
   */
  @Bean
  public WebhookHookService webhookHookService(WebhookInboxRepository repository) {
    return new WebhookHookService(repository);
  }

  /**
   * Define the verification of the signature of the webhooks
   *
   * @return Webhook signature verifier
   */
  @Bean
  public WebhookSignatureVerifier webhookSignatureVerifier() {
    return new WebhookSignatureVerifier(Clock.systemUTC(), schedulerConfigProperties.getWebhooks().getTolerance());
  }

  /**
   * Define the endpoint that receives the webhooks that launch tasks
   *
   * @return Webhook controller
   */
  @Bean
  public WebhookController webhookController(WebhookInboxRepository repository, WebhookSignatureVerifier verifier,
                                             Environment environment, ApplicationEventPublisher eventPublisher) {
    return new WebhookController(repository, verifier, environment, eventPublisher,
      schedulerConfigProperties.getWebhooks().getMaxBodySize().toBytes());
  }

  /**
   * Define the processor that launches the tasks of the webhooks of the inbox. A node that only talks to a remote
   * scheduler instance does not launch anything: the scheduler instance processes the shared inbox.
   *
   * @return Webhook processor
   */
  @Bean(initMethod = "start", destroyMethod = "stop")
  public WebhookProcessor webhookProcessor(WebhookInboxRepository repository, TaskDAO taskDAO, Scheduler scheduler) {
    boolean launches = !schedulerConfigProperties.isRemoteEnabled() || schedulerConfigProperties.isSchedulerInstance();
    return new WebhookProcessor(repository, taskDAO, schedulerConfigProperties.getWebhooks().getProcessInterval(),
      schedulerConfigProperties.getWebhooks().getInboxRetention(), () -> launches && isRunning(scheduler),
      Clock.systemUTC());
  }

  private static boolean isRunning(Scheduler scheduler) {
    try {
      return scheduler.isStarted() && !scheduler.isInStandbyMode() && !scheduler.isShutdown();
    } catch (SchedulerException exc) {
      return false;
    }
  }

  /**
   * Define the periodic check that interrupts the deferred executions past their due date
   *
   * @return Deferred execution watcher
   */
  @Bean(initMethod = "start", destroyMethod = "stop")
  public DeferredExecutionWatcher deferredExecutionWatcher(TaskDAO taskDAO,
                                                           SchedulerExecutionCompletionService completionService) {
    return new DeferredExecutionWatcher(taskDAO, completionService,
      schedulerConfigProperties.getDeferred().getTimeoutCheckInterval());
  }

  /**
   * Define Scheduler service
   *
   * @return Scheduler service
   */
  @Bean
  public RemoteSchedulerService remoteSchedulerService(SchedulerService schedulerService, RemoteScheduler remoteScheduler,
                                                       ObjectMapper objectMapper) {
    return new RemoteSchedulerService(schedulerService, remoteScheduler, objectMapper,
      schedulerConfigProperties.isRemoteEnabled());
  }

  /**
   * Define Task service
   *
   * @return Task service
   */
  @Bean
  public TaskService taskService(QueryService queryService, QueryUtil queryUtil, TaskDAO taskDAO) {
    return new TaskService(queryService, queryUtil, taskDAO);
  }

  /**
   * Define Scheduler service
   *
   * @return Scheduler service
   */
  @Bean
  public ExecutionService timeoutService(Scheduler scheduler) {
    return new ExecutionService(scheduler);
  }

  /*
   * JOB SERVICES
   */

  /**
   * Define Maintain job service
   *
   * @return Scheduler service
   */
  @Bean
  public MaintainJobService maintainJobService(ExecutionService executionService, MaintainService maintainService,
                                               QueryUtil queryUtil, TaskDAO taskDAO, ApplicationEventPublisher eventPublisher,
                                               ObjectMapper mapper, ExecutionLogStore executionLogStore, RestTemplate restTemplate) {
    MaintainJobService service = new MaintainJobService(executionService, maintainService, queryUtil, taskDAO,
      eventPublisher, mapper,
      executionLogStore,
      schedulerConfigProperties.getTaskTimeout(),
      schedulerConfigProperties.isSchedulerInstance(),
      schedulerConfigProperties.getRemoteCallbackUrl(),
      schedulerConfigProperties.isRemoteCallbackSecureEnabled(),
      schedulerConfigProperties.getRemoteCallbackUser(),
      schedulerConfigProperties.getRemoteCallbackPassword(),
      maintainClient(restTemplate, mapper));
    service.setDeferredDefaultTimeout(schedulerConfigProperties.getDeferred().getDefaultTimeout());
    return service;
  }

  /**
   * Define Command job service
   *
   * @return Scheduler service
   */
  @Bean
  public CommandJobService commandJobService(ExecutionService executionService, MaintainService maintainService, QueryUtil queryUtil, TaskDAO taskDAO, ApplicationEventPublisher eventPublisher, CommandDAO commandDAO, ExecutionLogStore executionLogStore) {
    return new CommandJobService(executionService, maintainService, queryUtil, taskDAO, eventPublisher, commandDAO, executionLogStore, schedulerConfigProperties.getTaskTimeout());
  }

  /**
   * Scheduler report service
   *
   * @return Scheduler report service
   */
  @Bean
  public SchedulerReportService schedulerReportService() {
    return new SchedulerReportService();
  }

  /**
   * Report job service
   *
   * @param schedulerReportService Scheduler report service
   * @param mapper                 AWE JSON mapper, used to read the answer of the application
   * @return Report job service
   */
  @Bean
  public ReportJobService reportJobService(SchedulerReportService schedulerReportService, ObjectMapper mapper) {
    return new ReportJobService(schedulerReportService,
      schedulerConfigProperties.isSchedulerInstance(),
      schedulerConfigProperties.getRemoteCallbackUrl(),
      schedulerConfigProperties.isRemoteCallbackSecureEnabled(),
      schedulerConfigProperties.getRemoteCallbackUser(),
      schedulerConfigProperties.getRemoteCallbackPassword(),
      mapper);
  }

  /*
   * JOB TYPES
   */

  /**
   * Define progress job
   *
   * @return Scheduler job
   */
  @Bean
  @Scope("prototype")
  public ProgressJob progressJob(ApplicationEventPublisher eventPublisher) {
    return new ProgressJob(eventPublisher);
  }

  /**
   * Define timeout job
   *
   * @return Scheduler job
   */
  @Bean
  @Scope("prototype")
  public TimeoutJob timeoutJob() {
    return new TimeoutJob();
  }

  /**
   * Define Maintain job
   *
   * @return Scheduler job
   */
  @Bean
  @Scope("prototype")
  public MaintainJob maintainJob(MaintainJobService jobService) {
    return new MaintainJob(jobService);
  }

  /**
   * Define Command job
   *
   * @return Scheduler job
   */
  @Bean
  @Scope("prototype")
  public CommandJob commandJob(CommandJobService jobService) {
    return new CommandJob(jobService);
  }

  /**
   * Define maintain report service
   *
   * @return Maintain report service
   */
  @Bean
  public SchedulerMaintainReportService maintainReportService(QueryUtil queryUtil, MaintainService maintainService) {
    return new SchedulerMaintainReportService(queryUtil, maintainService);
  }
  /**
   * Define none report service
   *
   * @return None report service
   */
  @Bean
  public SchedulerNoneReport schedulerNoneReportService() {
    return new SchedulerNoneReport();
  }

  /**
   * Define email report job
   *
   * @return Email report service
   */
  @Bean
  public SchedulerEmailReportService emailReportService(QueryUtil queryUtil, MaintainService maintainService,
                                                        QueryService queryService, ObjectMapper mapper) {
    return new SchedulerEmailReportService(queryUtil, maintainService, queryService, mapper);
  }

  /**
   * Define broadcast report service
   *
   * @return Broadcast report service
   */
  @Bean
  public SchedulerBroadcastReportService broadcastReportService(BroadcastService broadcastService) {
    return new SchedulerBroadcastReportService(broadcastService);
  }

  /**
   * Report service factory
   *
   * @param schedulerReportServiceList Scheduler report service list
   * @return Report service factory bean
   */
  @Bean
  public ReportServiceFactory reportServiceFactory(List<ISchedulerReportService> schedulerReportServiceList) {
    return new ReportServiceFactory(schedulerReportServiceList);
  }

  /*
   * DAO
   */

  /**
   * Database Data Object Access
   *
   * @return Database DAO
   */
  @Bean
  public DatabaseDAO databaseDAO(QueryService queryService) {
    return new DatabaseDAO(queryService);
  }

  /**
   * Calendar Data Object Access
   *
   * @return Calendar DAO
   */
  @Bean
  public CalendarDAO calendarDAO(Scheduler scheduler, QueryService queryService, QueryUtil queryUtil, ObjectMapper mapper) {
    return new CalendarDAO(scheduler, queryService, queryUtil, mapper);
  }

  /**
   * Scheduler Data Object Access
   *
   * @return Scheduler DAO
   */
  @Bean
  public SchedulerDAO schedulerDAO(Scheduler scheduler, CalendarDAO calendarDAO, TaskService taskService,
                                   SchedulerTriggerListener triggerListener, SchedulerJobListener jobListener) {
    return new SchedulerDAO(scheduler, schedulerConfigProperties.isTasksLoadOnStart(), calendarDAO, taskService, triggerListener, jobListener);
  }

  /**
   * Task Data Object Access
   *
   * @return Task DAO
   */
  @Bean
  public TaskDAO taskDAO(Scheduler scheduler, QueryService queryService, MaintainService maintainService,
                         QueryUtil queryUtil, CalendarDAO calendarDAO, ServerDAO serverDAO, FileChecker fileChecker,
                         ExecutionLogStore executionLogStore) {
    return new TaskDAO(scheduler, schedulerConfigProperties.getStoredExecutions(), queryService, maintainService, queryUtil, calendarDAO, serverDAO, fileChecker, executionLogStore);
  }

  /**
   * File Data Object Access
   *
   * @return File DAO
   */
  @Bean
  public FileDAO fileDAO(MaintainService maintainService, QueryUtil queryUtil) {
    return new FileDAO(maintainService, queryUtil);
  }

  /**
   * Server Data Object Access
   *
   * @return File DAO
   */
  @Bean
  public ServerDAO serverDAO(QueryService queryService, QueryUtil queryUtil) {
    return new ServerDAO(queryService, queryUtil);
  }

  /**
   * Command DAO
   *
   * @return Command DAO
   */
  @Bean
  public CommandDAO commandDAO(CommandExecutorResolver commandExecutorResolver) {
    return new CommandDAO(commandExecutorResolver);
  }

  /**
   * Server connection test service backing the test-connection button on the
   * new/update server screens. Reuses the SSH host-key policy and known_hosts
   * file configured for SSH command tasks and SFTP triggers, so trust decisions
   * are consistent across all of them, while running under its own shorter
   * interactive timeout
   *
   * @return Server connection service
   */
  @Bean
  public ServerConnectionService serverConnectionService(ServerDAO serverDAO, FTPClient ftpClient) {
    return new ServerConnectionService(serverDAO, ftpClient,
      schedulerConfigProperties.getSshHostKeyPolicy(),
      Path.of(schedulerConfigProperties.getSshKnownHostsPath()),
      schedulerConfigProperties.getConnectionTestTimeout());
  }

  /*
   * COMMAND EXECUTORS
   */

  /**
   * Command output/error stream logger, shared by local and SSH executors
   * so both emit output in the exact same format.
   *
   * @return Command stream logger
   */
  @Bean
  public CommandStreamLogger commandStreamLogger() {
    return new CommandStreamLogger();
  }

  /**
   * Local command executor (JVM process API)
   *
   * @return Local command executor
   */
  @Bean
  public LocalCommandExecutor localCommandExecutor(Runtime runtime, CommandStreamLogger commandStreamLogger) {
    return new LocalCommandExecutor(runtime, commandStreamLogger);
  }

  /**
   * SSH command executor (Apache MINA SSHD)
   *
   * @return Ssh command executor
   */
  @Bean
  public SshCommandExecutor sshCommandExecutor(CommandStreamLogger commandStreamLogger, ServerDAO serverDAO) {
    return new SshCommandExecutor(commandStreamLogger, serverDAO,
      schedulerConfigProperties.getSshHostKeyPolicy(),
      Path.of(schedulerConfigProperties.getSshKnownHostsPath()),
      schedulerConfigProperties.getSshConnectTimeout());
  }

  /**
   * Command executor resolver: chooses the local or SSH executor per task
   *
   * @return Command executor resolver
   */
  @Bean
  public CommandExecutorResolver commandExecutorResolver(LocalCommandExecutor localCommandExecutor,
                                                         SshCommandExecutor sshCommandExecutor, ServerDAO serverDAO) {
    return new CommandExecutorResolver(localCommandExecutor, sshCommandExecutor, serverDAO);
  }

  /*
   * Checkers
   */

  /**
   * Define file checker
   *
   * @return File checker
   */
  @Bean
  public FileChecker fileChecker(FTPFileChecker ftpFileChecker, FolderFileChecker folderFileChecker,
                                 SftpFileChecker sftpFileChecker) {
    return new FileChecker(ftpFileChecker, folderFileChecker, sftpFileChecker);
  }

  /**
   * Define sftp file checker. Reuses the SSH host-key policy, known_hosts file and connect
   * timeout configured for SSH command tasks, so trust decisions are consistent across both
   *
   * @return SFTP File checker
   */
  @Bean
  public SftpFileChecker sftpFileChecker(FileDAO fileDAO) {
    return new SftpFileChecker(fileDAO,
      schedulerConfigProperties.getSshHostKeyPolicy(),
      Path.of(schedulerConfigProperties.getSshKnownHostsPath()),
      schedulerConfigProperties.getSshConnectTimeout());
  }

  /**
   * Define ftp file checker
   *
   * @return FTP File checker
   */
  @Bean
  public FTPFileChecker ftpFileChecker(FileDAO fileDAO, FTPClient ftpClient) {
    return new FTPFileChecker(fileDAO, ftpClient);
  }

  /**
   * Define folder file checker
   *
   * @return Folder File checker
   */
  @Bean
  public FolderFileChecker folderFileChecker(FileDAO fileDAO, FileClient fileClient) {
    return new FolderFileChecker(fileDAO, fileClient);
  }

  /*********************************************************************************************************************
   LISTENERS
   ********************************************************************************************************************/
  @Bean
  public SchedulerTriggerListener schedulerTriggerListener(TaskDAO taskDAO) {
    return new SchedulerTriggerListener(taskDAO);
  }

  @Bean
  public SchedulerJobListener schedulerJobListener(ApplicationEventPublisher eventPublisher,
                                                    PrototypeRequestBeanHolder prototypeRequestBeanHolder) {
    return new SchedulerJobListener(eventPublisher, prototypeRequestBeanHolder);
  }

  @Bean
  public SchedulerEventListener schedulerEventListener(BroadcastService broadcastService, AweConnectionTracker connectionTracker,
                                                       TaskDAO taskDAO) {
    return new SchedulerEventListener(broadcastService, connectionTracker, taskDAO);
  }
}
