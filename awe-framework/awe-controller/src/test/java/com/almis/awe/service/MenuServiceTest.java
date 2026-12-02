package com.almis.awe.service;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.exception.AWESessionException;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.*;
import com.almis.awe.model.entities.actions.ClientAction;
import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.entities.menu.Option;
import com.almis.awe.model.entities.screen.Screen;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.service.screen.ScreenRestrictionRequestCache;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

/**
 * Menu service tests
 *
 * @author pgarcia
 */
@Slf4j
@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

  @InjectMocks
  private MenuService menuService;
  @Mock
  private ApplicationContext context;
  @Mock
  private AweElements aweElements;
  @Mock
  private AweSession aweSession;
  @Mock
  private QueryService queryService;
  @Mock
  private MaintainService maintainService;
  @Mock
  private BaseConfigProperties baseConfigProperties;
  @Mock
  private FavouriteService favouriteService;

  @Mock
  private BaseConfigProperties.Files files;

  @BeforeEach
  void setUp() {
    menuService.setApplicationContext(context);
    QueryUtil queryUtil = mock(QueryUtil.class);
    lenient().when(context.getBean(QueryUtil.class)).thenReturn(queryUtil);
    lenient().when(queryUtil.getParameters(any(), any(), any())).thenAnswer(invocation -> JsonNodeFactory.instance.objectNode());
  }

  @Test
  void testGetMenu() throws AWException {
    when(context.getBean(AweSession.class)).thenReturn(aweSession);
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweSession.isAuthenticated()).thenReturn(false);
    when(baseConfigProperties.getFiles()).thenReturn(files);
    when(files.getMenuPublic()).thenReturn("public");
    when(aweElements.getMenu(anyString())).thenReturn(new Menu());
    assertNotNull(menuService.getMenu());
  }

  @Test
  void testGetPrivateMenuEmpty() throws AWException {
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweElements.getMenu(anyString())).thenReturn(new Menu());
    assertNotNull(menuService.getMenu("private"));
  }

  @Test
  void testUpdateMenuRestrictionTree() throws Exception {
    // When
    DataList dataList = new DataList();
    DataListUtil.addColumnWithOneRow(dataList, "restrictions", 4);
    when(queryService.launchPrivateQuery(anyString(), anyString(), anyString())).thenReturn(new ServiceData().setDataList(dataList));

    // Do
    ServiceData serviceData = menuService.updateMenuRestrictionTree("option");

    // Check
    assertEquals(AnswerType.OK, serviceData.getType());
    assertEquals(1, serviceData.getClientActionList().size());
    assertEquals(4, ((JsonNode) serviceData.getClientActionList().get(0).getParameterMap().get("data")).get("value").asInt());
  }

  @Test
  void testUpdateMenuRestrictionTreeNoData() throws Exception {
    // When
    when(queryService.launchPrivateQuery(anyString(), anyString(), anyString())).thenReturn(new ServiceData().setDataList(new DataList()));

    // Do
    ServiceData serviceData = menuService.updateMenuRestrictionTree("option");

    // Check
    assertEquals(AnswerType.OK, serviceData.getType());
  }

  @Test
  void testUpdateMenuRestrictionTreeCheckAction() throws Exception {
    // Arrange
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("restrictions", new CellData(2));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), anyString(), anyString())).thenReturn(new ServiceData().setDataList(dataList));
    String option = "option1";

    // Act
    ServiceData result = menuService.updateMenuRestrictionTree(option);

    // Assert
    assertNotNull(result);
    assertEquals(1, result.getClientActionList().size());
    ClientAction clientAction = result.getClientActionList().get(0);
    assertEquals("update-cell", clientAction.getType());
    assertEquals("report", clientAction.getAddress().getView());
    assertEquals("menu-option-tree", clientAction.getAddress().getComponent());
    assertEquals(option, clientAction.getAddress().getRow());
    assertEquals("number-of-restrictions", clientAction.getAddress().getColumn());
    assertNotNull(clientAction.getParameterMap());
    assertEquals(1, clientAction.getParameterMap().size());
    assertTrue(clientAction.getParameterMap().containsKey("data"));
    assertNotNull(clientAction.getParameterMap().get("data"));
  }

  @Test
  void testUpdateMenuRestrictionTreeThrowsException() throws Exception {
    // Arrange
    when(queryService.launchPrivateQuery(anyString(), anyString(), anyString())).thenThrow(new AWException("Error retrieving data"));
    String option = "option1";

    // Act & Assert
    assertThrows(AWException.class, () -> menuService.updateMenuRestrictionTree(option));
  }

  @Test
  void testGetMenuOptionTree() throws Exception {
    // Arrange
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("option", new CellData("option-2"));
    row.put("restrictions", new CellData(2));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), anyString(), anyString())).thenReturn(new ServiceData().setDataList(dataList));
    Menu menu = new Menu();
    menu
      .addElement(new Option().setName("option-1"))
      .addElement(new Option().setSeparator(true).setName("option-2"))
      .addElement(new Option().setName("option-3")
        .addElement(new Option().setName("option-4"))
        .addElement(new Option().setName("option-5")
          .addElement(new Option().setName("option-6"))
          .addElement(new Option().setRestricted(true).setName("option-7")))
        .addElement(new Option().setName("option-8")))
      .addElement(new Option().setName("option-9")
        .addElement(new Option().setScreen("screen").setName("option-10"))
        .addElement(new Option().setSeparator(true).setName("option-11")))
      .addElement(new Option().setName("option-12")
        .addElement(new Option().setScreen("screen").setName("option-13")));
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweElements.getMenu(anyString())).thenReturn(menu);
    when(baseConfigProperties.getFiles()).thenReturn(files);
    when(files.getMenuPrivate()).thenReturn("private");

    // Act
    ServiceData serviceData = menuService.getMenuOptionTree();

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    assertEquals(13, serviceData.getDataList().getRecords());
  }

  @Test
  void testGetMenuOptionTreeByModule() throws Exception {
    // Arrange
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("option", new CellData("option-2"));
    row.put("restriction", new CellData("R"));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(dataList));
    Menu menu = new Menu();
    menu
      .addElement(new Option().setScreen("screen").setName("option-1"))
      .addElement(new Option().setSeparator(true).setName("option-2"))
      .addElement(new Option().setName("option-3")
        .addElement(new Option().setName("option-4"))
        .addElement(new Option().setName("option-5")
          .addElement(new Option().setScreen("screen").setName("option-6"))
          .addElement(new Option().setRestricted(true).setName("option-7")))
        .addElement(new Option().setName("option-8")))
      .addElement(new Option().setName("option-9")
        .addElement(new Option().setName("option-10"))
        .addElement(new Option().setName("option-11")))
      .addElement(new Option().setName("option-12")
        .addElement(new Option().setName("option-13")));
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweElements.getMenu(anyString())).thenReturn(menu);
    when(baseConfigProperties.getFiles()).thenReturn(files);
    when(files.getMenuPrivate()).thenReturn("private");

    // Act
    ServiceData serviceData = menuService.getMenuOptionTreeByModule(null, null, null);

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    assertEquals(12, serviceData.getDataList().getRecords());
  }

  @Test
  void testGetMenuOptionTreeByModuleWithProfile() throws Exception {
    // Arrange
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("option", new CellData("option-2"));
    row.put("restriction", new CellData("R"));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(dataList));
    Menu menu = new Menu();
    menu
      .addElement(new Option().setName("option-1"))
      .addElement(new Option().setSeparator(true).setName("option-2"))
      .addElement(new Option().setScreen("screen").setName("option-3")
        .addElement(new Option().setName("option-4"))
        .addElement(new Option().setName("option-5")
          .addElement(new Option().setName("option-6"))
          .addElement(new Option().setScreen("screen").setName("option-7")))
        .addElement(new Option().setName("option-8")))
      .addElement(new Option().setName("option-9")
        .addElement(new Option().setName("option-10"))
        .addElement(new Option().setName("option-11")))
      .addElement(new Option().setRestricted(true).setName("option-12")
        .addElement(new Option().setName("option-13")));
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweElements.getMenu(anyString())).thenReturn(menu);
    when(baseConfigProperties.getFiles()).thenReturn(files);
    when(files.getMenuPrivate()).thenReturn("private");

    // Act
    ServiceData serviceData = menuService.getMenuOptionTreeByModule(null, 1, "test");

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    assertEquals(12, serviceData.getDataList().getRecords());
  }

  @Test
  void testGetMenuOptionTreeByModuleWithUser() throws Exception {
    // Arrange
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("option", new CellData("option-2"));
    row.put("restriction", new CellData("R"));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(dataList));
    Menu menu = new Menu();
    menu
      .addElement(new Option().setName("option-1"))
      .addElement(new Option().setName("option-2"))
      .addElement(new Option().setName("option-3")
        .addElement(new Option().setRestricted(true).setName("option-4"))
        .addElement(new Option().setName("option-5")
          .addElement(new Option().setName("option-6"))
          .addElement(new Option().setScreen("screen").setName("option-7")))
        .addElement(new Option().setName("option-8")))
      .addElement(new Option().setName("option-9")
        .addElement(new Option().setScreen("screen").setName("option-10"))
        .addElement(new Option().setSeparator(true).setName("option-11")))
      .addElement(new Option().setName("option-12")
        .addElement(new Option().setName("option-13")));
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweElements.getMenu(anyString())).thenReturn(menu);
    when(baseConfigProperties.getFiles()).thenReturn(files);
    when(files.getMenuPrivate()).thenReturn("private");

    // Act
    ServiceData serviceData = menuService.getMenuOptionTreeByModule(1, null, "test");

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    assertEquals(12, serviceData.getDataList().getRecords());
    assertEquals("R", ((ObjectNode) serviceData.getDataList().getRows().get(1).get("restriction").getObjectValue()).get("value").asString());
  }

  @Test
  void testAllowMenuOption() throws Exception {
    // Arrange
    changeOptionRestriction();
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("option", new CellData("option-2"));
    row.put("restriction", new CellData("R"));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(dataList));

    // Act
    ServiceData serviceData = menuService.allowMenuOption(null, null, "test");

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    verify(maintainService, times(1)).launchPrivateMaintain(anyString(), any(ObjectNode.class));
  }

  @Test
  void testRestrictMenuOption() throws Exception {
    // Arrange
    changeOptionRestriction();
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(new DataList()));

    // Act
    ServiceData serviceData = menuService.restrictMenuOption(null, null, "test");

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    verify(maintainService, times(1)).launchPrivateMaintain(anyString(), any(ObjectNode.class));
  }

  @Test
  void testRemoveRestriction() throws Exception {
    // Arrange
    changeOptionRestriction();
    DataList dataList = new DataList();
    Map<String, CellData> row = new HashMap<>();
    row.put("option", new CellData("option-2"));
    row.put("restriction", new CellData("R"));
    dataList.addRow(row);
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(dataList));

    // Act
    ServiceData serviceData = menuService.removeRestriction(null, null, "test");

    // Assert
    assertEquals(AnswerType.OK, serviceData.getType());
    verify(maintainService, times(1)).launchPrivateMaintain(anyString(), any(ObjectNode.class));
  }

  private void changeOptionRestriction() {
    // Arrange
    when(context.getBean(MaintainService.class)).thenReturn(maintainService);
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
  }

  @Test
  void testGetMenuWithFavourites() throws AWException {
    when(context.getBean(AweSession.class)).thenReturn(aweSession);
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweSession.isAuthenticated()).thenReturn(true);
    when(aweSession.getUser()).thenReturn("user");
    when(baseConfigProperties.getFiles()).thenReturn(files);
    when(files.getMenuPrivate()).thenReturn("private");
    when(aweElements.getMenu(anyString())).thenReturn(new Menu()
      .addElement(new Option().setName("test"))
      .addElement(new Option().setName("test2"))
      .addElement(new Option().setName("test3"))
      .addElement(new Option().setName("test4"))
    );
    when(favouriteService.getFavourites(anyString())).thenReturn(Arrays.asList(
      new Favourite().setOption("test"),
      new Favourite().setOption("test4")
    ));
    Menu menu = menuService.getMenu();
    assertNotNull(menu);
    assertEquals(8, menu.getElementsByType(Option.class).size());
    assertEquals("favourites - favourite-test - favourite-test4 - favourites-separator - test - test2 - test3 - test4",
      menu.getElementsByType(Option.class).stream().map(Option::getId).collect(Collectors.joining(" - ")));
  }

  @Test
  void getMenuWithRestrictions() throws AWException {
    Menu menu = new Menu()
      .addElement(new Option().setName("test"))
      .addElement(new Option().setName("test2"))
      .addElement(new Option().setName("test3")
        .addElement(new Option().setName("test3-1")
          .addElement(new Option().setName("test3-1-1"))))
      .addElement(new Option().setName("test4"))
      .addElement(new Option().setName("test5")
        .addElement(new Option().setName("test5-1")
          .addElement(new Option().setName("test5-1-1"))
          .addElement(new Option().setName("test5-1-2")))
        .addElement(new Option().setName("test5-2")))
      .addElement(new Option().setName("test6"))
      .addElement(new Option().setName("test7"));

    List<ScreenRestriction> screenRestrictionList = Arrays.asList(
      new ScreenRestriction().setOption("test").setRestricted(true),
      new ScreenRestriction().setOption("test").setRestricted(true).setProfile("1"),
      new ScreenRestriction().setOption("test").setRestricted(false).setUser("test"),
      new ScreenRestriction().setOption("test2").setRestricted(true),
      new ScreenRestriction().setOption("test2").setRestricted(false).setProfile("1"),
      new ScreenRestriction().setOption("test3").setRestricted(true),
      new ScreenRestriction().setOption("test4").setRestricted(true).setUser("test"),
      new ScreenRestriction().setOption("test6").setRestricted(true).setProfile("1"),
      new ScreenRestriction().setOption("test7").setRestricted(false),
      new ScreenRestriction().setOption("test7").setRestricted(true).setUser("test"),
      new ScreenRestriction().setOption("test5-1").setRestricted(true).setProfile("1")
    );

    when(context.getBean(AweSession.class)).thenReturn(aweSession);
    when(aweSession.isAuthenticated()).thenReturn(true);
    when(queryService.launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(
      DataListUtil.fromBeanList(screenRestrictionList)
    ));

    menu = menuService.getMenuWithRestrictions(menu);

    assertEquals(13, menu.getElementsByType(Option.class).size());
    assertEquals(9, menu.getElementsByType(Option.class).stream().filter(Option::isRestricted).count());
  }

  @Nested
  class ScreenRestrictionsInARequest {

    private final List<ScreenRestriction> restrictions = List.of(
      new ScreenRestriction().setOption("test").setRestricted(true),
      new ScreenRestriction().setOption("test2").setRestricted(true).setUser("test"));

    @BeforeEach
    void setUpRequest() throws AWException {
      RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
      when(context.getBean(AweSession.class)).thenReturn(aweSession);
      when(aweSession.isAuthenticated()).thenReturn(true);
      lenient().when(aweSession.getParameter(String.class, AweConstants.SESSION_USER)).thenReturn("test");
      when(queryService.launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class)))
        .thenAnswer(invocation -> new ServiceData().setDataList(DataListUtil.fromBeanList(restrictions)));
    }

    @AfterEach
    void tearDownRequest() {
      RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void areReadFromTheDatabaseOncePerRequest() throws AWException {
      Menu first = menuService.getMenuWithRestrictions(restrictableMenu());
      Menu second = menuService.getMenuWithRestrictions(restrictableMenu());

      verify(queryService, times(1)).launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class));
      assertEquals(List.of("test", "test2"), restrictedNames(first));
      assertEquals(List.of("test", "test2"), restrictedNames(second));
    }

    @Test
    void areReadAgainOutsideARequest() throws AWException {
      RequestContextHolder.resetRequestAttributes();

      menuService.getMenuWithRestrictions(restrictableMenu());
      menuService.getMenuWithRestrictions(restrictableMenu());

      verify(queryService, times(2)).launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {AweConstants.SESSION_USER, AweConstants.SESSION_PROFILE, AweConstants.SESSION_RESTRICTION,
      AweConstants.SESSION_DATABASE, AweConstants.SESSION_LANGUAGE})
    void areReadAgainWhenTheSessionChanges(String sessionParameter) throws AWException {
      menuService.getMenuWithRestrictions(restrictableMenu());
      lenient().when(aweSession.getParameter(String.class, sessionParameter)).thenReturn("changed");

      menuService.getMenuWithRestrictions(restrictableMenu());

      verify(queryService, times(2)).launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class));
    }

    @Test
    void areReadAgainAfterAMaintain() throws AWException {
      menuService.getMenuWithRestrictions(restrictableMenu());
      ScreenRestrictionRequestCache.clear();

      menuService.getMenuWithRestrictions(restrictableMenu());

      verify(queryService, times(2)).launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class));
    }

    private Menu restrictableMenu() {
      return new Menu()
        .addElement(new Option().setName("test"))
        .addElement(new Option().setName("test2"))
        .addElement(new Option().setName("test3"));
    }

    private List<String> restrictedNames(Menu menu) {
      return menu.getElementsByType(Option.class).stream().filter(Option::isRestricted).map(Option::getName).toList();
    }
  }

  private Option launcherOption(String name, Option... children) {
    Option option = new Option().setMenuScreen(true).setScreen(name + "-screen");
    option.setName(name);
    option.setLabel("LABEL_" + name);
    for (Option child : children) {
      option.addElement(child);
    }
    return option;
  }

  private Menu threeLevelLauncherMenu() {
    Option leaf = new Option().setScreen("leaf-screen");
    leaf.setName("level3-leaf");
    Menu menu = new Menu().addElement(
      launcherOption("level1", launcherOption("level2", launcherOption("level3", leaf))));
    menu.defineRelationship();
    return menu;
  }

  private void mockAvailableOptions(Menu menu) throws AWException {
    when(context.getBean(AweSession.class)).thenReturn(aweSession);
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweSession.isAuthenticated()).thenReturn(false);
    when(baseConfigProperties.getScreen()).thenReturn(new BaseConfigProperties.Screen());
    when(aweElements.getMenu(anyString())).thenReturn(menu);
  }

  @Test
  void nestedLaunchersAreGeneratedAtEveryLevel() throws AWException {
    Menu menu = threeLevelLauncherMenu();
    mockAvailableOptions(menu);

    for (String level : List.of("level1", "level2", "level3")) {
      assertEquals(level + "-screen", menuService.getAvailableOptionScreen(level, menu).getId());
    }
  }

  @Test
  void restrictedNestedLauncherCannotBeOpened() throws AWException {
    Menu menu = threeLevelLauncherMenu();
    menu.getOptionByName("level2").setRestricted(true);
    mockAvailableOptions(menu);

    assertEquals("level1-screen", menuService.getAvailableOptionScreen("level1", menu).getId());
    // Without a session a nested launcher that cannot be resolved is an expired session: the client asks the user to
    // sign in again instead of showing the screen as not found (#935)
    assertThrows(AWESessionException.class, () -> menuService.getAvailableOptionScreen("level2", menu));
    assertThrows(AWESessionException.class, () -> menuService.getAvailableOptionScreen("level3", menu));
  }

  @Test
  void getScreenStoresAnInitializedCopyIndependentOfTheReturnedScreen() throws AWException {
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    Screen definition = new Screen();
    definition.setId("screen");
    when(aweElements.getScreen("screen")).thenReturn(definition);
    ArgumentCaptor<Screen> stored = ArgumentCaptor.forClass(Screen.class);

    Screen screen = menuService.getScreen("screen", "option");

    verify(aweElements).setScreen(stored.capture());
    assertTrue(screen.isInitialized());
    assertTrue(stored.getValue().isInitialized());
    assertNotSame(screen, stored.getValue());
  }

  @Test
  void getScreenDoesNotStoreAnAlreadyInitializedScreen() throws AWException {
    when(context.getBean(AweElements.class)).thenReturn(aweElements);
    Screen definition = new Screen();
    definition.setId("screen");
    definition.setInitialized(true);
    when(aweElements.getScreen("screen")).thenReturn(definition);

    Screen screen = menuService.getScreen("screen", "option");

    assertTrue(screen.isInitialized());
    verify(aweElements, never()).setScreen(any());
  }
}
