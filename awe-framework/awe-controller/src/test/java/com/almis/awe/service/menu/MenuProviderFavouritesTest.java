package com.almis.awe.service.menu;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.dto.Favourite;
import com.almis.awe.model.entities.Element;
import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.entities.menu.Option;
import com.almis.awe.service.FavouriteService;
import com.almis.awe.service.QueryService;
import com.almis.awe.service.screen.ScreenComponentGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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
    menu.setElementList(new ArrayList<>(List.of(option("users"), option("profiles"))));
    when(aweElements.getMenu(baseConfigProperties.getFiles().getMenuPrivate())).thenReturn(menu);
  }

  @Test
  void ignoresFavouriteOfOptionMissingFromMenu() throws Exception {
    when(favouriteService.getFavourites("test")).thenReturn(List.of(favourite("removed"), favourite("users")));

    Menu menu = menuProvider.getMenu();

    assertThat(names(menu.getElementList())).containsExactly("favourites", "favourites-separator", "users", "profiles");
    assertThat(names(menu.getElementList().getFirst().getElementList())).containsExactly("users");
  }

  @Test
  void omitsFavouritesGroupWhenNoFavouriteIsInMenu() throws Exception {
    when(favouriteService.getFavourites("test")).thenReturn(List.of(favourite("removed")));

    Menu menu = menuProvider.getMenu();

    assertThat(names(menu.getElementList())).containsExactly("users", "profiles");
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
