package com.almis.awe.test.integration.database;

import com.almis.awe.component.AweDatabaseContextHolder;
import com.almis.awe.model.util.file.FileUtil;
import com.almis.awe.service.EncodeService;
import com.almis.awe.service.FileService;
import com.almis.awe.test.integration.AbstractSpringAppIntegrationTest;
import com.almis.awe.test.integration.util.WallClockTime;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import javax.imageio.ImageIO;
import javax.sql.DataSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Class used for testing queries through ActionController
 */
@DisplayName("Query tests")
@Slf4j
@WithMockUser
public class QueryTest extends AbstractSpringAppIntegrationTest {

  // Constants
  private static final String DATABASE = null;

  @Autowired
  DataSource dataSource;

  @Autowired
  private AweDatabaseContextHolder aweDatabaseContextHolder;

  @Autowired
  private EncodeService encodeService;

  @Autowired
  private FileService fileService;

  private MockHttpSession session;

  @BeforeEach
  void setUp() {
    session = new MockHttpSession();
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySimpleGetAll() throws Exception {
    String queryName = "SimpleGetAll";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"Ide\":6},{\"Ide\":8},{\"Ide\":9},{\"Ide\":6},{\"Ide\":8},{\"Ide\":9},{\"Ide\":7},{\"Ide\":15},{\"Ide\":16},{\"Ide\":7},{\"Ide\":15},{\"Ide\":16}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 12, 1, 1, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySimpleGetValue() throws Exception {
    String queryName = "SimpleGetValue";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"IdeSit\":17}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySubqueryInTable() throws Exception {
    String queryName = "SubqueryInTable";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"Asdf\":6},{\"Asdf\":8},{\"Asdf\":9},{\"Asdf\":6},{\"Asdf\":8},{\"Asdf\":9},{\"Asdf\":7},{\"Asdf\":15},{\"Asdf\":16},{\"Asdf\":7},{\"Asdf\":15},{\"Asdf\":16}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySubqueryInJoin() throws Exception {
    String queryName = "SubqueryInJoin";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"nameAll\":\"test\",\"name\":\"test\",\"id\":1},{\"nameAll\":\"donald\",\"name\":\"donald\",\"id\":2},{\"nameAll\":\"jorgito\",\"name\":\"jorgito\",\"id\":3},{\"nameAll\":\"juanito\",\"name\":\"juanito\",\"id\":4},{\"nameAll\":\"jaimito\",\"name\":\"jaimito\",\"id\":5}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 5);
  }

  /**
   * Test of launch query without tables.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryWithOutTables() throws Exception {
    String queryName = "testQueryWithOutTables";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"Sum\":2}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryTwoTables() throws Exception {
    String queryName = "QueryTwoTables";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":8,\"rows\":[{\"IdeModPro\":62,\"Nam\":\"Base\"},{\"IdeModPro\":65,\"Nam\":\"Base\"},{\"IdeModPro\":74,\"Nam\":\"Base\"},{\"IdeModPro\":937,\"Nam\":\"Base\"},{\"IdeModPro\":62,\"Nam\":\"Test\"},{\"IdeModPro\":65,\"Nam\":\"Test\"},{\"IdeModPro\":74,\"Nam\":\"Test\"},{\"IdeModPro\":937,\"Nam\":\"Test\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 8);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFieldFunctions() throws Exception {
    String queryName = "TestFieldFunctions";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"AbsInteger\":1212,\"CntDst\":3,\"Max\":2584,\"Trim\":\"as as  daef\",\"StrLength\":4,\"Cnt\":12,\"Sum\":24,\"Min\":60,\"Avg\":10,\"AbsOpe\":2584,\"id\":1,\"AbsIde\":15934,\"AbsDouble\":1212.12123}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";
    String result = performRequest(queryName, variables, DATABASE);
    logger.debug(expected);

    ArrayNode dataListRows = assertResultJson(queryName, result, 1);

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      assertEquals(24, component.get("Sum").asInt());
      assertEquals(2584, component.get("Max").asInt());
      assertEquals(2584, component.get("AbsOpe").asInt());
      assertEquals(15934, component.get("AbsIde").asInt());
      assertEquals(10, component.get("Avg").asInt());
      assertEquals(12, component.get("Cnt").asInt());
      assertEquals(3, component.get("CntDst").asInt());
      assertEquals(60, component.get("Min").asInt());
      assertEquals("as as  daef", component.get("Trim").asString());
      assertEquals(4, component.get("StrLength").asInt());
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFieldGroupByFunctions() throws Exception {

    assumeTrue(!isHSQLDatabase());

    String queryName = "TestFieldGroupByFunctions";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3},{\"First\":1,\"Last\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE);
    logger.info("testDatabaseQueryFieldGroupByFunctions");
    logger.info(result);

    ArrayNode dataListRows = assertResultJson(queryName, result, 12);

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      assertEquals(1, component.get("First").asInt());
      assertEquals(3, component.get("Last").asInt());
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFieldDateFunctions() throws Exception {
    String queryName = "TestFieldDateFunctions";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"Sum\":24,\"Max\":2584,\"Avg\":10.16666666666666666666666666666666666667,\"CntDst\":3\"Cnt\":12,\"Min\":60}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE);
    logger.debug(expected);

    ArrayNode dataListRows = assertResultJson(queryName, result, 1);

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      assertEquals(1978, component.get("year").asInt());
      assertEquals(10, component.get("month").asInt());
      assertEquals(23, component.get("day").asInt());
      assertEquals(15, component.get("hour").asInt());
      assertEquals(6, component.get("minute").asInt());
      assertEquals(21, component.get("second").asInt());
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySubqueryInField() throws Exception {
    String queryName = "SubqueryInField";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"},{\"subquery\":\"Onate\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySubqueryInFieldDistinct() throws Exception {
    String queryName = "SubqueryInFieldDistinct";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"subquery\":\"Onate\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryValueInField() throws Exception {
    String queryName = "QueryValueInField";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"one\":\"1\",\"IdeModPro\":62,\"id\":1},{\"one\":\"1\",\"IdeModPro\":65,\"id\":2},{\"one\":\"1\",\"IdeModPro\":74,\"id\":3},{\"one\":\"1\",\"IdeModPro\":937,\"id\":4}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryVariableInField() throws Exception {
    String queryName = "QueryVariableInField";
    String variables = "\"variable\": 1";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"FieldVar\":1,\"IdeModPro\":62,\"id\":1},{\"FieldVar\":1,\"IdeModPro\":65,\"id\":2},{\"FieldVar\":1,\"IdeModPro\":74,\"id\":3},{\"FieldVar\":1,\"IdeModPro\":937,\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.debug(result);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryStaticVariableInField() throws Exception {
    String queryName = "QueryStaticVariableInField";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"FieldVar\":1,\"IdeModPro\":62,\"id\":1},{\"FieldVar\":1,\"IdeModPro\":65,\"id\":2},{\"FieldVar\":1,\"IdeModPro\":74,\"id\":3},{\"FieldVar\":1,\"IdeModPro\":937,\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySimpleUnion() throws Exception {
    String queryName = "SimpleUnion";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"miau\":\"com.microsoft.sqlserver.jdbc.SQLServerDriver\"},{\"miau\":\"com.sybase.jdbc3.jdbc.SybDriver\"},{\"miau\":\"oracle.jdbc.driver.OracleDriver\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySimpleUnionAll() throws Exception {
    String queryName = "SimpleUnionAll";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"Drv\":\"com.sybase.jdbc3.jdbc.SybDriver\"},{\"Drv\":\"com.microsoft.sqlserver.jdbc.SQLServerDriver\"},{\"Drv\":\"oracle.jdbc.driver.OracleDriver\"},{\"Drv\":\"oracle.jdbc.driver.OracleDriver\"},{\"Drv\":\"com.microsoft.sqlserver.jdbc.SQLServerDriver\"},{\"Drv\":\"com.sybase.jdbc3.jdbc.SybDriver\"},{\"Drv\":\"com.sybase.jdbc3.jdbc.SybDriver\"},{\"Drv\":\"com.microsoft.sqlserver.jdbc.SQLServerDriver\"},{\"Drv\":\"oracle.jdbc.driver.OracleDriver\"},{\"Drv\":\"oracle.jdbc.driver.OracleDriver\"},{\"Drv\":\"com.microsoft.sqlserver.jdbc.SQLServerDriver\"},{\"Drv\":\"com.sybase.jdbc3.jdbc.SybDriver\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySimpleLeftJoin() throws Exception {
    String queryName = "SimpleLeftJoin";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":2,\"rows\":[{\"thm_name\":null,\"db_name\":\"Base\"},{\"thm_name\":null,\"db_name\":\"Test\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 2);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQuerySimpleRightJoinWithAlias() throws Exception {
    String queryName = "SimpleRightJoinWithAlias";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"thm_name\":\"adminflare\",\"db_name\":null},{\"thm_name\":\"amazonia\",\"db_name\":null},{\"thm_name\":\"asphalt\",\"db_name\":null},{\"thm_name\":\"clean\",\"db_name\":null},{\"thm_name\":\"default\",\"db_name\":null},{\"thm_name\":\"dust\",\"db_name\":null},{\"thm_name\":\"eclipse\",\"db_name\":null},{\"thm_name\":\"fresh\",\"db_name\":null},{\"thm_name\":\"frost\",\"db_name\":null},{\"thm_name\":\"grass\",\"db_name\":null},{\"thm_name\":\"purple-hills\",\"db_name\":null},{\"thm_name\":\"silver\",\"db_name\":null},{\"thm_name\":\"sky\",\"db_name\":null},{\"thm_name\":\"sunny\",\"db_name\":null},{\"thm_name\":\"sunset\",\"db_name\":null},{\"thm_name\":\"white\",\"db_name\":null}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarEq() throws Exception {
    String queryName = "FilterField-Var-Eq";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":10},{\"IdeAweAppPar\":7},{\"IdeAweAppPar\":8},{\"IdeAweAppPar\":9}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldNoTableVarEq() throws Exception {
    String queryName = "FilterFieldNoTable-Var-Eq";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":7},{\"IdeAweAppPar\":8},{\"IdeAweAppPar\":9},{\"IdeAweAppPar\":10}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarNe() throws Exception {
    String queryName = "FilterField-Var-Ne";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":35,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":11,\"id\":7},{\"IdeAweAppPar\":12,\"id\":8},{\"IdeAweAppPar\":13,\"id\":9},{\"IdeAweAppPar\":14,\"id\":10},{\"IdeAweAppPar\":15,\"id\":11},{\"IdeAweAppPar\":16,\"id\":12},{\"IdeAweAppPar\":17,\"id\":13},{\"IdeAweAppPar\":18,\"id\":14},{\"IdeAweAppPar\":19,\"id\":15},{\"IdeAweAppPar\":20,\"id\":16},{\"IdeAweAppPar\":21,\"id\":17},{\"IdeAweAppPar\":22,\"id\":18},{\"IdeAweAppPar\":23,\"id\":19},{\"IdeAweAppPar\":24,\"id\":20},{\"IdeAweAppPar\":25,\"id\":21},{\"IdeAweAppPar\":26,\"id\":22},{\"IdeAweAppPar\":27,\"id\":23},{\"IdeAweAppPar\":28,\"id\":24},{\"IdeAweAppPar\":29,\"id\":25},{\"IdeAweAppPar\":30,\"id\":26},{\"IdeAweAppPar\":31,\"id\":27},{\"IdeAweAppPar\":32,\"id\":28},{\"IdeAweAppPar\":33,\"id\":29},{\"IdeAweAppPar\":34,\"id\":30}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarGe() throws Exception {
    String queryName = "FilterField-Var-Ge";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":39,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":7,\"id\":7},{\"IdeAweAppPar\":8,\"id\":8},{\"IdeAweAppPar\":9,\"id\":9},{\"IdeAweAppPar\":10,\"id\":10},{\"IdeAweAppPar\":11,\"id\":11},{\"IdeAweAppPar\":12,\"id\":12},{\"IdeAweAppPar\":13,\"id\":13},{\"IdeAweAppPar\":14,\"id\":14},{\"IdeAweAppPar\":15,\"id\":15},{\"IdeAweAppPar\":16,\"id\":16},{\"IdeAweAppPar\":17,\"id\":17},{\"IdeAweAppPar\":18,\"id\":18},{\"IdeAweAppPar\":19,\"id\":19},{\"IdeAweAppPar\":20,\"id\":20},{\"IdeAweAppPar\":21,\"id\":21},{\"IdeAweAppPar\":22,\"id\":22},{\"IdeAweAppPar\":23,\"id\":23},{\"IdeAweAppPar\":24,\"id\":24},{\"IdeAweAppPar\":25,\"id\":25},{\"IdeAweAppPar\":26,\"id\":26},{\"IdeAweAppPar\":27,\"id\":27},{\"IdeAweAppPar\":28,\"id\":28},{\"IdeAweAppPar\":29,\"id\":29},{\"IdeAweAppPar\":30,\"id\":30}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarGeDouble() throws Exception {
    String queryName = "FilterField-Var-GeDouble";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":35,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":11,\"id\":7},{\"IdeAweAppPar\":12,\"id\":8},{\"IdeAweAppPar\":13,\"id\":9},{\"IdeAweAppPar\":14,\"id\":10},{\"IdeAweAppPar\":15,\"id\":11},{\"IdeAweAppPar\":16,\"id\":12},{\"IdeAweAppPar\":17,\"id\":13},{\"IdeAweAppPar\":18,\"id\":14},{\"IdeAweAppPar\":19,\"id\":15},{\"IdeAweAppPar\":20,\"id\":16},{\"IdeAweAppPar\":21,\"id\":17},{\"IdeAweAppPar\":22,\"id\":18},{\"IdeAweAppPar\":23,\"id\":19},{\"IdeAweAppPar\":24,\"id\":20},{\"IdeAweAppPar\":25,\"id\":21},{\"IdeAweAppPar\":26,\"id\":22},{\"IdeAweAppPar\":27,\"id\":23},{\"IdeAweAppPar\":28,\"id\":24},{\"IdeAweAppPar\":29,\"id\":25},{\"IdeAweAppPar\":30,\"id\":26},{\"IdeAweAppPar\":31,\"id\":27},{\"IdeAweAppPar\":32,\"id\":28},{\"IdeAweAppPar\":33,\"id\":29},{\"IdeAweAppPar\":34,\"id\":30}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarGeFloat() throws Exception {
    String queryName = "FilterField-Var-GeFloat";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":35,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":11,\"id\":7},{\"IdeAweAppPar\":12,\"id\":8},{\"IdeAweAppPar\":13,\"id\":9},{\"IdeAweAppPar\":14,\"id\":10},{\"IdeAweAppPar\":15,\"id\":11},{\"IdeAweAppPar\":16,\"id\":12},{\"IdeAweAppPar\":17,\"id\":13},{\"IdeAweAppPar\":18,\"id\":14},{\"IdeAweAppPar\":19,\"id\":15},{\"IdeAweAppPar\":20,\"id\":16},{\"IdeAweAppPar\":21,\"id\":17},{\"IdeAweAppPar\":22,\"id\":18},{\"IdeAweAppPar\":23,\"id\":19},{\"IdeAweAppPar\":24,\"id\":20},{\"IdeAweAppPar\":25,\"id\":21},{\"IdeAweAppPar\":26,\"id\":22},{\"IdeAweAppPar\":27,\"id\":23},{\"IdeAweAppPar\":28,\"id\":24},{\"IdeAweAppPar\":29,\"id\":25},{\"IdeAweAppPar\":30,\"id\":26},{\"IdeAweAppPar\":31,\"id\":27},{\"IdeAweAppPar\":32,\"id\":28},{\"IdeAweAppPar\":33,\"id\":29},{\"IdeAweAppPar\":34,\"id\":30}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLe() throws Exception {
    String queryName = "FilterField-Var-Le";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":7,\"id\":1},{\"IdeAweAppPar\":8,\"id\":2},{\"IdeAweAppPar\":9,\"id\":3},{\"IdeAweAppPar\":10,\"id\":4}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarGt() throws Exception {
    String queryName = "FilterField-Var-Gt";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":35,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":11,\"id\":7},{\"IdeAweAppPar\":12,\"id\":8},{\"IdeAweAppPar\":13,\"id\":9},{\"IdeAweAppPar\":14,\"id\":10},{\"IdeAweAppPar\":15,\"id\":11},{\"IdeAweAppPar\":16,\"id\":12},{\"IdeAweAppPar\":17,\"id\":13},{\"IdeAweAppPar\":18,\"id\":14},{\"IdeAweAppPar\":19,\"id\":15},{\"IdeAweAppPar\":20,\"id\":16},{\"IdeAweAppPar\":21,\"id\":17},{\"IdeAweAppPar\":22,\"id\":18},{\"IdeAweAppPar\":23,\"id\":19},{\"IdeAweAppPar\":24,\"id\":20},{\"IdeAweAppPar\":25,\"id\":21},{\"IdeAweAppPar\":26,\"id\":22},{\"IdeAweAppPar\":27,\"id\":23},{\"IdeAweAppPar\":28,\"id\":24},{\"IdeAweAppPar\":29,\"id\":25},{\"IdeAweAppPar\":30,\"id\":26},{\"IdeAweAppPar\":31,\"id\":27},{\"IdeAweAppPar\":32,\"id\":28},{\"IdeAweAppPar\":33,\"id\":29},{\"IdeAweAppPar\":34,\"id\":30}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLt() throws Exception {
    String queryName = "FilterField-Var-Lt";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":7,\"id\":1},{\"IdeAweAppPar\":8,\"id\":2},{\"IdeAweAppPar\":9,\"id\":3},{\"IdeAweAppPar\":10,\"id\":4}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarIn() throws Exception {
    String queryName = "FilterField-Var-In";
    String variables = "\"list\":[0, 1]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":7,\"id\":1},{\"IdeAweAppPar\":8,\"id\":2},{\"IdeAweAppPar\":9,\"id\":3},{\"IdeAweAppPar\":10,\"id\":4}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarNotIn() throws Exception {
    String queryName = "FilterField-Var-NotIn";
    String variables = "\"list\":[0, 1]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":35,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":11,\"id\":7},{\"IdeAweAppPar\":12,\"id\":8},{\"IdeAweAppPar\":13,\"id\":9},{\"IdeAweAppPar\":14,\"id\":10},{\"IdeAweAppPar\":15,\"id\":11},{\"IdeAweAppPar\":16,\"id\":12},{\"IdeAweAppPar\":17,\"id\":13},{\"IdeAweAppPar\":18,\"id\":14},{\"IdeAweAppPar\":19,\"id\":15},{\"IdeAweAppPar\":20,\"id\":16},{\"IdeAweAppPar\":21,\"id\":17},{\"IdeAweAppPar\":22,\"id\":18},{\"IdeAweAppPar\":23,\"id\":19},{\"IdeAweAppPar\":24,\"id\":20},{\"IdeAweAppPar\":25,\"id\":21},{\"IdeAweAppPar\":26,\"id\":22},{\"IdeAweAppPar\":27,\"id\":23},{\"IdeAweAppPar\":28,\"id\":24},{\"IdeAweAppPar\":29,\"id\":25},{\"IdeAweAppPar\":30,\"id\":26},{\"IdeAweAppPar\":31,\"id\":27},{\"IdeAweAppPar\":32,\"id\":28},{\"IdeAweAppPar\":33,\"id\":29},{\"IdeAweAppPar\":34,\"id\":30}]}}},{\"type\":\"end-load\"}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldIsNull() throws Exception {
    String queryName = "FilterField-IsNull";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":21,\"rows\":[{\"IdeAweAppPar\":8,\"id\":1},{\"IdeAweAppPar\":16,\"id\":2},{\"IdeAweAppPar\":21,\"id\":3},{\"IdeAweAppPar\":22,\"id\":4},{\"IdeAweAppPar\":23,\"id\":5},{\"IdeAweAppPar\":24,\"id\":6},{\"IdeAweAppPar\":25,\"id\":7},{\"IdeAweAppPar\":26,\"id\":8},{\"IdeAweAppPar\":27,\"id\":9},{\"IdeAweAppPar\":28,\"id\":10},{\"IdeAweAppPar\":29,\"id\":11},{\"IdeAweAppPar\":30,\"id\":12},{\"IdeAweAppPar\":31,\"id\":13},{\"IdeAweAppPar\":32,\"id\":14},{\"IdeAweAppPar\":33,\"id\":15},{\"IdeAweAppPar\":34,\"id\":16},{\"IdeAweAppPar\":35,\"id\":17},{\"IdeAweAppPar\":36,\"id\":18},{\"IdeAweAppPar\":37,\"id\":19},{\"IdeAweAppPar\":38,\"id\":20},{\"IdeAweAppPar\":39,\"id\":21}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 21);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldIsNotNull() throws Exception {
    String queryName = "FilterField-IsNotNull";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":18,\"rows\":[{\"IdeAweAppPar\":5},{\"IdeAweAppPar\":10},{\"IdeAweAppPar\":12},{\"IdeAweAppPar\":13},{\"IdeAweAppPar\":14},{\"IdeAweAppPar\":15},{\"IdeAweAppPar\":17},{\"IdeAweAppPar\":18},{\"IdeAweAppPar\":20},{\"IdeAweAppPar\":1},{\"IdeAweAppPar\":2},{\"IdeAweAppPar\":3},{\"IdeAweAppPar\":4},{\"IdeAweAppPar\":6},{\"IdeAweAppPar\":7},{\"IdeAweAppPar\":9},{\"IdeAweAppPar\":11},{\"IdeAweAppPar\":19}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 18);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLikeStringL() throws Exception {
    String queryName = "FilterField-Var-LikeStringL";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"IdeAweAppPar\":6,\"id\":1},{\"IdeAweAppPar\":11,\"id\":2},{\"IdeAweAppPar\":12,\"id\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLikeStringR() throws Exception {
    String queryName = "FilterField-Var-LikeStringR";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":11,\"id\":1},{\"IdeAweAppPar\":12,\"id\":2},{\"IdeAweAppPar\":13,\"id\":3},{\"IdeAweAppPar\":14,\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLikeStringB() throws Exception {
    String queryName = "FilterField-Var-LikeStringB";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":18,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":7,\"id\":7},{\"IdeAweAppPar\":8,\"id\":8},{\"IdeAweAppPar\":9,\"id\":9},{\"IdeAweAppPar\":10,\"id\":10},{\"IdeAweAppPar\":11,\"id\":11},{\"IdeAweAppPar\":12,\"id\":12},{\"IdeAweAppPar\":13,\"id\":13},{\"IdeAweAppPar\":14,\"id\":14},{\"IdeAweAppPar\":15,\"id\":15},{\"IdeAweAppPar\":16,\"id\":16},{\"IdeAweAppPar\":17,\"id\":17},{\"IdeAweAppPar\":18,\"id\":18}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 18);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLikeStringLIgnoreCase() throws Exception {
    String queryName = "FilterField-Var-LikeStringLIgnoreCase";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"IdeAweAppPar\":6,\"id\":1},{\"IdeAweAppPar\":11,\"id\":2},{\"IdeAweAppPar\":12,\"id\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLikeStringRIgnoreCase() throws Exception {
    String queryName = "FilterField-Var-LikeStringRIgnoreCase";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":11,\"id\":1},{\"IdeAweAppPar\":12,\"id\":2},{\"IdeAweAppPar\":13,\"id\":3},{\"IdeAweAppPar\":14,\"id\":4}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldVarLikeStringBIgnoreCase() throws Exception {
    String queryName = "FilterField-Var-LikeStringBIgnoreCase";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":18,\"rows\":[{\"IdeAweAppPar\":1,\"id\":1},{\"IdeAweAppPar\":2,\"id\":2},{\"IdeAweAppPar\":3,\"id\":3},{\"IdeAweAppPar\":4,\"id\":4},{\"IdeAweAppPar\":5,\"id\":5},{\"IdeAweAppPar\":6,\"id\":6},{\"IdeAweAppPar\":7,\"id\":7},{\"IdeAweAppPar\":8,\"id\":8},{\"IdeAweAppPar\":9,\"id\":9},{\"IdeAweAppPar\":10,\"id\":10},{\"IdeAweAppPar\":11,\"id\":11},{\"IdeAweAppPar\":12,\"id\":12},{\"IdeAweAppPar\":13,\"id\":13},{\"IdeAweAppPar\":14,\"id\":14},{\"IdeAweAppPar\":15,\"id\":15},{\"IdeAweAppPar\":16,\"id\":16},{\"IdeAweAppPar\":17,\"id\":17},{\"IdeAweAppPar\":18,\"id\":18}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 18);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldFieldEq() throws Exception {
    String queryName = "FilterField-Field-Eq";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":7,\"id\":1},{\"IdeAweAppPar\":8,\"id\":2},{\"IdeAweAppPar\":9,\"id\":3},{\"IdeAweAppPar\":10,\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldFieldEqCntTable() throws Exception {
    String queryName = "FilterField-Field-EqCntTable";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"IdeAweAppPar\":7,\"id\":1},{\"IdeAweAppPar\":8,\"id\":2},{\"IdeAweAppPar\":9,\"id\":3},{\"IdeAweAppPar\":10,\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterFieldSubquery() throws Exception {
    String queryName = "FilterField-Subquery";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"Nam\":\"Onate\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 1);
  }

  /**
   * Test of filter condition exists in query. Result is OK
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterExistsOK() throws Exception {
    testDatabaseRequest(
      "testExistsOK",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"abs\":1,\"name\":\"donald\",\"id\":1},{\"abs\":1,\"name\":\"jaimito\",\"id\":2},{\"abs\":1,\"name\":\"jorgito\",\"id\":3},{\"abs\":1,\"name\":\"juanito\",\"id\":4},{\"abs\":1,\"name\":\"test\",\"id\":5}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of filter condition exists in query. Result is KO
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterExistsKO() throws Exception {
    testDatabaseRequest(
      "testExistsKO",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":0,\"rows\":[]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      0);
  }

  /**
   * Test of filter condition exists in query. Result is OK
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterNotExistsOK() throws Exception {
    testDatabaseRequest(
      "testNotExistsOK",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1},{\"name\":\"jaimito\",\"id\":2},{\"name\":\"jorgito\",\"id\":3},{\"name\":\"juanito\",\"id\":4},{\"name\":\"test\",\"id\":5}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of filter condition exists in query. Result is KO
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryFilterNotExistsKO() throws Exception {
    testDatabaseRequest(
      "testNotExistsKO",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":0,\"rows\":[]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      0);
  }

  /**
   * Test of coalesce operation
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationCoalesce() throws Exception {
    testDatabaseRequest(
      "testCoalesce",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"nameNotNull\":\"test\",\"name\":\"test\",\"id\":1}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      1);
  }

  /**
   * Test of replace operation
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationReplace() throws Exception {
    testDatabaseRequest(
      "testReplace",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"nameWithoutSpaces\":\"namewithspaces\",\"name\":\"test\",\"id\":1}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      1);
  }

  /**
   * SUBSTRING operation: "Hello World".substring(6, 11) == "World",
   * "test".substring(0, 2) == "te".
   * Contract follows Java/QueryDSL semantics: 0-based beginIndex, exclusive endIndex.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationSubstring() throws Exception {
    String queryName = "testSubstring";
    String result = performRequest(queryName, "", DATABASE);
    ArrayNode rows = assertResultJson(queryName, result, 1);
    for (JsonNode element : rows) {
      ObjectNode row = (ObjectNode) element;
      assertEquals("World", row.get("substringResult").asString(),
        "SUBSTRING('Hello World', 6, 11) should return 'World'");
      assertEquals("te", row.get("substringShort").asString(),
        "SUBSTRING('test', 0, 2) should return 'te'");
      assertEquals("test", row.get("name").asString());
    }
  }

  /**
   * SUBSTRING 1-arg form: "Hello World".substring(6) == "World" (extracts to end of string).
   * Contract follows Java/QueryDSL semantics: 0-based beginIndex, extracts to end.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationSubstringOneArg() throws Exception {
    String queryName = "testSubstringOneArg";
    String result = performRequest(queryName, "", DATABASE);
    ArrayNode rows = assertResultJson(queryName, result, 1);
    for (JsonNode element : rows) {
      ObjectNode row = (ObjectNode) element;
      assertEquals("World", row.get("substringFromIndex").asString(),
        "SUBSTRING('Hello World', 6) should return 'World'");
      assertEquals("test", row.get("name").asString());
    }
  }

  /**
   * SUBSTRING with wrong operand count (1 instead of 2 or 3) must return a query error.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationSubstringBadOperandCount() throws Exception {
    String result = performRequest("testSubstringBadOperandCount", "", DATABASE);
    assertQueryErrorMessage(result,
      "Error in query",
      "SUBSTRING operation requires 2 or 3 operands");
  }

  /**
   * SUBSTRING with a STRING constant for beginIndex (operand 2) must return a type validation error.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationSubstringBadOperandType() throws Exception {
    String result = performRequest("testSubstringBadOperandType", "", DATABASE);
    assertQueryErrorMessage(result,
      "Error in query",
      "SUBSTRING operand 2 must be an integer-compatible");
  }

  /**
   * Test of adding numbers with strings (cast?)
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationAddNumbers() throws Exception {
    testDatabaseRequest(
      "testCastToNumber",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"castToLong\":96,\"castToString\":\"12-21\",\"castToDouble\":4.9,\"castToInteger\":19,\"name\":\"test\",\"id\":1,\"castToFloat\":1.5}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      1);
  }

  /**
   * Test of add operation with computed field
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationAddNumbersWithComputed() throws Exception {
    testDatabaseRequest(
            "testOperationWithComputed",
            "",
            "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"castToInteger\":19,\"name\":\"test\",\"id\":1,\"nom\":\"test19\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
            1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryOrderBy() throws Exception {
    testDatabaseRequest(
      "SimpleOrderBy",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":39,\"rows\":[{\"ParNam\":\"PwdPat\",\"Cat\":1,\"id\":1},{\"ParNam\":\"PwdMaxNumLog\",\"Cat\":1,\"id\":2},{\"ParNam\":\"PwdExp\",\"Cat\":1,\"id\":3},{\"ParNam\":\"MinPwd\",\"Cat\":1,\"id\":4},{\"ParNam\":\"Param9\",\"Cat\":2,\"id\":5},{\"ParNam\":\"Param8\",\"Cat\":2,\"id\":6},{\"ParNam\":\"Param7\",\"Cat\":2,\"id\":7},{\"ParNam\":\"Param6\",\"Cat\":2,\"id\":8},{\"ParNam\":\"Param5\",\"Cat\":2,\"id\":9},{\"ParNam\":\"Param4\",\"Cat\":2,\"id\":10},{\"ParNam\":\"Param3\",\"Cat\":2,\"id\":11},{\"ParNam\":\"Param2\",\"Cat\":2,\"id\":12},{\"ParNam\":\"Param19\",\"Cat\":2,\"id\":13},{\"ParNam\":\"Param18\",\"Cat\":2,\"id\":14},{\"ParNam\":\"Param17\",\"Cat\":2,\"id\":15},{\"ParNam\":\"Param16\",\"Cat\":2,\"id\":16},{\"ParNam\":\"Param15\",\"Cat\":2,\"id\":17},{\"ParNam\":\"Param14\",\"Cat\":2,\"id\":18},{\"ParNam\":\"Param13\",\"Cat\":2,\"id\":19},{\"ParNam\":\"Param12\",\"Cat\":2,\"id\":20},{\"ParNam\":\"Param11\",\"Cat\":2,\"id\":21},{\"ParNam\":\"Param10\",\"Cat\":2,\"id\":22},{\"ParNam\":\"Param1\",\"Cat\":2,\"id\":23},{\"ParNam\":\"MaxFntVer\",\"Cat\":2,\"id\":24},{\"ParNam\":\"MaxFntHor\",\"Cat\":2,\"id\":25},{\"ParNam\":\"DjrVerMar\",\"Cat\":2,\"id\":26},{\"ParNam\":\"DjrSubTitStl\",\"Cat\":2,\"id\":27},{\"ParNam\":\"DjrSepTck\",\"Cat\":2,\"id\":28},{\"ParNam\":\"DjrRmvLin\",\"Cat\":2,\"id\":29},{\"ParNam\":\"DjrRepPth\",\"Cat\":2,\"id\":30}]}}},{\"type\":\"end-load\"}]",
      30);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSimplePagination() throws Exception {
    String queryName = "SimplePagination";
    String variables = "\"max\": 5";
    String result = performRequest(queryName, variables, DATABASE);

    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(8, dataList.get("total").asInt());
    assertEquals(1, dataList.get("page").asInt());
    assertEquals(39, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(5, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSimplePaginationPage1Max30() throws Exception {
    String queryName = "SimplePagination";
    String variables = "\"page\": 1, \"max\": 30";
    String result = performRequest(queryName, variables, DATABASE);

    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(2, dataList.get("total").asInt());
    assertEquals(1, dataList.get("page").asInt());
    assertEquals(39, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(30, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSimplePaginationPage1Max10() throws Exception {
    String queryName = "SimplePagination";
    String variables = "\"page\": 1, \"max\": 10";
    String result = performRequest(queryName, variables, DATABASE);

    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(4, dataList.get("total").asInt());
    assertEquals(1, dataList.get("page").asInt());
    assertEquals(39, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(10, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSimplePaginationPage2Max10() throws Exception {
    String queryName = "SimplePagination";
    String variables = "\"page\": 2, \"max\": 10";
    String result = performRequest(queryName, variables, DATABASE);

    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(4, dataList.get("total").asInt());
    assertEquals(2, dataList.get("page").asInt());
    assertEquals(39, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(10, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");
  }

  /*
   *
   * TESTS FOR QUERIES ALREADY IN QUERIES.XML FILE
   *
   */

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryHaving() throws Exception {
    String queryName = "HavTstUni";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);
    logger.warn(result);
    ArrayNode resultList = assertResultJson(queryName, result, 1);
    assertEquals(1, resultList.size());
    assertEquals(16, resultList.get(0).get("sumAct").asInt());
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQrySitModDbsOrd() throws Exception {
    String queryName = "QrySitModDbsOrd";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"Ord\":1,\"Als\":\"aweora1\",\"NamSit\":\"Madrid\",\"IdeSit\":10,\"IdeDbs\":6,\"NamMod\":\"Test\",\"IdeSitModDbs\":2580,\"IdeMod\":916},{\"Ord\":1,\"Als\":\"aweora1\",\"NamSit\":\"Madrid\",\"IdeSit\":10,\"IdeDbs\":6,\"NamMod\":\"Base\",\"IdeSitModDbs\":75,\"IdeMod\":28},{\"Ord\":1,\"Als\":\"aweora2\",\"NamSit\":\"Onate\",\"IdeSit\":17,\"IdeDbs\":7,\"NamMod\":\"Test\",\"IdeSitModDbs\":2579,\"IdeMod\":916},{\"Ord\":1,\"Als\":\"aweora2\",\"NamSit\":\"Onate\",\"IdeSit\":17,\"IdeDbs\":7,\"NamMod\":\"Base\",\"IdeSitModDbs\":60,\"IdeMod\":28},{\"Ord\":2,\"Als\":\"awesqs1\",\"NamSit\":\"Madrid\",\"IdeSit\":10,\"IdeDbs\":8,\"NamMod\":\"Test\",\"IdeSitModDbs\":2582,\"IdeMod\":916},{\"Ord\":2,\"Als\":\"awesqs1\",\"NamSit\":\"Madrid\",\"IdeSit\":10,\"IdeDbs\":8,\"NamMod\":\"Base\",\"IdeSitModDbs\":76,\"IdeMod\":28},{\"Ord\":3,\"Als\":\"awesybase1\",\"NamSit\":\"Madrid\",\"IdeSit\":10,\"IdeDbs\":9,\"NamMod\":\"Test\",\"IdeSitModDbs\":2584,\"IdeMod\":916},{\"Ord\":3,\"Als\":\"awesybase1\",\"NamSit\":\"Madrid\",\"IdeSit\":10,\"IdeDbs\":9,\"NamMod\":\"Base\",\"IdeSitModDbs\":77,\"IdeMod\":28},{\"Ord\":2,\"Als\":\"awesqs2\",\"NamSit\":\"Onate\",\"IdeSit\":17,\"IdeDbs\":15,\"NamMod\":\"Test\",\"IdeSitModDbs\":2581,\"IdeMod\":916},{\"Ord\":2,\"Als\":\"awesqs2\",\"NamSit\":\"Onate\",\"IdeSit\":17,\"IdeDbs\":15,\"NamMod\":\"Base\",\"IdeSitModDbs\":78,\"IdeMod\":28},{\"Ord\":3,\"Als\":\"awesybase2\",\"NamSit\":\"Onate\",\"IdeSit\":17,\"IdeDbs\":16,\"NamMod\":\"Test\",\"IdeSitModDbs\":2583,\"IdeMod\":916},{\"Ord\":3,\"Als\":\"awesybase2\",\"NamSit\":\"Onate\",\"IdeSit\":17,\"IdeDbs\":16,\"NamMod\":\"Base\",\"IdeSitModDbs\":79,\"IdeMod\":28}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQrySitModDbsOrdTot() throws Exception {
    String queryName = "QrySitModDbsOrdTot";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":25,\"rows\":[{\"IdeSitModDbs\":2580,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1\",\"IdeMod\":916,\"IdeDbs\":6,\"NamMod\":\"Test\",\"id\":1},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-1\"},{\"IdeSitModDbs\":75,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1\",\"IdeMod\":28,\"IdeDbs\":6,\"NamMod\":\"Base\",\"id\":2},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-3\"},{\"IdeSitModDbs\":2579,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1\",\"IdeMod\":916,\"IdeDbs\":7,\"NamMod\":\"Test\",\"id\":3},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-5\"},{\"IdeSitModDbs\":60,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1\",\"IdeMod\":28,\"IdeDbs\":7,\"NamMod\":\"Base\",\"id\":4},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-7\"},{\"IdeSitModDbs\":2582,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2\",\"IdeMod\":916,\"IdeDbs\":8,\"NamMod\":\"Test\",\"id\":5},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-9\"},{\"IdeSitModDbs\":76,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2\",\"IdeMod\":28,\"IdeDbs\":8,\"NamMod\":\"Base\",\"id\":6},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-11\"},{\"IdeSitModDbs\":2584,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3\",\"IdeMod\":916,\"IdeDbs\":9,\"NamMod\":\"Test\",\"id\":7},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-13\"},{\"IdeSitModDbs\":77,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3\",\"IdeMod\":28,\"IdeDbs\":9,\"NamMod\":\"Base\",\"id\":8},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-15\"},{\"IdeSitModDbs\":2581,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2\",\"IdeMod\":916,\"IdeDbs\":15,\"NamMod\":\"Test\",\"id\":9},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-17\"},{\"IdeSitModDbs\":78,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2\",\"IdeMod\":28,\"IdeDbs\":15,\"NamMod\":\"Base\",\"id\":10},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-19\"},{\"IdeSitModDbs\":2583,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3\",\"IdeMod\":916,\"IdeDbs\":16,\"NamMod\":\"Test\",\"id\":11},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-21\"},{\"IdeSitModDbs\":79,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3\",\"IdeMod\":28,\"IdeDbs\":16,\"NamMod\":\"Base\",\"id\":12},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-23\"},{\"IdeSitModDbs\":null,\"Als3\":\"Total\",\"_style_\":\"TOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"24\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":null,\"id\":\"TOT-24\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 25);
    logger.debug(expected);
    logger.debug(result);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryUniTst() throws Exception {
    testDatabaseRequest(
      "QryUniTst",
      "",
      null,
      6);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryUniTstId() throws Exception {
    testDatabaseRequest(
      "QryUniTstId",
      "",
      null,
      6);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryChkPrg() throws Exception {
    testDatabaseRequest(
      "QryChkPrg",
      "",
      null,
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryEdiTst() throws Exception {
    testDatabaseRequest(
      "QryEdiTst",
      "",
      null,
      16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryEdiTstWithoutLimit() throws Exception {
    testDatabaseRequest(
      "QryEdiTst",
      "\"max\": 0",
      null,
      16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryEdiTstChk() throws Exception {
    testDatabaseRequest(
      "QryEdiTstChk",
      "",
      null,
      16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryQryEdiSug() throws Exception {
    testDatabaseRequest(
      "QryEdiSug",
      "\"suggest\": \"fr\"",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":2,\"rows\":[{\"name\":\"frost\",\"value\":7,\"label\":\"Prueba - frost\"},{\"name\":\"fresh\",\"value\":8,\"label\":\"Prueba - fresh\"}]}}},{\"type\":\"end-load\"}]",
      2);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseCriteriaDate() throws Exception {
    testDatabaseRequest(
      "CrtTstDat",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":6,\"rows\":[{\"TxtRea\":1000000.12123},{\"TxtRea\":1000000.12123},{\"TxtRea\":1000000.12123},{\"TxtRea\":1000000.12123},{\"TxtRea\":1000000.12123},{\"TxtRea\":1000000.12123}]}}},{\"type\":\"end-load\"}]",
      6);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstUsrSug() throws Exception {
    testDatabaseRequest(
      "TstUsrSug",
      "\"suggest\": \"ito\"",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"label\":\"jaimito (Jaimito)\",\"id\":1,\"value\":\"jaimito\",\"nom\":\"Jaimito\"},{\"label\":\"jorgito (Jorgito)\",\"id\":2,\"value\":\"jorgito\",\"nom\":\"Jorgito\"},{\"label\":\"juanito (Juanito)\",\"id\":3,\"value\":\"juanito\",\"nom\":\"Juanito\"}]}}},{\"type\":\"end-load\"}]",
      3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseUserSuggest() throws Exception {
    testDatabaseRequest(
      "TstUsrSugIde",
      "\"suggest\": 1",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"label\":1,\"id\":1,\"value\":1},{\"label\":811,\"id\":2,\"value\":811},{\"label\":1702,\"id\":3,\"value\":1702}]}}},{\"type\":\"end-load\"}]",
      3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstUsrSel() throws Exception {
    testDatabaseRequest(
      "TstUsrSel",
      "\"suggest\": \"jaimito\"",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"label\":\"jaimito (Jaimito)\",\"id\":1,\"value\":\"jaimito\",\"nom\":\"Jaimito\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstChrOneDatSrc() throws Exception {
    String queryName = "TstChrOneDatSrc";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 32, 951);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstChrOneDatSrcPagination() throws Exception {
    String queryName = "TstChrOneDatSrcPagination";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 32, 951);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstChrOTwoDatSrc() throws Exception {
    String queryName = "TstChrTwoDatSrc";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 32, 951);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstChrOTwoDatSrcPagination() throws Exception {
    String queryName = "TstChrTwoDatSrcPagination";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 32, 951);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTstChrTwoSrcLab() throws Exception {
    String queryName = "TstChrTwoSrcLab";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 32, 950);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSugTstLst() throws Exception {
    String queryName = "SugTstLst";
    String variables = "\"suggest\": \"jaimito\"";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 200, 6000);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSugTstLstPagination() throws Exception {
    String queryName = "SugTstLstPagination";
    String variables = "\"suggest\": \"jaimito\"";

    String result = performRequest(queryName, variables, DATABASE);
    assertResultJson(queryName, result, 30, 1, 200, 6000);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseProModTrePro() throws Exception {
    String queryName = "ProModTrePro";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":15,\"rows\":[{\"parent\":\"\",\"TreGrd_id\":\"Proadministrator\",\"TreGrdEdi_parent\":\"\",\"TreGrd_lev\":{\"value\":\"1\",\"label\":\"1\",\"style\":\"text-danger\"},\"TreGrd_parent\":\"\",\"isLeaf\":0,\"TreGrd_Nam\":\"administrator\",\"id\":\"Proadministrator\",\"Nam\":\"administrator\",\"TreGrdEdi_Nam\":\"administrator\",\"Lev\":1,\"TreGrdEdi_id\":\"Proadministrator\",\"TreGrdEdi_lev\":\"1\"},{\"parent\":\"Proadministrator\",\"TreGrd_id\":\"Proadministrator-ModBase\",\"TreGrdEdi_parent\":\"Proadministrator\",\"TreGrd_lev\":{\"value\":\"2\",\"label\":\"2\",\"style\":\"text-success\"},\"TreGrd_parent\":\"Proadministrator\",\"isLeaf\":0,\"TreGrd_Nam\":\"Base\",\"id\":\"Proadministrator-ModBase\",\"Nam\":\"Base\",\"TreGrdEdi_Nam\":\"Base\",\"Lev\":2,\"TreGrdEdi_id\":\"Proadministrator-ModBase\",\"TreGrdEdi_lev\":\"2\"},{\"parent\":\"Proadministrator-ModBase\",\"TreGrd_id\":\"Proadministrator-ModBase-SitMadrid\",\"TreGrdEdi_parent\":\"Proadministrator-ModBase\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Proadministrator-ModBase\",\"isLeaf\":1,\"TreGrd_Nam\":\"Madrid\",\"id\":\"Proadministrator-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"TreGrdEdi_Nam\":\"Madrid\",\"Lev\":3,\"TreGrdEdi_id\":\"Proadministrator-ModBase-SitMadrid\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"Proadministrator-ModBase\",\"TreGrd_id\":\"Proadministrator-ModBase-SitOnate\",\"TreGrdEdi_parent\":\"Proadministrator-ModBase\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Proadministrator-ModBase\",\"isLeaf\":1,\"TreGrd_Nam\":\"Onate\",\"id\":\"Proadministrator-ModBase-SitOnate\",\"Nam\":\"Onate\",\"TreGrdEdi_Nam\":\"Onate\",\"Lev\":3,\"TreGrdEdi_id\":\"Proadministrator-ModBase-SitOnate\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"Proadministrator\",\"TreGrd_id\":\"Proadministrator-ModTest\",\"TreGrdEdi_parent\":\"Proadministrator\",\"TreGrd_lev\":{\"value\":\"2\",\"label\":\"2\",\"style\":\"text-success\"},\"TreGrd_parent\":\"Proadministrator\",\"isLeaf\":0,\"TreGrd_Nam\":\"Test\",\"id\":\"Proadministrator-ModTest\",\"Nam\":\"Test\",\"TreGrdEdi_Nam\":\"Test\",\"Lev\":2,\"TreGrdEdi_id\":\"Proadministrator-ModTest\",\"TreGrdEdi_lev\":\"2\"},{\"parent\":\"Proadministrator-ModTest\",\"TreGrd_id\":\"Proadministrator-ModTest-SitMadrid\",\"TreGrdEdi_parent\":\"Proadministrator-ModTest\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Proadministrator-ModTest\",\"isLeaf\":1,\"TreGrd_Nam\":\"Madrid\",\"id\":\"Proadministrator-ModTest-SitMadrid\",\"Nam\":\"Madrid\",\"TreGrdEdi_Nam\":\"Madrid\",\"Lev\":3,\"TreGrdEdi_id\":\"Proadministrator-ModTest-SitMadrid\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"Proadministrator-ModTest\",\"TreGrd_id\":\"Proadministrator-ModTest-SitOnate\",\"TreGrdEdi_parent\":\"Proadministrator-ModTest\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Proadministrator-ModTest\",\"isLeaf\":1,\"TreGrd_Nam\":\"Onate\",\"id\":\"Proadministrator-ModTest-SitOnate\",\"Nam\":\"Onate\",\"TreGrdEdi_Nam\":\"Onate\",\"Lev\":3,\"TreGrdEdi_id\":\"Proadministrator-ModTest-SitOnate\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"\",\"TreGrd_id\":\"Progeneral\",\"TreGrdEdi_parent\":\"\",\"TreGrd_lev\":{\"value\":\"1\",\"label\":\"1\",\"style\":\"text-danger\"},\"TreGrd_parent\":\"\",\"isLeaf\":0,\"TreGrd_Nam\":\"general\",\"id\":\"Progeneral\",\"Nam\":\"general\",\"TreGrdEdi_Nam\":\"general\",\"Lev\":1,\"TreGrdEdi_id\":\"Progeneral\",\"TreGrdEdi_lev\":\"1\"},{\"parent\":\"Progeneral\",\"TreGrd_id\":\"Progeneral-ModBase\",\"TreGrdEdi_parent\":\"Progeneral\",\"TreGrd_lev\":{\"value\":\"2\",\"label\":\"2\",\"style\":\"text-success\"},\"TreGrd_parent\":\"Progeneral\",\"isLeaf\":0,\"TreGrd_Nam\":\"Base\",\"id\":\"Progeneral-ModBase\",\"Nam\":\"Base\",\"TreGrdEdi_Nam\":\"Base\",\"Lev\":2,\"TreGrdEdi_id\":\"Progeneral-ModBase\",\"TreGrdEdi_lev\":\"2\"},{\"parent\":\"Progeneral-ModBase\",\"TreGrd_id\":\"Progeneral-ModBase-SitMadrid\",\"TreGrdEdi_parent\":\"Progeneral-ModBase\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Progeneral-ModBase\",\"isLeaf\":1,\"TreGrd_Nam\":\"Madrid\",\"id\":\"Progeneral-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"TreGrdEdi_Nam\":\"Madrid\",\"Lev\":3,\"TreGrdEdi_id\":\"Progeneral-ModBase-SitMadrid\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"Progeneral-ModBase\",\"TreGrd_id\":\"Progeneral-ModBase-SitOnate\",\"TreGrdEdi_parent\":\"Progeneral-ModBase\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Progeneral-ModBase\",\"isLeaf\":1,\"TreGrd_Nam\":\"Onate\",\"id\":\"Progeneral-ModBase-SitOnate\",\"Nam\":\"Onate\",\"TreGrdEdi_Nam\":\"Onate\",\"Lev\":3,\"TreGrdEdi_id\":\"Progeneral-ModBase-SitOnate\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"\",\"TreGrd_id\":\"Prooperator\",\"TreGrdEdi_parent\":\"\",\"TreGrd_lev\":{\"value\":\"1\",\"label\":\"1\",\"style\":\"text-danger\"},\"TreGrd_parent\":\"\",\"isLeaf\":0,\"TreGrd_Nam\":\"operator\",\"id\":\"Prooperator\",\"Nam\":\"operator\",\"TreGrdEdi_Nam\":\"operator\",\"Lev\":1,\"TreGrdEdi_id\":\"Prooperator\",\"TreGrdEdi_lev\":\"1\"},{\"parent\":\"Prooperator\",\"TreGrd_id\":\"Prooperator-ModBase\",\"TreGrdEdi_parent\":\"Prooperator\",\"TreGrd_lev\":{\"value\":\"2\",\"label\":\"2\",\"style\":\"text-success\"},\"TreGrd_parent\":\"Prooperator\",\"isLeaf\":0,\"TreGrd_Nam\":\"Base\",\"id\":\"Prooperator-ModBase\",\"Nam\":\"Base\",\"TreGrdEdi_Nam\":\"Base\",\"Lev\":2,\"TreGrdEdi_id\":\"Prooperator-ModBase\",\"TreGrdEdi_lev\":\"2\"},{\"parent\":\"Prooperator-ModBase\",\"TreGrd_id\":\"Prooperator-ModBase-SitMadrid\",\"TreGrdEdi_parent\":\"Prooperator-ModBase\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Prooperator-ModBase\",\"isLeaf\":1,\"TreGrd_Nam\":\"Madrid\",\"id\":\"Prooperator-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"TreGrdEdi_Nam\":\"Madrid\",\"Lev\":3,\"TreGrdEdi_id\":\"Prooperator-ModBase-SitMadrid\",\"TreGrdEdi_lev\":\"3\"},{\"parent\":\"Prooperator-ModBase\",\"TreGrd_id\":\"Prooperator-ModBase-SitOnate\",\"TreGrdEdi_parent\":\"Prooperator-ModBase\",\"TreGrd_lev\":{\"value\":\"3\",\"label\":\"3\",\"style\":\"\"},\"TreGrd_parent\":\"Prooperator-ModBase\",\"isLeaf\":1,\"TreGrd_Nam\":\"Onate\",\"id\":\"Prooperator-ModBase-SitOnate\",\"Nam\":\"Onate\",\"TreGrdEdi_Nam\":\"Onate\",\"Lev\":3,\"TreGrdEdi_id\":\"Prooperator-ModBase-SitOnate\",\"TreGrdEdi_lev\":\"3\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 15, 1, 1, 15);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseProModTreProLoa() throws Exception {
    String queryName = "ProModTreProLoa";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"TreGrdEdiLoa_lev\":\"4\",\"parent\":\"\",\"TreGrdLoa_lev\":\"2\",\"TreGrdLoaEdi_parent\":\"\",\"TreGrdLoa_id\":\"Proadministrator\",\"isLeaf\":0,\"TreGrdLoa_Nam\":\"administrator\",\"TreGrdLoaEdi_Nam\":\"administrator\",\"id\":\"Proadministrator\",\"Nam\":\"administrator\",\"TreGrdLoa_parent\":\"\",\"TreGrdLoaEdi_id\":\"Proadministrator\"},{\"TreGrdEdiLoa_lev\":\"4\",\"parent\":\"\",\"TreGrdLoa_lev\":\"2\",\"TreGrdLoaEdi_parent\":\"\",\"TreGrdLoa_id\":\"Progeneral\",\"isLeaf\":0,\"TreGrdLoa_Nam\":\"general\",\"TreGrdLoaEdi_Nam\":\"general\",\"id\":\"Progeneral\",\"Nam\":\"general\",\"TreGrdLoa_parent\":\"\",\"TreGrdLoaEdi_id\":\"Progeneral\"},{\"TreGrdEdiLoa_lev\":\"4\",\"parent\":\"\",\"TreGrdLoa_lev\":\"2\",\"TreGrdLoaEdi_parent\":\"\",\"TreGrdLoa_id\":\"Prooperator\",\"isLeaf\":0,\"TreGrdLoa_Nam\":\"operator\",\"TreGrdLoaEdi_Nam\":\"operator\",\"id\":\"Prooperator\",\"Nam\":\"operator\",\"TreGrdLoa_parent\":\"\",\"TreGrdLoaEdi_id\":\"Prooperator\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 3, 1, 1, 3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseProModTreProBas() throws Exception {
    String queryName = "ProModTreProBas";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":15,\"rows\":[{\"parent\":\"\",\"id\":\"Proadministrator\",\"Nam\":\"administrator\",\"Lev\":1,\"isLeaf\":0},{\"parent\":\"Proadministrator\",\"id\":\"Proadministrator-ModBase\",\"Nam\":\"Base\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Proadministrator-ModBase\",\"id\":\"Proadministrator-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Proadministrator-ModBase\",\"id\":\"Proadministrator-ModBase-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Proadministrator\",\"id\":\"Proadministrator-ModTest\",\"Nam\":\"Test\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Proadministrator-ModTest\",\"id\":\"Proadministrator-ModTest-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Proadministrator-ModTest\",\"id\":\"Proadministrator-ModTest-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"\",\"id\":\"Progeneral\",\"Nam\":\"general\",\"Lev\":1,\"isLeaf\":0},{\"parent\":\"Progeneral\",\"id\":\"Progeneral-ModBase\",\"Nam\":\"Base\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Progeneral-ModBase\",\"id\":\"Progeneral-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Progeneral-ModBase\",\"id\":\"Progeneral-ModBase-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"\",\"id\":\"Prooperator\",\"Nam\":\"operator\",\"Lev\":1,\"isLeaf\":0},{\"parent\":\"Prooperator\",\"id\":\"Prooperator-ModBase\",\"Nam\":\"Base\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Prooperator-ModBase\",\"id\":\"Prooperator-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Prooperator-ModBase\",\"id\":\"Prooperator-ModBase-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 15, 1, 1, 15);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseProModTreMod() throws Exception {
    String queryName = "ProModTreMod";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"parent\":\"Proadministrator\",\"id\":\"Proadministrator-ModBase\",\"Nam\":\"Base\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Proadministrator\",\"id\":\"Proadministrator-ModTest\",\"Nam\":\"Test\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Progeneral\",\"id\":\"Progeneral-ModBase\",\"Nam\":\"Base\",\"Lev\":2,\"isLeaf\":0},{\"parent\":\"Prooperator\",\"id\":\"Prooperator-ModBase\",\"Nam\":\"Base\",\"Lev\":2,\"isLeaf\":0}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4, 1, 1, 4);
    logger.debug(expected);
    logger.debug(result);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseProSitTreMod() throws Exception {
    String queryName = "ProSitTreMod";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":8,\"rows\":[{\"parent\":\"Proadministrator-ModBase\",\"id\":\"Proadministrator-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Proadministrator-ModBase\",\"id\":\"Proadministrator-ModBase-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Proadministrator-ModTest\",\"id\":\"Proadministrator-ModTest-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Proadministrator-ModTest\",\"id\":\"Proadministrator-ModTest-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Progeneral-ModBase\",\"id\":\"Progeneral-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Progeneral-ModBase\",\"id\":\"Progeneral-ModBase-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Prooperator-ModBase\",\"id\":\"Prooperator-ModBase-SitMadrid\",\"Nam\":\"Madrid\",\"Lev\":3,\"isLeaf\":1},{\"parent\":\"Prooperator-ModBase\",\"id\":\"Prooperator-ModBase-SitOnate\",\"Nam\":\"Onate\",\"Lev\":3,\"isLeaf\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 8, 1, 1, 8);
    logger.debug(expected);
    logger.debug(result);
  }

  // *****************************************************************************************************************//
  // CASE WHEN ELSE TESTS
  // **************************************************************************************************************** //

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testCaseWhenElseDistinct() throws Exception {
    String queryName = "testCaseWhenElseDistinct";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"other\":3,\"another\":\"purple-hills\",\"label\":null,\"id\":1,\"value\":null},{\"other\":3,\"another\":\"sunset\",\"label\":\"SUNSET\",\"id\":2,\"value\":1},{\"other\":3,\"another\":\"purple-hills\",\"label\":\"3333\",\"id\":3,\"value\":2},{\"other\":3,\"another\":\"purple-hills\",\"label\":\"PURPLE-HILLS\",\"id\":4,\"value\":3}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(expected);
    logger.warn(result);
    assertResultJson(queryName, result, 4, 1, 1, 4);
  }

  /**
   * Test Case clause inside group-by
   *
   * @throws Exception Test error
   */
  @Test
  void testCaseInGroupBy() throws Exception {
    String queryName = "testGroupByWithCase";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"theme\":\"SUNSET\",\"Nam\":\"donald\",\"id\":1},{\"theme\":\"SUNSET\",\"Nam\":\"jaimito\",\"id\":2},{\"theme\":\"SUNSET\",\"Nam\":\"jorgito\",\"id\":3},{\"theme\":\"SUNSET\",\"Nam\":\"juanito\",\"id\":4},{\"theme\":\"SUNSET\",\"Nam\":\"test\",\"id\":5}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.info(expected);
    logger.info(result);
    assertResultJson(queryName, result, 5, 1, 1, 5);
  }

  /**
   * Test query with when clause with multiple filters.
   *
   * @throws Exception Test error
   */
  @Test
  void testCaseWhenWithMultipleFilters() throws Exception {
    String queryName = "testCaseWithMultipleConditionInWhen";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"label\":null,\"id\":1},{\"label\":\"PURPLE-HILLS\",\"id\":2},{\"label\":\"SUNNY\",\"id\":3},{\"label\":\"SUNSET\",\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]\n";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 4, 1, 1, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testCaseWhenElse() throws Exception {
    String queryName = "testCaseWhenElse";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"label\":\"other\",\"id\":1,\"value\":0},{\"label\":\"other\",\"id\":2,\"value\":0},{\"label\":\"other\",\"id\":3,\"value\":0},{\"label\":\"other\",\"id\":4,\"value\":0},{\"label\":\"other\",\"id\":5,\"value\":0},{\"label\":\"other\",\"id\":6,\"value\":0},{\"label\":\"other\",\"id\":7,\"value\":0},{\"label\":\"other\",\"id\":8,\"value\":0},{\"label\":\"other\",\"id\":9,\"value\":0},{\"label\":\"other\",\"id\":10,\"value\":0},{\"label\":\"PURPLE-HILLS\",\"id\":11,\"value\":3},{\"label\":\"other\",\"id\":12,\"value\":0},{\"label\":\"other\",\"id\":13,\"value\":0},{\"label\":\"SUNNY\",\"id\":14,\"value\":2},{\"label\":\"SUNSET\",\"id\":15,\"value\":1},{\"label\":\"other\",\"id\":16,\"value\":0}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(expected);
    logger.warn(result);
    assertResultJson(queryName, result, 16, 1, 1, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testCaseWhenElseInFilter() throws Exception {
    String queryName = "testCaseWhenElseInFilter";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"label\":\"SUNSET\",\"id\":1,\"value\":1}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(expected);
    logger.warn(result);
    assertResultJson(queryName, result, 1, 1, 1, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDiffDates() throws Exception {
    String queryName = "testDiffDates";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"diffWeeks\":14,\"diffMonths\":252,\"diffDays\":6,\"diffYears\":34,\"name\":\"donald\",\"id\":1,\"diffSeconds\":24648},{\"diffWeeks\":14,\"diffMonths\":252,\"diffDays\":6,\"diffYears\":34,\"name\":\"jaimito\",\"id\":2,\"diffSeconds\":24648},{\"diffWeeks\":14,\"diffMonths\":252,\"diffDays\":6,\"diffYears\":34,\"name\":\"jorgito\",\"id\":3,\"diffSeconds\":24648},{\"diffWeeks\":14,\"diffMonths\":252,\"diffDays\":6,\"diffYears\":34,\"name\":\"juanito\",\"id\":4,\"diffSeconds\":24648},{\"diffWeeks\":14,\"diffMonths\":252,\"diffDays\":6,\"diffYears\":34,\"name\":\"test\",\"id\":5,\"diffSeconds\":24648}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(expected);
    logger.warn(result);
    assertResultJson(queryName, result, 5, 1, 1, 5);
  }

  // *****************************************************************************************************************//
  // QUERY RESULT TESTS
  // **************************************************************************************************************** //

  private void assertQueryResultJson(String queryName, String result, int expectedRows) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(1, dataList.get("total").asInt());
    assertEquals(1, dataList.get("page").asInt());
    assertEquals(expectedRows, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(expectedRows, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      logger.debug(component.toString());
    }

    logger.debug("--------------------------------------------------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("--------------------------------------------------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformBoolean() throws Exception {
    String queryName = "TransformBoolean";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"boolean2\":false,\"boolean3\":true,\"boolean1\":true,\"id\":1,\"boolean4\":false},{\"boolean2\":false,\"boolean3\":true,\"boolean1\":true,\"id\":2,\"boolean4\":false},{\"boolean2\":false,\"boolean3\":true,\"boolean1\":true,\"id\":3,\"boolean4\":false},{\"boolean2\":false,\"boolean3\":true,\"boolean1\":true,\"id\":4,\"boolean4\":false},{\"boolean2\":false,\"boolean3\":true,\"boolean1\":true,\"id\":5,\"boolean4\":false}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformNumber() throws Exception {
    String queryName = "TransformNumber";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"number\":\"811,00\",\"id\":4,\"value\":\"juanito\",\"email\":\"juanito@test.com\"},{\"number\":\"1.702,00\",\"id\":2,\"value\":\"jaimito\",\"email\":\"jaimito@test.com\"},{\"number\":\"1,00\",\"id\":5,\"value\":\"test\",\"email\":\"test@test.com\"},{\"number\":\"3,00\",\"id\":3,\"value\":\"jorgito\",\"email\":\"jorgito@test.com\"},{\"number\":\"2,00\",\"id\":1,\"value\":\"donald\",\"email\":\"donald@test.com\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformNumberPlain() throws Exception {
    String queryName = "TransformNumberPlain";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"number\":811,\"number_transformed\":811.0,\"id\":4,\"value\":\"juanito\",\"email\":\"juanito@test.com\"},{\"number\":1702,\"number_transformed\":1702.0,\"id\":2,\"value\":\"jaimito\",\"email\":\"jaimito@test.com\"},{\"number\":1,\"number_transformed\":1.0,\"id\":5,\"value\":\"test\",\"email\":\"test@test.com\"},{\"number\":3,\"number_transformed\":3.0,\"id\":3,\"value\":\"jorgito\",\"email\":\"jorgito@test.com\"},{\"number\":2,\"number_transformed\":2.0,\"id\":1,\"value\":\"donald\",\"email\":\"donald@test.com\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformDate() throws Exception {
    String queryName = "TransformDate";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":\"04/11/2013\",\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":\"23/10/2013\",\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * The checked days of a date column filter keep the rows of those whole days, on a datetime column with hours (#1067)
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseColumnFilterDateValues() throws Exception {
    assertEquals(List.of("23/10/2013"), filterDates("[\"23/10/2013\"]"));
    assertEquals(Set.of("23/10/2013", "04/11/2013"), new HashSet<>(filterDates("[\"23/10/2013\",\"04/11/2013\"]")));
  }

  private List<String> filterDates(String values) throws Exception {
    String columnFilters = "\"columnFilters\":[{\"id\":\"fecha\",\"type\":\"date\",\"values\":" + values + "}]";
    JsonNode fill = objectMapper.readTree(performRequest("TransformDate", columnFilters, DATABASE)).get(0);
    assertEquals("fill", fill.get("type").asString(), fill.toString());
    JsonNode rows = fill.get("parameters").get("datalist").get("rows");
    return StreamSupport.stream(rows.spliterator(), false).map(row -> row.get("fecha").asString()).toList();
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformDateService() throws Exception {
    String queryName = "TransformDateService";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"date6\":\"15:06:23\",\"date5\":\"01/10/1978\",\"date4\":\"01/10/1978 15:06:23\",\"date3\":\"10-JAN-1978\",\"id\":1,\"date1\":\"10/01/1978\"},{\"date6\":\"03:30:12\",\"date5\":\"01/02/2015\",\"date4\":\"01/02/2015 03:30:12\",\"date3\":\"02-JAN-2015\",\"id\":2,\"date1\":\"02/01/2015\"},{\"date6\":\"13:26:55\",\"date5\":\"01/08/2020\",\"date4\":\"01/08/2020 13:26:55\",\"date3\":\"08-JAN-2020\",\"id\":3,\"date1\":\"08/01/2020\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTimestampService() throws Exception {
    String queryName = "TransformTimestampService";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"date2\":\"10/01/1978 15:06:23.232\",\"date1\":\"10/01/1978 15:06:23\"},{\"date2\":\"02/01/2015 03:30:12.123\",\"date1\":\"02/01/2015 03:30:12\"},{\"date2\":\"08/01/2020 13:26:55.111\",\"date1\":\"08/01/2020 13:26:55\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformElapsedTimeService() throws Exception {
    String queryName = "TransformElapsedTimeService";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"years\":\"3 years\",\"year\":\"1 year\",\"months\":\"2 months\",\"month\":\"1 month\",\"weeks\":\"2 weeks\",\"week\":\"1 week\",\"days\":\"3d\",\"hours\":\"8h\",\"minutes\":\"5m\",\"seconds\":\"7s\",\"milliseconds\":\"222ms\", \"dateSince\":\"3 years ago\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformDateJavascript() throws Exception {
    String queryName = "TransformJavascriptDate";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":\"11/04/2013\",\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":\"10/23/2013\",\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformDateGeneric() throws Exception {
    String queryName = "TransformGenericDate";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":\"04/11/2013 8:57\",\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":\"23/10/2013 16:02\",\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformDateMilliseconds() throws Exception {
    String queryName = "TransformDateMilliseconds";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":1383555422000,\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":1382544122000,\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE);
    assertQueryResultJson(queryName, result, 5);

    ArrayNode expectedList = (ArrayNode) objectMapper.readTree(expected);
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);

    ObjectNode fillExpectedAction = (ObjectNode) expectedList.get(0);
    ObjectNode fillResultAction = (ObjectNode) resultList.get(0);
    ObjectNode expectedParameters = (ObjectNode) fillExpectedAction.get("parameters");
    ObjectNode resultParameters = (ObjectNode) fillResultAction.get("parameters");
    ObjectNode expectedDatalist = (ObjectNode) expectedParameters.get("datalist");
    ObjectNode resultDatalist = (ObjectNode) resultParameters.get("datalist");
    ArrayNode expectedRows = (ArrayNode) expectedDatalist.get("rows");
    ArrayNode resultRows = (ArrayNode) resultDatalist.get("rows");
    ObjectNode expectedRow1 = (ObjectNode) expectedRows.get(2);
    ObjectNode resultRow1 = (ObjectNode) resultRows.get(4);
    ObjectNode expectedRow2 = (ObjectNode) expectedRows.get(4);
    ObjectNode resultRow2 = (ObjectNode) resultRows.get(0);

    assertTrue(Math.abs(expectedRow1.get("fecha").asLong() - resultRow1.get("fecha").asLong()) < 7200001);
    assertTrue(Math.abs(expectedRow2.get("fecha").asLong() - resultRow2.get("fecha").asLong()) < 7200001);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformDateRDB() throws Exception {
    String queryName = "TransformDateRDB";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":\"23-OCT-2013\",\"id\":1},{\"fecha\":null,\"id\":2},{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":4},{\"fecha\":\"04-NOV-2013\",\"id\":5}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE);
    logger.warn(result);
    assertQueryResultJson(queryName, result, 5);

    ArrayNode expectedList = (ArrayNode) objectMapper.readTree(expected);
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);

    ObjectNode fillExpectedAction = (ObjectNode) expectedList.get(0);
    ObjectNode fillResultAction = (ObjectNode) resultList.get(0);
    ObjectNode expectedParameters = (ObjectNode) fillExpectedAction.get("parameters");
    ObjectNode resultParameters = (ObjectNode) fillResultAction.get("parameters");
    ObjectNode expectedDatalist = (ObjectNode) expectedParameters.get("datalist");
    ObjectNode resultDatalist = (ObjectNode) resultParameters.get("datalist");
    ArrayNode expectedRows = (ArrayNode) expectedDatalist.get("rows");
    ArrayNode resultRows = (ArrayNode) resultDatalist.get("rows");
    ObjectNode expectedRow1 = (ObjectNode) expectedRows.get(0);
    ObjectNode resultRow1 = (ObjectNode) resultRows.get(0);
    ObjectNode expectedRow2 = (ObjectNode) expectedRows.get(4);
    ObjectNode resultRow2 = (ObjectNode) resultRows.get(4);

    assertEquals(expectedRow1.get("fecha").stringValue().toUpperCase(), resultRow1.get("fecha").stringValue().toUpperCase());
    assertEquals(expectedRow2.get("fecha").stringValue().toUpperCase(), resultRow2.get("fecha").stringValue().toUpperCase());
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTime() throws Exception {
    String queryName = "TransformTime";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":\"08:57:02\",\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":\"16:02:02\",\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTimestamp() throws Exception {
    String queryName = "TransformTimestamp";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":\"04/11/2013 08:57:02\",\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":\"23/10/2013 16:02:02\",\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTimestampJavascript() throws Exception {
    String queryName = "TransformJavascriptTimestamp";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"fecha\":null,\"id\":3},{\"fecha\":null,\"id\":2},{\"fecha\":\"11/04/2013 08:57:02\",\"id\":5},{\"fecha\":null,\"id\":4},{\"fecha\":\"10/23/2013 16:02:02\",\"id\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformEncryptDecrypt() throws Exception {
    String queryName = "TransformEncryptDecrypt";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"codigo\":\"T81NvNhwVLs=\",\"descodificado\":\"hola\",\"nombre\":\"juanito\"},{\"codigo\":\"T81NvNhwVLs=\",\"descodificado\":\"hola\",\"nombre\":\"jaimito\"},{\"codigo\":\"T81NvNhwVLs=\",\"descodificado\":\"hola\",\"nombre\":\"test\"},{\"codigo\":\"T81NvNhwVLs=\",\"descodificado\":\"hola\",\"nombre\":\"jorgito\"},{\"codigo\":\"T81NvNhwVLs=\",\"descodificado\":\"hola\",\"nombre\":\"donald\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformArrayAndList() throws Exception {
    String queryName = "TransformArrayAndList";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"lArrayNode\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"id\":1,\"lArrayList\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"nombre\":\"donald\"},{\"lArrayNode\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"id\":2,\"lArrayList\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"nombre\":\"jaimito\"},{\"lArrayNode\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"id\":3,\"lArrayList\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"nombre\":\"jorgito\"},{\"lArrayNode\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"id\":4,\"lArrayList\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"nombre\":\"juanito\"},{\"lArrayNode\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"id\":5,\"lArrayList\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\"],\"nombre\":\"test\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(result);
    logger.warn(expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTextHTML() throws Exception {
    String queryName = "TransformTextHtml";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"text\":\"&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;\",\"nombre\":\"juanito\"},{\"text\":\"&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;\",\"nombre\":\"jaimito\"},{\"text\":\"&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;\",\"nombre\":\"test\"},{\"text\":\"&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;\",\"nombre\":\"jorgito\"},{\"text\":\"&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;<br/>&lt;a href='tutu'&gt;aaa&lt;/a&gt;\",\"nombre\":\"donald\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTextPlain() throws Exception {
    String queryName = "TransformTextPlain";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"text\":\"<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\",\"nombre\":\"juanito\"},{\"text\":\"<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\",\"nombre\":\"jaimito\"},{\"text\":\"<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\",\"nombre\":\"test\"},{\"text\":\"<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\",\"nombre\":\"jorgito\"},{\"text\":\"<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\\n<a href='tutu'>aaa</a>\",\"nombre\":\"donald\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTransformTextUniline() throws Exception {
    String queryName = "TransformTextUniline";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"text\":\"<a href='tutu'>aaa</a> <a href='tutu'>aaa</a> <a href='tutu'>aaa</a>\",\"nombre\":\"juanito\"},{\"text\":\"<a href='tutu'>aaa</a> <a href='tutu'>aaa</a> <a href='tutu'>aaa</a>\",\"nombre\":\"jaimito\"},{\"text\":\"<a href='tutu'>aaa</a> <a href='tutu'>aaa</a> <a href='tutu'>aaa</a>\",\"nombre\":\"test\"},{\"text\":\"<a href='tutu'>aaa</a> <a href='tutu'>aaa</a> <a href='tutu'>aaa</a>\",\"nombre\":\"jorgito\"},{\"text\":\"<a href='tutu'>aaa</a> <a href='tutu'>aaa</a> <a href='tutu'>aaa</a>\",\"nombre\":\"donald\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTranslateBasic() throws Exception {
    String queryName = "TranslateBasic";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"active\":\"Yes\",\"value\":\"frost\"},{\"active\":\"Yes\",\"value\":\"silver\"},{\"active\":\"Yes\",\"value\":\"fresh\"},{\"active\":\"Yes\",\"value\":\"clean\"},{\"active\":\"Yes\",\"value\":\"default\"},{\"active\":\"Yes\",\"value\":\"adminflare\"},{\"active\":\"Yes\",\"value\":\"dust\"},{\"active\":\"Yes\",\"value\":\"white\"},{\"active\":\"Yes\",\"value\":\"asphalt\"},{\"active\":\"Yes\",\"value\":\"purple-hills\"},{\"active\":\"Yes\",\"value\":\"amazonia\"},{\"active\":\"Yes\",\"value\":\"sunset\"},{\"active\":\"Yes\",\"value\":\"sky\"},{\"active\":\"Yes\",\"value\":\"eclipse\"},{\"active\":\"Yes\",\"value\":\"grass\"},{\"active\":\"Yes\",\"value\":\"sunny\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test translate field of query with not defined enumerated.
   *
   * @throws Exception Test error
   */
  @Test
  void testTranslateWithNotDefinedEnumerated() throws Exception {
    // Give
    String queryName = "TranslateNotDefined";
    String variables = "";
    String expected = "[{\"type\":\"end-load\",\"parameters\":{}},{\"type\":\"message\",\"parameters\":{\"type\":\"error\",\"title\":\"Error retrieving data\",\"message\":\"There has been a problem executing TranslateNotDefined query.\"}}]";
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertEquals(expected, result);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedBasic() throws Exception {
    String queryName = "ComputedBasic";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"label\":\"juanito (juanito@test.com)\",\"id\":4,\"value\":\"juanito\",\"email\":\"juanito@test.com\"},{\"label\":\"jaimito (jaimito@test.com)\",\"id\":2,\"value\":\"jaimito\",\"email\":\"jaimito@test.com\"},{\"label\":\"test (test@test.com)\",\"id\":5,\"value\":\"test\",\"email\":\"test@test.com\"},{\"label\":\"jorgito (jorgito@test.com)\",\"id\":3,\"value\":\"jorgito\",\"email\":\"jorgito@test.com\"},{\"label\":\"donald (donald@test.com)\",\"id\":1,\"value\":\"donald\",\"email\":\"donald@test.com\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputeAndTranslate() throws Exception {
    String queryName = "ComputeAndTranslate";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":1,\"value\":\"white\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":2,\"value\":\"sunset\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":3,\"value\":\"sunny\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":4,\"value\":\"sky\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":5,\"value\":\"silver\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":6,\"value\":\"purple-hills\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":7,\"value\":\"grass\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":8,\"value\":\"frost\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":9,\"value\":\"fresh\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":10,\"value\":\"eclipse\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":11,\"value\":\"dust\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":12,\"value\":\"default\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":13,\"value\":\"clean\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":14,\"value\":\"asphalt\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":15,\"value\":\"amazonia\"},{\"Act\":1,\"ActTxt\":\"Yes\",\"id\":16,\"value\":\"adminflare\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(result);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalString() throws Exception {
    String queryName = "ComputedEvalString";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"label\":\"Manager\",\"value\":\"adminflare\"},{\"label\":\"No manager\",\"value\":\"amazonia\"},{\"label\":\"No manager\",\"value\":\"asphalt\"},{\"label\":\"No manager\",\"value\":\"clean\"},{\"label\":\"No manager\",\"value\":\"default\"},{\"label\":\"No manager\",\"value\":\"dust\"},{\"label\":\"No manager\",\"value\":\"eclipse\"},{\"label\":\"No manager\",\"value\":\"fresh\"},{\"label\":\"No manager\",\"value\":\"frost\"},{\"label\":\"No manager\",\"value\":\"grass\"},{\"label\":\"No manager\",\"value\":\"purple-hills\"},{\"label\":\"No manager\",\"value\":\"silver\"},{\"label\":\"No manager\",\"value\":\"sky\"},{\"label\":\"No manager\",\"value\":\"sunny\"},{\"label\":\"No manager\",\"value\":\"sunset\"},{\"label\":\"No manager\",\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalNumber() throws Exception {
    String queryName = "ComputedEvalNumber";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"label\":1,\"value\":\"adminflare\"},{\"label\":0,\"value\":\"amazonia\"},{\"label\":0,\"value\":\"asphalt\"},{\"label\":0,\"value\":\"clean\"},{\"label\":0,\"value\":\"default\"},{\"label\":0,\"value\":\"dust\"},{\"label\":0,\"value\":\"eclipse\"},{\"label\":0,\"value\":\"fresh\"},{\"label\":0,\"value\":\"frost\"},{\"label\":0,\"value\":\"grass\"},{\"label\":0,\"value\":\"purple-hills\"},{\"label\":0,\"value\":\"silver\"},{\"label\":0,\"value\":\"sky\"},{\"label\":0,\"value\":\"sunny\"},{\"label\":0,\"value\":\"sunset\"},{\"label\":0,\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalVariable() throws Exception {
    String queryName = "ComputedEvalVariable";
    String variables = "\"prueba\":\"lalala\"";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"variable\":\"lalala\",\"label\":1,\"value\":\"adminflare\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"amazonia\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"asphalt\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"clean\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"default\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"dust\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"eclipse\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"fresh\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"frost\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"grass\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"purple-hills\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"silver\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"sky\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"sunny\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"sunset\"},{\"variable\":\"lalala\",\"label\":0,\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalService() throws Exception {
    String queryName = "ComputedEvalService";
    String variables = "\"prueba\":\"lalala\"";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"zero\":0,\"double\":1.2,\"numbers\":\"1,44\",\"integer\":1,\"text\":\"text\",\"label\":\"1-text-X-1.2-1.2-0\",\"id\":1,\"float\":1.2,\"empty\":null}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalVariableValue() throws Exception {
    String queryName = "ComputedEvalVariableValue";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"variable\":\"prueba\",\"label\":1,\"value\":\"adminflare\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"amazonia\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"asphalt\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"clean\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"default\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"dust\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"eclipse\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"fresh\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"frost\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"grass\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"purple-hills\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"silver\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"sky\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"sunny\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"sunset\"},{\"variable\":\"prueba\",\"label\":0,\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalVariableProperty() throws Exception {
    String queryName = "ComputedEvalVariableProperty";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"variable\":\"awe-boot\",\"label\":1,\"value\":\"adminflare\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"amazonia\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"asphalt\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"clean\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"default\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"dust\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"eclipse\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"fresh\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"frost\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"grass\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"purple-hills\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"silver\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"sky\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"sunny\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"sunset\"},{\"variable\":\"awe-boot\",\"label\":0,\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalTransform() throws Exception {
    String queryName = "ComputedEvalTransform";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"label\":\"123.456,00\",\"value\":\"adminflare\"},{\"label\":\"0,24\",\"value\":\"amazonia\"},{\"label\":\"0,24\",\"value\":\"asphalt\"},{\"label\":\"0,24\",\"value\":\"clean\"},{\"label\":\"0,24\",\"value\":\"default\"},{\"label\":\"0,24\",\"value\":\"dust\"},{\"label\":\"0,24\",\"value\":\"eclipse\"},{\"label\":\"0,24\",\"value\":\"fresh\"},{\"label\":\"0,24\",\"value\":\"frost\"},{\"label\":\"0,24\",\"value\":\"grass\"},{\"label\":\"0,24\",\"value\":\"purple-hills\"},{\"label\":\"0,24\",\"value\":\"silver\"},{\"label\":\"0,24\",\"value\":\"sky\"},{\"label\":\"0,24\",\"value\":\"sunny\"},{\"label\":\"0,24\",\"value\":\"sunset\"},{\"label\":\"0,24\",\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalTranslate() throws Exception {
    String queryName = "ComputedEvalTranslate";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"label\":\"Yes\",\"value\":\"adminflare\"},{\"label\":\"No\",\"value\":\"amazonia\"},{\"label\":\"No\",\"value\":\"asphalt\"},{\"label\":\"No\",\"value\":\"clean\"},{\"label\":\"No\",\"value\":\"default\"},{\"label\":\"No\",\"value\":\"dust\"},{\"label\":\"No\",\"value\":\"eclipse\"},{\"label\":\"No\",\"value\":\"fresh\"},{\"label\":\"No\",\"value\":\"frost\"},{\"label\":\"No\",\"value\":\"grass\"},{\"label\":\"No\",\"value\":\"purple-hills\"},{\"label\":\"No\",\"value\":\"silver\"},{\"label\":\"No\",\"value\":\"sky\"},{\"label\":\"No\",\"value\":\"sunny\"},{\"label\":\"No\",\"value\":\"sunset\"},{\"label\":\"No\",\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseComputedEvalTransformTranslate() throws Exception {
    String queryName = "ComputedEvalTransformTranslate";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"label\":\"Yes\",\"value\":\"adminflare\"},{\"label\":\"No\",\"value\":\"amazonia\"},{\"label\":\"No\",\"value\":\"asphalt\"},{\"label\":\"No\",\"value\":\"clean\"},{\"label\":\"No\",\"value\":\"default\"},{\"label\":\"No\",\"value\":\"dust\"},{\"label\":\"No\",\"value\":\"eclipse\"},{\"label\":\"No\",\"value\":\"fresh\"},{\"label\":\"No\",\"value\":\"frost\"},{\"label\":\"No\",\"value\":\"grass\"},{\"label\":\"No\",\"value\":\"purple-hills\"},{\"label\":\"No\",\"value\":\"silver\"},{\"label\":\"No\",\"value\":\"sky\"},{\"label\":\"No\",\"value\":\"sunny\"},{\"label\":\"No\",\"value\":\"sunset\"},{\"label\":\"No\",\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseCompoundBasic() throws Exception {
    String queryName = "CompoundBasic";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"compuesto\":{\"value\":\"adminflare\",\"label\":\"Yes\"},\"id\":1},{\"compuesto\":{\"value\":\"amazonia\",\"label\":\"No\"},\"id\":2},{\"compuesto\":{\"value\":\"asphalt\",\"label\":\"No\"},\"id\":3},{\"compuesto\":{\"value\":\"clean\",\"label\":\"No\"},\"id\":4},{\"compuesto\":{\"value\":\"default\",\"label\":\"No\"},\"id\":5},{\"compuesto\":{\"value\":\"dust\",\"label\":\"No\"},\"id\":6},{\"compuesto\":{\"value\":\"eclipse\",\"label\":\"No\"},\"id\":7},{\"compuesto\":{\"value\":\"fresh\",\"label\":\"No\"},\"id\":8},{\"compuesto\":{\"value\":\"frost\",\"label\":\"No\"},\"id\":9},{\"compuesto\":{\"value\":\"grass\",\"label\":\"No\"},\"id\":10},{\"compuesto\":{\"value\":\"purple-hills\",\"label\":\"No\"},\"id\":11},{\"compuesto\":{\"value\":\"silver\",\"label\":\"No\"},\"id\":12},{\"compuesto\":{\"value\":\"sky\",\"label\":\"No\"},\"id\":13},{\"compuesto\":{\"value\":\"sunny\",\"label\":\"No\"},\"id\":14},{\"compuesto\":{\"value\":\"sunset\",\"label\":\"No\"},\"id\":15},{\"compuesto\":{\"value\":\"white\",\"label\":\"No\"},\"id\":16}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTotalizeTotal() throws Exception {
    String queryName = "TotalizeTotal";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":13,\"rows\":[{\"IdeSitModDbs\":60,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":7,\"NamMod\":\"Base\",\"id\":1},{\"IdeSitModDbs\":75,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":6,\"NamMod\":\"Base\",\"id\":2},{\"IdeSitModDbs\":76,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":8,\"NamMod\":\"Base\",\"id\":3},{\"IdeSitModDbs\":77,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":9,\"NamMod\":\"Base\",\"id\":4},{\"IdeSitModDbs\":78,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":15,\"NamMod\":\"Base\",\"id\":5},{\"IdeSitModDbs\":79,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":16,\"NamMod\":\"Base\",\"id\":6},{\"IdeSitModDbs\":2579,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":7,\"NamMod\":\"Test\",\"id\":7},{\"IdeSitModDbs\":2580,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":6,\"NamMod\":\"Test\",\"id\":8},{\"IdeSitModDbs\":2581,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":15,\"NamMod\":\"Test\",\"id\":9},{\"IdeSitModDbs\":2582,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":8,\"NamMod\":\"Test\",\"id\":10},{\"IdeSitModDbs\":2583,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":16,\"NamMod\":\"Test\",\"id\":11},{\"IdeSitModDbs\":2584,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":9,\"NamMod\":\"Test\",\"id\":12},{\"IdeSitModDbs\":null,\"Als3\":\"Total\",\"_style_\":\"TOTAL\",\"IdeSit\":null,\"NamSit\":\"Onate\",\"Ord3\":\"24,00\",\"IdeMod\":2,\"IdeDbs\":null,\"NamMod\":\"Test\",\"id\":\"TOT-12\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 13);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTotalizeSubtotal() throws Exception {
    String queryName = "TotalizeSubtotal";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":24,\"rows\":[{\"IdeSitModDbs\":2580,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":6,\"NamMod\":\"Test\",\"id\":1},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-1\"},{\"IdeSitModDbs\":75,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":6,\"NamMod\":\"Base\",\"id\":2},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-3\"},{\"IdeSitModDbs\":2579,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":7,\"NamMod\":\"Test\",\"id\":3},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-5\"},{\"IdeSitModDbs\":60,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":7,\"NamMod\":\"Base\",\"id\":4},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-7\"},{\"IdeSitModDbs\":2582,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":8,\"NamMod\":\"Test\",\"id\":5},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-9\"},{\"IdeSitModDbs\":76,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":8,\"NamMod\":\"Base\",\"id\":6},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-11\"},{\"IdeSitModDbs\":2584,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":9,\"NamMod\":\"Test\",\"id\":7},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-13\"},{\"IdeSitModDbs\":77,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":9,\"NamMod\":\"Base\",\"id\":8},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-15\"},{\"IdeSitModDbs\":2581,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":15,\"NamMod\":\"Test\",\"id\":9},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-17\"},{\"IdeSitModDbs\":78,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":15,\"NamMod\":\"Base\",\"id\":10},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-19\"},{\"IdeSitModDbs\":2583,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":16,\"NamMod\":\"Test\",\"id\":11},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-21\"},{\"IdeSitModDbs\":79,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":16,\"NamMod\":\"Base\",\"id\":12},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-23\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 24);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTotalizeTotalSubtotal() throws Exception {
    String queryName = "TotalizeTotalSubtotal";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":25,\"rows\":[{\"IdeSitModDbs\":2580,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":6,\"NamMod\":\"Test\",\"id\":1},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-1\"},{\"IdeSitModDbs\":75,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":6,\"NamMod\":\"Base\",\"id\":2},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-3\"},{\"IdeSitModDbs\":2579,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":7,\"NamMod\":\"Test\",\"id\":3},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-5\"},{\"IdeSitModDbs\":60,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":7,\"NamMod\":\"Base\",\"id\":4},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-7\"},{\"IdeSitModDbs\":2582,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":8,\"NamMod\":\"Test\",\"id\":5},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-9\"},{\"IdeSitModDbs\":76,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":8,\"NamMod\":\"Base\",\"id\":6},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-11\"},{\"IdeSitModDbs\":2584,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":9,\"NamMod\":\"Test\",\"id\":7},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-13\"},{\"IdeSitModDbs\":77,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":9,\"NamMod\":\"Base\",\"id\":8},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-15\"},{\"IdeSitModDbs\":2581,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":15,\"NamMod\":\"Test\",\"id\":9},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-17\"},{\"IdeSitModDbs\":78,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":15,\"NamMod\":\"Base\",\"id\":10},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-19\"},{\"IdeSitModDbs\":2583,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":16,\"NamMod\":\"Test\",\"id\":11},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-21\"},{\"IdeSitModDbs\":79,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":16,\"NamMod\":\"Base\",\"id\":12},{\"IdeSitModDbs\":null,\"Als3\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-23\"},{\"IdeSitModDbs\":null,\"Als3\":\"Total\",\"_style_\":\"TOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"24,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":null,\"id\":\"TOT-24\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 25);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTotalizeTotalSubtotalOfComputed() throws Exception {
    String queryName = "TotalizeTotalSubtotalOfComputed";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":25,\"rows\":[{\"IdeSitModDbs\":2580,\"Als3\":\"aweora1\",\"_style_\":\"\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":6,\"NamMod\":\"Test\",\"id\":1},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-1\"},{\"IdeSitModDbs\":75,\"Als3\":\"aweora1\",\"_style_\":\"\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":6,\"NamMod\":\"Base\",\"id\":2},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-3\"},{\"IdeSitModDbs\":2579,\"Als3\":\"aweora2\",\"_style_\":\"\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":916,\"IdeDbs\":7,\"NamMod\":\"Test\",\"id\":3},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-5\"},{\"IdeSitModDbs\":60,\"Als3\":\"aweora2\",\"_style_\":\"\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"IdeMod\":28,\"IdeDbs\":7,\"NamMod\":\"Base\",\"id\":4},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"1,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-7\"},{\"IdeSitModDbs\":2582,\"Als3\":\"awesqs1\",\"_style_\":\"\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":8,\"NamMod\":\"Test\",\"id\":5},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-9\"},{\"IdeSitModDbs\":76,\"Als3\":\"awesqs1\",\"_style_\":\"\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":8,\"NamMod\":\"Base\",\"id\":6},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-11\"},{\"IdeSitModDbs\":2584,\"Als3\":\"awesybase1\",\"_style_\":\"\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":9,\"NamMod\":\"Test\",\"id\":7},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-13\"},{\"IdeSitModDbs\":77,\"Als3\":\"awesybase1\",\"_style_\":\"\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":9,\"NamMod\":\"Base\",\"id\":8},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-15\"},{\"IdeSitModDbs\":2581,\"Als3\":\"awesqs2\",\"_style_\":\"\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":916,\"IdeDbs\":15,\"NamMod\":\"Test\",\"id\":9},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-17\"},{\"IdeSitModDbs\":78,\"Als3\":\"awesqs2\",\"_style_\":\"\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"IdeMod\":28,\"IdeDbs\":15,\"NamMod\":\"Base\",\"id\":10},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"2,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-19\"},{\"IdeSitModDbs\":2583,\"Als3\":\"awesybase2\",\"_style_\":\"\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":916,\"IdeDbs\":16,\"NamMod\":\"Test\",\"id\":11},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-21\"},{\"IdeSitModDbs\":79,\"Als3\":\"awesybase2\",\"_style_\":\"\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"IdeMod\":28,\"IdeDbs\":16,\"NamMod\":\"Base\",\"id\":12},{\"IdeSitModDbs\":null,\"_style_\":\"SUBTOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"3,00\",\"IdeMod\":null,\"IdeDbs\":null,\"NamMod\":\"Subtotal\",\"id\":\"TOT-23\"},{\"IdeSitModDbs\":null,\"Als3\":\"Total\",\"_style_\":\"TOTAL\",\"IdeSit\":null,\"NamSit\":null,\"Ord3\":\"24,00\",\"IdeMod\":null,\"IdeDbs\":null,\"id\":\"TOT-24\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 25);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseTranslateAndTransformInsideComputedInsideCompounds() throws Exception {
    String queryName = "TranslateAndTransformInsideComputedInsideCompounds";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"Ord\":1,\"IdeSitModDbs\":2580,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"1,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":916,\"IdeDbs\":6,\"NamMod\":\"Test\",\"id\":1},{\"Ord\":1,\"IdeSitModDbs\":75,\"Als3\":\"aweora1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"1,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"1,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":28,\"IdeDbs\":6,\"NamMod\":\"Base\",\"id\":2},{\"Ord\":1,\"IdeSitModDbs\":2579,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"1,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":916,\"IdeDbs\":7,\"NamMod\":\"Test\",\"id\":3},{\"Ord\":1,\"IdeSitModDbs\":60,\"Als3\":\"aweora2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"1,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"1,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":28,\"IdeDbs\":7,\"NamMod\":\"Base\",\"id\":4},{\"Ord\":2,\"IdeSitModDbs\":2582,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"2,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":916,\"IdeDbs\":8,\"NamMod\":\"Test\",\"id\":5},{\"Ord\":2,\"IdeSitModDbs\":76,\"Als3\":\"awesqs1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"2,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"2,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":28,\"IdeDbs\":8,\"NamMod\":\"Base\",\"id\":6},{\"Ord\":3,\"IdeSitModDbs\":2584,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"3,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":916,\"IdeDbs\":9,\"NamMod\":\"Test\",\"id\":7},{\"Ord\":3,\"IdeSitModDbs\":77,\"Als3\":\"awesybase1\",\"IdeSit\":10,\"NamSit\":\"Madrid\",\"Ord3\":\"3,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"3,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":28,\"IdeDbs\":9,\"NamMod\":\"Base\",\"id\":8},{\"Ord\":2,\"IdeSitModDbs\":2581,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"2,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":916,\"IdeDbs\":15,\"NamMod\":\"Test\",\"id\":9},{\"Ord\":2,\"IdeSitModDbs\":78,\"Als3\":\"awesqs2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"2,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"2,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":28,\"IdeDbs\":15,\"NamMod\":\"Base\",\"id\":10},{\"Ord\":3,\"IdeSitModDbs\":2583,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"3,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":916,\"IdeDbs\":16,\"NamMod\":\"Test\",\"id\":11},{\"Ord\":3,\"IdeSitModDbs\":79,\"Als3\":\"awesybase2\",\"IdeSit\":17,\"NamSit\":\"Onate\",\"Ord3\":\"3,00\",\"testCompound\":{\"testComputedInsideCompoundWithTransform\":\"3,00\",\"testComputedInsideCompoundWithTranslate\":\"Yes\"},\"IdeMod\":28,\"IdeDbs\":16,\"NamMod\":\"Base\",\"id\":12}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  // *****************************************************************************************************************//
  // SORT TESTS
  // **************************************************************************************************************** //

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseNoSort() throws Exception {
    String queryName = "SortGetAll";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"site\":10,\"database\":6,\"module\":916,\"id\":2580,\"order\":1},{\"site\":10,\"database\":6,\"module\":28,\"id\":75,\"order\":1},{\"site\":17,\"database\":7,\"module\":916,\"id\":2579,\"order\":1},{\"site\":17,\"database\":7,\"module\":28,\"id\":60,\"order\":1},{\"site\":10,\"database\":8,\"module\":28,\"id\":76,\"order\":2},{\"site\":10,\"database\":8,\"module\":916,\"id\":2582,\"order\":2},{\"site\":10,\"database\":9,\"module\":916,\"id\":2584,\"order\":3},{\"site\":10,\"database\":9,\"module\":28,\"id\":77,\"order\":3},{\"site\":17,\"database\":15,\"module\":916,\"id\":2581,\"order\":2},{\"site\":17,\"database\":15,\"module\":28,\"id\":78,\"order\":2},{\"site\":17,\"database\":16,\"module\":916,\"id\":2583,\"order\":3},{\"site\":17,\"database\":16,\"module\":28,\"id\":79,\"order\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSortOneFieldAsc() throws Exception {
    String queryName = "SortGetAll";
    String variables = "\"sort\":[{\"id\":\"order\",\"direction\":\"asc\"}]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"site\":10,\"database\":6,\"module\":916,\"id\":2580,\"order\":1},{\"site\":10,\"database\":6,\"module\":28,\"id\":75,\"order\":1},{\"site\":17,\"database\":7,\"module\":916,\"id\":2579,\"order\":1},{\"site\":17,\"database\":7,\"module\":28,\"id\":60,\"order\":1},{\"site\":10,\"database\":8,\"module\":916,\"id\":2582,\"order\":2},{\"site\":10,\"database\":8,\"module\":28,\"id\":76,\"order\":2},{\"site\":17,\"database\":15,\"module\":916,\"id\":2581,\"order\":2},{\"site\":17,\"database\":15,\"module\":28,\"id\":78,\"order\":2},{\"site\":10,\"database\":9,\"module\":916,\"id\":2584,\"order\":3},{\"site\":10,\"database\":9,\"module\":28,\"id\":77,\"order\":3},{\"site\":17,\"database\":16,\"module\":916,\"id\":2583,\"order\":3},{\"site\":17,\"database\":16,\"module\":28,\"id\":79,\"order\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSortOneFieldDesc() throws Exception {
    String queryName = "SortGetAll";
    String variables = "\"sort\":[{\"id\":\"order\",\"direction\":\"desc\"}]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"site\":10,\"database\":9,\"module\":916,\"id\":2584,\"order\":3},{\"site\":10,\"database\":9,\"module\":28,\"id\":77,\"order\":3},{\"site\":17,\"database\":16,\"module\":916,\"id\":2583,\"order\":3},{\"site\":17,\"database\":16,\"module\":28,\"id\":79,\"order\":3},{\"site\":10,\"database\":8,\"module\":916,\"id\":2582,\"order\":2},{\"site\":10,\"database\":8,\"module\":28,\"id\":76,\"order\":2},{\"site\":17,\"database\":15,\"module\":916,\"id\":2581,\"order\":2},{\"site\":17,\"database\":15,\"module\":28,\"id\":78,\"order\":2},{\"site\":10,\"database\":6,\"module\":28,\"id\":75,\"order\":1},{\"site\":10,\"database\":6,\"module\":916,\"id\":2580,\"order\":1},{\"site\":17,\"database\":7,\"module\":916,\"id\":2579,\"order\":1},{\"site\":17,\"database\":7,\"module\":28,\"id\":60,\"order\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSortTwoFieldsAscDesc() throws Exception {
    String queryName = "SortGetAll";
    String variables = "\"sort\":[{\"id\":\"order\",\"direction\":\"asc\"},{\"id\":\"module\",\"direction\":\"desc\"}]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"site\":10,\"database\":6,\"module\":916,\"id\":2580,\"order\":1},{\"site\":17,\"database\":7,\"module\":916,\"id\":2579,\"order\":1},{\"site\":10,\"database\":6,\"module\":28,\"id\":75,\"order\":1},{\"site\":17,\"database\":7,\"module\":28,\"id\":60,\"order\":1},{\"site\":10,\"database\":8,\"module\":916,\"id\":2582,\"order\":2},{\"site\":17,\"database\":15,\"module\":916,\"id\":2581,\"order\":2},{\"site\":10,\"database\":8,\"module\":28,\"id\":76,\"order\":2},{\"site\":17,\"database\":15,\"module\":28,\"id\":78,\"order\":2},{\"site\":10,\"database\":9,\"module\":916,\"id\":2584,\"order\":3},{\"site\":17,\"database\":16,\"module\":916,\"id\":2583,\"order\":3},{\"site\":10,\"database\":9,\"module\":28,\"id\":77,\"order\":3},{\"site\":17,\"database\":16,\"module\":28,\"id\":79,\"order\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSortTwoFieldsDescDesc() throws Exception {
    String queryName = "SortGetAll";
    String variables = "\"sort\":[{\"id\":\"order\",\"direction\":\"desc\"},{\"id\":\"module\",\"direction\":\"desc\"}]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"site\":10,\"database\":9,\"module\":916,\"id\":2584,\"order\":3},{\"site\":17,\"database\":16,\"module\":916,\"id\":2583,\"order\":3},{\"site\":10,\"database\":9,\"module\":28,\"id\":77,\"order\":3},{\"site\":17,\"database\":16,\"module\":28,\"id\":79,\"order\":3},{\"site\":10,\"database\":8,\"module\":916,\"id\":2582,\"order\":2},{\"site\":17,\"database\":15,\"module\":916,\"id\":2581,\"order\":2},{\"site\":10,\"database\":8,\"module\":28,\"id\":76,\"order\":2},{\"site\":17,\"database\":15,\"module\":28,\"id\":78,\"order\":2},{\"site\":10,\"database\":6,\"module\":916,\"id\":2580,\"order\":1},{\"site\":17,\"database\":7,\"module\":916,\"id\":2579,\"order\":1},{\"site\":10,\"database\":6,\"module\":28,\"id\":75,\"order\":1},{\"site\":17,\"database\":7,\"module\":28,\"id\":60,\"order\":1}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSortThreeFieldsAscDescDesc() throws Exception {
    String queryName = "SortGetAll";
    String variables = "\"sort\":[{\"id\":\"order\",\"direction\":\"asc\"},{\"id\":\"database\",\"direction\":\"desc\"},{\"id\":\"module\",\"direction\":\"desc\"}]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":12,\"rows\":[{\"site\":17,\"database\":7,\"module\":916,\"id\":2579,\"order\":1},{\"site\":17,\"database\":7,\"module\":28,\"id\":60,\"order\":1},{\"site\":10,\"database\":6,\"module\":916,\"id\":2580,\"order\":1},{\"site\":10,\"database\":6,\"module\":28,\"id\":75,\"order\":1},{\"site\":17,\"database\":15,\"module\":916,\"id\":2581,\"order\":2},{\"site\":17,\"database\":15,\"module\":28,\"id\":78,\"order\":2},{\"site\":10,\"database\":8,\"module\":916,\"id\":2582,\"order\":2},{\"site\":10,\"database\":8,\"module\":28,\"id\":76,\"order\":2},{\"site\":17,\"database\":16,\"module\":916,\"id\":2583,\"order\":3},{\"site\":17,\"database\":16,\"module\":28,\"id\":79,\"order\":3},{\"site\":10,\"database\":9,\"module\":916,\"id\":2584,\"order\":3},{\"site\":10,\"database\":9,\"module\":28,\"id\":77,\"order\":3}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertQueryResultJson(queryName, result, 12);
  }

  // *****************************************************************************************************************//
  // VARIABLE TESTS
  // **************************************************************************************************************** //

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    Query name
   * @param result       Query result
   * @param expectedRows Expected rows number
   * @return Value list
   * @throws Exception Test error
   */
  private ArrayNode assertResultVariablesJson(String queryName, String result, int expectedRows) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(1, dataList.get("total").asInt());
    assertEquals(1, dataList.get("page").asInt());
    assertEquals(expectedRows, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(expectedRows, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    // Test all keys
    for (JsonNode element : dataListRows) {
      ObjectNode component = (ObjectNode) element;
      logger.debug(component.toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("-------------------------------------------");

    return dataListRows;
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseQueryVariableStringNull() throws Exception {
    String queryName = "VariableStringNull";
    String variables = "\"stringNull\":null";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"value\":\"adminflare\"},{\"value\":\"amazonia\"},{\"value\":\"asphalt\"},{\"value\":\"clean\"},{\"value\":\"default\"},{\"value\":\"dust\"},{\"value\":\"eclipse\"},{\"value\":\"fresh\"},{\"value\":\"frost\"},{\"value\":\"grass\"},{\"value\":\"purple-hills\"},{\"value\":\"silver\"},{\"value\":\"sky\"},{\"value\":\"sunny\"},{\"value\":\"sunset\"},{\"value\":\"white\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 16);
  }

  @Test
  void testDatabaseQueryRequestBodyStringNullContracts() throws Exception {
    String queryName = "RequestBodyStringContract";
    String variables = "\"string\":null,\"stringN\":null";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertEquals("", row.get("string").asString());
    assertTrue(row.get("stringN").isNull());
  }

  @Test
  void testDatabaseQueryRequestBodyStringEmptyContracts() throws Exception {
    String queryName = "RequestBodyStringContract";
    String variables = "\"string\":\"\",\"stringN\":\"\"";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertEquals("", row.get("string").asString());
    assertEquals("", row.get("stringN").asString());
  }

  @Test
  void testDatabaseQueryRequestBodyNumericValuesFromJsonNumber() throws Exception {
    String queryName = "RequestBodyNumericContract";
    String variables = "\"integerValue\":7,\"longValue\":2147483648,\"doubleValue\":10.5,\"floatValue\":2.25";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertEquals(7, row.get("integerValue").asInt());
    assertEquals(2147483648L, row.get("longValue").asLong());
    assertEquals(10.5d, row.get("doubleValue").asDouble(), 0.001d);
    assertEquals(2.25d, row.get("floatValue").asDouble(), 0.001d);
  }

  @Test
  void testDatabaseQueryRequestBodyNumericValuesFromNumericString() throws Exception {
    String queryName = "RequestBodyNumericContract";
    String variables = "\"integerValue\":\"7\",\"longValue\":\"2147483648\",\"doubleValue\":\"10.5\",\"floatValue\":\"2.25\"";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertEquals(7, row.get("integerValue").asInt());
    assertEquals(2147483648L, row.get("longValue").asLong());
    assertEquals(10.5d, row.get("doubleValue").asDouble(), 0.001d);
    assertEquals(2.25d, row.get("floatValue").asDouble(), 0.001d);
  }

  @Test
  void testDatabaseQueryRequestBodyNumericEmptyStringBecomesNull() throws Exception {
    String queryName = "RequestBodyNumericContract";
    String variables = "\"integerValue\":\"\",\"longValue\":\"\",\"doubleValue\":\"\",\"floatValue\":\"\"";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertTrue(row.get("integerValue").isNull());
    assertTrue(row.get("longValue").isNull());
    assertTrue(row.get("doubleValue").isNull());
    assertTrue(row.get("floatValue").isNull());
  }

  @Test
  void testDatabaseQueryRequestBodyTemporalValues() throws Exception {
    String queryName = "RequestBodyTemporalContract";
    String variables = "\"dateValue\":\"22/10/3100\",\"timestampValue\":\"23/10/1978 15:03:01.000\"";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertEquals("22/10/3100", row.get("dateValue").asString());
    assertEquals("23/10/1978 15:03:01", row.get("timestampValue").asString());
  }

  @Test
  void testDatabaseQueryRequestBodyTemporalEmptyStringBecomesNull() throws Exception {
    String queryName = "RequestBodyTemporalContract";
    String variables = "\"dateValue\":\"\",\"timestampValue\":\"\"";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertTrue(row.get("dateValue").isNull());
    assertTrue(row.get("timestampValue").isNull());
  }

  @Test
  void testDatabaseQueryRequestBodyTemporalNullPreserved() throws Exception {
    String queryName = "RequestBodyTemporalContract";
    String variables = "\"dateValue\":null,\"timestampValue\":null";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 1);
    ObjectNode row = (ObjectNode) rows.get(0);

    assertTrue(row.get("dateValue").isNull());
    assertTrue(row.get("timestampValue").isNull());
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringHash() throws Exception {
    String queryName = "VariableStringHash";
    String variables = "";
    String hashPbkResult = encodeService.encodePBKDF2WithHmacSHA1("prueba");
    String hashEncryptResult = encodeService.encryptRipEmd160("prueba");
    String hashRipEmdResult = EncodeService.encodeRipEmd160("prueba");
    String hashShaResult = encodeService.hash(EncodeService.HashingAlgorithms.SHA_256, "prueba");
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"hashEncrypt\":\"" + hashEncryptResult + "\",\"l1_nom\":\"test\",\"hashPbk\":\"" + hashPbkResult + "\",\"hashRipemd\":\"" + hashRipEmdResult + "\",\"hashSha\":\"" + hashShaResult + "\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableDate() throws Exception {
    String queryName = "VariableDate";
    String variables = "\"date\":\"22/10/3100\"";
    setParameter("date", "22/03/2011");
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"date\":\"23/10/1978\",\"dateParameter\":\"22/10/3100\",\"sessionDate\":\"22/03/2011\",\"Als\":\"Theme test\",\"id\":1,\"timestamp\":\"23/10/1978 15:03:01\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  /**
   * Test a date list as parameter for a Java Service
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseServiceDateList() throws Exception {
    String queryName = "VariableDateList";
    String variables = "\"FilDat\":[\"11/03/1921\",\"15/01/1988\",\"28/04/2007\",\"18/06/2017\",\"10/05/2019\",\"22/10/3100\"]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":11,\"rows\":[{\"date\":\"11/03/1921\",\"id\":1},{\"date\":\"15/01/1988\",\"id\":2},{\"date\":\"28/04/2007\",\"id\":3},{\"date\":\"18/06/2017\",\"id\":4},{\"date\":\"10/05/2019\",\"id\":5},{\"date\":\"22/10/3100\",\"id\":6},{\"date\":\"23/10/1978\",\"id\":7},{\"date\":null,\"id\":8},{\"date\":null,\"id\":9},{\"date\":null,\"id\":10},{\"date\":null,\"id\":11}]}}},{\"type\":\"end-load\",\"parameters\":{}},{\"type\":\"replace-columns\",\"target\":\"GrdMus\",\"parameters\":{\"columns\":[{\"actions\":[],\"align\":\"right\",\"autoload\":false,\"charlength\":20,\"checkEmpty\":false,\"checkInitial\":true,\"checked\":false,\"contextMenu\":[],\"dependencies\":[],\"elementList\":[],\"elementType\":\"Column\",\"frozen\":false,\"hidden\":false,\"label\":\"BUTTON_NEW ELEMENT_TYPE_COLUMN 1\",\"loadAll\":false,\"movable\":true,\"name\":\"GrdMus-newColumn1\",\"optional\":false,\"printable\":true,\"readonly\":false,\"required\":false,\"sendable\":true,\"sortable\":true,\"strict\":true,\"value\":\"1\",\"visible\":true},{\"actions\":[],\"align\":\"center\",\"autoload\":false,\"charlength\":20,\"checkEmpty\":false,\"checkInitial\":true,\"checked\":false,\"component\":\"icon\",\"contextMenu\":[],\"dependencies\":[],\"elementList\":[],\"elementType\":\"Column\",\"frozen\":false,\"hidden\":false,\"label\":\"BUTTON_NEW ELEMENT_TYPE_COLUMN 2\",\"loadAll\":false,\"movable\":true,\"name\":\"GrdMus-newColumn2\",\"optional\":false,\"printable\":true,\"readonly\":false,\"required\":false,\"sendable\":true,\"sortable\":true,\"strict\":true,\"value\":\"aaaa\",\"visible\":true}]}},{\"type\":\"fill\",\"target\":\"GrdMus\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":11,\"rows\":[{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":1,\"GrdMus-newColumn1\":\"1921-03-11@00:00:00.000+0000\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":2,\"GrdMus-newColumn1\":\"1988-01-15@00:00:00.000+0100\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":3,\"GrdMus-newColumn1\":\"2007-04-28@00:00:00.000+0200\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":4,\"GrdMus-newColumn1\":\"2017-06-18@00:00:00.000+0200\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":5,\"GrdMus-newColumn1\":\"2019-05-10@00:00:00.000+0200\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":6,\"GrdMus-newColumn1\":\"3100-10-22@00:00:00.000+0200\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":7,\"GrdMus-newColumn1\":\"1978-10-23@00:00:00.000+0100\"},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":8},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":9},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":10},{\"GrdMus-newColumn2\":{\"value\":\"icono\",\"icon\":\"fa-check\",\"style\":\"text-success\"},\"id\":11}]}}}]";
    logger.warn("LAUNCHED testDatabaseServiceDateList");
    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 11);
  }


  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableSystemDate() throws Exception {
    String queryName = "VariableSystemDate";
    String variables = "";

    String result = performRequest(queryName, variables, DATABASE);

    ArrayNode data = assertResultVariablesJson(queryName, result, 1);

    // Retrieve output values
    ObjectNode firstRow = (ObjectNode) data.get(0);
    String date = firstRow.get("date").asString();
    String time = firstRow.get("time").asString();
    String timestamp = firstRow.get("timestamp").asString();

    // Check current date vs retrieved date. The values are wall-clock times without offset: read them as their earliest
    // instant, so the repeated hour when summer time ends is not taken as one hour in the future
    Instant currentDate = Instant.now();
    ZoneId zone = ZoneId.systemDefault();
    Instant parsedDate = WallClockTime.earliestInstant(WallClockTime.parse(date, time), zone);
    logger.debug("Retrieved date: " + parsedDate + " - Current date: " + currentDate);
    logger.debug("Difference between dates: " + Duration.between(parsedDate, currentDate).toMillis());

    Instant parsedTimestamp = WallClockTime.earliestInstant(WallClockTime.parseTimestamp(timestamp), zone);
    logger.debug("Difference between timestamp: " + Duration.between(parsedTimestamp, currentDate).toMillis());

    // Check that the retrieved values are not later than now (less than a second ahead)
    assertTrue(Duration.between(currentDate, parsedDate).toMillis() < 1000);
    assertTrue(Duration.between(currentDate, parsedTimestamp).toMillis() < 1000);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableNull() throws Exception {
    String queryName = "VariableNull";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"null\":null,\"l1_nom\":\"test\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseOperationNullIf() throws Exception {
    String queryName = "OperationNullIf";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"null\":\"default\",\"Nam\":\"default\",\"id\":1},{\"null\":\"purple-hills\",\"Nam\":\"purple-hills\",\"id\":2},{\"null\":\"sunny\",\"Nam\":\"sunny\",\"id\":3},{\"null\":null,\"Nam\":\"sunset\",\"id\":4}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    logger.warn(result);
    assertResultVariablesJson(queryName, result, 4);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableObject() throws Exception {
    String queryName = "VariableObject";
    String variables = "\"object\":{\"total\":1,\"page\":1,\"records\":1}";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"l1_nom\":\"test\",\"object\":\"{\\\"total\\\":1,\\\"page\\\":1,\\\"records\\\":1}\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  @Test
  void testDatabaseQueryUsesVariableNameFromRequestBody() throws Exception {
    String queryName = "ContractQueryVariableByName";
    String variables = "\"frontendThemeName\":\"sunset\"";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"IdeThm\":1,\"Nam\":\"sunset\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  @Test
  void testDatabaseQueryUsesVariableNameFromRequestBodyWithNoMatches() throws Exception {
    String queryName = "ContractQueryVariableByName";
    String variables = "\"frontendThemeName\":\"does-not-exist\"";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":0,\"rows\":[]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 0);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableProperty() throws Exception {
    String propertyValue = "awe-boot";
    String queryName = "VariableProperty";
    String variables = "\"object\":{\"total\":1,\"page\":1,\"records\":1}";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"l1_nom\":\"test\",\"property\":\"" + propertyValue + "\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, propertyValue, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableOptionalFilter() throws Exception {
    String queryName = "VariableOptionalFilter";
    String variables = "\"var1\":null,\"var2\":1";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"l1_nom\":\"test\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableOptional() throws Exception {
    String queryName = "VariableOptional";
    String variables = "\"var1\":1";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":0,\"rows\":[]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 0);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableOptionalWithValue() throws Exception {
    String queryName = "VariableOptional";
    String variables = "\"var1\":null,\"var2\":1";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"l1_nom\":\"test\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseVariableList() throws Exception {
    String queryName = "VariableList";
    String variables = "\"list1\":null,\"list2\":[\"1\",\"2\",\"3\",\"4\"],\"list3\":[],\"list4\":[1,3,4,5]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":2,\"rows\":[{\"l1_nom\":\"test\"},{\"l1_nom\":\"jorgito\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 2);
  }

  @Test
  void testDatabaseVariableListOptionalArraysAreOmittedWhenEmpty() throws Exception {
    String queryName = "VariableList";
    String variables = "\"list1\":[],\"list2\":[],\"list3\":[],\"list4\":[1,3,4,5]";

    String result = performRequest(queryName, variables, DATABASE);
    ArrayNode rows = assertResultVariablesJson(queryName, result, 2);

    Set<String> actualNames = StreamSupport.stream(rows.spliterator(), false)
      .map(row -> row.get("l1_nom").asString())
      .collect(Collectors.toSet());

    assertEquals(Set.of("test", "jorgito"), actualNames);
  }

  @Test
  void testDatabaseVariableListEmptyNonOptionalReturnsRealError() throws Exception {
    String queryName = "VariableList";
    String variables = "\"list1\":[],\"list2\":[],\"list3\":[],\"list4\":[]";

    String result = performRequest(queryName, variables, DATABASE);
    assertQueryErrorMessage(result, "Error generating SQL filter",
      "If a list can be empty, use optional in filter");
  }

  /**
   * Test of filter in subquery
   *
   * @throws Exception Test error
   */
  @Test
  void testFilterInSubQuery() throws Exception {
    String queryName = "FilterInSubQuery";
    String variables = "\"test\":[\"test\",\"jaimito\",\"juanito\",\"jorgito\"]";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":4,\"rows\":[{\"l1_nom\":\"test\"},{\"l1_nom\":\"jorgito\"},{\"l1_nom\":\"jaimito\"},{\"l1_nom\":\"juanito\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultVariablesJson(queryName, result, 4);
  }

  // *****************************************************************************************************************//
  // SERVICE TESTS
  // **************************************************************************************************************** //

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    Query name
   * @param result       result
   * @param expectedRows Expected rows
   * @return Result list
   * @throws Exception Test error
   */
  private ArrayNode assertResultServiceJson(String queryName, String result, int expectedRows) throws Exception {
    return assertResultServiceJson(queryName, result, expectedRows, 1, 1, expectedRows);
  }

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    query name
   * @param result       result
   * @param expectedRows Expected rows
   * @param page         page
   * @param totalPages   total pages
   * @param records      records
   * @return Record list
   * @throws Exception Test error
   */
  private ArrayNode assertResultServiceJson(String queryName, String result, int expectedRows, int page, int totalPages, int records) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(totalPages, dataList.get("total").asInt());
    assertEquals(page, dataList.get("page").asInt());
    assertEquals(records, dataList.get("records").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(expectedRows, dataListRows.size());

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    logger.debug("--------------------------------------------------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("--------------------------------------------------------------------------------------");

    return dataListRows;
  }

  private void testDatabaseRequest(String query, String variables, String expected, Integer expectedRows) throws Exception {
    assertResultJson(query, performRequest(query, variables, DATABASE, expected), expectedRows);
  }

  private void assertQueryErrorMessage(String result, String expectedTitle, String expectedMessageFragment) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode endLoad = (ObjectNode) resultList.get(0);
    assertEquals("end-load", endLoad.get("type").stringValue());

    ObjectNode messageAction = (ObjectNode) resultList.get(1);
    assertEquals("message", messageAction.get("type").stringValue());

    ObjectNode parameters = (ObjectNode) messageAction.get("parameters");
    assertEquals("error", parameters.get("type").asString());
    assertEquals(expectedTitle, parameters.get("title").asString());
    assertTrue(parameters.get("message").asString().contains(expectedMessageFragment));
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseDatalistNoParams() throws Exception {
    testDatabaseRequest(
      "DatalistNoParams",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"id\":1,\"value\":\"0\"},{\"id\":2,\"value\":\"1\"},{\"id\":3,\"value\":\"2\"}]}}},{\"type\":\"end-load\"}]",
      3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayNoParams() throws Exception {
    testDatabaseRequest(
      "StringArrayNoParams",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":3,\"rows\":[{\"id\":1,\"value\":\"a\"},{\"id\":2,\"value\":\"b\"},{\"id\":3,\"value\":\"c\"}]}}},{\"type\":\"end-load\"}]",
      3);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayTwoStringsParams() throws Exception {
    testDatabaseRequest(
      "ServiceQueryTwoParams",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"id\":1,\"IdeSitModDbsSrv\":\"QrySitModDbsOrd\",\"IdeSitSrv\":\"IdeSitModDbs,IdeSit,NamSit,IdeMod,NamMod,IdeDbs,Als,Ord\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayNumberParam() throws Exception {
    testDatabaseRequest(
      "StringArrayNumberParam",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"id\":1,\"value\":\"10\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayLongParam() throws Exception {
    testDatabaseRequest(
      "StringArrayLongParam",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"id\":1,\"value\":\"10\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayDoubleParam() throws Exception {
    testDatabaseRequest(
      "StringArrayDoubleParam",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"id\":1,\"value\":\"10.0\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayFloatParam() throws Exception {
    testDatabaseRequest(
      "StringArrayFloatParam",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"id\":1,\"value\":\"10.0\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseStringArrayBooleanParam() throws Exception {
    testDatabaseRequest(
      "StringArrayBooleanParam",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"id\":1,\"value\":\"true\"}]}}},{\"type\":\"end-load\"}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabasePagination() throws Exception {
    String queryName = "SimplePaginationService";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":3,\"page\":1,\"records\":65,\"rows\":[{\"id\":1,\"value\":\"0\"},{\"id\":2,\"value\":\"1\"},{\"id\":3,\"value\":\"2\"},{\"id\":4,\"value\":\"3\"},{\"id\":5,\"value\":\"4\"},{\"id\":6,\"value\":\"5\"},{\"id\":7,\"value\":\"6\"},{\"id\":8,\"value\":\"7\"},{\"id\":9,\"value\":\"8\"},{\"id\":10,\"value\":\"9\"},{\"id\":11,\"value\":\"10\"},{\"id\":12,\"value\":\"11\"},{\"id\":13,\"value\":\"12\"},{\"id\":14,\"value\":\"13\"},{\"id\":15,\"value\":\"14\"},{\"id\":16,\"value\":\"15\"},{\"id\":17,\"value\":\"16\"},{\"id\":18,\"value\":\"17\"},{\"id\":19,\"value\":\"18\"},{\"id\":20,\"value\":\"19\"},{\"id\":21,\"value\":\"20\"},{\"id\":22,\"value\":\"21\"},{\"id\":23,\"value\":\"22\"},{\"id\":24,\"value\":\"23\"},{\"id\":25,\"value\":\"24\"},{\"id\":26,\"value\":\"25\"},{\"id\":27,\"value\":\"26\"},{\"id\":28,\"value\":\"27\"},{\"id\":29,\"value\":\"28\"},{\"id\":30,\"value\":\"29\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 30, 1, 3, 65);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabasePaginationMax10() throws Exception {
    String queryName = "SimplePaginationService";
    String variables = "\"max\": 10";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":7,\"page\":1,\"records\":65,\"rows\":[{\"id\":1,\"value\":\"0\"},{\"id\":2,\"value\":\"1\"},{\"id\":3,\"value\":\"2\"},{\"id\":4,\"value\":\"3\"},{\"id\":5,\"value\":\"4\"},{\"id\":6,\"value\":\"5\"},{\"id\":7,\"value\":\"6\"},{\"id\":8,\"value\":\"7\"},{\"id\":9,\"value\":\"8\"},{\"id\":10,\"value\":\"9\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 10, 1, 7, 65);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseManagedPagination() throws Exception {
    String queryName = "SimpleManagedPaginationService";
    String variables = "\"page\": 2, \"max\": 10";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":7,\"page\":2,\"records\":65,\"rows\":[{\"id\":1,\"value\":\"10\"},{\"id\":2,\"value\":\"11\"},{\"id\":3,\"value\":\"12\"},{\"id\":4,\"value\":\"13\"},{\"id\":5,\"value\":\"14\"},{\"id\":6,\"value\":\"15\"},{\"id\":7,\"value\":\"16\"},{\"id\":8,\"value\":\"17\"},{\"id\":9,\"value\":\"18\"},{\"id\":10,\"value\":\"19\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 10, 2, 7, 65);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseManagedPaginationSQL_ON() throws Exception {
    String queryName = "test-data-pagination";
    String variables = "\"page\": 5, \"max\": 50";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":120,\"page\":5,\"records\":6000,\"rows\":[{\"name\":\"test\",\"id\":1,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":2,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":3,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":4,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":5,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":6,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":7,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":8,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":9,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":10,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":11,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":12,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":13,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":14,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":15,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":16,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":17,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":18,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":19,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":20,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":21,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":22,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":23,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":24,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":25,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":26,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":27,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":28,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":29,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":30,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":31,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":32,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":33,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":34,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":35,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":36,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":37,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":38,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":39,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":40,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":41,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":42,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":43,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":44,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":45,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":46,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":47,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":48,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":49,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":50,\"email\":\"Theme test\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 50, 5, 120, 6000);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseManagedPaginationSQL_OFF() throws Exception {
    String queryName = "test-data-pagination-no-managed";
    String variables = "\"page\": 5, \"max\": 50";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":120,\"page\":5,\"records\":6000,\"rows\":[{\"name\":\"test\",\"id\":1,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":2,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":3,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":4,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":5,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":6,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":7,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":8,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":9,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":10,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":11,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":12,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":13,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":14,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":15,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":16,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":17,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":18,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":19,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":20,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":21,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":22,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":23,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":24,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":25,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":26,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":27,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":28,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":29,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":30,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":31,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":32,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":33,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":34,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":35,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":36,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":37,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":38,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":39,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":40,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":41,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":42,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":43,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":44,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":45,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":46,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":47,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":48,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":49,\"email\":\"Theme test\"},{\"name\":\"test\",\"id\":50,\"email\":\"Theme test\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 50, 5, 120, 6000);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testRowNumber() throws Exception {
    assumeTrue(isInMemoryDatabase());
    testDatabaseRequest(
      "testRowNumber",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1,\"rowNumber\":1},{\"name\":\"jaimito\",\"id\":2,\"rowNumber\":2},{\"name\":\"jorgito\",\"id\":3,\"rowNumber\":3},{\"name\":\"juanito\",\"id\":4,\"rowNumber\":4},{\"name\":\"test\",\"id\":5,\"rowNumber\":5}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testCaseOver() throws Exception {
    assumeTrue(isInMemoryDatabase());
    testDatabaseRequest(
      "testCaseOver",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1,\"value\":0},{\"name\":\"jaimito\",\"id\":2,\"value\":0},{\"name\":\"jorgito\",\"id\":3,\"value\":1},{\"name\":\"juanito\",\"id\":4,\"value\":0},{\"name\":\"test\",\"id\":5,\"value\":2}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testRowNumberWithOperation() throws Exception {
    assumeTrue(isInMemoryDatabase());
    testDatabaseRequest(
      "testRowNumberWithOperation",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1,\"rowNumber\":2},{\"name\":\"jaimito\",\"id\":2,\"rowNumber\":3},{\"name\":\"jorgito\",\"id\":3,\"rowNumber\":4},{\"name\":\"juanito\",\"id\":4,\"rowNumber\":5},{\"name\":\"test\",\"id\":5,\"rowNumber\":6}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of POWER operation of one field
   *
   * @throws Exception Test error
   */
  @Test
  void testPowerOfFieldOperation() throws Exception {
    assumeTrue(isInMemoryDatabase());
    testDatabaseRequest(
      "testPowerOfFieldOperation",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"powerField\":2.0,\"name\":\"donald\",\"id\":1},{\"powerField\":4.0,\"name\":\"jaimito\",\"id\":2},{\"powerField\":8.0,\"name\":\"jorgito\",\"id\":3},{\"powerField\":16.0,\"name\":\"juanito\",\"id\":4},{\"powerField\":32.0,\"name\":\"test\",\"id\":5}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of ROUND operation
   * Round to nearest integer
   *
   * @throws Exception Test error
   */
  @Test
  void testRoundFieldOperation() throws Exception {
    assumeTrue(isInMemoryDatabase());
    testDatabaseRequest(
      "testRoundField",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"name\":\"donald\",\"roundField\":2,\"id\":1}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      1);
  }

  /**
   * Test of ROUND operation
   * Round to a decimal places
   *
   * @throws Exception Test error
   */
  @Test
  void testRoundFieldOperationWithDecimals() throws Exception {
    assumeTrue(isInMemoryDatabase());
    testDatabaseRequest(
      "testRoundFieldWithDecimals",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"name\":\"donald\",\"roundField\":2.13,\"id\":1}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      1);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testNullIf() throws Exception {
    testDatabaseRequest(
      "testNullIf",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1,\"nullif\":\"donald\"},{\"name\":\"jaimito\",\"id\":2,\"nullif\":\"jaimito\"},{\"name\":\"jorgito\",\"id\":3,\"nullif\":\"jorgito\"},{\"name\":\"juanito\",\"id\":4,\"nullif\":\"juanito\"},{\"name\":\"test\",\"id\":5,\"nullif\":null}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testSum1() throws Exception {
    testDatabaseRequest(
      "testSum1",
      "",
      "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":16,\"rows\":[{\"sum1\":1,\"sum2\":1,\"id\":1},{\"sum1\":1,\"sum2\":1,\"id\":2},{\"sum1\":1,\"sum2\":1,\"id\":3},{\"sum1\":1,\"sum2\":1,\"id\":4},{\"sum1\":1,\"sum2\":1,\"id\":5},{\"sum1\":1,\"sum2\":1,\"id\":6},{\"sum1\":1,\"sum2\":1,\"id\":7},{\"sum1\":1,\"sum2\":1,\"id\":8},{\"sum1\":1,\"sum2\":1,\"id\":9},{\"sum1\":1,\"sum2\":1,\"id\":10},{\"sum1\":1,\"sum2\":1,\"id\":11},{\"sum1\":1,\"sum2\":1,\"id\":12},{\"sum1\":1,\"sum2\":1,\"id\":13},{\"sum1\":1,\"sum2\":1,\"id\":14},{\"sum1\":1,\"sum2\":1,\"id\":15},{\"sum1\":1,\"sum2\":1,\"id\":16}]}}},{\"type\":\"end-load\",\"parameters\":{}}]",
      16);
  }

  /**
   * Test of launchAction method, of class ActionController.
   * Launches an exception
   *
   * @throws Exception Test error
   */
  @Test
  void testOverPartitionOrderNotSupported() throws Exception {
    String queryName = "testOverPartitionOrder";
    assumeTrue(isInMemoryDatabase());
    performRequest(queryName, "", DATABASE);
  }


  /**
   * Test of launchAction method, of class ActionController.
   * To be launched when launching tests on ORACLE, SQLSERVER or MYSQL databases
   *
   * @throws Exception Test error
   */
  @Test
  void testOverPartitionOrder() throws Exception {
    String queryName = "testOverPartitionOrder";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1,\"rowNumber\":\"donald\",\"rankValue\":1},{\"name\":\"jaimito\",\"id\":2,\"rowNumber\":\"jaimito\",\"rankValue\":1},{\"name\":\"jorgito\",\"id\":3,\"rowNumber\":\"jorgito\",\"rankValue\":1},{\"name\":\"juanito\",\"id\":4,\"rowNumber\":\"juanito\",\"rankValue\":1},{\"name\":\"test\",\"id\":5,\"rowNumber\":null,\"rankValue\":1}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";
    assumeTrue(!isHSQLDatabase());
    String result = performRequest(queryName, "", DATABASE, expected);
    assertResultJson(queryName, result, 5);
  }

  /**
   * Test of launchAction method, of class ActionController.
   * To be launched when launching tests on ORACLE, SQLSERVER or MYSQL databases
   *
   * @throws Exception Test error
   */
  @Test
  void testOverPartitionOrderOperation() throws Exception {
    String queryName = "testOverPartitionOrderOperation";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":5,\"rows\":[{\"name\":\"donald\",\"id\":1,\"rowNumber\":2},{\"name\":\"jaimito\",\"id\":2,\"rowNumber\":4},{\"name\":\"jorgito\",\"id\":3,\"rowNumber\":6},{\"name\":\"juanito\",\"id\":4,\"rowNumber\":8},{\"name\":\"test\",\"id\":5,\"rowNumber\":10}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";
    assumeTrue(!isHSQLDatabase());
    String result = performRequest(queryName, "", DATABASE, expected);
    assertResultJson(queryName, result, 5);
  }

  // *****************************************************************************************************************//
  // INITIAL LOAD TESTS
  // **************************************************************************************************************** //

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  @WithAnonymousUser
  void testCheckInitialQueryTarget() throws Exception {
    MvcResult mvcResult = mockMvc.perform(post("/screen-data/test-initial-load")
        .with(csrf())
        .content("{\"view\":\"base\"}")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk())
      .andReturn();
    String result = mvcResult.getResponse().getContentAsString();

    ObjectNode screenData = (ObjectNode) objectMapper.readTree(result);
    assertEquals(0, screenData.get("actions").size());
    assertEquals(0, screenData.get("messages").size());
    ArrayNode screenDataComponents = (ArrayNode) screenData.get("components");
    assertEquals(5, screenDataComponents.size());
    assertEquals("TestInitialLoad", screenData.get("screen").get("name").stringValue());
    assertEquals("test-initial-load", screenData.get("screen").get("option").stringValue());

    // Test all keys
    for (JsonNode element : screenDataComponents) {
      ObjectNode component = (ObjectNode) element;
      String key = component.get("id").asString();
      logger.debug(key + ": " + component.get("model").get("selected").toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + screenDataComponents.size() + " component in the screen " + screenData.get("screen").get("name"));
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  @WithMockUser(username = "LaloElMalo", roles = {"ADMIN", "USER"})
  void testCheckInitialQuerySelectedValues() throws Exception {
    setParameter("user", "LaloElMalo");
    MvcResult mvcResult = mockMvc.perform(post("/screen-data/test-initial-values")
        .with(csrf())
        .content("{\"view\":\"base\"}")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .session(session))
      .andExpect(status().isOk())
      .andReturn();
    String result = mvcResult.getResponse().getContentAsString();

    ObjectNode screenData = (ObjectNode) objectMapper.readTree(result);

    assertEquals(0, screenData.get("actions").size());
    assertEquals(0, screenData.get("messages").size());
    ArrayNode screenDataComponents = (ArrayNode) screenData.get("components");
    assertEquals(9, screenDataComponents.size());
    assertEquals("TestInitialValues", screenData.get("screen").get("name").stringValue());
    assertEquals("test-initial-values", screenData.get("screen").get("option").stringValue());

    // Test all keys
    for (JsonNode element : screenDataComponents) {
      ObjectNode component = (ObjectNode) element;
      String key = component.get("id").asString();
      logger.debug(key + ": " + component.get("model").get("selected").toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + screenDataComponents.size() + " component in the screen " + screenData.get("screen").get("name"));
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  @WithAnonymousUser
  void testCheckInitialVariables() throws Exception {
    String parameters = "\"SelectEnum\":\"1\",\"SelectQuery\":\"2\",\"InitialLoadValue\":\"otra\",\"StaticValue\":\"variableStatic\",\"SessionValue\":\"variableSession\",\"PropertyValue\":\"variableProperty\",";
    MvcResult mvcResult = mockMvc.perform(post("/screen-data/test-initial-values")
        .with(csrf())
        .content("{" + parameters + "\"view\":\"base\"}")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk())
      .andReturn();
    String result = mvcResult.getResponse().getContentAsString();
    logger.info(("AYUDA:" + result));

    ObjectNode screenData = (ObjectNode) objectMapper.readTree(result);

    assertEquals(0, screenData.get("actions").size());
    assertEquals(0, screenData.get("messages").size());
    ArrayNode screenDataComponents = (ArrayNode) screenData.get("components");
    assertEquals(9, screenDataComponents.size());
    assertEquals("TestInitialValues", screenData.get("screen").get("name").stringValue());
    assertEquals("test-initial-values", screenData.get("screen").get("option").stringValue());

    // Test all keys
    for (JsonNode element : screenDataComponents) {
      ObjectNode component = (ObjectNode) element;
      String key = component.get("id").asString();
      logger.debug(key + ": " + component.get("model").get("selected").toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + screenDataComponents.size() + " component in the screen " + screenData.get("screen").get("name"));
    logger.debug("-------------------------------------------");
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  @WithAnonymousUser
  void testCheckInitialQueryTargetVariables() throws Exception {
    String parameters = "\"SelectEnum\":\"1\",\"SelectQuery\":\"2\",\"InitialLoadValue\":\"otra\",\"StaticValue\":\"variableStatic\",\"SessionValue\":\"variableSession\",\"PropertyValue\":\"variableProperty\",";
    MvcResult mvcResult = mockMvc.perform(post("/screen-data/test-initial-values-load")
        .with(csrf())
        .content("{" + parameters + "\"view\":\"base\"}")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk())
      .andReturn();
    String result = mvcResult.getResponse().getContentAsString();

    ObjectNode screenData = (ObjectNode) objectMapper.readTree(result);

    assertEquals(0, screenData.get("actions").size());
    assertEquals(0, screenData.get("messages").size());
    ArrayNode screenDataComponents = (ArrayNode) screenData.get("components");
    assertEquals(10, screenDataComponents.size());
    assertEquals("TestInitialValuesLoad", screenData.get("screen").get("name").stringValue());
    assertEquals("test-initial-values-load", screenData.get("screen").get("option").stringValue());

    ObjectNode hydratedSuggest = findScreenComponent(screenDataComponents, "ComponentSuggestCheckInitial");
    assertEquals("3", hydratedSuggest.get("model").get("selected").get(0).asString());
    assertEquals(1, hydratedSuggest.get("model").get("values").size());
    assertEquals("3", hydratedSuggest.get("model").get("values").get(0).get("value").asString());
    assertTrue(!hydratedSuggest.get("model").get("values").get(0).get("label").asString().isBlank());

    ObjectNode unresolvedSuggest = findScreenComponent(screenDataComponents, "ComponentSuggestCheckInitialMissing");
    assertEquals("999", unresolvedSuggest.get("model").get("selected").get(0).asString());
    assertEquals(0, unresolvedSuggest.get("model").get("values").size());

    // Test all keys
    for (JsonNode element : screenDataComponents) {
      ObjectNode component = (ObjectNode) element;
      String key = component.get("id").asString();
      logger.debug(key + ": " + component.get("model").get("selected").toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + screenDataComponents.size() + " component in the screen " + screenData.get("screen").get("name"));
    logger.debug("-------------------------------------------");
  }

  private ObjectNode findScreenComponent(ArrayNode screenDataComponents, String componentId) {
    return StreamSupport.stream(screenDataComponents.spliterator(), false)
      .map(ObjectNode.class::cast)
      .filter(component -> componentId.equals(component.get("id").asString()))
      .findFirst()
      .orElseThrow(() -> new AssertionError("Missing component " + componentId));
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseGridsAndChartScreen() throws Exception {
    setParameter("restriction", "administrator");
    MvcResult mvcResult = mockMvc.perform(post("/screen-data/grid-and-chart")
                    .session(session)
                    .with(csrf())
                    .content("{\"view\":\"report\"}")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk())
      .andReturn();
    String result = mvcResult.getResponse().getContentAsString();
    logger.warn(result);
    ObjectNode screenData = (ObjectNode) objectMapper.readTree(result);

    // Only the state of the favourite button of the header (#1075)
    assertEquals(3, screenData.get("actions").size());
    assertEquals("favourite", screenData.get("actions").get(0).get("address").get("component").stringValue());
    assertEquals(0, screenData.get("messages").size());
    ArrayNode screenDataComponents = (ArrayNode) screenData.get("components");
    // The print dialog (PrnOpt) included in the screen has the rows to print criterion (#994)
    assertEquals(28, screenDataComponents.size());
    assertEquals("GrdChrPrn", screenData.get("screen").get("name").stringValue());
    assertEquals("grid-and-chart", screenData.get("screen").get("option").stringValue());

    // Test all keys
    for (JsonNode element : screenDataComponents) {
      ObjectNode component = (ObjectNode) element;
      String key = component.get("id").asString();
      logger.debug(key + ": " + component.get("model").get("selected").toString());
    }

    logger.debug("-------------------------------------------");
    logger.debug("There are " + screenDataComponents.size() + " component in the screen " + screenData.get("screen").get("name"));
    logger.debug("-------------------------------------------");
  }

  // *****************************************************************************************************************//
  // ENUM TESTS
  // **************************************************************************************************************** //

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    Query name
   * @param result       Query result
   * @param expectedRows Expected rows
   * @return Result data lines
   * @throws Exception Test error
   */
  private ArrayNode assertResultEnumJson(String queryName, String result, int expectedRows) throws Exception {
    return assertResultServiceJson(queryName, result, expectedRows, 1, 1, expectedRows);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseSimpleEnum() throws Exception {
    String queryName = "SimpleEnum";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":2,\"rows\":[{\"id\":1,\"value\":\"0\",\"label\":\"ENUM_NO\"},{\"id\":2,\"value\":\"1\",\"label\":\"ENUM_YES\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 2);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseLongerEnum() throws Exception {
    String queryName = "LongerEnum";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":3,\"page\":1,\"records\":88,\"rows\":[{\"id\":1,\"value\":\"required\",\"label\":\"ENUM_SCR_ATR_REQUIRED\"},{\"id\":2,\"value\":\"validation\",\"label\":\"ENUM_SCR_ATR_VALIDATION\"},{\"id\":3,\"value\":\"style\",\"label\":\"ENUM_SCR_ATR_STYLE\"},{\"id\":4,\"value\":\"label\",\"label\":\"ENUM_SCR_ATR_LABEL\"},{\"id\":5,\"value\":\"value\",\"label\":\"ENUM_SCR_ATR_VALUE\"},{\"id\":6,\"value\":\"session\",\"label\":\"ENUM_SCR_ATR_SESSION\"},{\"id\":7,\"value\":\"variable\",\"label\":\"ENUM_SCR_ATR_VARIABLE\"},{\"id\":8,\"value\":\"componentType\",\"label\":\"ENUM_SCR_ATR_COMPONENT\"},{\"id\":9,\"value\":\"initialLoad\",\"label\":\"ENUM_SCR_ATR_INITLOAD\"},{\"id\":10,\"value\":\"numberFormat\",\"label\":\"ENUM_SCR_ATR_NUMFORMAT\"},{\"id\":11,\"value\":\"capitalize\",\"label\":\"ENUM_SCR_ATR_CAPITALIZE\"},{\"id\":12,\"value\":\"visible\",\"label\":\"ENUM_SCR_ATR_VISIBLE\"},{\"id\":13,\"value\":\"readonly\",\"label\":\"ENUM_SCR_ATR_READONLY\"},{\"id\":14,\"value\":\"checked\",\"label\":\"ENUM_SCR_ATR_CHECKED\"},{\"id\":15,\"value\":\"strict\",\"label\":\"ENUM_SCR_ATR_STRICT\"},{\"id\":16,\"value\":\"serverAction\",\"label\":\"ENUM_SCR_ATR_SERVERACTION\"},{\"id\":17,\"value\":\"targetAction\",\"label\":\"ENUM_SCR_ATR_TARGETACTION\"},{\"id\":18,\"value\":\"message\",\"label\":\"ENUM_SCR_ATR_MESSAGE\"},{\"id\":19,\"value\":\"formule\",\"label\":\"ENUM_SCR_ATR_FORMULE\"},{\"id\":20,\"value\":\"optional\",\"label\":\"ENUM_SCR_ATR_OPTIONAL\"},{\"id\":21,\"value\":\"max\",\"label\":\"ENUM_SCR_ATR_MAX\"},{\"id\":22,\"value\":\"movable\",\"label\":\"ENUM_SCR_ATR_MOVABLE\"},{\"id\":23,\"value\":\"printable\",\"label\":\"ENUM_SCR_ATR_PRINTABLE\"},{\"id\":24,\"value\":\"unit\",\"label\":\"ENUM_SCR_ATR_UNIT\"},{\"id\":25,\"value\":\"checkEmpty\",\"label\":\"ENUM_SCR_ATR_CHECKEMPTY\"},{\"id\":26,\"value\":\"checkInitial\",\"label\":\"ENUM_SCR_ATR_CHECKINITIAL\"},{\"id\":27,\"value\":\"checkTarget\",\"label\":\"ENUM_SCR_ATR_CHECKTARGET\"},{\"id\":28,\"value\":\"specific\",\"label\":\"ENUM_SCR_ATR_SPECIFIC\"},{\"id\":29,\"value\":\"timeout\",\"label\":\"ENUM_SCR_ATR_TIMEOUT\"},{\"id\":30,\"value\":\"field\",\"label\":\"ENUM_SCR_ATR_FIELD\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 30, 1, 3, 88);
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testDatabaseLongerPaginatedEnum() throws Exception {
    String queryName = "LongerEnum";
    String variables = "\"max\": 45, \"page\": 1";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":2,\"page\":1,\"records\":88,\"rows\":[{\"id\":1,\"value\":\"required\",\"label\":\"ENUM_SCR_ATR_REQUIRED\"},{\"id\":2,\"value\":\"validation\",\"label\":\"ENUM_SCR_ATR_VALIDATION\"},{\"id\":3,\"value\":\"style\",\"label\":\"ENUM_SCR_ATR_STYLE\"},{\"id\":4,\"value\":\"label\",\"label\":\"ENUM_SCR_ATR_LABEL\"},{\"id\":5,\"value\":\"value\",\"label\":\"ENUM_SCR_ATR_VALUE\"},{\"id\":6,\"value\":\"session\",\"label\":\"ENUM_SCR_ATR_SESSION\"},{\"id\":7,\"value\":\"variable\",\"label\":\"ENUM_SCR_ATR_VARIABLE\"},{\"id\":8,\"value\":\"componentType\",\"label\":\"ENUM_SCR_ATR_COMPONENT\"},{\"id\":9,\"value\":\"initialLoad\",\"label\":\"ENUM_SCR_ATR_INITLOAD\"},{\"id\":10,\"value\":\"numberFormat\",\"label\":\"ENUM_SCR_ATR_NUMFORMAT\"},{\"id\":11,\"value\":\"capitalize\",\"label\":\"ENUM_SCR_ATR_CAPITALIZE\"},{\"id\":12,\"value\":\"visible\",\"label\":\"ENUM_SCR_ATR_VISIBLE\"},{\"id\":13,\"value\":\"readonly\",\"label\":\"ENUM_SCR_ATR_READONLY\"},{\"id\":14,\"value\":\"checked\",\"label\":\"ENUM_SCR_ATR_CHECKED\"},{\"id\":15,\"value\":\"strict\",\"label\":\"ENUM_SCR_ATR_STRICT\"},{\"id\":16,\"value\":\"serverAction\",\"label\":\"ENUM_SCR_ATR_SERVERACTION\"},{\"id\":17,\"value\":\"targetAction\",\"label\":\"ENUM_SCR_ATR_TARGETACTION\"},{\"id\":18,\"value\":\"message\",\"label\":\"ENUM_SCR_ATR_MESSAGE\"},{\"id\":19,\"value\":\"formule\",\"label\":\"ENUM_SCR_ATR_FORMULE\"},{\"id\":20,\"value\":\"optional\",\"label\":\"ENUM_SCR_ATR_OPTIONAL\"},{\"id\":21,\"value\":\"max\",\"label\":\"ENUM_SCR_ATR_MAX\"},{\"id\":22,\"value\":\"movable\",\"label\":\"ENUM_SCR_ATR_MOVABLE\"},{\"id\":23,\"value\":\"printable\",\"label\":\"ENUM_SCR_ATR_PRINTABLE\"},{\"id\":24,\"value\":\"unit\",\"label\":\"ENUM_SCR_ATR_UNIT\"},{\"id\":25,\"value\":\"checkEmpty\",\"label\":\"ENUM_SCR_ATR_CHECKEMPTY\"},{\"id\":26,\"value\":\"checkInitial\",\"label\":\"ENUM_SCR_ATR_CHECKINITIAL\"},{\"id\":27,\"value\":\"checkTarget\",\"label\":\"ENUM_SCR_ATR_CHECKTARGET\"},{\"id\":28,\"value\":\"specific\",\"label\":\"ENUM_SCR_ATR_SPECIFIC\"},{\"id\":29,\"value\":\"timeout\",\"label\":\"ENUM_SCR_ATR_TIMEOUT\"},{\"id\":30,\"value\":\"field\",\"label\":\"ENUM_SCR_ATR_FIELD\"},{\"id\":31,\"value\":\"width\",\"label\":\"ENUM_SCR_ATR_WIDTH\"},{\"id\":32,\"value\":\"charLength\",\"label\":\"ENUM_SCR_ATR_CHARLENGTH\"},{\"id\":33,\"value\":\"align\",\"label\":\"ENUM_SCR_ATR_ALIGN\"},{\"id\":34,\"value\":\"sortable\",\"label\":\"ENUM_SCR_ATR_SORTABLE\"},{\"id\":35,\"value\":\"hidden\",\"label\":\"ENUM_SCR_ATR_HIDDEN\"},{\"id\":36,\"value\":\"sendable\",\"label\":\"ENUM_SCR_ATR_SENDABLE\"},{\"id\":37,\"value\":\"summaryType\",\"label\":\"ENUM_SCR_ATR_SUMMARYTYPE\"},{\"id\":38,\"value\":\"formatter\",\"label\":\"ENUM_SCR_ATR_FORMATTER\"},{\"id\":39,\"value\":\"formatOptions\",\"label\":\"ENUM_SCR_ATR_FORMATOPTIONS\"},{\"id\":40,\"value\":\"frozen\",\"label\":\"ENUM_SCR_ATR_FROZEN\"},{\"id\":41,\"value\":\"position\",\"label\":\"ENUM_SCR_ATR_POSITION\"},{\"id\":42,\"value\":\"autoload\",\"label\":\"ENUM_SCR_ATR_AUTOLOAD\"},{\"id\":43,\"value\":\"totalize\",\"label\":\"ENUM_SCR_ATR_TOTALIZE\"},{\"id\":44,\"value\":\"showTotals\",\"label\":\"ENUM_SCR_ATR_SHOWTOTALS\"},{\"id\":45,\"value\":\"autorefresh\",\"label\":\"ENUM_SCR_ATR_AUTOREFRESH\"}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 45, 1, 2, 88);
  }

  // *****************************************************************************************************************//
  // SECURITY TESTS
  // **************************************************************************************************************** //

  /**
   * Test check authenticated user query
   *
   * @throws Exception Error in test
   */

  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testCheckAuthenticatedUserQuery() throws Exception {
    String queryName = "SimpleGetAll";
    String variables = "";
    MvcResult mvcResult = mockMvc.perform(post("/action/data/" + queryName)
        .with(csrf())
        .content("{" + variables + "\"option\":\"grid-and-chart\",\"view\":\"base\"}")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk())
      .andReturn();
    String result = mvcResult.getResponse().getContentAsString();
    assertResultSecurityJson(queryName, result, 12, 1, 1, 12);
  }

  /**
   * connectedUser must return a null image when the connected user has no AweUserSettings row,
   * while value/name/label remain unchanged and description carries the profile of the user.
   *
   * @throws Exception Test error
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testConnectedUserWithoutAvatarReturnsNullImage() throws Exception {
    setParameter("user", "test");
    String queryName = "connectedUser";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"value\":\"test\",\"name\":\"Manager\",\"label\":\"Manager (test)\",\"description\":\"administrator\",\"image\":null}]}}},{\"type\":\"end-load\"}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultJson(queryName, result, 1);
  }

  /**
   * connectedUser must return a cache-busting "/avatar?v=&lt;hash&gt;" image URL — not the
   * constant "/avatar" — when the connected user has an AweUserSettings row with a non-null
   * AvatarImage token, while value/name/label remain unchanged. The version suffix is a
   * non-cryptographic hash of the stored token (never the raw token itself, which would be a
   * replayable capability reference), so it changes only when the avatar changes and forces the
   * browser to refetch the &lt;img&gt; after a re-upload.
   *
   * @throws Exception Test error
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testConnectedUserWithAvatarReturnsAvatarImagePath() throws Exception {
    setParameter("user", "test");
    insertUserSettingsRow(9001, "test", "fake-avatar-token");
    try {
      String queryName = "connectedUser";
      String variables = "";
      String expectedImage = "/avatar?v=" + avatarTokenHash("fake-avatar-token");
      String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"value\":\"test\",\"name\":\"Manager\",\"label\":\"Manager (test)\",\"description\":\"administrator\",\"image\":\"" + expectedImage + "\"}]}}},{\"type\":\"end-load\"}]";

      String result = performRequest(queryName, variables, DATABASE, expected);
      assertResultJson(queryName, result, 1);
    } finally {
      deleteUserSettingsRow(9001);
    }
  }

  /**
   * Freshness regression: {@code connectedUser} is {@code cacheable="true"}, so its result for a
   * given user is cached by the query layer. Uploading a new avatar (a {@code saveUserAvatar}
   * maintain call) must still be visible on the next {@code connectedUser} read through the SAME
   * cached path, because {@code MaintainLauncher.launchMaintain} carries a global
   * {@code @CacheEvict(cacheNames = "queryData", allEntries = true)} that flushes the whole
   * queryData cache (including connectedUser and getAvatarToken) on every maintain. This test
   * locks in that behavior: prime the cache, upsert a new token, then read again through the
   * cached path and confirm the new value — not a stale cached one — is returned. It also proves
   * the cache-buster contract: the {@code ?v=} suffix is STABLE when the same token is re-saved,
   * and DIFFERS when the token actually changes — proving the URL forces a refetch only when the
   * avatar really changed.
   *
   * @throws Exception Test error
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testAvatarUpdateIsVisibleAfterCacheEvictOnUpsert() throws Exception {
    setParameter("user", "test");
    String token = stageAvatar("query-test-first.png");
    String otherToken = stageAvatar("query-test-second.png");
    try {
      // Prime the queryData cache with the "no avatar" state for both connectedUser and
      // getAvatarToken.
      String noAvatarExpected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"value\":\"test\",\"name\":\"Manager\",\"label\":\"Manager (test)\",\"description\":\"administrator\",\"image\":null}]}}},{\"type\":\"end-load\"}]";
      performRequest("connectedUser", "", DATABASE, noAvatarExpected);
      performRequest("getAvatarToken", "", DATABASE);

      // Upsert a new avatar token for the same user (a maintain call, which triggers the global
      // queryData cache evict).
      saveUserAvatar(token);

      // Re-read through the SAME cached query path: the cache evict must make the new value
      // visible, not a stale "no avatar" result from the primed cache above.
      String firstVersion = avatarTokenHash(token);
      String withAvatarExpected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"value\":\"test\",\"name\":\"Manager\",\"label\":\"Manager (test)\",\"description\":\"administrator\",\"image\":\"/avatar?v=" + firstVersion + "\"}]}}},{\"type\":\"end-load\"}]";
      performRequest("connectedUser", "", DATABASE, withAvatarExpected);

      String tokenExpected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"avatarToken\":\"" + token + "\"}]}}},{\"type\":\"end-load\"}]";
      performRequest("getAvatarToken", "", DATABASE, tokenExpected);

      // STABILITY: re-saving the SAME token (forcing another cache evict + recompute) must
      // yield the SAME ?v= value.
      saveUserAvatar(token);
      performRequest("connectedUser", "", DATABASE, withAvatarExpected);

      // FRESHNESS: saving a genuinely DIFFERENT token must yield a DIFFERENT ?v= value.
      saveUserAvatar(otherToken);
      String secondVersion = avatarTokenHash(otherToken);
      assertNotEquals(firstVersion, secondVersion, "cache-buster version must change when the avatar token changes");
      String withNewAvatarExpected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"value\":\"test\",\"name\":\"Manager\",\"label\":\"Manager (test)\",\"description\":\"administrator\",\"image\":\"/avatar?v=" + secondVersion + "\"}]}}},{\"type\":\"end-load\"}]";
      performRequest("connectedUser", "", DATABASE, withNewAvatarExpected);
    } finally {
      deleteUserSettingsRowByOpe("test");
    }
  }

  /**
   * Upload an image to the avatar folder
   *
   * @return Token of the file
   */
  private String stageAvatar(String fileName) throws Exception {
    ByteArrayOutputStream image = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", image);
    return FileUtil.fileDataToString(fileService.uploadFile(
      new MockMultipartFile("file", fileName, "image/png", image.toByteArray()), "avatar"));
  }

  private void saveUserAvatar(String token) throws Exception {
    mockMvc.perform(post("/action/maintain/saveUserAvatar")
        .with(csrf())
        .session(session)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"CrtAvatar\":\"" + token + "\"}")
        .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk());
  }

  /**
   * Reproduces, in Java, the non-cryptographic djb2 string hash (base36-encoded) that the
   * {@code connectedUser} query's {@code image} computed applies to the stored avatar token, so
   * tests can assert against the exact expected {@code ?v=} value instead of a loose "starts
   * with" check. Algebraically, the JS expression {@code h = (((h&lt;&lt;5)+h)+charCode) >>> 0}
   * reduces to {@code h = (33*h + charCode) mod 2^32} for every iteration (h stays within the
   * unsigned 32-bit range throughout, so no precision is lost representing it as a Java
   * {@code long}), which is what this method computes directly.
   *
   * @param token Raw avatar token (the same string the query reads from AweUserSettings)
   * @return Base36-encoded djb2 hash, identical to what the production {@code eval="true"}
   * computed in {@code connectedUser} produces for the same input
   */
  private static String avatarTokenHash(String token) {
    long hash = 5381;
    for (int i = 0; i < token.length(); i++) {
      hash = (33 * hash + token.charAt(i)) & 0xFFFFFFFFL;
    }
    return Long.toString(hash, 36);
  }

  /**
   * Deletes a row from AweUserSettings by Ope (username), used to clean up test fixtures created
   * through the real maintain path (no known IdeUsrSet to key on).
   *
   * @param user Ope (username) value
   * @throws Exception Error deleting row
   */
  private void deleteUserSettingsRowByOpe(String user) throws Exception {
    try (java.sql.Connection connection = dataSource.getConnection();
         java.sql.PreparedStatement statement = connection.prepareStatement(
           "DELETE FROM AweUserSettings WHERE Ope = ?")) {
      statement.setString(1, user);
      statement.executeUpdate();
    }
  }

  /**
   * Inserts a row into AweUserSettings for test fixture purposes.
   *
   * @param id          IdeUsrSet value
   * @param user        Ope (username) value
   * @param avatarToken AvatarImage token value
   * @throws Exception Error inserting row
   */
  private void insertUserSettingsRow(int id, String user, String avatarToken) throws Exception {
    try (java.sql.Connection connection = dataSource.getConnection();
         java.sql.PreparedStatement statement = connection.prepareStatement(
           "INSERT INTO AweUserSettings (IdeUsrSet, Ope, AvatarImage) VALUES (?, ?, ?)")) {
      statement.setInt(1, id);
      statement.setString(2, user);
      statement.setString(3, avatarToken);
      statement.executeUpdate();
    }
  }

  /**
   * Deletes a row from AweUserSettings by IdeUsrSet, used to clean up test fixtures.
   *
   * @param id IdeUsrSet value
   * @throws Exception Error deleting row
   */
  private void deleteUserSettingsRow(int id) throws Exception {
    try (java.sql.Connection connection = dataSource.getConnection();
         java.sql.PreparedStatement statement = connection.prepareStatement(
           "DELETE FROM AweUserSettings WHERE IdeUsrSet = ?")) {
      statement.setInt(1, id);
      statement.executeUpdate();
    }
  }

  /**
   * nextIdForUserSettings must return 1 when the AweUserSettings table is empty, mirroring
   * nextIdForFavourites's COALESCE(MAX(...),0)+1 semantics.
   *
   * @throws Exception Test error
   */
  @Test
  void testNextIdForUserSettingsWhenTableEmpty() throws Exception {
    String queryName = "nextIdForUserSettings";
    String variables = "";
    String result = performRequest(queryName, variables, DATABASE);
    assertResultServiceJson(queryName, result, 1);
  }

  /**
   * nextIdForUserSettings must return MAX(IdeUsrSet)+1 when rows exist.
   *
   * @throws Exception Test error
   */
  @Test
  void testNextIdForUserSettingsWhenRowsExist() throws Exception {
    insertUserSettingsRow(9002, "nextIdFixtureUser", "some-token");
    try {
      String queryName = "nextIdForUserSettings";
      String variables = "";
      String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"value\":9003}]}}},{\"type\":\"end-load\"}]";
      String result = performRequest(queryName, variables, DATABASE, expected);
      assertResultServiceJson(queryName, result, 1);
    } finally {
      deleteUserSettingsRow(9002);
    }
  }

  /**
   * getAvatarToken must return the AvatarImage token for the connected user when a row exists.
   *
   * @throws Exception Test error
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testGetAvatarTokenReturnsStoredToken() throws Exception {
    setParameter("user", "test");
    insertUserSettingsRow(9004, "test", "fake-avatar-token");
    try {
      String queryName = "getAvatarToken";
      String variables = "";
      String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":1,\"rows\":[{\"avatarToken\":\"fake-avatar-token\"}]}}},{\"type\":\"end-load\"}]";
      String result = performRequest(queryName, variables, DATABASE, expected);
      assertResultJson(queryName, result, 1);
    } finally {
      deleteUserSettingsRow(9004);
    }
  }

  /**
   * Test of launchAction method, of class ActionController.
   *
   * @throws Exception Test error
   */
  @Test
  void testQueryServiceNoPostProcess() throws Exception {
    String queryName = "testQueryWithOutPostProcess";
    String variables = "";
    String expected = "[{\"type\":\"fill\",\"parameters\":{\"datalist\":{\"total\":1,\"page\":1,\"records\":7,\"rows\":[{\"id\":2,\"value\":null},{\"id\":4,\"value\":null},{\"id\":5,\"value\":\"BMW\"},{\"id\":3,\"value\":\"Mercedes\"},{\"id\":7,\"value\":\"Skoda\"},{\"id\":1,\"value\":\"Toyota\"},{\"id\":6,\"value\":\"Volkswagen\"}]}}},{\"type\":\"end-load\",\"parameters\":{}}]";

    String result = performRequest(queryName, variables, DATABASE, expected);
    assertResultServiceJson(queryName, result, 7);
  }

  /**
   * Test of big data evaluation
   *
   * @throws Exception Test error
   */
  @Test
  void testBigDataEvalPerformance() throws Exception {
    String queryName = "NumTstLst";
    String result = performRequest(queryName, "", DATABASE);
    assertResultServiceJson(queryName, result, 30, 1, 200, 6000);
  }

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    Query name
   * @param result       Result
   * @param expectedRows Expected rows
   * @param page         Page
   * @param totalPages   Total pages
   * @param records      Total records
   * @return Result list
   * @throws Exception Test error
   */
  public ArrayNode assertResultSecurityJson(String queryName, String result, int expectedRows, int page, int totalPages, int records) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(page, dataList.get("page").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(expectedRows, dataListRows.size());
    if (totalPages > -1) {
      assertTrue(totalPages <= dataList.get("total").asInt());
    }
    if (records > -1) {
      assertTrue(records <= dataList.get("records").asInt());
    }

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    return dataListRows;
  }

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    query name
   * @param result       Result
   * @param expectedRows Expected rows
   * @return Result list
   * @throws Exception Test error
   */
  private ArrayNode assertResultJson(String queryName, String result, int expectedRows) throws Exception {
    return assertResultJson(queryName, result, expectedRows, 1, 1, expectedRows);
  }

  /**
   * Asserts the JSON in the response
   *
   * @param queryName    Query name
   * @param result       Result
   * @param expectedRows Expected rows
   * @param page         Page
   * @param totalPages   Total pages
   * @param records      Total records
   * @return Result list
   * @throws Exception Test error
   */
  public ArrayNode assertResultJson(String queryName, String result, int expectedRows, int page, int totalPages, int records) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    ObjectNode fillAction = (ObjectNode) resultList.get(0);
    assertEquals("fill", fillAction.get("type").stringValue());
    ObjectNode fillParameters = (ObjectNode) fillAction.get("parameters");
    assertEquals(1, fillParameters.size());
    ObjectNode dataList = (ObjectNode) fillParameters.get("datalist");
    assertEquals(page, dataList.get("page").asInt());
    ArrayNode dataListRows = (ArrayNode) dataList.get("rows");
    assertEquals(expectedRows, dataListRows.size());
    if (totalPages > -1) {
      assertTrue(totalPages <= dataList.get("total").asInt());
    }
    if (records > -1) {
      assertTrue(records <= dataList.get("records").asInt());
    }

    ObjectNode endLoad = (ObjectNode) resultList.get(1);
    assertEquals("end-load", endLoad.get("type").stringValue());

    logger.debug("--------------------------------------------------------------------------------------");
    logger.debug("There are " + dataListRows.size() + " rows as a result of launching query " + queryName);
    logger.debug("--------------------------------------------------------------------------------------");

    return dataListRows;
  }

  /**
   * Performs the mock request and returns the response as a string
   *
   * @param queryName Query ID
   * @param variables Variables
   * @param database  Database
   * @param expected  Expected result
   * @return Output
   * @throws Exception Error performing request
   */
  private String performRequest(String queryName, String variables, String database, String expected) throws Exception {
    return performRequest(queryName, variables, database, expected, null);
  }

  /**
   * Performs the mock request and returns the response as a string
   *
   * @param queryName Query ID
   * @param variables Variables
   * @param database  Database
   * @return Output
   * @throws Exception Error performing request
   */
  private String performRequest(String queryName, String variables, String database) throws Exception {
    return performRequest(queryName, variables, database, null, null);
  }

  /**
   * Performs the mock request and returns the response as a string
   *
   * @param queryName Query ID
   * @param variables Variables
   * @param database  Database
   * @return Output
   * @throws Exception Error performing request
   */
  private String performRequest(String queryName, String variables, String database, String expected, Map<String, Object> sessionAttr) throws Exception {
    setParameter("database", database);
    MockHttpServletRequestBuilder requestBuilder = post("/action/data/" + queryName)
      .with(csrf())
      .session(session)
      .content("{" + variables + "}")
      .contentType(MediaType.APPLICATION_JSON)
      .accept(MediaType.APPLICATION_JSON);

    if (sessionAttr != null) {
      requestBuilder.sessionAttrs(sessionAttr);
    }

    // Perform request
    ResultActions mockMvcPerform = mockMvc.perform(requestBuilder)
      .andExpect(status().isOk());

    if (expected != null) {
      logger.info("Result: {}", mockMvcPerform.andReturn().getResponse().getContentAsString());
      logger.info("Expect: {}", expected);
      mockMvcPerform.andExpect(content().json(expected));
    }

    MvcResult mvcResult = mockMvcPerform.andReturn();
    return mvcResult.getResponse().getContentAsString();
  }

  /**
   * Check if current database is in memory database
   *
   * @return <code>true</code> if in memory database
   * @throws Exception Exception {@link Exception}
   */
  private boolean isInMemoryDatabase() throws Exception {
    List<String> validDatabases = Arrays.asList("hsqldb", "h2");
    return validDatabases.contains(aweDatabaseContextHolder.getDatabaseType(dataSource));
  }

  /**
   * Check if current database is HSQL database
   *
   * @return <code>true</code> if HSQL database
   * @throws Exception Exception {@link Exception}
   */
  private boolean isHSQLDatabase() throws Exception {
    List<String> validDatabases = Collections.singletonList("hsqldb");
    return validDatabases.contains(aweDatabaseContextHolder.getDatabaseType(dataSource));
  }

  /**
   * Set parameter in session
   *
   * @param name  Parameter name
   * @param value Parameter value
   */
  private void setParameter(String name, String value) throws Exception {
    MvcResult mvcResult = mockMvc.perform(post(String.format("/session/set/%s", name))
        .with(csrf())
        .param("value", value)
        .session(session))
      .andReturn();
    mvcResult.getResponse().getContentAsString();
  }

  /**
   * Rows of the datalist of a query answer
   *
   * @param result Answer of the query
   * @return Rows
   * @throws Exception Error reading the answer
   */
  private List<JsonNode> datalistRows(String result) throws Exception {
    ArrayNode resultList = (ArrayNode) objectMapper.readTree(result);
    assertEquals("fill", resultList.get(0).get("type").stringValue(), result);
    List<JsonNode> rows = new ArrayList<>();
    resultList.get(0).get("parameters").get("datalist").get("rows").forEach(rows::add);
    return rows;
  }

  private static String text(JsonNode row, String field) {
    JsonNode value = row.get(field);
    return value == null || value.isNull() ? "" : value.asString("");
  }

  /**
   * The fields that the user administration screen adds to UsrLst (#793) give the same text on every database: the
   * secondary line is exactly "login · email" (or the login), with no padding of char columns, no lost separator and no
   * empty text turned into null, and the state, tone and two-factor codes are known values
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseUserListFieldsOfTheUserAdministrationScreen() throws Exception {
    List<JsonNode> rows = datalistRows(performRequest("UsrLst", "", DATABASE));

    assertTrue(rows.stream().anyMatch(row -> "test".equals(text(row, "Nom").trim())), "The test user is listed");
    for (JsonNode row : rows) {
      String login = text(row, "Nom").trim();
      String email = text(row, "Eml").trim();
      assertEquals(email.isEmpty() ? login : login + " · " + email, text(row, "UsrSec"), "Secondary line of " + login);
      assertTrue(!text(row, "FulNam").isBlank() && !text(row, "Ini").isBlank(), "Name and avatar of " + login);
      assertTrue(Set.of("active", "inactive", "locked").contains(text(row, "StaCod")), "State of " + login);
      assertTrue(Set.of("primary", "info", "success", "warning", "danger", "neutral").contains(text(row, "IniTon")),
        "Avatar tone of " + login);
      assertTrue(Set.of("on", "off").contains(text(row, "2faCod")), "Two-factor of " + login);
    }

    List<JsonNode> found = datalistRows(performRequest("UsrLst", "\"CrtUsrTxt\":\"TEST\"", DATABASE));
    assertTrue(found.stream().anyMatch(row -> "test".equals(text(row, "Nom").trim())), "The search ignores the case");
  }

  /**
   * The quick filter counts of the user administration screen (#793) run on every database: the four states, and the
   * count of All is the number of users of UsrLst
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseUserStateCountsOfTheUserAdministrationScreen() throws Exception {
    int users = datalistRows(performRequest("UsrLst", "", DATABASE)).size();
    List<JsonNode> counts = datalistRows(performRequest("UsrStaCnt", "", DATABASE));

    assertEquals(4, counts.size(), counts.toString());
    JsonNode all = counts.stream().filter(row -> text(row, "value").isEmpty()).findFirst().orElseThrow();
    assertEquals(users, all.get("count").asInt(), counts.toString());
  }

  /**
   * The fields that the profile administration screen adds to ProLst (#793) give the same text on every database: the
   * secondary line is exactly "acronym · theme" (or the acronym), with no padding of char columns, and the state and
   * tone codes are known values
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseProfileListFieldsOfTheProfileAdministrationScreen() throws Exception {
    List<JsonNode> rows = datalistRows(performRequest("ProLst", "", DATABASE));

    assertTrue(rows.stream().anyMatch(row -> "administrator".equals(text(row, "Nam").trim())), "The administrator profile is listed");
    for (JsonNode row : rows) {
      String acronym = text(row, "Acr").trim();
      String theme = text(row, "ThmTxt").trim();
      assertEquals(theme.isEmpty() ? acronym : acronym + " · " + theme, text(row, "ProSec"), "Secondary line of " + acronym);
      assertTrue(!text(row, "Ini").isBlank(), "Avatar of " + acronym);
      assertTrue(Set.of("active", "inactive").contains(text(row, "StaCod")), "State of " + acronym);
      assertTrue(Set.of("primary", "info", "success", "warning", "danger", "neutral").contains(text(row, "IniTon")),
        "Avatar tone of " + acronym);
    }

    List<JsonNode> found = datalistRows(performRequest("ProLst", "\"CrtProTxt\":\"ADMINISTRATOR\"", DATABASE));
    assertTrue(found.stream().anyMatch(row -> "administrator".equals(text(row, "Nam").trim())), "The search ignores the case");
  }

  /**
   * The quick filter counts of the profile administration screen (#793) run on every database: All, Active and
   * Inactive, the count of All is the number of profiles of ProLst and the others add up to it
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseProfileStateCountsOfTheProfileAdministrationScreen() throws Exception {
    int profiles = datalistRows(performRequest("ProLst", "", DATABASE)).size();
    List<JsonNode> counts = datalistRows(performRequest("ProStaCnt", "", DATABASE));

    assertEquals(3, counts.size(), counts.toString());
    assertEquals(profiles, counts.get(0).get("count").asInt(), counts.toString());
    assertEquals(profiles, counts.get(1).get("count").asInt() + counts.get(2).get("count").asInt(), counts.toString());
  }

  /**
   * The fields that the theme administration screen adds to ThmLst (#793) give the same text on every database: the
   * secondary line is the primary colour and the surface (a translated palette or a hex), the mode is translated and the
   * state and tone codes are known values
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseThemeListFieldsOfTheThemeAdministrationScreen() throws Exception {
    List<JsonNode> rows = datalistRows(performRequest("ThmLst", "\"lang\":\"en-GB\"", DATABASE));

    JsonNode sunset = rows.stream().filter(row -> "sunset".equals(text(row, "NamVal").trim())).findFirst().orElseThrow();
    assertEquals("Red · Automatic", text(sunset, "ThmSec"), sunset.toString());
    assertEquals("System", text(sunset, "MdeTxt"), sunset.toString());
    for (JsonNode row : rows) {
      String name = text(row, "NamVal").trim();
      assertTrue(text(row, "ThmSec").contains(" · "), "Secondary line of " + name);
      assertTrue(!text(row, "Ini").isBlank(), "Avatar of " + name);
      assertTrue(Set.of("active", "inactive").contains(text(row, "StaCod")), "State of " + name);
      assertTrue(Set.of("primary", "info", "success", "warning", "danger", "neutral").contains(text(row, "IniTon")),
        "Avatar tone of " + name);
    }

    List<JsonNode> found = datalistRows(performRequest("ThmLst", "\"CrtThmTxt\":\"SUNSET\"", DATABASE));
    assertTrue(found.stream().anyMatch(row -> "sunset".equals(text(row, "NamVal").trim())), "The search ignores the case");
  }

  /**
   * The quick filter counts of the theme administration screen (#793) run on every database: All, Active and Inactive,
   * the count of All is the number of themes of ThmLst and the others add up to it
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseThemeStateCountsOfTheThemeAdministrationScreen() throws Exception {
    int themes = datalistRows(performRequest("ThmLst", "", DATABASE)).size();
    List<JsonNode> counts = datalistRows(performRequest("ThmStaCnt", "", DATABASE));

    assertEquals(3, counts.size(), counts.toString());
    assertEquals(themes, counts.get(0).get("count").asInt(), counts.toString());
    assertEquals(themes, counts.get(1).get("count").asInt() + counts.get(2).get("count").asInt(), counts.toString());
  }

  /**
   * The list of the module administration screen runs on every database: each module has its avatar, a known state and
   * the counts of its profiles, users and sites (correlated subqueries) match the rows of QryLstProByMod, QryLstUsrByMod
   * and QryLstSitDbsByMod
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseModuleListFieldsOfTheModuleAdministrationScreen() throws Exception {
    List<JsonNode> rows = datalistRows(performRequest("ModLstAdm", "\"lang\":\"en-GB\"", DATABASE));

    assertTrue(!rows.isEmpty(), "There are modules");
    for (JsonNode row : rows) {
      String name = text(row, "Nam").trim();
      String module = "\"IdeMod\":" + text(row, "IdeMod");
      assertTrue(!text(row, "Ini").isBlank(), "Avatar of " + name);
      assertTrue(Set.of("active", "inactive").contains(text(row, "StaCod")), "State of " + name);
      assertEquals(datalistRows(performRequest("QryLstProByMod", module, DATABASE)).size(), row.get("ProCnt").asInt(),
        "Profiles of " + name);
      assertEquals(datalistRows(performRequest("QryLstUsrByMod", module, DATABASE)).size(), row.get("UsrCnt").asInt(),
        "Users of " + name);
      assertEquals(datalistRows(performRequest("QryLstSitDbsByMod", module, DATABASE)).stream()
        .map(site -> text(site, "IdeSit")).distinct().count(), row.get("SitCnt").asLong(), "Sites of " + name);
    }
  }

  /**
   * The quick filter counts of the module administration screen run on every database: All, Active and Inactive, the
   * count of All is the number of modules of ModLstAdm and the others add up to it
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseModuleStateCountsOfTheModuleAdministrationScreen() throws Exception {
    int modules = datalistRows(performRequest("ModLstAdm", "", DATABASE)).size();
    List<JsonNode> counts = datalistRows(performRequest("ModStaCnt", "", DATABASE));

    assertEquals(3, counts.size(), counts.toString());
    assertEquals(modules, counts.get(0).get("count").asInt(), counts.toString());
    assertEquals(modules, counts.get(1).get("count").asInt() + counts.get(2).get("count").asInt(), counts.toString());
  }

  /**
   * The fields that the database administration screen adds to DbsLst (#793) give the same values on every database: the
   * avatar is the alias, the state and tone codes are known values, and the search finds a connection by its alias
   * ignoring the case
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseConnectionListFieldsOfTheDatabaseAdministrationScreen() throws Exception {
    List<JsonNode> rows = datalistRows(performRequest("DbsLst", "\"lang\":\"en-GB\"", DATABASE));

    assertTrue(!rows.isEmpty(), "There are connections");
    for (JsonNode row : rows) {
      String alias = text(row, "Als").trim();
      assertEquals(alias, text(row, "Ini").trim(), "Avatar of " + alias);
      assertTrue(Set.of("active", "inactive").contains(text(row, "StaCod")), "State of " + alias);
      assertEquals("active".equals(text(row, "StaCod")) ? "Active" : "Inactive", text(row, "StaTxt"), "State label of " + alias);
      assertTrue(Set.of("primary", "info", "success", "warning", "danger", "neutral").contains(text(row, "IniTon")),
        "Avatar tone of " + alias);
    }

    String alias = text(rows.getFirst(), "Als").trim();
    List<JsonNode> found = datalistRows(performRequest("DbsLst", "\"CrtDbsTxt\":\"" + alias.toUpperCase() + "\"", DATABASE));
    assertTrue(found.stream().anyMatch(row -> alias.equals(text(row, "Als").trim())), "The search ignores the case");
  }

  /**
   * The quick filter counts of the database administration screen (#793) run on every database: All, Active and
   * Inactive, the count of All is the number of connections of DbsLst and the others add up to it
   */
  @Test
  @WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
  void testDatabaseConnectionStateCountsOfTheDatabaseAdministrationScreen() throws Exception {
    int connections = datalistRows(performRequest("DbsLst", "", DATABASE)).size();
    List<JsonNode> counts = datalistRows(performRequest("DbsStaCnt", "", DATABASE));

    assertEquals(3, counts.size(), counts.toString());
    assertEquals(connections, counts.get(0).get("count").asInt(), counts.toString());
    assertEquals(connections, counts.get(1).get("count").asInt() + counts.get(2).get("count").asInt(), counts.toString());
  }
}
