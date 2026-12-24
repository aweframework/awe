package com.almis.awe.service;

import com.almis.awe.component.AweDatabaseContextHolder;
import com.almis.awe.component.MaintainTransactionManagerProvider;
import com.almis.awe.config.DatabaseConfigProperties;
import com.almis.awe.config.MaintainConfigProperties;
import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWEUnauthorizedException;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.details.MaintainResultDetails;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.maintain.*;
import com.almis.awe.model.entities.queries.*;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.type.ParameterType;
import com.almis.awe.model.type.RowType;
import com.almis.awe.model.util.data.ListUtil;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.security.authorization.TargetKind;
import com.almis.awe.security.authorization.TargetLaunchAuthorizer;
import com.almis.awe.service.data.builder.SQLMaintainBuilder;
import com.almis.awe.service.data.connector.maintain.MaintainLauncher;
import com.almis.awe.service.data.connector.query.QueryLauncher;
import com.almis.awe.service.observation.ExecutionObserver;
import com.querydsl.sql.Configuration;
import com.querydsl.sql.SQLQueryFactory;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.function.Supplier;

/**
 * Provides methods to insert/update/delete application data
 *
 * @author Pablo GARCIA
 */
@Slf4j
public class MaintainService extends ServiceConfig {

  // Observer of the executions (metrics, traces...). Optional: without one the execution just runs
  private ExecutionObserver executionObserver = ExecutionObserver.NONE;

  /**
   * Set the observer of the executions
   *
   * @param executionObserver Execution observer (optional, defined by the application when it needs one)
   */
  @Autowired(required = false)
  public void setExecutionObserver(ExecutionObserver executionObserver) {
    this.executionObserver = executionObserver == null ? ExecutionObserver.NONE : executionObserver;
  }

  // Cache manager used to evict the query cache once the data is committed. Optional: without one nothing is evicted here
  private CacheManager cacheManager;

  /**
   * Set the cache manager
   *
   * @param cacheManager Cache manager (optional, defined when the application enables caching)
   */
  @Autowired(required = false)
  public void setCacheManager(CacheManager cacheManager) {
    this.cacheManager = cacheManager;
  }

  // Maintain transaction boundaries. Optional: without them each maintain commits its own connection
  private MaintainConfigProperties maintainConfigProperties;
  private MaintainTransactionManagerProvider maintainTransactionManagerProvider;

  /**
   * Set the maintain configuration properties
   *
   * @param maintainConfigProperties Maintain configuration properties
   */
  @Autowired(required = false)
  public void setMaintainConfigProperties(MaintainConfigProperties maintainConfigProperties) {
    this.maintainConfigProperties = maintainConfigProperties;
  }

  /**
   * Set the provider of the transaction managers used to delimit each maintain
   *
   * @param maintainTransactionManagerProvider Maintain transaction manager provider (defined with the database configuration)
   */
  @Autowired(required = false)
  public void setMaintainTransactionManagerProvider(MaintainTransactionManagerProvider maintainTransactionManagerProvider) {
    this.maintainTransactionManagerProvider = maintainTransactionManagerProvider;
  }

  // Connection of the maintain step running in this thread, offered to the maintains nested in it
  private final ThreadLocal<DatabaseConnection> stepConnection = new ThreadLocal<>();

  // Constants
  private static final String QUERY_DATA_CACHE = "queryData";
  private static final String ERROR_TITLE_LAUNCHING_MAINTAIN = "ERROR_TITLE_LAUNCHING_MAINTAIN";
  private static final String ERROR_MESSAGE_MAINTAIN_NOT_FOUND = "ERROR_MESSAGE_MAINTAIN_NOT_FOUND";
  private static final String ERROR_MESSAGE_DURING_MAINTAIN = "ERROR_MESSAGE_DURING_MAINTAIN";
  /**
   * @deprecated A refusal answers {@link AWEUnauthorizedException#MESSAGE_KEY}, which does not show the target name
   */
  @Deprecated(since = "5.0.0")
  public static final String ERROR_MESSAGE_LAUNCHING_UNAUTHORIZED_MAINTAIN = "ERROR_MESSAGE_LAUNCHING_UNAUTHORIZED_MAINTAIN";

  // Autowired services
  private final MaintainLauncher maintainLauncher;
  private final QueryUtil queryUtil;
  private final DatabaseConfigProperties databaseConfigProperties;
  private final TargetLaunchAuthorizer targetLaunchAuthorizer;

  /**
   * Autowired constructor
   *
   * @param maintainLauncher         Maintain launcher
   * @param queryUtil                Query utilities
   * @param databaseConfigProperties Database  configuration properties
   * @param targetLaunchAuthorizer   Authorizer of the maintain targets launched by a client
   */
  public MaintainService(MaintainLauncher maintainLauncher, QueryUtil queryUtil,
                         DatabaseConfigProperties databaseConfigProperties,
                         TargetLaunchAuthorizer targetLaunchAuthorizer) {
    this.maintainLauncher = maintainLauncher;
    this.queryUtil = queryUtil;
    this.databaseConfigProperties = databaseConfigProperties;
    this.targetLaunchAuthorizer = Objects.requireNonNull(targetLaunchAuthorizer,
      "targetLaunchAuthorizer is required: pass the TargetLaunchAuthorizerChain bean");
  }

