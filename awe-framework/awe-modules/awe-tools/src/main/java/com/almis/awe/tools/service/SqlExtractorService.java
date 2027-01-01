package com.almis.awe.tools.service;

import com.almis.awe.builder.client.MessageActionBuilder;
import com.almis.awe.builder.client.grid.ReplaceColumnsActionBuilder;
import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.screen.component.grid.Column;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.util.data.StringUtil;
import com.almis.awe.model.util.file.FileUtil;
import com.almis.awe.service.data.builder.DataListBuilder;
import com.almis.awe.tools.type.SqlExtractorQueriesType;

import lombok.extern.slf4j.Slf4j;

import javax.sql.DataSource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sql Extractor Engine service
 */
@Slf4j
public class SqlExtractorService extends ServiceConfig {

  // Autowired services
  private final DataListBuilder builder;
  private final DataSource dataSource;

  private static final String[] WRITE_STATEMENTS = {"insert", "delete", "update", "drop", "create"};
  private static final String SELECTED_GRID = "selectGrid";
  private static final String USER_HOME = "user.home";
  private static final String ERROR_TITLE_WRITING_SELECTS = "ERROR_TITLE_WRITING_SELECTS";
  private static final String ERROR_MESSAGE_WRITING_SELECTS = "ERROR_MESSAGE_WRITING_SELECTS";
  private static final String SELECTS_PATH = AweConstants.FILE_SEPARATOR + "aweFiles" + AweConstants.FILE_SEPARATOR;
  private static final String DATABASE_MESSAGE_TITLE = "DATABASE_MESSAGE_TITLE";
  private static final String STRING = "STRING";

  /**
   * Autowired constructor
   *
   * @param builder
   * @param dataSource
   */
  public SqlExtractorService(DataListBuilder builder, DataSource dataSource) {
    this.builder = builder;
    this.dataSource = dataSource;
  }

  /**
   * Extract data
   *
   * @param select Select
   * @param type   Data type
   * @return Extracted data
   * @throws AWException Error in extraction
   */
  public ServiceData extractData(String select, String type) throws AWException {

    ServiceData serviceData = new ServiceData();
    DataList dataList = new DataList();
    boolean isWriteQuery = checkWriteQuery(select);
    boolean isWriteQueryPermission = type.equalsIgnoreCase(SqlExtractorQueriesType.W.name());

    if (!isWriteQuery || isWriteQueryPermission) {

      // Try with resources
      try (Connection conn = dataSource.getConnection();
           Statement stmt = conn.createStatement();
           ResultSet resultSet = stmt.executeQuery(select)) {

        if (!isWriteQuery) {
          // Extract metadata of the query
          ResultSetMetaData metaData = resultSet.getMetaData();

          // Get number of columns
          int columnTotal = metaData.getColumnCount();

          List<Map<String, CellData>> rows = new ArrayList<>();
          Integer rowIndex = 0;

          while (resultSet.next()) {
            rows.add(getDataRow(rowIndex, columnTotal, metaData, resultSet));
            rowIndex++;
          }
          // Add generated rows to datalist
          dataList.setRows(rows);
          dataList.setRecords(rows.size());

          serviceData = fillGrid(metaData, dataList);
        } else {
          // Create message action
          serviceData.addClientAction(new MessageActionBuilder(AnswerType.OK, getLocale(DATABASE_MESSAGE_TITLE), getLocale("DATABASE_MESSAGE_RESPONSE_OK")).build());
        }
      } catch (AWException exc) {
        throw new AWException(getLocale(DATABASE_MESSAGE_TITLE), getLocale("ERROR_MESSAGE_SELECT_RUN") + ": " + exc.getMessage(), exc);
      } catch (SQLException exc) {
        throw new AWException(getLocale(DATABASE_MESSAGE_TITLE), getLocale("ERROR_MESSAGE_SQL") + ": " + exc.getMessage(), exc);
      }
    } else {
      throw new AWException(getLocale(DATABASE_MESSAGE_TITLE), getLocale("ERROR_MESSAGE_PERMISION_DENIED"));
    }

    return serviceData;
  }

