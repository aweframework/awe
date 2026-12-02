package com.almis.awe.service.access;

import com.almis.awe.model.entities.menu.Menu;
import com.almis.awe.model.entities.menu.Option;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Computes the effective access of a subject (a profile or a user) to every option of a menu, with the layer that
 * decides it. It follows the order of the real menu of a session ({@code MenuProvider.getMenuWithAllRestrictions} with
 * {@code ScreenRestrictionGenerator}): the module restriction first, then the global rules (the base profile file, then
 * the database rules without user nor profile), the profile rules and the user rules. The last rule wins and a rule
 * applies to the option and all its descendants.
 */
public final class AccessCascade {

  private AccessCascade() {
  }

  /**
   * Layer of a rule, in the order of the cascade
   */
  public enum Layer {
    NONE, MODULE, BASE_PROFILE, GLOBAL, PROFILE, USER
  }

  /**
   * Warning of an option
   */
  public enum Warning {
    // Allowed while an ancestor is denied: it is not reachable from the menu
    PARENT_DENIED,
    // The own rule of the subject does not change the access, without module nor in any module of the menu
    REDUNDANT
  }

  /**
   * A rule of a layer on an option
   *
   * @param layer      Layer
   * @param option     Option name
   * @param restricted Restricted (deny) or not (allow)
   */
  public record Rule(Layer layer, String option, boolean restricted) {
  }

  /**
   * Effective access of an option
   *
   * @param option       Option
   * @param parent       Parent option (null on the first level)
   * @param allowed      The option is allowed
   * @param layer        Layer that decides (NONE when no rule applies: allowed by default)
   * @param ruleOption   Option that carries the deciding rule (itself, or an ancestor when it is inherited)
   * @param moduleOption Option whose module hides this one (itself or an ancestor), null when the module does not hide it
   * @param ownRule      Own rule of the subject on the option: "A", "R" or ""
   * @param warning      Warning, null when there is none
   */
  public record OptionAccess(Option option, Option parent, boolean allowed, Layer layer, Option ruleOption,
                             Option moduleOption, String ownRule, Warning warning) {

    /**
     * The deciding rule is on an ancestor
     *
     * @return Inherited
     */
    public boolean inherited() {
      return ruleOption != null && ruleOption != option;
    }
  }

  /**
   * Result of the cascade
   *
   * @param options Effective access of every option, parents before their children
   * @param rules   Rules of the cascade
   */
  public record Result(List<OptionAccess> options, List<Rule> rules) {

    /**
     * Find the access of an option by name
     *
     * @param name Option name
     * @return Option access
     */
    public Optional<OptionAccess> find(String name) {
      return options.stream().filter(access -> access.option().getName().equalsIgnoreCase(name)).findFirst();
    }

    /**
     * Rule of a layer on an option (the last one of the layer)
     *
     * @param layer  Layer
     * @param option Option name
     * @return "A", "R" or "" when the layer has no rule on the option
     */
    public String ruleOf(Layer layer, String option) {
      return AccessCascade.ruleOf(rules, layer, option);
    }
  }

  /**
   * Evaluate the cascade
   *
   * @param menu         Menu (not modified)
   * @param module       Selected module (null for none)
   * @param rules        Rules (any order of layers; the order inside a layer is kept)
   * @param subjectLayer Layer of the subject: PROFILE or USER
   * @return Result
   */
  public static Result evaluate(Menu menu, String module, List<Rule> rules, Layer subjectLayer) {
    List<Rule> ordered = order(rules);
    Tree tree = new Tree(menu.getElementList());
    States states = tree.simulate(module, ordered);
    List<String> contexts = getContexts(tree, module);
    Map<String, List<Rule>> ownRules = Tree.byName(ordered.stream()
      .filter(rule -> rule.layer() == subjectLayer)
      .toList());
    Redundancy redundancy = new Redundancy(tree, contexts, ordered, subjectLayer);

    Map<String, Boolean> redundantByName = new HashMap<>();
    List<OptionAccess> options = new ArrayList<>();
    for (int node = 0; node < tree.size(); node++) {
      Option option = tree.option(node);
      int slot = tree.slot(node);
      String ownRule = lastRule(ownRules, option.getName());
      Warning warning = null;
      if (!states.restricted[slot] && tree.hasDeniedAncestor(node, states)) {
        warning = Warning.PARENT_DENIED;
      } else if (!ownRule.isEmpty() && redundantByName.computeIfAbsent(option.getName().toLowerCase(),
        redundancy::isRedundant)) {
        warning = Warning.REDUNDANT;
      }
      int parent = tree.parent(node);
      options.add(new OptionAccess(option, parent < 0 ? null : tree.option(parent), !states.restricted[slot],
        states.layer[slot], states.ruleOption[slot], states.moduleOption[slot], ownRule, warning));
    }
    return new Result(List.copyOf(options), ordered);
  }

