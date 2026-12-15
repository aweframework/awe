package com.almis.awe.scheduler.descriptor;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Structural (golden) checks on {@code global/Queries.xml}: the database-mode execution log
 * queries exist with the expected shape. Full query execution against a real datasource is out
 * of scope for this module's unit test tier (covered by the awe-boot integration tests).
 */
class QueriesXmlTest {

  private static final String RESOURCE = "application/awe-scheduler/global/Queries.xml";

  @Test
  void getExecutionLogLinesOrdersByEventTimestampThenOriginThenLineNumberAndReturnsTheFullStoredWindow() throws IOException {
    String xml = readDescriptor();

    int start = xml.indexOf("<query id=\"getExecutionLogLines\">");
    int end = xml.indexOf("</query>", start);
    assertTrue(start >= 0, "getExecutionLogLines query must exist");
    String query = xml.substring(start, end);

    assertTrue(query.contains("<table id=\"AweSchExeLog\"/>"));
    assertTrue(query.contains("<field id=\"Src\" alias=\"origin\"/>"));
    assertTrue(query.contains("<field id=\"LinTxt\" alias=\"lineText\"/>"));
    assertTrue(query.contains("<field id=\"LogDat\" alias=\"logDate\"/>"));
    // Read merges every origin's rows into one time-ordered stream (D5): the query pre-sorts by
    // event timestamp, then origin, then line number, so the Java merge tie-break is stable.
    int logDatOrder = query.indexOf("<order-by field=\"LogDat\" type=\"ASC\"/>");
    int srcOrder = query.indexOf("<order-by field=\"Src\" type=\"ASC\"/>");
    int linNumOrder = query.indexOf("<order-by field=\"LinNum\" type=\"ASC\"/>");
    assertTrue(logDatOrder >= 0 && srcOrder > logDatOrder && linNumOrder > srcOrder,
      "Expected order-by clauses in the sequence LogDat, Src, LinNum");
    assertTrue(query.contains("<filter left-field=\"IdeTsk\" condition=\"eq\" right-variable=\"taskId\"/>"));
    assertTrue(query.contains("<filter left-field=\"ExeTsk\" condition=\"eq\" right-variable=\"executionId\"/>"));
    assertTrue(query.contains("<variable id=\"taskId\" type=\"INTEGER\" name=\"taskId\"/>"));
    assertTrue(query.contains("<variable id=\"executionId\" type=\"INTEGER\" name=\"executionId\"/>"));
    // No offset/LinNum pushdown filter: DatabaseExecutionLogStore.read needs the full window.
    assertFalse(query.contains("offsetLine"));
  }

  @Test
  void getExecutionLogKeysReturnsDistinctTaskAndExecutionIdentifiers() throws IOException {
    String xml = readDescriptor();

    int start = xml.indexOf("<query id=\"getExecutionLogKeys\"");
    int end = xml.indexOf("</query>", start);
    assertTrue(start >= 0, "getExecutionLogKeys query must exist");
    String query = xml.substring(start, end);

    assertTrue(query.contains("distinct=\"true\""));
    assertTrue(query.contains("<table id=\"AweSchExeLog\"/>"));
    assertTrue(query.contains("<field id=\"IdeTsk\" alias=\"taskId\"/>"));
    assertTrue(query.contains("<field id=\"ExeTsk\" alias=\"executionId\"/>"));
  }

  @Test
  void deferredExecutionIsFoundByItsExecutionKey() throws IOException {
    String query = query(readDescriptor(), "getDeferredExecution");

    assertTrue(query.contains("<table id=\"AweSchExeExt\" alias=\"Ext\"/>"));
    assertTrue(query.contains("<field id=\"ExtRef\" alias=\"externalReference\" table=\"Ext\"/>"));
    assertTrue(query.contains("<filter left-field=\"IdeTsk\" left-table=\"Ext\" condition=\"eq\" right-variable=\"taskId\"/>"));
    assertTrue(query.contains("<filter left-field=\"ExeTsk\" left-table=\"Ext\" condition=\"eq\" right-variable=\"taskExecution\"/>"));
    assertFalse(query.contains("<join"), "a closed execution must still be found");
  }

  @Test
  void runningDeferredExecutionsAreFilteredByTaskOnlyWhenGiven() throws IOException {
    String query = query(readDescriptor(), "getRunningDeferredExecutions");

    assertTrue(query.contains("<join type=\"INNER\">"));
    assertTrue(query.contains("<filter left-field=\"Sta\" left-table=\"Exe\" condition=\"eq\" right-variable=\"status\"/>"));
    assertTrue(query.contains("<variable id=\"status\" type=\"INTEGER\" value=\"4\"/>"));
    assertTrue(query.contains("right-variable=\"taskId\" optional=\"true\"/>"));
    assertFalse(query.contains("DueDat\" left-table=\"Ext\" condition"), "the overdue ones have their own query");
  }

  @Test
  void overdueDeferredExecutionsCompareTheDueDateWithTheDatabaseClock() throws IOException {
    String query = query(readDescriptor(), "getOverdueDeferredExecutions");

    // The due date is computed from the database clock, so "now" has to be the database clock too (#1040)
    assertTrue(query.contains("<join type=\"INNER\">"));
    assertTrue(query.contains("<filter left-field=\"Sta\" left-table=\"Exe\" condition=\"eq\" right-variable=\"status\"/>"));
    assertTrue(query.contains("<variable id=\"status\" type=\"INTEGER\" value=\"4\"/>"));
    assertTrue(query.contains("<filter left-field=\"DueDat\" left-table=\"Ext\" condition=\"lt\" right-variable=\"now\"/>"));
    assertTrue(query.contains("<variable id=\"now\" type=\"SYSTEM_TIMESTAMP\"/>"));
  }

  @Test
  void theStartupSubqueryCorrelatesWithTheExecutionTable() throws IOException {
    String query = query(readDescriptor(), "getDeferredExecutionState");

    assertTrue(query.contains("right-field=\"IdeTsk\" right-table=\"AweSchExe\""));
    assertTrue(query.contains("right-field=\"ExeTsk\" right-table=\"AweSchExe\""));
  }

  @Test
  void theStartSubqueryCorrelatesTheDeferredRowWithItsExecution() throws IOException {
    String query = query(readDescriptor(), "getExecutionOfDeferredExecution");

    assertTrue(query.contains("<table id=\"AweSchExe\""));
    assertTrue(query.contains("right-field=\"IdeTsk\" right-table=\"AweSchExeExt\""));
    assertTrue(query.contains("right-field=\"ExeTsk\" right-table=\"AweSchExeExt\""));
  }

  private String query(String xml, String id) {
    int start = xml.indexOf("<query id=\"" + id + "\">");
    assertTrue(start >= 0, id + " query must exist");
    return xml.substring(start, xml.indexOf("</query>", start));
  }

  private String readDescriptor() throws IOException {
    try (InputStream stream = getClass().getClassLoader().getResourceAsStream(RESOURCE)) {
      assertNotNull(stream, RESOURCE + " must be on the test classpath");
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