  /**
   * Check query statement
   *
   * @param query Query
   * @return Is a write statement
   */
  private boolean checkWriteQuery(String query) {
    for (String statement : WRITE_STATEMENTS) {
      if (StringUtil.containsIgnoreCase(query, statement)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Retrieve data row from resultset
   *
   * @param rowIndex    Row index
   * @param columnTotal Column total
   * @param metaData    Metadata
   * @param resultSet   Resultset
   * @return Data row
   * @throws SQLException Error retrieving data row
   */
  private Map<String, CellData> getDataRow(Integer rowIndex, Integer columnTotal, ResultSetMetaData metaData, ResultSet resultSet) throws SQLException {
    Map<String, CellData> row = new HashMap<>();
    row.put("id", new CellData(rowIndex));
    for (int i = 1; i <= columnTotal; i++) {
      String cell = resultSet.getString(metaData.getColumnName(i));
      row.put(metaData.getColumnName(i), new CellData(cell));
    }
    return row;
  }

  /**
   * Get existing select files
   *
   * @return Selected file
   * @throws AWException Error retrieving file
   */
  public ServiceData getSelectFile() throws AWException {

    ServiceData serviceData = new ServiceData();

    String userHome = System.getProperty(USER_HOME);
    String selectsPath = userHome + SELECTS_PATH;
    List<String> keys = new ArrayList<>();

    File folder = new File(selectsPath);

    if (!folder.exists()) {
      folder.mkdir();
    }

    File[] listOfFiles = folder.listFiles();
    // listFiles returns null when the path is not a readable directory
    if (listOfFiles == null) {
      listOfFiles = new File[0];
    }

    for (File listOfFile : listOfFiles) {
      if (listOfFile.isFile()) {
        keys.add(listOfFile.getName());
      }
    }

    builder.addColumn("label", keys, STRING);
    builder.addColumn("value", keys, STRING);

    serviceData.setDataList(builder.build());

    return serviceData;

  }

  /**
   * Save select file
   *
   * @param fileName File name
   * @return Selected sentence
   * @throws AWException Error loading sentence
   * @throws IOException Error retrieving file
   */
  public ServiceData loadSelectSentence(String fileName) throws AWException, IOException {

    ServiceData serviceData = new ServiceData();
    List<String> keys = new ArrayList<>();

    try (FileInputStream file = new FileInputStream(resolveSelectFile(fileName));
         BufferedReader reader = new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8))) {

      StringBuilder stringBuilder = new StringBuilder();
      String aux = "";

      while ((aux = reader.readLine()) != null) {
        stringBuilder.append(aux).append('\n');
      }

      keys.add(stringBuilder.toString());
    } catch (IOException exc) {
      throw new AWException(getLocale(ERROR_TITLE_WRITING_SELECTS), getLocale(ERROR_MESSAGE_WRITING_SELECTS), exc);
    }

    builder.addColumn("label", keys, STRING);
    builder.addColumn("value", keys, STRING);

    serviceData.setDataList(builder.build());

    return serviceData;
  }

  /**
   * Save select file
   *
   * @param fileName File name
   * @param selects  Select
   * @return Selected file
   * @throws AWException Error storing file
   */
  public ServiceData saveSelectFile(String fileName, String selects) throws AWException {

    ServiceData serviceData = new ServiceData();

    String userHome = System.getProperty(USER_HOME);
    String selectsPath = userHome + SELECTS_PATH;
    File file = resolveSelectFile(fileName + ".txt");

    // Instantiate selects files path
    File folder = new File(selectsPath);
    // Check if path exists and create it
    if (!folder.exists()) {
      folder.mkdir();
    }

    try (FileOutputStream is = new FileOutputStream(file);
         OutputStreamWriter osw = new OutputStreamWriter(is);
         Writer w = new BufferedWriter(osw)) {

      w.write(selects);
    } catch (IOException exc) {
      throw new AWException(getLocale(ERROR_TITLE_WRITING_SELECTS), getLocale(ERROR_MESSAGE_WRITING_SELECTS), exc);
    }

    return serviceData;
  }

  /**
   * Check file exists
   *
   * @param fileName File name
   * @return Check
   * @throws AWException The file is not in the folder of the selects
   */
  public ServiceData checkFile(String fileName) throws AWException {

    ServiceData serviceData = new ServiceData();

    String userHome = System.getProperty(USER_HOME);
    String selectsPath = userHome + SELECTS_PATH;
    File file = resolveSelectFile(fileName + ".txt");

    // Instantiate selects files path
    File folder = new File(selectsPath);
    // Check if path exists and create it
    if (!folder.exists()) {
      folder.mkdir();
    }

    // Check if file already exists
    if (file.exists()) {
      serviceData.addVariable("MESSAGE_TYPE", AnswerType.ERROR.toString());
      serviceData.addVariable("MESSAGE_TITLE", getLocale("WARNING_TITLE_DUPLICATED_FILE"));
      serviceData.addVariable("MESSAGE_DESCRIPTION", getLocale("WARNING_MESSAGE_DUPLICATED_FILE"));
      return serviceData;
    }

    serviceData.setType(AnswerType.OK);
    return serviceData;
  }

  /**
   * Retrieve a file of the folder of the selects, whose name comes from the client
   *
   * @param fileName File name
   * @return File
   * @throws AWException The file is not in the folder of the selects
   */
  private File resolveSelectFile(String fileName) throws AWException {
    try {
      Path folder = Path.of(System.getProperty(USER_HOME) + SELECTS_PATH).toAbsolutePath().normalize();
      Path file = Path.of(folder + AweConstants.FILE_SEPARATOR + fileName).normalize();
      if (FileUtil.isWithin(file, folder)) {
        return file.toFile();
      }
    } catch (InvalidPathException | IOException exc) {
      log.debug("Select file path could not be resolved", exc);
    }
    log.warn("Select file rejected: the path is not in the folder of the selects");
    throw new AWException(getLocale(ERROR_TITLE_WRITING_SELECTS), getLocale(ERROR_MESSAGE_WRITING_SELECTS));
  }

  /**
   * Delete columns from grid
   *
   * @return clientActionList
   */
  public ServiceData deleteColumns() {

    // Variable initialization
    ServiceData serviceData = new ServiceData();
    // Columns
    List<Column> columns = new ArrayList<>();
    Column column = new Column();
    column.setId("NONE");
    columns.add(column);

    // Add columns to the multiselect grid
    return serviceData.addClientAction(new ReplaceColumnsActionBuilder(SELECTED_GRID, columns).build());

  }

  /**
   * Fill grid with data
   *
   * @param rsMetaData Metadata
   * @param datalist   Datalist
   * @return Client actions
   * @throws AWException Error filling grid
   */
  private ServiceData fillGrid(ResultSetMetaData rsMetaData, DataList datalist) throws AWException {
    // Variable initialization
    return new ServiceData()
      .addClientAction(new ReplaceColumnsActionBuilder(SELECTED_GRID, getColumnList(rsMetaData, datalist)).build())
      .setDataList(datalist);
  }

  /**
   * Generate columns structure
   *
   * @param rsMetaData Metadata
   * @param index      Index
   * @return Column
   * @throws SQLException Error retrieving column
   */
  private Column getColumn(ResultSetMetaData rsMetaData, DataList dataList, Integer index) throws SQLException {

    // New column
    Column column = new Column();
    String columnName = rsMetaData.getColumnName(index);

    column.setCharLength(Math.max(dataList.getRows().stream().map(row -> row.get(columnName).getStringValue().length()).max(Integer::compareTo).orElse(6) + 2, columnName.length() + 3));
    column.setField(columnName);
    column.setName(columnName);
    column.setLabel(columnName);

    switch (rsMetaData.getColumnType(index)) {
      case java.sql.Types.FLOAT:
      case java.sql.Types.DECIMAL:
      case java.sql.Types.NUMERIC:
        column.setAlign("right");
        break;
      case java.sql.Types.CHAR:
      case java.sql.Types.VARCHAR:
        column.setAlign("left");
        break;
      default:
        column.setAlign("center");
    }

    return column;
  }

  /**
   * Build columns structure list
   *
   * @param rsMetaData Metadata
   * @return Column list
   * @throws AWException Error retrieving column list
   */
  private List<Column> getColumnList(ResultSetMetaData rsMetaData, DataList dataList) throws AWException {

    List<Column> columns = new ArrayList<>();

    try {
      for (int i = 1, t = rsMetaData.getColumnCount(); i <= t; i++) {
        columns.add(getColumn(rsMetaData, dataList, i));
      }

    } catch (SQLException exc) {
      throw new AWException(getLocale("ERROR_TITLE_BUILD_COLUMNS"), getLocale("ERROR_MESSAGE_BUILD_COLUMNS"), exc);
    }
    return columns;
  }
}