  /**
   * Launch maintain action (from services)
   *
   * @return Service data
   * @throws AWException AWE exception
   */
  public ServiceData launchMaintainAction() throws AWException {
    return launchMaintain(getRequest().getTargetAction());
  }

  /**
   * Retrieve maintain list
   *
   * @param search Search text
   * @return Maintain list
   */
  public ServiceData getMaintainList(String search) {
    DataList result = new DataList();
    Map<String, Target> maintainMap = getElements().getMaintainMap();

    // For each retrieved maintain, filter by suggest
    for (Map.Entry<String, Target> entry : maintainMap.entrySet()) {
      if (entry.getKey().toUpperCase().contains(search.toUpperCase())) {
        Map<String, CellData> row = new HashMap<>();
        row.put("Ide", new CellData(entry.getKey()));
        result.addRow(row);
      }
    }

    // Retrieve datalist
    return new ServiceData().setDataList(result);
  }

  /**
   * Launches a maintain
   *
   * @param maintainId Maintain identifier
   * @return Service output
   * @throws AWException Error launching maintain
   */
  public ServiceData launchMaintain(String maintainId) throws AWException {
    return launchMaintain(maintainId, queryUtil.getParameters());
  }

  /**
   * Launches a maintain with an alias
   *
   * @param maintainId Maintain identifier
   * @param alias      Connection alias
   * @return Service output
   * @throws AWException Error launching maintain
   */
  public ServiceData launchMaintain(String maintainId, String alias) throws AWException {
    return launchMaintain(maintainId, queryUtil.getParameters(alias, "1", "0"));
  }

    /**
     * Launches one maintain with parameters
     *
     * @param maintainId Maintain identifier
     * @param parameters Launch parameters
     * @return Service output
     * @throws AWException Error launching maintain
     */
    public ServiceData launchMaintain(String maintainId, ObjectNode parameters) throws AWException {
    Target maintainTarget = prepareMaintain(maintainId, true);
    return launchMaintain(maintainTarget, parameters, getDatabaseConnection(parameters), false);
    }

    /**
     * Launches one maintain with a connection
     *
     * @param maintainId          Maintain identifier
     * @param databaseConnection  Database connection
     * @param keepAliveConnection Keep alive connection (for treatments)
     * @return Service output
     * @throws AWException Error launching maintain
     */
    public ServiceData launchMaintain(String maintainId, DatabaseConnection databaseConnection, boolean keepAliveConnection) throws AWException {
    Target maintainTarget = prepareMaintain(maintainId, true);
    return launchMaintain(maintainTarget, queryUtil.getParameters(), databaseConnection, keepAliveConnection);
    }

    /**
     * Launches one maintain with a connection
     *
     * @param maintainId          Maintain identifier
     * @param databaseConnection  Database connection
     * @param keepAliveConnection Keep alive connection (for treatments)
     * @return Service output
     * @throws AWException Error launching maintain
     */
    public ServiceData launchMaintain(String maintainId, ObjectNode parameters, DatabaseConnection databaseConnection, boolean keepAliveConnection) throws AWException {
    Target maintainTarget = prepareMaintain(maintainId, true);

    // Check if database connection is defined
    if (databaseConnection == null || databaseConnection.getConnection() == null) {
      throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale("ERROR_MESSAGE_INVALID_CONNECTION", maintainId));
    }

