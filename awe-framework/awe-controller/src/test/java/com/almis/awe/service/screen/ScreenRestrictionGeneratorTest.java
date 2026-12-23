package com.almis.awe.service.screen;

import com.almis.awe.model.dto.ScreenRestriction;
import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.entities.menu.Option;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Restrictions applied to the options of a menu
 */
class ScreenRestrictionGeneratorTest {

  /**
   * Only the group of favourites that AWE adds gets the restrictions of the favourites: an option of the application with
   * the same name keeps the order of the levels, the user after the profile, also when the user has favourites
   */
  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void anOwnFavouritesOptionKeepsTheOrderOfTheLevels(boolean userWithFavourites) {
    Option child = option("favourite-child");
    List<Option> options = new ArrayList<>(List.of(option("group", option("favourites", child))));
    if (userWithFavourites) {
      Option favourite = option("users");
      favourite.setId("favourite-users");
      options.addAll(0, List.of(option("favourites", favourite), option("favourites-separator")));
      options.add(option("users"));
    }
    Menu menu = new Menu();
    menu.setElementList(new ArrayList<>(options));

    new ScreenRestrictionGenerator().applyScreenRestriction(List.of(
      new ScreenRestriction().setOption("favourite-child").setProfile("profile").setRestricted(false),
      new ScreenRestriction().setOption("favourites").setUser("user").setRestricted(true)), menu);

    assertThat(child.isRestricted()).isTrue();
    // The restriction of the group of the user hides it and its separator, not the option of its favourite
    if (userWithFavourites) {
      assertThat(options.subList(0, 2)).allMatch(Option::isRestricted);
      assertThat(options.get(options.size() - 1).isRestricted()).isFalse();
    }
  }

  private static Option option(String name, Option... children) {
    return (Option) new Option().setName(name).setElementList(new ArrayList<>(List.of(children)));
  }
}
