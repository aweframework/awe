package com.almis.awe.test.service;

import com.almis.awe.builder.client.ClientActionBuilder;
import com.almis.awe.builder.client.SelectActionBuilder;
import com.almis.awe.builder.client.grid.UpdateCellActionBuilder;
import com.almis.awe.builder.enumerates.Action;
import com.almis.awe.builder.screen.ScreenBuilder;
import com.almis.awe.builder.screen.TagBuilder;
import com.almis.awe.builder.screen.button.ButtonActionBuilder;
import com.almis.awe.builder.screen.button.ButtonBuilder;
import com.almis.awe.builder.screen.criteria.HiddenCriteriaBuilder;
import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.dto.SortColumn;
import com.almis.awe.model.entities.actions.ComponentAddress;
import com.almis.awe.model.entities.email.ParsedEmail;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.scheduler.util.SchedulerDeferred;
import com.almis.awe.service.EmailService;
import com.almis.awe.service.QueryService;
import com.almis.awe.service.data.builder.DataListBuilder;
import com.almis.awe.test.bean.Planet;
import com.almis.awe.test.bean.Planets;
import com.almis.awe.test.model.ProfileModel;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.io.File;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static java.lang.Thread.sleep;

/**
 * Dummy Service class to test the queries that call services
 *
 * @author jbellon
 */
@Slf4j
@Service
public class DummyService extends ServiceConfig {

  // Echo of a radio group without choice
  private static final String NO_CHOICE = "-";

  // Rows of the sparkline grid
  private static final int SPARKLINE_ROWS = 100;

  // Points of the map test screen
  private static final List<String> MAP_IDS = List.of("1", "2", "3", "4");
  private static final List<Double> MAP_LATITUDES = List.of(40.4168, 41.3874, 39.4699, 37.3891);
  private static final List<Double> MAP_LONGITUDES = List.of(-3.7038, 2.1686, -0.3763, -5.9845);
  private static final List<String> MAP_NAMES = List.of("Madrid", "Barcelona", "Valencia", "Sevilla");

  public static final String PROFILE_VALUE = "profileValue";
  public static final String PROFILE_NAME = "profileName";

  // Autowired services
  private WebApplicationContext context;
  private Random random = new Random();
  private final QueryService queryService;

  /**
   * Autowired constructor
   *
   * @param context Context
   */
  public DummyService(WebApplicationContext context, QueryService queryService) {
    this.context = context;
    this.queryService = queryService;
  }

  /**
   * Returns a list of values to test pagination
   *
   * @return
   * @throws AWException
   */
  public ServiceData paginate() throws AWException {
    ServiceData out = new ServiceData();
    String[] data = new String[65];
    for (int i = 0; i < data.length; i++) {
      data[i] = i + "";
    }

    DataListBuilder builder = context.getBean(DataListBuilder.class);
    out.setDataList(builder.setServiceQueryResult(data).build());

    return out;
  }

  /**
   * Returns a list of values to test pagination
   *
   * @return
   * @throws AWException
   */
  public ServiceData paginate(Long page, Long max) throws AWException {
    ServiceData out = new ServiceData();
    String[] data = new String[65];
    for (int i = 0; i < data.length; i++) {
      data[i] = i + "";
    }

    int offset = (int) ((page - 1) * max);
    List<String> subset = new ArrayList<>(Arrays.asList(data).subList(offset, (int) (offset + max)));

    DataListBuilder builder = context.getBean(DataListBuilder.class);
    out.setDataList(
      builder.setServiceQueryResult(subset.toArray(new String[0]))
        .setRecords((long) data.length)
        .setPage(page)
        .setMax(max)
        .build());

    return out;
  }

  /**
   * Returns a simple DataList without post processing
   *
   * @return DataList
   * @throws AWException
   */
  public ServiceData getDummyUnprocessedData() throws AWException {
    ServiceData out = new ServiceData();
    String[] data = new String[]{"Toyota", null, "Mercedes", null, "BMW", "Volkswagen", "Skoda"};

    DataListBuilder builder = context.getBean(DataListBuilder.class);
    DataList dataList = builder.setServiceQueryResult(data).build();
    DataListUtil.sort(dataList, Collections.singletonList(new SortColumn("value", "asc")), true);
    out.setDataList(dataList);

    return out;
  }