  /**
   * Rules after a change of the own rules of a layer on some options, as the restriction maintains store it: a rule of
   * the layer on the option changes in its place (update-restriction keeps its row), a new one goes last in its layer
   * (new-restriction) and a removal drops it (delete-restriction). Nothing is stored
   *
   * @param rules      Rules
   * @param layer      Layer of the own rules: PROFILE or USER
   * @param options    Option names
   * @param restricted Deny (true), allow (false) or remove the rule (null)
   * @return Rules after the change
   */
  public static List<Rule> change(List<Rule> rules, Layer layer, Collection<String> options, Boolean restricted) {
    Map<String, String> pending = new LinkedHashMap<>();
    options.forEach(option -> pending.putIfAbsent(option.toLowerCase(), option));
    Set<String> changing = Set.copyOf(pending.keySet());
    List<Rule> changed = new ArrayList<>();
    for (Rule rule : rules) {
      String name = rule.option() == null ? null : rule.option().toLowerCase();
      if (rule.layer() != layer || !changing.contains(name)) {
        changed.add(rule);
      } else {
        pending.remove(name);
        if (restricted != null) {
          changed.add(new Rule(layer, rule.option(), restricted));
        }
      }
    }
    if (restricted != null) {
      pending.values().forEach(option -> changed.add(new Rule(layer, option, restricted)));
    }
    return changed;
  }

  /**
   * Rules in the order of the cascade: base profile file, database global rules, profile and user rules, keeping the
   * order inside each layer as ScreenRestrictionGenerator does (getScreenRestrictions lists the base profile rules first)
   */
  private static List<Rule> order(List<Rule> rules) {
    return rules.stream()
      .filter(rule -> rule.layer() != Layer.NONE && rule.layer() != Layer.MODULE)
      .sorted(Comparator.comparingInt(AccessCascade::group))
      .toList();
  }

  private static int group(Rule rule) {
    return switch (rule.layer()) {
      case GLOBAL -> 1;
      case PROFILE -> 2;
      case USER -> 3;
      default -> 0;
    };
  }

  private static String ruleOf(List<Rule> rules, Layer layer, String option) {
    String rule = "";
    for (Rule candidate : rules) {
      if (candidate.layer() == layer && candidate.option() != null && candidate.option().equalsIgnoreCase(option)) {
        rule = candidate.restricted() ? "R" : "A";
      }
    }
    return rule;
  }

  /**
   * Last rule of a list of rules indexed by name that matches an option name ignoring case, as {@link #ruleOf}
   */
  private static String lastRule(Map<String, List<Rule>> rulesByName, String option) {
    if (option == null) {
      return "";
    }
    List<Rule> candidates = rulesByName.getOrDefault(fold(option), List.of());
    for (int index = candidates.size() - 1; index >= 0; index--) {
      Rule candidate = candidates.get(index);
      if (candidate.option().equalsIgnoreCase(option)) {
        return candidate.restricted() ? "R" : "A";
      }
    }
    return "";
  }

  /**
   * Key of a name for the indexes: two names equal ignoring case ({@link String#equalsIgnoreCase}) always have the same
   * key, so a lookup by key followed by equalsIgnoreCase finds exactly the names a full scan would
   */
  private static String fold(String name) {
    StringBuilder folded = new StringBuilder(name.length());
    name.codePoints().forEach(codePoint -> folded.appendCodePoint(
      Character.toLowerCase(Character.toUpperCase(codePoint))));
    return folded.toString();
  }

  /**
   * Modules the real menu can be evaluated in: none, the selected one and the module of each option. A rule wins over the
   * module restriction, so a rule that changes nothing without module can show an option of another module
   */
  private static List<String> getContexts(Tree tree, String module) {
    Map<String, String> modules = new LinkedHashMap<>();
    if (module != null) {
      modules.put(module.toLowerCase(), module);
    }
    for (int node = 0; node < tree.size(); node++) {
      String optionModule = tree.option(node).getModule();
      if (optionModule != null) {
        modules.putIfAbsent(optionModule.toLowerCase(), optionModule);
      }
    }
    List<String> contexts = new ArrayList<>();
    contexts.add(null);
    contexts.addAll(modules.values());
    return contexts;
  }

  /**
   * The own rules of the subject on an option are redundant when the access of every option is the same without them,
   * without module and in every module of the menu: removing them changes nothing in any menu of the subject. The
   * access with every rule is computed once per context and reused for every option
   */
  private static final class Redundancy {
    private final Tree tree;
    private final List<String> contexts;
    private final List<Rule> rules;
    private final Layer subjectLayer;
    private final Map<String, States> statesByContext = new HashMap<>();

    private Redundancy(Tree tree, List<String> contexts, List<Rule> rules, Layer subjectLayer) {
      this.tree = tree;
      this.contexts = contexts;
      this.rules = rules;
      this.subjectLayer = subjectLayer;
    }

