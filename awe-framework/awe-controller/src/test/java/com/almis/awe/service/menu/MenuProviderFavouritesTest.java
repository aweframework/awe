package com.almis.awe.service.menu;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.Favourite;
import com.almis.awe.model.dto.ScreenRestriction;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.Element;
import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.entities.menu.Option;
import com.almis.awe.model.entities.screen.component.action.ButtonAction;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.model.util.data.QueryUtil;
import com.almis.awe.service.FavouriteService;
import com.almis.awe.service.QueryService;
import com.almis.awe.service.screen.ScreenComponentGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * Favourites added to the private menu by {@link MenuProvider}
 */
@ExtendWith(MockitoExtension.class)
class MenuProviderFavouritesTest {

  @Mock
  private QueryService queryService;
  @Mock
  private ScreenComponentGenerator screenComponentGenerator;
  @Mock
  private FavouriteService favouriteService;
  @Mock
  private ApplicationContext applicationContext;
  @Mock
  private AweSession aweSession;
  @Mock
  private AweElements aweElements;
  @Mock
  private QueryUtil queryUtil;

  private MenuProvider menuProvider;

  @BeforeEach
  void setUp() throws Exception {
    BaseConfigProperties baseConfigProperties = new BaseConfigProperties();
    menuProvider = new MenuProvider(queryService, screenComponentGenerator, baseConfigProperties, favouriteService);
    menuProvider.setApplicationContext(applicationContext);
    when(applicationContext.getBean(AweSession.class)).thenReturn(aweSession);
    when(applicationContext.getBean(AweElements.class)).thenReturn(aweElements);
    when(aweSession.isAuthenticated()).thenReturn(true);
    when(aweSession.getUser()).thenReturn("test");

    Menu menu = new Menu();
    menu.setElementList(new ArrayList<>(List.of(option("users"), option("profiles"),
      option("hidden").setInvisible(true),
      (Option) option("tools").setElementList(new ArrayList<>(List.of(option("sites")))))));
    when(aweElements.getMenu(baseConfigProperties.getFiles().getMenuPrivate())).thenReturn(menu);
  }

  @Test
  void ignoresFavouriteOfOptionMissingFromMenu() throws Exception {
    when(favouriteService.getFavourites("test")).thenReturn(List.of(favourite("removed"), favourite("users")));

    Menu menu = menuProvider.getMenu();

    assertThat(names(menu.getElementList())).containsExactly("favourites", "favourites-separator", "users", "profiles", "hidden", "tools");
    assertThat(names(menu.getElementList().getFirst().getElementList())).containsExactly("users");
  }

  @Test
  void omitsFavouritesGroupWhenNoFavouriteIsShownInMenu() throws Exception {
    // A group with only hidden options opened a screen that does not exist
    when(favouriteService.getFavourites("test")).thenReturn(List.of(favourite("removed"), favourite("hidden")));

    Menu menu = menuProvider.getMenu();

    assertThat(names(menu.getElementList())).containsExactly("users", "profiles", "hidden", "tools");
  }

  @Test
  void refreshMenuGivesActionsToTheFavouritesGroup() throws Exception {
    when(favouriteService.getFavourites("test")).thenReturn(List.of(favourite("users")));
    when(applicationContext.getBean(QueryUtil.class)).thenReturn(queryUtil);
    when(queryUtil.getParameters(null, "1", "0")).thenReturn(JsonNodeFactory.instance.objectNode());
    when(queryService.launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class)))
      .thenReturn(new ServiceData().setDataList(new DataList()));
    doAnswer(invocation -> {
      invocation.<Menu>getArgument(0).getElementsByType(Option.class)
        .forEach(option -> option.setActionList(List.of(new ButtonAction())));
      return null;
    }).when(screenComponentGenerator).applyOptionActions(any(Menu.class));

    @SuppressWarnings("unchecked")
    List<Option> options = (List<Option>) menuProvider.refreshMenu()
      .getVariable(AweConstants.ACTION_MENU_OPTIONS).getObjectValue();

    assertThat(names(options)).containsExactly("favourites", "favourites-separator", "users", "profiles", "hidden", "tools");
    assertThat(options).allSatisfy(option -> assertThat(option.getActionList()).as(option.getName()).isNotNull());
  }

  /**
   * A favourite is available only while its option is: the restriction of the group of the option reaches it, and the
   * favourites group goes away without any available option. Allowing the group does not allow its favourites
   */
  @ParameterizedTest
  @CsvSource({"users, false", "sites, true"})
  void aFavouriteFollowsTheRestrictionOfTheGroupOfItsOption(String otherFavourite, boolean groupRestricted) throws Exception {
    when(favouriteService.getFavourites("test")).thenReturn(List.of(favourite("sites"), favourite(otherFavourite)));
    when(applicationContext.getBean(QueryUtil.class)).thenReturn(queryUtil);
    when(queryUtil.getParameters(null, "1", "0")).thenReturn(JsonNodeFactory.instance.objectNode());
    when(queryService.launchPrivateQuery(eq(AweConstants.SCREEN_RESTRICTION_QUERY), any(ObjectNode.class)))
      .thenReturn(new ServiceData().setDataList(DataListUtil.fromBeanList(List.of(
        new ScreenRestriction().setOption("tools").setProfile("ADM").setRestricted(true),
        new ScreenRestriction().setOption("favourites").setUser("test").setRestricted(false)))));

    Menu menu = menuProvider.getMenuWithRestrictions();

    Option group = menu.getOptionByName("favourites");
    assertThat(group.isRestricted()).isEqualTo(groupRestricted);
    assertThat(menu.getOptionByName("favourites-separator").isRestricted()).isEqualTo(groupRestricted);
    assertThat(menu.getOptionsByName("sites")).hasSizeGreaterThan(1).allMatch(Option::isRestricted);
    assertThat(menu.getOptionsByName("users")).noneMatch(Option::isRestricted);
  }

  private static Option option(String name) {
    return (Option) new Option().setName(name);
  }

  private static Favourite favourite(String option) {
    return new Favourite().setOption(option);
  }

  private static List<String> names(List<? extends Element> elements) {
    return elements.stream().map(element -> ((Option) element).getName()).toList();
  }
}