  /**
   * Returns a simple DataList asking for no parameters
   *
   * @return DataList
   * @throws AWException
   */
  public ServiceData returnDatalistNoParams() throws AWException {
    ServiceData out = new ServiceData();
    String[] data = new String[3];
    for (int i = 0; i < data.length; i++) {
      data[i] = i + "";
    }

    DataListBuilder builder = context.getBean(DataListBuilder.class);
    out.setDataList(builder.setServiceQueryResult(data).build());

    return out;
  }

  /**
   * Returns a simple String[] asking for no parameters
   *
   * @return String[]
   */
  public ServiceData returnStringArrayNoParams() {
    ServiceData out = new ServiceData();
    out.setData(new String[]{"a", "b", "c"});

    return out;
  }

  /**
   * Returns a simple String[] asking for two parameters (string)
   *
   * @return String[]
   */
  public ServiceData returnStringArrayTwoStringParams(String name, List<String> fields) {
    ServiceData out = new ServiceData();
    out.setData(new String[]{name, fields.toString().replaceAll("[\\[\\]\\s]", "")});

    return out;
  }

  /**
   * Returns a simple String[] asking for a parameter (number)
   *
   * @return String[]
   */
  public ServiceData returnStringArrayNumberParam(Integer value) {
    ServiceData out = new ServiceData();
    out.setData(new String[]{String.valueOf(value)});

    return out;
  }

  /**
   * Returns a simple String[] asking for a parameter (number)
   *
   * @return String[]
   */
  public ServiceData returnStringArrayLongParam(Long value) {
    ServiceData out = new ServiceData();
    out.setData(new String[]{String.valueOf(value)});

    return out;
  }

  /**
   * Returns a simple String[] asking for a parameter (number)
   *
   * @return String[]
   */
  public ServiceData returnStringArrayDoubleParam(Double value) {
    ServiceData out = new ServiceData();
    out.setData(new String[]{String.valueOf(value)});
    return out;
  }

  /**
   * Returns a simple String[] asking for a parameter (number)
   *
   * @return String[]
   */
  public ServiceData returnStringArrayFloatParam(Float value) {
    ServiceData out = new ServiceData();
    out.setData(new String[]{String.valueOf(value)});

    return out;
  }

  /**
   * Returns a simple String[] asking for a parameter (boolean)
   *
   * @return String[]
   */
  public ServiceData returnStringArrayBooleanParam(Boolean value) {
    ServiceData out = new ServiceData();
    out.setData(new String[]{String.valueOf(value)});

    return out;
  }

  /**
   * Returns the rows of the sparkline grid: the special series first (rising, falling, negatives, a single value, an empty
   * one and one that is not a series), then generated rows of twelve points up to a hundred rows. Every sparkline column
   * of the grid shows the same series, drawn in a different way
   *
   * @return ServiceData
   */
  public ServiceData getSparklineSeries() {
    List<Integer> ids = new ArrayList<>();
    List<String> names = new ArrayList<>();
    List<String> series = new ArrayList<>();
    String[][] special = {
      {"Rising", "[1, 2, 3, 5, 8, 13]"},
      {"Falling", "[13, 8, 5, 3, 2, 1]"},
      {"Negatives", "[3, 5, -1, 8, -4, 2]"},
      {"All negative", "[-3, -5, -1, -8]"},
      {"Single value", "[7]"},
      {"Empty series", "[]"},
      {"Not a series", "oops"}
    };
    for (String[] row : special) {
      ids.add(ids.size() + 1);
      names.add(row[0]);
      series.add(row[1]);
    }
    while (ids.size() < SPARKLINE_ROWS) {
      int row = ids.size() + 1;
      List<String> points = new ArrayList<>();
      for (int point = 0; point < 12; point++) {
        points.add(String.valueOf(Math.round(Math.sin((row + point) / 2.0) * 50)));
      }
      ids.add(row);
      names.add("Row " + row);
      series.add("[" + String.join(", ", points) + "]");
    }

    ServiceData out = new ServiceData();
    out.setDataList(new DataList());
    DataListUtil.addColumn(out.getDataList(), "id", ids);
    DataListUtil.addColumn(out.getDataList(), "name", names);
    for (String column : new String[]{"line", "bar", "area", "marks"}) {
      DataListUtil.addColumn(out.getDataList(), column, series);
    }
    return out;
  }