    private boolean isRedundant(String optionName) {
      List<Rule> withoutOwnRule = rules.stream()
        .filter(rule -> rule.layer() != subjectLayer || !optionName.equalsIgnoreCase(rule.option()))
        .toList();
      for (String context : contexts) {
        States states = statesByContext.computeIfAbsent(context, module -> tree.simulate(module, rules));
        States alternative = tree.simulate(context, withoutOwnRule);
        if (!Arrays.equals(states.restricted, alternative.restricted)) {
          return false;
        }
      }
      return true;
    }
  }

  /**
   * The options of the menu, parents before their children: the descendants of an option are the nodes that follow it
   * up to its end, so a rule applies to a range of nodes instead of walking the whole menu. Each node keeps the state
   * of its option (an option found twice in the menu shares it, as the options are compared by identity)
   */
  private static final class Tree {
    private final List<Option> options = new ArrayList<>();
    private final List<Integer> parents = new ArrayList<>();
    private final int[] ends;
    private final int[] slots;
    private final int slotCount;
    private final Map<String, List<Integer>> nodesByName = new HashMap<>();

    private Tree(List<Option> topOptions) {
      List<Integer> endList = new ArrayList<>();
      collect(topOptions, -1, endList);
      ends = endList.stream().mapToInt(Integer::intValue).toArray();
      slots = new int[options.size()];
      Map<Option, Integer> slotByOption = new IdentityHashMap<>();
      for (int node = 0; node < options.size(); node++) {
        Option option = options.get(node);
        Integer slot = slotByOption.get(option);
        if (slot == null) {
          slot = slotByOption.size();
          slotByOption.put(option, slot);
        }
        slots[node] = slot;
        if (option.getName() != null) {
          nodesByName.computeIfAbsent(fold(option.getName()), key -> new ArrayList<>()).add(node);
        }
      }
      slotCount = slotByOption.size();
    }

    private void collect(List<Option> children, int parent, List<Integer> endList) {
      for (Option option : children) {
        int node = options.size();
        options.add(option);
        parents.add(parent);
        endList.add(0);
        collect(option.getOptions(), node, endList);
        endList.set(node, options.size());
      }
    }

    private int size() {
      return options.size();
    }

    private Option option(int node) {
      return options.get(node);
    }

    private int parent(int node) {
      return parents.get(node);
    }

    private int slot(int node) {
      return slots[node];
    }

    /**
     * Index some rules by the key of their option name, keeping their order
     */
    private static Map<String, List<Rule>> byName(List<Rule> rules) {
      Map<String, List<Rule>> rulesByName = new HashMap<>();
      rules.stream().filter(rule -> rule.option() != null)
        .forEach(rule -> rulesByName.computeIfAbsent(fold(rule.option()), key -> new ArrayList<>()).add(rule));
      return rulesByName;
    }

    private States simulate(String module, List<Rule> rules) {
      States states = new States(slotCount);

      // Module restriction: options of another module, with their descendants
      if (module != null) {
        for (int node = 0; node < size(); node++) {
          Option option = option(node);
          if (option.getModule() != null && !module.equalsIgnoreCase(option.getModule())) {
            applyModule(states, node, option);
          }
        }
      }

      // Rules: the last one wins and applies to the descendants
      for (Rule rule : rules) {
        if (rule.option() != null) {
          applyRule(states, rule);
        }
      }
      return states;
    }

    private void applyModule(States states, int node, Option option) {
      for (int descendant = node; descendant < ends[node]; descendant++) {
        int slot = slots[descendant];
        states.restricted[slot] = true;
        states.layer[slot] = Layer.MODULE;
        states.ruleOption[slot] = option;
        states.moduleOption[slot] = option;
      }
    }

    private void applyRule(States states, Rule rule) {
      for (int node : nodesByName.getOrDefault(fold(rule.option()), List.of())) {
        Option option = option(node);
        if (rule.option().equalsIgnoreCase(option.getName())) {
          for (int descendant = node; descendant < ends[node]; descendant++) {
            int slot = slots[descendant];
            states.restricted[slot] = rule.restricted();
            states.layer[slot] = rule.layer();
            states.ruleOption[slot] = option;
          }
        }
      }
    }

    private boolean hasDeniedAncestor(int node, States states) {
      for (int ancestor = parent(node); ancestor >= 0; ancestor = parent(ancestor)) {
        if (states.restricted[slots[ancestor]]) {
          return true;
        }
      }
      return false;
    }
  }

  /**
   * State of every option of a tree, by slot
   */
  private static final class States {
    private final boolean[] restricted;
    private final Layer[] layer;
    private final Option[] ruleOption;
    private final Option[] moduleOption;

    private States(int size) {
      restricted = new boolean[size];
      layer = new Layer[size];
      Arrays.fill(layer, Layer.NONE);
      ruleOption = new Option[size];
      moduleOption = new Option[size];
    }
  }
}