    return launchMaintain(maintainTarget, parameters, databaseConnection, keepAliveConnection);
    }

  /**
   * Launches a maintain
   *
   * @param maintainId Maintain identifier
   * @return Service output
   * @throws AWException Error launching maintain
   */
  public ServiceData launchPrivateMaintain(String maintainId) throws AWException {
    return launchPrivateMaintain(maintainId, queryUtil.getParameters());
  }

  /**
   * Launches a maintain with an alias
   *
   * @param maintainId Maintain identifier
   * @param alias      Connection alias
   * @return Service output
   * @throws AWException Error launching maintain
   */
  public ServiceData launchPrivateMaintain(String maintainId, String alias) throws AWException {
    return launchPrivateMaintain(maintainId, queryUtil.getParameters(alias, "1", "0"));
  }

    /**
     * Launches one maintain with parameters
     *
     * @param maintainId Maintain identifier
     * @param parameters Launch parameters
     * @return Service output
     * @throws AWException Error launching maintain
     */
    public ServiceData launchPrivateMaintain(String maintainId, ObjectNode parameters) throws AWException {
    Target maintainTarget = prepareMaintain(maintainId, false);
    return launchMaintain(maintainTarget, parameters, getDatabaseConnection(parameters), false);
    }

    /**
     * Launches one maintain with a connection without checking session
     *
     * @param maintainId          Maintain identifier
     * @param databaseConnection  Database connection
     * @param keepAliveConnection Keep alive connection (for treatments)
     * @return Service output
     * @throws AWException Error launching maintain
     */
    public ServiceData launchPrivateMaintain(String maintainId, DatabaseConnection databaseConnection, boolean keepAliveConnection) throws AWException {
    Target maintainTarget = prepareMaintain(maintainId, false);
    return launchMaintain(maintainTarget, queryUtil.getParameters(), databaseConnection, keepAliveConnection);
    }

    /**
     * Launches one maintain with a connection without checking session
     *
     * @param maintainId          Maintain identifier
     * @param parameters          Parameters
     * @param databaseConnection  Database connection
     * @param keepAliveConnection Keep alive connection (for treatments)
     * @return Service output
     * @throws AWException Error launching maintain
     */
    public ServiceData launchPrivateMaintain(String maintainId, ObjectNode parameters, DatabaseConnection databaseConnection, boolean keepAliveConnection) throws AWException {
    Target maintainTarget = prepareMaintain(maintainId, false);

    // Check if the database connection is defined
    if (databaseConnection == null || databaseConnection.getConnection() == null) {
      throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale("ERROR_MESSAGE_INVALID_CONNECTION", maintainId));
    }

    return launchMaintain(maintainTarget, parameters, databaseConnection, keepAliveConnection);
    }

  /**
   * Launches a maintain without checking session as part of the maintain that is running in this thread: always on the
   * connection of the outer maintain, which commits or rolls back both, also when the maintain transactions are
   * disabled. For the Java services (serve) whose maintains depend on the rows the outer maintain has not committed
   * yet. Without an outer maintain it is the same as {@link #launchPrivateMaintain(String, ObjectNode)}
   *
   * @param maintainId Maintain identifier
   * @param parameters Launch parameters
   * @return Service output
   * @throws AWException Error launching maintain
   */
  public ServiceData launchNestedMaintain(String maintainId, ObjectNode parameters) throws AWException {
    DatabaseConnection outer = stepConnection.get();
    if (outer == null || !outer.hasConnection()) {
      return launchPrivateMaintain(maintainId, parameters);
    }
    // In a maintain transaction it joins that transaction, so its failures and ERROR results roll it back
    DatabaseConnection joined = new DatabaseConnection(outer.getConnectionType(), outer.getDataSource(), outer.getDatabaseAlias());
    if (isTransactional(joined, false) && DataSourceUtils.isConnectionTransactional(outer.getConnection(), outer.getDataSource())) {
      return launchMaintain(prepareMaintain(maintainId, false), parameters, joined, false);
    }
    return launchPrivateMaintain(maintainId, parameters, outer, true);
  }

  /**
   * Retrieve database connection from alias checking nulls
   *
   * @param alias Alias
   * @return Database connection
   * @throws AWException Error retrieving database connection
   */
  private DatabaseConnection getSafeDatabaseConnection(String alias) throws AWException {
    return alias == null || !databaseConfigProperties.isMultidatabaseEnable() ? getSessionDatabaseConnection() : getDatabaseConnection(alias);
  }

  /**
   * Retrieve database connection from parameters
   *
   * @param parameters Parameters
   * @return Database connection
   * @throws AWException Error retrieving database connection
   */
  public DatabaseConnection getDatabaseConnection(ObjectNode parameters) throws AWException {
    JsonNode database = queryUtil.getRequestParameter(databaseConfigProperties.getParameterName(), parameters);
    return getSafeDatabaseConnection(Optional.ofNullable(database).orElse(JsonNodeFactory.instance.nullNode()).stringValue());
  }

  /**
   * Retrieve database connection
   *
   * @return Database connection
   * @throws AWException Error retrieving database connection
   */
  public DatabaseConnection getDatabaseConnection() throws AWException {
    return getDatabaseConnection(queryUtil.getParameters());
  }

  /**
   * Get database connection
   *
   * @param alias Alias
   * @return Database connection
   * @throws AWException AWE exception
   */
  public DatabaseConnection getDatabaseConnection(String alias) throws AWException {
    return getBean(AweDatabaseContextHolder.class).getDatabaseConnection(alias);
  }

  /**
   * Get database connection
   *
   * @param dataSource Datasource
   * @return Database connection
   * @throws AWException AWE exception
   */
  public DatabaseConnection getDatabaseConnection(DataSource dataSource) throws AWException {
    return getBean(AweDatabaseContextHolder.class).getDatabaseConnection(dataSource);
  }

  /**
   * Get current database connection
   *
   * @return Database connection
   * @throws AWException AWE exception
   */
  private DatabaseConnection getSessionDatabaseConnection() throws AWException {
    return getDatabaseConnection(getSessionDataSource());
  }

  /**
   * Get datasource
   *
   * @return Datasource
   */
  private DataSource getSessionDataSource() {
    return getBean(DataSource.class);
  }

  /**
   * Launches a maintain
   *
   * @param maintainTarget      Maintain target
   * @param databaseConnection  Database connection
   * @param keepAliveConnection Keep alive connection (for treatments)
   * @return Service output
   * @throws AWException Error launching maintain
   */
  public ServiceData launchMaintain(Target maintainTarget, ObjectNode parameters, DatabaseConnection databaseConnection, boolean keepAliveConnection) throws AWException {
    return executionObserver.observe(ExecutionObserver.ExecutionType.MAINTAIN, maintainTarget.getName(), Map.of(),
      () -> launchObservedMaintain(maintainTarget, parameters, databaseConnection, keepAliveConnection), data -> data == null ? null : data.getType());
  }

  /**
   * Launches a maintain once it is being observed
   *
   * @param maintainTarget      Maintain target
   * @param parameters          Parameters
   * @param databaseConnection  Database connection
   * @param keepAliveConnection Keep alive connection (for treatments)
   * @return Service output
   * @throws AWException Error launching maintain
   */
  private ServiceData launchObservedMaintain(Target maintainTarget, ObjectNode parameters, DatabaseConnection databaseConnection, boolean keepAliveConnection) throws AWException {
    if (isTransactional(databaseConnection, keepAliveConnection)) {
      return launchTransactionalMaintain(maintainTarget, parameters, databaseConnection);
    }

    String statementList = "";
    boolean manageConnection = !keepAliveConnection;

    try {
      // Remove autocommit
      if (databaseConnection != null && databaseConnection.getConnection() != null) {
        databaseConnection.getConnection().setAutoCommit(false);
        MDC.put(AweConstants.SESSION_DATABASE, databaseConnection.getDatabaseAlias());
      } else {
        // If the connection is null, avoid connection management
        manageConnection = false;
      }

      // Manage maintain queries
      return manageMaintainQueries(maintainTarget, parameters, getMaintainQueryList(maintainTarget, new HashSet<>()), databaseConnection,
        manageConnection, manageConnection, () -> {});
    } catch (AWException exc) {
      doRollback(databaseConnection, statementList, manageConnection);
      throw exc;
    } catch (Exception exc) {
      doRollback(databaseConnection, statementList, manageConnection);
      throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale(ERROR_MESSAGE_DURING_MAINTAIN), exc);
    } finally {
      if (manageConnection && databaseConnection.hasConnection()) {
        DataSourceUtils.releaseConnection(databaseConnection.getConnection(), databaseConnection.getDataSource());
      }
    }
  }

  /**
   * Check if the maintain must run inside a transaction of its DataSource. Only when the transaction boundaries are
   * enabled and the maintain owns its connection: when the caller keeps the connection alive or supplies an already
   * opened one, the caller manages it as before.
   *
   * @param databaseConnection  Database connection
   * @param keepAliveConnection Keep alive connection (for treatments)
   * @return Maintain must be transactional
   */
  private boolean isTransactional(DatabaseConnection databaseConnection, boolean keepAliveConnection) {
    return !keepAliveConnection
      && maintainTransactionManagerProvider != null
      && maintainConfigProperties != null && maintainConfigProperties.getTransaction().isEnabled()
      && databaseConnection != null && databaseConnection.getDataSource() != null
      && !databaseConnection.hasConnection();
  }

  /**
   * Launches a maintain inside a transaction of its DataSource (joining the current one if it exists).
   * Any exception or ERROR result rolls the transaction back.
   *
   * @param maintainTarget     Maintain target
   * @param parameters         Parameters
   * @param databaseConnection Database connection (without connection yet)
   * @return Service output
   * @throws AWException Error launching maintain
   */
  private ServiceData launchTransactionalMaintain(Target maintainTarget, ObjectNode parameters, DatabaseConnection databaseConnection) throws AWException {
    TransactionTemplate transactionTemplate = new TransactionTemplate(maintainTransactionManagerProvider.getTransactionManager(databaseConnection.getDataSource()));
    transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
    try {
      return transactionTemplate.execute(status -> launchMaintainInTransaction(maintainTarget, parameters, databaseConnection, status));
    } catch (MaintainFailure failure) {
      throw failure.getFailure();
    } catch (RuntimeException exc) {
      // Transaction failures: begin, commit or a nested maintain that marked the transaction as rollback-only
      throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale(ERROR_MESSAGE_DURING_MAINTAIN), exc);
    } finally {
      // The connection has been returned by the transaction manager: do not keep it
      databaseConnection.setConnection(null);
    }
  }

  /**
   * Launches the maintain queries on the transaction-bound connection
   *
   * @param maintainTarget     Maintain target
   * @param parameters         Parameters
   * @param databaseConnection Database connection
   * @param status             Transaction status
   * @return Service output
   */
  private ServiceData launchMaintainInTransaction(Target maintainTarget, ObjectNode parameters, DatabaseConnection databaseConnection, TransactionStatus status) {
    DataSource dataSource = databaseConnection.getDataSource();
    Connection connection = DataSourceUtils.getConnection(dataSource);
    databaseConnection.setConnection(connection);
    MDC.put(AweConstants.SESSION_DATABASE, databaseConnection.getDatabaseAlias());

    try {
      // The transaction manager commits at the end; <commit/> still commits in the middle
      return manageMaintainQueries(maintainTarget, parameters, getMaintainQueryList(maintainTarget, new HashSet<>()), databaseConnection,
        true, false, status::setRollbackOnly);
    } catch (AWException exc) {
      throw new MaintainFailure(exc);
    } catch (Exception exc) {
      throw new MaintainFailure(new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale(ERROR_MESSAGE_DURING_MAINTAIN), exc));
    } finally {
      DataSourceUtils.releaseConnection(connection, dataSource);
    }
  }

  /**
   * Carries a maintain failure out of the transaction callback, so the transaction is rolled back
   */
  private static final class MaintainFailure extends RuntimeException {
    private final AWException failure;

    MaintainFailure(AWException failure) {
      super(failure.getMessage(), failure, false, false);
      this.failure = failure;
    }

    AWException getFailure() {
      return failure;
    }
  }

  /**
   * Retrieve next sequence value (and increase sequence)
   *
   * @param sequence Sequence identifier
   * @return Sequence value
   * @throws AWException Error retrieving next sequence value
   */
  public Integer getNextSequenceValue(String sequence) throws AWException {
    return getNextSequenceValue(sequence, getDatabaseConnection());
  }

  /**
   * Retrieve next sequence value (and increase sequence)
   *
   * @param sequence      Sequence identifier
   * @param databaseAlias Database alias
   * @return Sequence value
   * @throws AWException Error retrieving next sequence value
   */
  public Integer getNextSequenceValue(String sequence, String databaseAlias) throws AWException {
    return getNextSequenceValue(sequence, getDatabaseConnection(databaseAlias));
  }

  /**
   * Retrieve next sequence value (and increase sequence)
   *
   * @param sequence           Sequence identifier
   * @param databaseConnection Database alias
   * @return Sequence value
   * @throws AWException Error retrieving next sequence value
   */
  public Integer getNextSequenceValue(String sequence, DatabaseConnection databaseConnection) throws AWException {
    try {
      final Connection connection = databaseConnection.getConnection();
      Supplier<Connection> connSupplier = () -> connection;
      Configuration configuration = (Configuration) getBean(databaseConnection.getConfigurationBean());

      // Get maintain builder
      return Integer.valueOf(getBean(SQLMaintainBuilder.class)
        .setFactory(new SQLQueryFactory(configuration, connSupplier))
        .getSequence(sequence));
    } catch (AWException exc) {
      throw exc;
    } catch (Exception exc) {
      throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale(ERROR_MESSAGE_DURING_MAINTAIN), exc);
    } finally {
      // Release connection
      if (databaseConnection != null && databaseConnection.hasConnection()) {
        DataSourceUtils.releaseConnection(databaseConnection.getConnection(), databaseConnection.getDataSource());
      }
    }
  }

  /**
   * Retrieve maintain target from maintain id
   *
   * @param maintainId   Maintain id
   * @param checkAvailable Check available
   * @return Maintain target
   * @throws AWException Error retrieving maintain target
   */
  private Target prepareMaintain(String maintainId, boolean checkAvailable) throws AWException {
    // Variable Definition
    Target maintain;
    try {
      if (getElements().getMaintain(maintainId) != null) {
        // Get maintain
        maintain = getElements().getMaintain(maintainId).copy();
        if (checkAvailable) {
          checkClientLaunch(maintainId, maintain);
        }
      } else {
        throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), getLocale(ERROR_MESSAGE_MAINTAIN_NOT_FOUND, maintainId));
      }
      return maintain;
    } catch (AWException exc) {
      // Launch AWException
      throw exc;
    } catch (Exception exc) {
      throw new AWException(getLocale(ERROR_TITLE_LAUNCHING_MAINTAIN), exc.toString(), exc);
    }
  }

  /**
   * Check that a maintain target can be launched from a client request
   *
   * @param maintainId Maintain id
   * @param maintain   Maintain target
   * @throws AWException The client cannot launch the maintain target
   */
  private void checkClientLaunch(String maintainId, Target maintain) throws AWException {
    // A server-only target can never be launched from a client request, whatever the session or public flag
    if (maintain.isServerOnly()) {
      log.warn("Client launch of server-only maintain [{}] refused{}", maintainId, maintain.isPublic() ? " (public flag ignored)" : "");
      throw unauthorized();
    }

    // If query is private, check security
    if (!maintain.isPublic() && !getSession().isAuthenticated()) {
      log.warn("Client launch of private maintain [{}] refused without an authenticated session", maintainId);
      throw unauthorized();
    }

    // A private target launched by a client goes on only when the authorizers allow it
    if (!maintain.isPublic() && !targetLaunchAuthorizer.authorize(maintainId, TargetKind.MAINTAIN)) {
      throw unauthorized();
    }
  }

  /**
   * Refusal of a client launch: a generic message that never shows the target name
   *
   * @return Refusal
   */
  private AWEUnauthorizedException unauthorized() {
    return new AWEUnauthorizedException(getLocale(AWEUnauthorizedException.TITLE_KEY),
      getLocale(AWEUnauthorizedException.MESSAGE_KEY));
  }

  /**
   * Manage maintain query
   *
   * @param maintainTarget     Target
   * @param queryList          Query list
   * @param databaseConnection Database connection
   * @param commitStep         Commit the connection on {@code <commit/>} steps
   * @param commitAtEnd        Commit the connection after the last step
   * @param onErrorResult      Called when a step returns an ERROR result
   * @return Service data
   * @throws AWException  Error in maintain query
   * @throws SQLException Error with database execution
   */
  private ServiceData manageMaintainQueries(Target maintainTarget, ObjectNode parameters, List<MaintainQuery> queryList, DatabaseConnection databaseConnection,
                                            boolean commitStep, boolean commitAtEnd, Runnable onErrorResult) throws AWException, SQLException {
    ServiceData result = new ServiceData();
    List<MaintainResultDetails> resultDetails = new ArrayList<>();
    StringBuilder messageBuilder = new StringBuilder();
    int operationNumber = 1;
    boolean maintainLaunched = false;

    for (MaintainQuery maintainQuery : queryList) {
      maintainQuery.setOperationId(maintainTarget.getName() + "-" + operationNumber++);
      if (maintainQuery instanceof Commit) {
        // If is a commit, launch it
        if (commitStep) {
          databaseConnection.getConnection().commit();
          evictQueryDataAfterManualCommit(maintainLaunched);
        }
      } else if (maintainQuery instanceof RetrieveData) {
        QueryLauncher queryLauncher = getBean(QueryLauncher.class);
        result = queryLauncher.launchQuery(maintainQuery, parameters);
        queryUtil.addDataListToRequestParameters(result.getDataList(), parameters);
      } else {
        // Else launch maintain or service action
        if (!maintainLaunched) {
          maintainLaunched = true;
          registerQueryDataEvictionAfterCompletion();
        }
        result = launchMaintainStep(maintainQuery, databaseConnection, parameters, result, resultDetails);
      }

      if (result.getType() == AnswerType.ERROR) {
        onErrorResult.run();
      }

      // Generate result message
      generateResultMessage(messageBuilder, result.getMessage(), maintainQuery.getLabel());
    }

    // Commit transaction if connection is not null
    if (commitAtEnd) {
      databaseConnection.getConnection().commit();
      evictQueryDataAfterManualCommit(maintainLaunched);
    }

    // Generate response and return data
    return generateResponse(result, maintainTarget, messageBuilder.toString(), resultDetails);
  }

  /**
   * Launch a maintain or service step and store its result details
   *
   * @param maintainQuery      Step
   * @param databaseConnection Database connection
   * @param parameters         Parameters
   * @param previous           Result before the step, kept when the step returns nothing
   * @param resultDetails      Result details to fill
   * @return Step result, or the previous one when the step returns nothing
   * @throws AWException Error in maintain query
   */
  private ServiceData launchMaintainStep(MaintainQuery maintainQuery, DatabaseConnection databaseConnection, ObjectNode parameters,
                                         ServiceData previous, List<MaintainResultDetails> resultDetails) throws AWException {
    ServiceData resultingServiceData;
    DatabaseConnection outerConnection = stepConnection.get();
    stepConnection.set(databaseConnection);
    try {
      resultingServiceData = maintainLauncher.launchMaintain(maintainQuery, databaseConnection, parameters);
    } finally {
      if (outerConnection == null) {
        stepConnection.remove();
      } else {
        stepConnection.set(outerConnection);
      }
    }
    if (resultingServiceData == null) {
      return previous;
    }
    resultDetails.addAll(resultingServiceData.getResultDetails());
    return resultingServiceData;
  }

  /**
   * Register the eviction of the query cache once the Spring transaction completes. The launcher already evicts it after
   * each step, but before the commit: a cacheable query launched in between would cache the old data again.
   * The manual commits evict on their own, whether or not a synchronization is active.
   * Limitation: when the caller keeps the connection alive and no transaction is active, the caller commits and
   * only the launcher eviction (before the commit) applies.
   */
  private void registerQueryDataEvictionAfterCompletion() {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCompletion(int status) {
          evictQueryData();
        }
      });
    }
  }

  /**
   * Evict the query cache after a manual commit when a maintain step has been launched. It does not depend on any
   * active transaction synchronization (it may belong to an unrelated outer transaction); a second eviction on
   * completion is harmless.
   *
   * @param maintainLaunched A maintain step has been launched
   */
  private void evictQueryDataAfterManualCommit(boolean maintainLaunched) {
    if (maintainLaunched) {
      evictQueryData();
    }
  }

  /**
   * Evict all the entries of the query cache (no-op without cache manager or cache). Best effort: the data is already
   * committed, so a cache provider failure is logged and never propagated.
   */
  private void evictQueryData() {
    if (cacheManager == null) {
      return;
    }
    try {
      Cache queryDataCache = cacheManager.getCache(QUERY_DATA_CACHE);
      if (queryDataCache != null) {
        queryDataCache.clear();
      }
    } catch (RuntimeException exc) {
      log.warn("Query cache '{}' could not be evicted", QUERY_DATA_CACHE, exc);
    }
  }

  /**
   * Retrieve maintain query list
   *
   * @param maintainTarget  Maintain target
   * @param includedTargets Included target list
   * @return Query list
   */
  private List<MaintainQuery> getMaintainQueryList(Target maintainTarget, Set<String> includedTargets) throws AWException {
    List<MaintainQuery> finalQueryList = new ArrayList<>();

    // Get Extra Maintain Query Statements
    for (MaintainQuery maintainQuery : maintainTarget.getQueryList()) {
      if (maintainQuery instanceof Multiple multiple) {
        // Add all individual statements to Query List
        finalQueryList.addAll(extractQueryList(multiple));
      } else if (maintainQuery instanceof IncludeTarget target) {
        // Add current target before including a new one (to avoid cyclic dependencies)
        includedTargets.add(maintainTarget.getName());
        String targetToInclude = target.getName();
        if (!includedTargets.contains(targetToInclude)) {
          finalQueryList.addAll(getMaintainQueryList(prepareMaintain(targetToInclude, false), includedTargets));
        }
      } else {
        // Launch maintain or service action
        finalQueryList.add(maintainQuery);
      }
    }

    return finalQueryList;
  }

  /**
   * Generate result message
   *
   * @param messageBuilder Message builder
   * @param message        Message
   * @param label          Maintain query label
   */
  private void generateResultMessage(StringBuilder messageBuilder, String message, String label) {
    // Define new line string
    String newLine = messageBuilder.length() == 0 ? "" : "<br/><br/>";

    // Get message result
    if (message != null && !message.trim().isEmpty()) {
      messageBuilder.append(newLine).append(message);
    } else if (label != null && !label.trim().isEmpty()) {
      messageBuilder.append(newLine).append(getLocale(label));
    }
  }

  /**
   * Do maintain rollback
   *
   * @param databaseConnection Database connection
   * @param statementList      Statement list
   * @param manageConnection   Manage connection
   * @throws AWException Error doing rollback
   */
  public void doRollback(DatabaseConnection databaseConnection, String statementList, boolean manageConnection) throws AWException {
    if (manageConnection && databaseConnection != null && databaseConnection.hasConnection()) {
      try {
        databaseConnection.getConnection().rollback();
      } catch (SQLException exc) {
        throw new AWException(getLocale("ERROR_TITLE_DURING_ROLLBACK"), getLocale("ERROR_MESSAGE_DURING_ROLLBACK") + "\n[" + statementList + "]", exc);
      }
    }
  }

  /**
   * Do maintain rollback
   *
   * @param databaseConnection Database connection
   * @param statementList      Statement list
   * @param manageConnection   Manage connection
   * @throws AWException Error doing rollback
   */
  public void doCommit(DatabaseConnection databaseConnection, String statementList, boolean manageConnection) throws AWException {
    if (manageConnection && databaseConnection != null && databaseConnection.hasConnection()) {
      try {
        databaseConnection.getConnection().commit();
      } catch (SQLException exc) {
        doRollback(databaseConnection, statementList, true);
        throw new AWException(getLocale("ERROR_TITLE_DURING_COMMIT"),
          getLocale("ERROR_MESSAGE_DURING_COMMIT") + "\n[" + statementList + "]", exc);
      }
    }
  }

  /**
   * Generate response message
   *
   * @param serviceData    Service data
   * @param maintainTarget Maintain target
   * @param message        Message
   * @param resultDetails  Result details
   * @return Service data filled
   */
  private ServiceData generateResponse(ServiceData serviceData, Target maintainTarget, String message, List<MaintainResultDetails> resultDetails) {

    // Set title if it is not defined
    if (serviceData.getTitle().isEmpty()) {
      if (maintainTarget.getLabel() == null) {
        serviceData.setTitle(getLocale("OK_TITLE_MAINTAIN_OPERATION"));
      } else {
        serviceData.setTitle(getLocale(maintainTarget.getLabel()));
      }
    }

    // Set message if it is not defined
    if (message.isEmpty()) {
      serviceData.setMessage(getLocale("OK_MESSAGE_MAINTAIN_OPERATION"));
    } else {
      serviceData.setMessage(message);
    }

    // Generate result
    addOutputVariables(serviceData, resultDetails);

    return serviceData;
  }

  /**
   * Returns the Query List
   *
   * @param maintain Multiple maintain
   * @return List of a maintain query
	 */
  private List<MaintainQuery> extractQueryList(Multiple maintain) {

    // Variable initialization
    List<MaintainQuery> queryList = new ArrayList<>();

    String typ;
    String rowTypIde = maintain.getGrid() + "-RowTyp";

    ArrayNode rowTypeList = (ArrayNode) getRequest().getParameter(rowTypIde);

    // Generate
    for (int i = 0; i < rowTypeList.size(); i++) {
      // Get Parameters
      typ = rowTypeList.get(i).asString("");
      MaintainQuery query;

      switch (RowType.valueOf(typ)) {
        case UPDATE:
          // Add an update target
          query = new Update();
          addFields(maintain, query, false, true);
          addFilters(maintain, query);
          break;
        case DELETE:
          // Add a delete target
          query = new Delete();
          addFields(maintain, query, false, false);
          addFilters(maintain, query);
          break;
        case INSERT:
          // Add an insert target
          query = new Insert();
          addFields(maintain, query, true, true);
          break;
        default:
          continue;
      }

      // Add generic fields
      addTables(maintain, query);
      addVariables(maintain, query);

      // Add attributes to query
      query.setVariableIndex(i);
      query.setLabel(maintain.getLabel());
      query.setAuditTable(maintain.getAuditTable());

      // Add maintain query to query list
      queryList.add(query);
    }

    return queryList;
  }

  /**
   * Add tables from multiple query to specific maintain query
   *
   * @param origin        Maintain multiple
   * @param maintainQuery Maintain query
   */
  private void addTables(Multiple origin, MaintainQuery maintainQuery) {

    // Table definition
    List<Table> tableList = new ArrayList<>();
    if (origin.getTableList() != null) {
      for (Table table : origin.getTableList()) {
        // Get table and table cloned
        Table clonedTable = table.copy();
        // Add variable to list
        tableList.add(clonedTable);
      }
    }

    // Set field list to query
    maintainQuery.setTableList(tableList);
  }

  /**
   * Add fields from multiple query to specific maintain query
   *
   * @param origin        Multiple maintain
   * @param maintainQuery Maintain query
   * @param addKeys       Add keys
   * @param addNonKeys    Add non keys
   */
  private void addFields(Multiple origin, MaintainQuery maintainQuery, boolean addKeys, boolean addNonKeys) {

    // Field definition
    List<SqlField> fieldList = new ArrayList<>();
    if (origin.getFieldList() != null) {
      for (Field field : origin.getFieldList()) {
        Field clonedField = field.copy();

        // If field is key, and addKeys is false, or field is not key and addNonKeys is false, set audit to true to
        // use the field only for audit (else let it with its own value)
        if ((field.isKey() && !addKeys) || (!field.isKey() && !addNonKeys)) {
          clonedField.setAudit(true);
        }

        // Add field copy to list
        fieldList.add(clonedField);
      }
    }

    // Set field list to query
    maintainQuery.setSqlFieldList(fieldList);
  }

  /**
   * Add filters from multiple query to specific maintain query
   *
   * @param maintainQuery Maintain query
   */
  private void addFilters(Multiple origin, MaintainQuery maintainQuery) {

    // Filter definition
    List<Filter> filterList = new ArrayList<>();
    FilterAnd filterGroup = new FilterAnd();

    // For each key field generate a filter
    if (origin.getFieldList() != null) {
      for (Field field : origin.getFieldList()) {

        // If field is key generate a filter with it
        if (field.isKey()) {
          // Generate a new filter and fill it
          Filter filter = Filter.builder()
            .leftField(field.getId())
            .leftTable(field.getTable())
            .condition("eq")
            .rightVariable(field.getVariable())
            .build();

          // If variable is a string, ignore case it
          Variable variable = origin.getVariableDefinition(field.getVariable());
          filter.setIgnoreCase(isCaseInsensitiveKey(ParameterType.valueOf(variable.getType())));

          // Add new filter to filter list
          filterList.add(filter);
        }
      }
    }

    // Add a filter list to filter group
    filterGroup.setFilterList(filterList);

    // Set the filter group list to query
    maintainQuery.setFilterGroup(filterGroup);
  }

  /**
   * Check if a key filter of a multiple maintain ignores the case of the variable (text variables)
   *
   * @param type Variable type
   * @return true if the filter ignores the case
   */
  static boolean isCaseInsensitiveKey(ParameterType type) {
    return switch (type) {
      case STRING, STRINGB, STRINGL, STRINGR, STRING_HASH_RIPEMD160, STRING_HASH_PASSWORD, STRING_HASH_SHA,
           STRING_HASH_PBKDF_2_W_HMAC_SHA_1, STRING_ENCRYPT -> true;
      default -> false;
    };
  }

  /**
   * Add variables from multiple query to specific maintain query
   *
   * @param origin        Maintain multiple
   * @param maintainQuery Maintain query
   */
  private void addVariables(Multiple origin, MaintainQuery maintainQuery) {
    // Set field list to query
    maintainQuery.setVariableDefinitionList(ListUtil.copyList(origin.getVariableDefinitionList()));
  }

  /**
   * Add output variables
   *
   * @param out Output
   */
  private void addOutputVariables(ServiceData out, List<MaintainResultDetails> resultDetails) {
    out
      .addVariable(AweConstants.ACTION_MESSAGE_TYPE, new CellData(out.getType().toString()))
      .addVariable(AweConstants.ACTION_MESSAGE_TITLE, new CellData(out.getTitle()))
      .addVariable(AweConstants.ACTION_MESSAGE_DESCRIPTION, new CellData(out.getMessage()))
      .addVariable(AweConstants.ACTION_MESSAGE_RESULT_DETAILS, new CellData(resultDetails));
  }
}