  /**
   * Returns the flow runs of the link column grid (GrdLinkTst screen): the run number, its task, its status, the
   * address of the documentation that the link column without actions opens and the history of the last executions
   * that the status strip column draws
   *
   * @return ServiceData
   */
  public ServiceData getLinkTstFlowRuns() {
    ServiceData out = new ServiceData();
    out.setDataList(new DataList());
    DataListUtil.addColumn(out.getDataList(), "runId", Arrays.asList(4807, 4812, 4815));
    DataListUtil.addColumn(out.getDataList(), "task", Arrays.asList("Nightly import", "Ledger reconciliation", "Report export"));
    DataListUtil.addColumn(out.getDataList(), "status", Arrays.asList("Success", "Running", "Failed"));
    DataListUtil.addColumn(out.getDataList(), "docUrl",
      Collections.nCopies(3, "https://docs.aweframework.com/docs/components/grid"));
    DataListUtil.addColumn(out.getDataList(), "history",
      Arrays.asList(getLinkTstHistory(4807, "SSSSSSWSDS"), getLinkTstHistory(4812, "SSSSISSSWS"),
        getLinkTstHistory(4815, "SDNSSSSWDD")));
    return out;
  }

  /**
   * Builds the history of the last executions of a flow run, as the JSON array of {tone, label, title} items of a
   * status strip column, with the labels in the language of the session and, as the title, the number, the start and
   * the duration of every execution ("#4807 · 17/11/2026 08:05 · 1 min 12 s"), one hour apart, the newest the last
   *
   * @param lastRun Number of the newest execution
   * @param pattern One letter per execution, from the oldest: S success, I info, W warning, D danger, N skipped (neutral)
   * @return JSON text of the history
   */
  private String getLinkTstHistory(int lastRun, String pattern) {
    ArrayNode history = JsonNodeFactory.instance.arrayNode();
    DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    LocalDateTime lastStart = LocalDateTime.of(2026, 11, 17, 8, 5);
    char[] executions = pattern.toCharArray();
    for (int index = 0; index < executions.length; index++) {
      char execution = executions[index];
      int age = executions.length - 1 - index;
      int seconds = 40 + (lastRun + index * 37) % 90;
      String duration = seconds < 60 ? seconds + " s" : seconds / 60 + " min " + seconds % 60 + " s";
      String title = "#" + (lastRun - age) + " · " + lastStart.minusHours(age).format(format) + " · " + duration;
      String[] status = switch (execution) {
        case 'I' -> new String[]{"info", "LINK_TST_HISTORY_INFO"};
        case 'W' -> new String[]{"warning", "LINK_TST_HISTORY_WARNING"};
        case 'D' -> new String[]{"danger", "LINK_TST_HISTORY_ERROR"};
        case 'N' -> new String[]{"neutral", "LINK_TST_HISTORY_SKIPPED"};
        default -> new String[]{"success", "LINK_TST_HISTORY_OK"};
      };
      history.addObject().put("tone", status[0]).put("label", getLocale(status[1])).put("title", title);
    }
    return history.toString();
  }

  /**
   * Pretends to answer an OK from a maintain
   *
   * @return ServiceData
   */
  public ServiceData returnMaintainOkNoParams() {
    ServiceData out = new ServiceData();

    out.setType(AnswerType.OK);
    out.setTitle("Operation successful");
    out.setMessage("The selected maintain operation has been successfully performed");

    return out;
  }

  /**
   * Echoes the choices that the radio and button-radio columns of a grid send, one per row: "id:choice/mode" for the rows
   * that have one of them, separated by semicolons, with a dash for the column without choice
   *
   * @param id     Row identifiers
   * @param choice Chosen value of the choice column in each row
   * @param mode   Chosen value of the mode column in each row
   * @return ServiceData
   */
  public ServiceData returnRadioChoices(List<String> id, List<String> choice, List<String> mode) {
    List<String> rows = new ArrayList<>();
    for (int row = 0; row < (id == null ? 0 : id.size()); row++) {
      String chosen = getChoice(choice, row);
      String chosenMode = getChoice(mode, row);
      if (!NO_CHOICE.equals(chosen) || !NO_CHOICE.equals(chosenMode)) {
        rows.add(id.get(row) + ":" + chosen + "/" + chosenMode);
      }
    }
    return returnMaintainOkMessageParam(String.join(";", rows));
  }

