package com.almis.awe.service.screen;

import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.ScreenRestriction;
import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.entities.menu.Option;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Manage the specific configuration of a screen
 */
public class ScreenRestrictionGenerator {

  /**
   * Store screen target data in components
   *
   * @param screenRestrictions Screen restriction list
   * @param menu               Component map
   */
  public void applyScreenRestriction(List<ScreenRestriction> screenRestrictions, Menu menu) {
    Option favourites = getFavourites(menu);

    // Apply global restrictions, then profile restrictions and then user restrictions
    List<ScreenRestriction> restrictions = Stream.of(
        screenRestrictions.stream().filter(restriction -> restriction.getUser() == null && restriction.getProfile() == null),
        screenRestrictions.stream().filter(restriction -> restriction.getUser() == null && restriction.getProfile() != null),
        screenRestrictions.stream().filter(restriction -> restriction.getUser() != null && restriction.getProfile() == null))
      .flatMap(Function.identity())
      .toList();
    restrictions.forEach(restriction -> applyScreenRestriction(restriction, menu, favourites));

    if (favourites != null) {
      // The last restriction of the group decides it. Without any available favourite it would be an option without screen
      boolean restricted = restrictions.stream()
        .filter(restriction -> AweConstants.FAVOURITES_OPTION.equalsIgnoreCase(restriction.getOption()))
        .reduce((previous, last) -> last)
        .map(ScreenRestriction::isRestricted)
        .orElse(false);
      if (restricted || favourites.getOptions().stream().allMatch(Option::isRestricted)) {
        favourites.setRestricted(true);
        menu.getOptionByName(AweConstants.FAVOURITES_SEPARATOR_OPTION).setRestricted(true);
      }
    }
  }

  /**
   * Group with the favourites of the user that AWE adds to the menu, known by the identifiers of its options. An option
   * of the application with the same name is not one
   *
   * @param menu Menu
   * @return Favourites group (null if the menu does not have it)
   */
  private Option getFavourites(Menu menu) {
    Option group = menu.getOptionByName(AweConstants.FAVOURITES_OPTION);
    return group != null && !group.getOptions().isEmpty() && group.getOptions().stream()
      .allMatch(option -> (AweConstants.FAVOURITE_ID_PREFIX + option.getName()).equals(option.getId())) ? group : null;
  }

  /**
   * Apply screen restriction to options. A favourite is a copy of its option out of its group, so it also gets the
   * restriction of the groups of its option, but not the one of the favourites group: allowing it does not allow them
   *
   * @param screenRestriction Screen restriction
   * @param menu              Menu to apply restrictions
   * @param favourites        Favourites group (null if the menu does not have it)
   */
  private void applyScreenRestriction(ScreenRestriction screenRestriction, Menu menu, Option favourites) {
    List<Option> options = menu.getOptionsByName(screenRestriction.getOption()).stream()
      .filter(option -> option != favourites)
      .toList();
    options.forEach(o -> deepRestriction(o, screenRestriction.isRestricted()));

    if (favourites != null) {
      Set<String> children = options.stream()
        .flatMap(o -> o.getElementsByType(Option.class).stream())
        .map(Option::getName)
        .collect(Collectors.toSet());
      favourites.getOptions().stream()
        .filter(favourite -> children.contains(favourite.getName()))
        .forEach(favourite -> favourite.setRestricted(screenRestriction.isRestricted()));
    }
  }

  /**
   * Store screen target data in components
   *
   * @param module Current module
   * @param menu   Component map
   */
  public void applyModuleRestriction(String module, Menu menu) {
    // Apply module restriction to menu
    if (module != null) {
      menu.getElementsByType(Option.class).stream()
        .filter(option -> option.getModule() != null && !module.equalsIgnoreCase(option.getModule()))
        .forEach(o -> deepRestriction(o, true));
    }
  }

  /**
   * Apply deep restriction
   *
   * @param currentOption Current option
   */
  private void deepRestriction(Option currentOption, boolean restricted) {
    // Set option as restricted
    currentOption.setRestricted(restricted);

    // Retrieve each option child and restrict it
    currentOption.getElementsByType(Option.class).forEach(option -> option.setRestricted(restricted));
  }
}
