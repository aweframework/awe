package com.almis.awe.test.integration.service;

import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.notifier.service.NotifierService;
import com.almis.awe.service.QueryService;
import com.almis.awe.test.integration.AbstractSpringAppIntegrationTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * SQL of the notifier screens (#1013) on the embedded database, as the screens launch it for the signed-in user: the
 * notification list with the values of its quick filters, the counts of the unread and active quick filters, the options of the
 * type and topic filters, the unread ids that Mark all as read uses and the subscription list. Two subscriptions (one by web,
 * one only by email) and three notifications of their own are stored and removed after each test; the search leaves out the
 * rows of other tests.
 */
@Tag("integration")
@DisplayName("Notifier queries tests")
@WithMockUser(username = "test", password = "test")
class NotifierQueriesTest extends AbstractSpringAppIntegrationTest {

  private static final int WEB_SUB = 9301;
  private static final int MAIL_SUB = 9302;
  private static final int[] NOTIFICATIONS = {9311, 9312, 9313};
  private static final String SEARCH = "ntfprobe";

  @Autowired
  private DataSource dataSource;
  @Autowired
  private QueryService queryService;
  @Autowired
  private NotifierService notifierService;
  @Autowired
  private AweSession aweSession;

  // The test schema of awe-boot has no notifier tables: they are created here (portable DDL) and dropped after the class
  private static final Map<String, String> TABLES = new java.util.LinkedHashMap<>(Map.of(
    "AweSub", "(Ide INTEGER NOT NULL, Acr VARCHAR(10) NOT NULL, Nom VARCHAR(30) NOT NULL, Des VARCHAR(250), Act INTEGER DEFAULT 1 NOT NULL)",
    "AweSubUsr", "(Ide INTEGER NOT NULL, IdeOpe INTEGER NOT NULL, IdeSub INTEGER NOT NULL, SubNot INTEGER DEFAULT 1 NOT NULL, SubEma INTEGER DEFAULT 0 NOT NULL)",
    "AweNot", "(Ide INTEGER NOT NULL, IdeSub INTEGER NOT NULL, Typ VARCHAR(10) NOT NULL, Ico VARCHAR(30) NOT NULL, Nom VARCHAR(30) NOT NULL, Des VARCHAR(250), Scr VARCHAR(100), Cod VARCHAR(100), Dat DATE NOT NULL)",
    "AweNotUsr", "(Ide INTEGER NOT NULL, IdeOpe INTEGER NOT NULL, IdeNot INTEGER NOT NULL, Unr INTEGER DEFAULT 1 NOT NULL)",
    "HISAweNotUsr", "(HISope VARCHAR(20) NOT NULL, HISdat DATE NOT NULL, HISact VARCHAR(1) NOT NULL, Ide INTEGER, IdeOpe INTEGER, IdeNot INTEGER, Unr INTEGER)"));
  private static final List<String> CREATED = new java.util.ArrayList<>();

  private JdbcTemplate jdbc;
  private int user;
  private boolean sequenceCreated;

  private void createMissingTables() throws Exception {
    try (java.sql.Connection connection = dataSource.getConnection()) {
      for (Map.Entry<String, String> table : TABLES.entrySet()) {
        try (java.sql.ResultSet found = connection.getMetaData().getTables(null, null, table.getKey().toUpperCase(), null)) {
          if (!found.next()) {
            jdbc.execute("CREATE TABLE " + table.getKey() + " " + table.getValue());
            CREATED.add(table.getKey());
          }
        }
      }
    }
  }

  @AfterAll
  static void dropCreatedTables(@Autowired DataSource dataSource) {
    CREATED.forEach(table -> new JdbcTemplate(dataSource).execute("DROP TABLE " + table));
    CREATED.clear();
  }

  @BeforeEach
  void store() throws Exception {
    jdbc = new JdbcTemplate(dataSource);
    // The queries read the user of the session variable, as the login stores it
    aweSession.setParameter("user", "test");
    createMissingTables();
    clean();
    user = jdbc.queryForObject("SELECT IdeOpe FROM ope WHERE l1_nom = 'test'", Integer.class);
    // The sequence of the rows that Mark all as read inserts
    if (jdbc.queryForObject("SELECT COUNT(*) FROM AweKey WHERE KeyNam = 'NotUsr'", Integer.class) == 0) {
      jdbc.update("INSERT INTO AweKey (KeyNam, KeyVal) VALUES ('NotUsr', 9400)");
      sequenceCreated = true;
    }
    jdbc.update("INSERT INTO AweSub (Ide, Acr, Nom, Des, Act) VALUES (?, 'NTFPRB1', 'Probe web', 'ntfprobe topic', 1)", WEB_SUB);
    jdbc.update("INSERT INTO AweSub (Ide, Acr, Nom, Des, Act) VALUES (?, 'NTFPRB2', 'Probe mail', 'ntfprobe topic', 0)", MAIL_SUB);
    // The user receives the first one by web and the second one only by email
    jdbc.update("INSERT INTO AweSubUsr (Ide, IdeOpe, IdeSub, SubNot, SubEma) VALUES (9331, ?, ?, 1, 0)", user, WEB_SUB);
    jdbc.update("INSERT INTO AweSubUsr (Ide, IdeOpe, IdeSub, SubNot, SubEma) VALUES (9332, ?, ?, 0, 1)", user, MAIL_SUB);
    notification(NOTIFICATIONS[0], WEB_SUB, "ERROR");
    notification(NOTIFICATIONS[1], WEB_SUB, "OK");
    notification(NOTIFICATIONS[2], MAIL_SUB, "INFO");
    // The second one is already read
    jdbc.update("INSERT INTO AweNotUsr (Ide, IdeOpe, IdeNot, Unr) VALUES (9341, ?, ?, 0)", user, NOTIFICATIONS[1]);
  }

  @AfterEach
  void clean() {
    jdbc = new JdbcTemplate(dataSource);
    jdbc.update("DELETE FROM AweNotUsr WHERE IdeNot BETWEEN 9311 AND 9319");
    jdbc.update("DELETE FROM AweNot WHERE Ide BETWEEN 9311 AND 9319");
    jdbc.update("DELETE FROM AweSubUsr WHERE IdeSub IN (?, ?)", WEB_SUB, MAIL_SUB);
    jdbc.update("DELETE FROM AweSub WHERE Ide IN (?, ?)", WEB_SUB, MAIL_SUB);
    jdbc.update("DELETE FROM HISAweNotUsr WHERE IdeNot BETWEEN 9311 AND 9319");
    if (sequenceCreated) {
      jdbc.update("DELETE FROM AweKey WHERE KeyNam = 'NotUsr'");
      sequenceCreated = false;
    }
  }

  private void notification(int id, int subscription, String type) {
    jdbc.update("INSERT INTO AweNot (Ide, IdeSub, Typ, Ico, Nom, Des, Dat) VALUES (?, ?, ?, 'bell', ?, 'probe', ?)",
      id, subscription, type, SEARCH + " " + id, java.sql.Date.valueOf(java.time.LocalDate.now()));
  }

  private List<Map<String, CellData>> run(String query, Map<String, Object> parameters) throws Exception {
    ObjectNode node = JsonNodeFactory.instance.objectNode().put("max", 100);
    parameters.forEach((key, value) -> node.put(key, String.valueOf(value)));
    return queryService.launchPrivateQuery(query, node).getDataList().getRows();
  }

  private List<Map<String, CellData>> list(Map<String, Object> filters) throws Exception {
    Map<String, Object> parameters = new HashMap<>(filters);
    parameters.put("search", SEARCH);
    return run("notification-list", parameters);
  }

  private static List<Integer> ids(List<Map<String, CellData>> rows, String column) {
    return rows.stream().map(row -> row.get(column).getIntegerValue()).toList();
  }

  private static Map<String, Integer> counts(List<Map<String, CellData>> rows) {
    return rows.stream().collect(Collectors.toMap(row -> row.get("value").getStringValue(),
      row -> row.get("count").getIntegerValue()));
  }

  @Test
  @DisplayName("The notification list shows the topics of any channel, and each quick filter narrows it")
  void notificationListFilters() throws Exception {
    assertThat(ids(list(Map.of("unread", "")), "id")).containsExactlyInAnyOrder(NOTIFICATIONS[0], NOTIFICATIONS[1], NOTIFICATIONS[2]);
    assertThat(ids(list(Map.of("unread", 1)), "id")).containsExactlyInAnyOrder(NOTIFICATIONS[0], NOTIFICATIONS[2]);
    assertThat(ids(list(Map.of("type", "ERROR")), "id")).containsExactly(NOTIFICATIONS[0]);
    assertThat(ids(list(Map.of("subscription", MAIL_SUB)), "id")).containsExactly(NOTIFICATIONS[2]);
  }

  @Test
  @DisplayName("The counts of the unread quick filter are the rows of the list for each option")
  void unreadCountsMatchTheList() throws Exception {
    Map<String, Integer> counts = counts(run("notification-unread-counts", Map.of("search", SEARCH)));
    assertThat(counts).containsEntry("", list(Map.of()).size()).containsEntry("1", list(Map.of("unread", 1)).size());
    assertThat(counts.get("")).isEqualTo(3);
    assertThat(counts.get("1")).isEqualTo(2);
    // Narrowed by a type, the counts follow
    assertThat(counts(run("notification-unread-counts", Map.of("search", SEARCH, "type", "OK"))))
      .containsEntry("", 1).containsEntry("1", 0);
    assertThat(run("notification-unread-count", Map.of("search", SEARCH))).hasSize(1);
  }

  @Test
  @DisplayName("The type and topic options are listed")
  void filterOptions() throws Exception {
    // Both filters start with All (empty value), then the types, and the topics ordered by name
    List<Map<String, CellData>> types = run("notification-type-options", Map.of());
    assertThat(types.get(0).get("value").getStringValue()).isEmpty();
    assertThat(types.stream().map(row -> row.get("value").getStringValue())).contains("NORMAL", "OK", "INFO", "WARNING", "ERROR");
    List<Map<String, CellData>> topics = run("notification-topic-options", Map.of());
    assertThat(topics.get(0).get("value").getStringValue()).isEmpty();
    assertThat(topics.get(0).get("label").getStringValue()).isEqualTo("SCREEN_TEXT_NOTIFICATION_FILTER_ALL");
    assertThat(topics.stream().skip(1).map(row -> row.get("label").getStringValue()).toList()).isSorted()
      .containsSubsequence("Probe mail", "Probe web");
    assertThat(topics.stream().skip(1).map(row -> row.get("value").getStringValue())).contains(String.valueOf(WEB_SUB), String.valueOf(MAIL_SUB));
  }

  @Test
  @DisplayName("The subscription list and the counts of the active quick filter agree")
  void subscriptionListAndCounts() throws Exception {
    assertThat(ids(run("subscription-list", Map.of("search", "ntfprb", "CrtSubAct", "")), "id")).containsExactlyInAnyOrder(WEB_SUB, MAIL_SUB);
    assertThat(ids(run("subscription-list", Map.of("search", "ntfprb", "CrtSubAct", 1)), "id")).containsExactly(WEB_SUB);
    assertThat(ids(run("subscription-list", Map.of("search", "ntfprb", "CrtSubAct", 0)), "id")).containsExactly(MAIL_SUB);
    Map<String, Integer> counts = counts(run("subscription-active-counts", Map.of("search", "ntfprb")));
    assertThat(counts).containsEntry("", 2).containsEntry("1", 1).containsEntry("0", 1);
    assertThat(run("subscription-active-count", Map.of("search", "ntfprb")).get(0).get("count").getIntegerValue()).isEqualTo(1);
    assertThat(run("subscription-inactive-count", Map.of("search", "ntfprb")).get(0).get("count").getIntegerValue()).isEqualTo(1);
  }

  @Test
  @DisplayName("Mark all as read reads the unread ids of the user, email-only topics included, and leaves none unread")
  void markAllAsRead() throws Exception {
    List<Integer> unread = ids(run("user-unread-notification-ids", Map.of()), "value");
    assertThat(unread).contains(NOTIFICATIONS[0], NOTIFICATIONS[2]).doesNotContain(NOTIFICATIONS[1]);
    // Every id is of a notification of a topic the user is subscribed to
    for (Integer id : unread) {
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM AweNot n JOIN AweSubUsr s ON s.IdeSub = n.IdeSub WHERE n.Ide = ? AND s.IdeOpe = ?",
        Integer.class, id, user)).as("notification %d of the user", id).isPositive();
    }

    notifierService.markAllNotificationsRead();

    assertThat(ids(list(Map.of("unread", 1)), "id")).isEmpty();
    assertThat(counts(run("notification-unread-counts", Map.of("search", SEARCH)))).containsEntry("1", 0).containsEntry("", 3);
    assertThat(run("user-unread-notification-ids", Map.of())).isEmpty();
  }
}