  private String getChoice(List<String> choices, int row) {
    String value = choices != null && row < choices.size() ? choices.get(row) : null;
    return value == null || value.isEmpty() || "null".equals(value) ? NO_CHOICE : value;
  }

  /**
   * Pretends to answer an OK from a maintain
   *
   * @return ServiceData
   */
  public ServiceData returnMaintainOkMessageParam(String message) {
    ServiceData out = new ServiceData();

    out.setType(AnswerType.OK);
    out.setTitle("Operation successful");
    out.setMessage(message);

    return out;
  }

  /**
   * Pretends to answer an OK from a maintain
   *
   * @return ServiceData
   */
  public ServiceData returnMaintainOkTitleMessageParam(String title, String message) {
    ServiceData out = new ServiceData();

    out.setType(AnswerType.OK);
    out.setTitle(title);
    out.setMessage(message);

    return out;
  }

  public ServiceData sendMail() {
    ServiceData out = new ServiceData();
    try {
      ParsedEmail email = new ParsedEmail()
        .setFrom(new InternetAddress("david.fuentes@almis.com"))
        .setTo(Arrays.asList(new InternetAddress("dfuentes.almis@gmail.com")))
        .setReplyTo(Arrays.asList(new InternetAddress("david.fuentes.other@almis.com")))
        .setCc(Arrays.asList(new InternetAddress("dovixman@gmail.com")))
        .setCco(Arrays.asList(new InternetAddress("dovixmancosas@gmail.com")))
        .setSubject("Test message")
        .setBody("<div style='background-color:red;'>Test div message</div>")
        .addAttachment("FileName.test", new File("C:\\Users\\dfuentes\\Pictures\\Saved Pictures\\tst.jpg"));
      getBean(EmailService.class).sendEmail(email);
    } catch (AddressException e) {
      e.printStackTrace();
    }
    return out;
  }

  /**
   * Returns the system date
   *
   * @return Service Data
   */
  public ServiceData getDate() {

    ServiceData serviceData = new ServiceData();
    try {
      // Generate date
      DateFormat df = new SimpleDateFormat("mm/dd/yyyy HH:mm:ss.S");
      Date date = df.parse("23/10/1978 15:06:23.232");

      // Get system version
      serviceData.setDataList(new DataList());
      DataListUtil.addColumnWithOneRow(serviceData.getDataList(), "value", date);
    } catch (Exception exc) {
      // Non useful
    }

    return serviceData;
  }

  /**
   * Returns the system date
   *
   * @return Service Data
   */
  /**
   * Available days of the date range test screen: the Mondays, Wednesdays and Fridays of the current and the next month
   *
   * @return Service data with the days in the value column
   */
  public ServiceData getDateRangeAvailableDays() {
    ServiceData serviceData = new ServiceData().setDataList(new DataList());
    DataListUtil.addColumn(serviceData.getDataList(), "value", availableDays(java.time.LocalDate.now()));
    return serviceData;
  }

  /**
   * Mondays, Wednesdays and Fridays of the month of a day and of the next month
   *
   * @param today Day
   * @return Days (dd/MM/yyyy)
   */
  static List<String> availableDays(java.time.LocalDate today) {
    java.time.LocalDate first = today.withDayOfMonth(1);
    return first.datesUntil(first.plusMonths(2))
      .filter(day -> Set.of(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.WEDNESDAY, java.time.DayOfWeek.FRIDAY)
        .contains(day.getDayOfWeek()))
      .map(day -> day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
      .toList();
  }

  public ServiceData getDateList() {

    ServiceData serviceData = new ServiceData();
    try {
      // Generate date
      List<Date> dates = new ArrayList<>();
      DateFormat df = new SimpleDateFormat("mm/dd/yyyy HH:mm:ss.S");
      dates.add(df.parse("23/10/1978 15:06:23.232"));
      dates.add(df.parse("11/02/2015 03:30:12.123"));
      dates.add(df.parse("01/08/2020 13:26:55.111"));

      // Get system version
      serviceData.setDataList(new DataList());
      DataListUtil.addColumn(serviceData.getDataList(), "date1", dates);
      DataListUtil.addColumn(serviceData.getDataList(), "date2", dates);
      DataListUtil.addColumn(serviceData.getDataList(), "date3", dates);
      DataListUtil.addColumn(serviceData.getDataList(), "date4", dates);
      DataListUtil.addColumn(serviceData.getDataList(), "date5", dates);
      DataListUtil.addColumn(serviceData.getDataList(), "date6", dates);
      DataListUtil.addColumn(serviceData.getDataList(), "date7", dates);
    } catch (Exception exc) {
      // Non useful
    }

    return serviceData;
  }

  /**
   * Retrieve dummy data
   *
   * @param planet Planet bean
   * @return Service data
   */
  public ServiceData getDummyData(Planet planet) {
    return new ServiceData();
  }

  /**
   * Retrieve dummy data
   *
   * @param planet Planet bean
   * @return Service data
   */
  public ServiceData getDummyData(JsonNode planet) {
    return new ServiceData()
      .setTitle("tutu")
      .setMessage("lala");
  }

  /**
   * Retrieve dummy data
   *
   * @param planetList Planet bean list
   * @return Service data
   */
  public ServiceData getDummyData(List<Planet> planetList) {
    return new ServiceData();
  }

  /**
   * Retrieve dummy data
   *
   * @param planets Planets bean
   * @return Service data
   */
  public ServiceData getDummyData(Planets planets) {
    return new ServiceData();
  }

  /**
   * Wait some seconds and retrieve a screen data
   *
   * @return
   */
  public ServiceData waitSomeSeconds(Integer seconds) throws AWException {
    try {
      int secondsToWait = random.nextInt(4) - 2 + seconds;
      logger.info("Waiting {} seconds", secondsToWait);
      sleep(secondsToWait * 1000L);
      logger.info("Waiting finished!");
    } catch (Exception exc) {
      throw new AWException("Interrupted thread exception", exc);
    }
    return new ServiceData();
  }

  /**
   * Answer a scheduler task as accepted, finishes later
   *
   * @return Deferred answer
   */
  public ServiceData deferredTestLaunch() {
    return SchedulerDeferred.accepted("external-ref-1", "Waiting for the external system");
  }

  /**
   * Do nothing
   *
   * @return
   */
  public ServiceData doNothing() {
    logger.info("Launching a test service");
    return new ServiceData();
  }

  /**
   * Dynamic screen generation
   *
   * @return Service data with dynamic screen
   */
  public ServiceData dynamicScreen() throws AWException {
    // Get profile list
    ServiceData serviceData = queryService.launchPrivateQuery("getProfiles");
    List<ProfileModel> profileModels = DataListUtil.asBeanList(serviceData.getDataList(), ProfileModel.class);
    TagBuilder profileModelCards = new TagBuilder()
      .setType("div")
      .setStyle("flex align-items-center justify-content-center pt-2 gap-2");
    for (ProfileModel profileModel : profileModels) {
      TagBuilder statPanel = generateStatPanel(profileModel.getName(), profileModel.getValue().toString(), new TagBuilder()
        .setType("div")
        .setStyle("p-card-footer")
        .addButton(new ButtonBuilder()
          .setId("Button" + profileModel.getValue().toString())
          .setLabel("BUTTON_VIEW")
          .addButtonAction(new ButtonActionBuilder()
            .setType(Action.VALUE)
            .setTarget(PROFILE_NAME)
            .setValue(profileModel.getName()))
          .addButtonAction(new ButtonActionBuilder()
            .setType(Action.VALUE)
            .setTarget(PROFILE_VALUE)
            .setValue(profileModel.getValue().toString()))
          .addButtonAction(new ButtonActionBuilder()
            .setType(Action.SCREEN)
            .setTarget("dynamic-subscreen"))
        )
      );
      profileModelCards.addTag(statPanel);
    }

    // Generate screen with profile list
    return new ServiceData().setData(new ScreenBuilder()
      .setTemplate("window")
      .setLabel("MENU_TEST_DYNAMIC_SCREEN")
      .addTag(new TagBuilder()
        .setSource("center")
        .addCriteria(new HiddenCriteriaBuilder().setId(PROFILE_NAME))
        .addCriteria(new HiddenCriteriaBuilder().setId(PROFILE_VALUE))
        .addTag(profileModelCards)
      )
      .build());
  }

  /**
   * Dynamic screen generation
   *
   * @return Service data with dynamic screen
   */
  public ServiceData dynamicSubScreen() throws AWException {
    // Get profile list
    ProfileModel profileModel = new ProfileModel()
      .setName(getRequest().getParameterAsString(PROFILE_NAME))
      .setValue(Integer.parseInt(getRequest().getParameterAsString(PROFILE_VALUE)));

    // Generate screen with profile list
    return new ServiceData().setData(new ScreenBuilder()
      .setTemplate("window")
      .setLabel("MENU_TEST_DYNAMIC_SUB_SCREEN")
      .addTag(new TagBuilder()
        .setSource("buttons")
        .addButton(new ButtonBuilder()
          .setId("ButtonBack")
          .setLabel("BUTTON_BACK")
          .addButtonAction(new ButtonActionBuilder()
            .setType(Action.BACK))
        )
      )
      .addTag(new TagBuilder()
        .setSource("center")
        .addTag(new TagBuilder()
          .setType("div")
          .setStyle("flex align-items-center justify-content-center pt-2 gap-2")
          .addTag(generateStatPanel(profileModel.getName(), profileModel.getValue().toString(), new TagBuilder()))
        )
      ).build());
  }

  private TagBuilder generateStatPanel(String title, String value, TagBuilder footer) {
    return new TagBuilder()
      .setType("div")
      .setStyle("w-2")
      .addTag(new TagBuilder()
        .setType("div")
        .setStyle("p-card")
        .addTag(new TagBuilder()
          .setType("div")
          .setStyle("p-card-body")
          .addTag(new TagBuilder()
            .setType("div")
            .setStyle("p-card-title")
            .setText(title),
            new TagBuilder()
              .setType("div")
              .setStyle("p-card-content")
              .setText(value),
            footer
          )
        )
      );
  }

  /**
   * @return ServiceData
   *
   * @throws NoSuchAlgorithmException NoSuchAlgorithmException
   * @author Santiago ROZAS
   * <p> * fill line chart with dummy data
   */
  public ServiceData dummyLineService(String years) throws NoSuchAlgorithmException {
    ServiceData serviceData = new ServiceData();
    DataList dataList = new DataList();

    // Parámetros
    double mu = 0.05;
    double sigma = 0.5;
    double dt = 1d;

    // Calculamos el primer día del gráfico en función de la selección
    Date firstDay;
    if (years == null)
      years = "currentYear";

    if (NumberUtils.isCreatable(years)) {
      firstDay = DateUtils.addYears(new Date(), -NumberUtils.toInt(years));
    } else if (years.equals("currentYear")) {
      firstDay = DateUtils.truncate(new Date(), Calendar.YEAR);
    } else {
      firstDay = DateUtils.addYears(new Date(), -12);
    }

    long diff = new Date().getTime() - firstDay.getTime();
    int n = (int) TimeUnit.DAYS.convert(diff, TimeUnit.MILLISECONDS);
    // Arrays para almacenar el tiempo y los valores de la serie
    Date[] dateSeries = new Date[n + 1];
    Double[] values = new Double[n + 1];
    Double[] amounts = new Double[n + 1];
    values[0] = 0.0;  dateSeries[0] = firstDay;
    amounts[0] = 250000d;
    Random rand = SecureRandom.getInstanceStrong();

    for (int i = 1; i <= n; i++) {
      double dW = rand.nextGaussian() * Math.sqrt(dt);
      values[i] = values[i - 1] + mu * dt + sigma * dW;
      dateSeries[i] = DateUtils.addDays(dateSeries[i - 1], (int) dt);
      amounts[i] = amounts[0]*(1d+values[i]/100d);
    }

    DataListUtil.addColumn(dataList, "dates", Arrays.asList(dateSeries));
    DataListUtil.addColumn(dataList, "profitability", Arrays.asList(values));
    DataListUtil.addColumn(dataList, "amount", List.of(amounts));
    return serviceData.setDataList(dataList);
  }

  public ServiceData wizardSteps() {
    // Fill serviceData with dataList
    DataList dataList = new DataList();
    DataListUtil.addColumn(dataList, "value", Arrays.asList("WizardStep1", "WizardStep2", "WizardStep3", "WizardStep4"));
    DataListUtil.addColumn(dataList, "label", Arrays.asList("ENUM_STEP_1", "ENUM_STEP_2", "ENUM_STEP_3", "ENUM_STEP_4"));
    DataListUtil.addColumn(dataList, "title", Arrays.asList("SCREEN_TEXT_STEP 1", "SCREEN_TEXT_STEP 2", "SCREEN_TEXT_STEP 3", "SCREEN_TEXT_STEP 4"));
    DataListUtil.addColumn(dataList, "icon", Arrays.asList("fa:home", "mdi:auto_fix_high", "mdi:add_a_photo", "mdi:landscape"));
    DataListUtil.addColumn(dataList, "unit", Arrays.asList("", "", "TEXT_NEW", "TEXT_NEW"));

    return new ServiceData().setDataList(dataList);
  }

  public ServiceData carousel() {
    // Fill serviceData with dataList
    DataList dataList = new DataList();
    DataListUtil.addColumn(dataList, "url", Arrays.asList("http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4", "https://www.orimi.com/pdf-test.pdf", "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",  "https://picsum.photos/640/480"));
    DataListUtil.addColumn(dataList, "title", Arrays.asList("SCREEN_TEXT_STEP 1", "SCREEN_TEXT_STEP 2", "SCREEN_TEXT_STEP 3", "SCREEN_TEXT_STEP 4"));
    DataListUtil.addColumn(dataList, "type", Arrays.asList("video", "pdf", "video", "image"));

    return new ServiceData().setDataList(dataList);
  }

  /**
   * Points of the map test screen: fixed cities, so the map always draws the same
   *
   * @return Service data with the id, latitude, longitude and name of every point
   */
  public ServiceData mapPoints() {
    DataList dataList = new DataList();
    DataListUtil.addColumn(dataList, "id", MAP_IDS);
    DataListUtil.addColumn(dataList, "Lat", MAP_LATITUDES);
    DataListUtil.addColumn(dataList, "Lon", MAP_LONGITUDES);
    DataListUtil.addColumn(dataList, "Lug", MAP_NAMES);
    return new ServiceData().setDataList(dataList);
  }

  /**
   * Route of the map test screen: goes through the points of the map in order
   *
   * @return Service data with the polyline action that draws the route in the map
   */
  public ServiceData mapRoute() {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int index = 0; index < MAP_IDS.size(); index++) {
      rows.add(Map.of("Lat", MAP_LATITUDES.get(index), "Lon", MAP_LONGITUDES.get(index)));
    }
    ClientActionBuilder<?> builder = new ClientActionBuilder<>();
    builder.setType("polyline");
    builder.setTarget("MapTst");
    builder.addParameter("rows", rows);
    return new ServiceData().addClientAction(builder.build());
  }

  public ServiceData picklist() {
    // Fill serviceData with dataList
    DataList dataList = new DataList();
    DataListUtil.addColumn(dataList, "value", Arrays.asList("1", "2", "3", "4"));
    DataListUtil.addColumn(dataList, "label", Arrays.asList("Title1", "Title2", "Title3", "Title4"));
    DataListUtil.addColumn(dataList, "description", Arrays.asList("SCREEN_TEXT_STEP 1", "SCREEN_TEXT_STEP 2", "SCREEN_TEXT_STEP 3", "SCREEN_TEXT_STEP 4"));
    DataListUtil.addColumn(dataList, "icon", Arrays.asList("fa:home", "mdi:auto_fix_high", "mdi:add_a_photo", "mdi:landscape"));
    DataListUtil.addColumn(dataList, "image", Arrays.asList("https://picsum.photos/56/38", "https://picsum.photos/56/38", "https://picsum.photos/56/38", "https://picsum.photos/56/38"));
    DataListUtil.addColumn(dataList, "unit", Arrays.asList("123€", "25€", "33€", "19€"));

    return new ServiceData().setDataList(dataList);
  }

  public ServiceData updateCell() throws AWException {
    // Fill serviceData with dataList
    return new ServiceData().addClientAction(new UpdateCellActionBuilder(new ComponentAddress("report", "GrdEdi", "3", "Txt"), new CellData("Prueba de texto")).build());
  }

  /**
   * Fill a suggest multiple with data
   *
   * @return Service data with the select action
   */
  public ServiceData testSuggestMultiple() {
    logger.info("Launching a suggest multiple select action");
    return new ServiceData().addClientAction(new SelectActionBuilder("SugMul", List.of("test", "pei")).build());
  }
}
