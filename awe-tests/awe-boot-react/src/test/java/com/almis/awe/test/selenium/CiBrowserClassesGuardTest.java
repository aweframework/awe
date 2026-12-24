package com.almis.awe.test.selenium;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Keeps the browser jobs of {@code .gitlab-ci.yml} honest: the jobs that run the IT classes listed in {@code TEST_CLASSES}
 * ({@code -Dit.test=}) must run a browser suite of one of the two engines, and a class name that is misspelled or that no
 * longer exists would make the job run fewer tests (or none) without failing. Every class listed there must have its source
 * in the test application of the engine of the job: {@code awe-tests/awe-boot-react} for the React jobs, {@code
 * awe-tests/awe-boot} for the AngularJS ones.
 *
 * <p>A job that lists {@code TEST_CLASSES} without running a browser suite of a known engine fails the check with its own
 * message, so it is not mistaken for a missing class.</p>
 *
 * <p>It is a unit test over the sources, so it runs with the unit tests and does not need a browser. When the module is
 * built on its own and the pipeline file is not reachable, the test is skipped with an explicit message.</p>
 */
// The surefire run of this module (Unit · Java) selects the "integration" tag (test.tags), so the tag is needed to run this unit test
@Tag("integration")
class CiBrowserClassesGuardTest {

  private static final Path BASEDIR = Path.of(System.getProperty("basedir", System.getProperty("user.dir"))).toAbsolutePath();
  private static final Path PIPELINE = BASEDIR.resolve("../../.gitlab-ci.yml").normalize();
  private static final Path SELENIUM_TESTS = BASEDIR.resolve("src/test/java/com/almis/awe/test/selenium");
  private static final String REACT_TEMPLATE = ".react-testing";
  private static final String BROWSER_TEMPLATE = ".browser-testing";
  private static final String QUARANTINE_TEMPLATE = ".quarantine-testing";
  private static final Pattern QUARANTINE_JOB = Pattern.compile("(?:E2E|Selenium) quarantine · .*+");
  private static final Path ANGULAR_TESTS = BASEDIR.resolve("../awe-boot/src/test/java/com/almis/awe/test/selenium").normalize();
  private static final String REACT_APP_MODULE = "awe-tests/awe-boot-react";
  private static final String REACT_TARGET_SUFFIX = "-react";
  private static final String ANGULAR_TARGET_SUFFIX = "-angularjs";
  private static final String CHAIN_RETRY_TEMPLATE = ".chain-retry";
  private static final String SONAR_JOB = "Analysis · Sonar";
  private static final String FIREFOX_CACHE_JOB = "Build · Firefox cache";
  private static final Pattern BROWSER_JOB_NAME = Pattern.compile("(E2E|Selenium) · (AngularJS|React) · (Chromium|Chrome|Firefox) · (\\S.*+)");
  private static final Pattern TARGET = Pattern.compile("^[ \\t]*+TARGET:[ \\t]*+([^\\s#]++)", Pattern.MULTILINE);
  private static final Pattern TEST_PORT = Pattern.compile("^[ \\t]*+TEST_PORT:[ \\t]*+\"?([^\\s\"#]++)", Pattern.MULTILINE);
  private static final Pattern TEST_NAME = Pattern.compile("^[ \\t]*+TEST_NAME:[ \\t]*+([^\\s#]++)", Pattern.MULTILINE);
  private static final Pattern RULES = Pattern.compile("^ {2}rules:[ \\t]*+([^\\s#][^\\s]*+)", Pattern.MULTILINE);
  private static final Pattern IT_APP_MODULE = Pattern.compile("^[ \\t]*+IT_APP_MODULE:[ \\t]*+([^\\s#]++)", Pattern.MULTILINE);
  private static final Pattern TAG = Pattern.compile("@Tag\\(\"([^\"]+)\"\\)");
  private static final Pattern TEST_TAGS = Pattern.compile("^[ \\t]*+(?:-[ \\t]*+)?TEST_TAGS:[ \\t]*+([^\\s#]++)", Pattern.MULTILINE);
  private static final Pattern EMPTY_EXCLUDED_GROUPS = Pattern.compile("-Dit\\.excluded-groups=(?:\\s|$)");
  private static final Pattern EXTENDS_KEY = Pattern.compile("^ {2}extends:[ \\t]*+(.*+)$");
  private static final Pattern LIST_ITEM = Pattern.compile("^ {4}-[ \\t]++(\\S.*+)$");
  private static final Pattern QUARANTINE_GREP = Pattern.compile("grep -rqE --include='([^']++)' \"\\$QUARANTINE_ANNOTATION\"");
  private static final Pattern MATRIX = Pattern.compile("^ {2}parallel:", Pattern.MULTILINE);
  private static final Pattern QUARANTINE_ANNOTATION = Pattern.compile("QUARANTINE_ANNOTATION:[ \\t]*+'([^']++)'");
  private static final Pattern JOB =Pattern.compile("^([^\\s#][^\\n]*):\\s*$", Pattern.MULTILINE);
  private static final Pattern TEST_CLASSES = Pattern.compile("^[ \\t]*+(?:-[ \\t]*+)?TEST_CLASSES:[ \\t]*+([^\\s#]++)", Pattern.MULTILINE);

  @Test
  void shouldRunTheListedClassesInTheBrowserSuiteOfTheirEngine() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI classes check skipped");

    String pipeline = Files.readString(PIPELINE);
    assertThat(listedClasses(pipeline)).as("Classes listed in the TEST_CLASSES of %s", PIPELINE).isNotEmpty();
    assertThat(classSelectionProblems(pipeline))
      .as("Jobs of %s that list TEST_CLASSES", PIPELINE)
      .isEmpty();
  }

  @Test
  void shouldReportAJobThatMixesTheTwoEngineSignals() {
    String pipeline = """
      .playwright-angularjs-chromium:
        extends: .playwright-chromium-testing
        variables:
          TARGET: chromium-angularjs
      E2E · AngularJS · Chromium · CRUD · Matrix:
        extends:
          - .playwright-angularjs-chromium
          - .react-testing
        variables:
          TEST_CLASSES: MatrixTestsIT
      """;

    assertThat(classSelectionProblems(pipeline)).singleElement().asString()
      .contains("mixes the React and AngularJS engine signals");
  }

  @Test
  void shouldRunEveryClassOfTheCrudTagGroupOnceInTheSplitCrudJobs() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI CRUD split check skipped");
    assumeTrue(Files.isDirectory(ANGULAR_TESTS), ANGULAR_TESTS + " is not reachable from this module: CI CRUD split check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(crudTaggedClasses(ANGULAR_TESTS)).as("Classes tagged CRUDCriteriaMatrixIT in awe-boot").isNotEmpty();
    assertThat(crudTaggedClasses(SELENIUM_TESTS)).as("Classes tagged CRUDCriteriaMatrixIT in awe-boot-react").isNotEmpty();
    assertThat(crudSplitProblems(pipeline))
      .as("The Chromium CRUD jobs of each engine must run every class tagged CRUDCriteriaMatrixIT exactly once")
      .isEmpty();
  }

  @Test
  void shouldReportAJobThatListsClassesWithoutRunningABrowserSuiteOfAKnownEngine() {
    String pipeline = """
      .playwright-angularjs-chromium:
        extends: .playwright-chromium-testing
        variables:
          TARGET: chromium-angularjs
      Not a browser job:
        variables:
          TEST_CLASSES: ATestsIT
      AngularJS class job:
        extends: .playwright-angularjs-chromium
        variables:
          TEST_CLASSES: MatrixTestsIT
      React job by target only:
        extends: .playwright-chromium-testing
        variables:
          TARGET: chromium-react
          TEST_CLASSES: MatrixTestsIT
      """;

    assertThat(classSelectionProblems(pipeline))
      .as("A job that lists TEST_CLASSES must run a browser suite of a known engine, by TARGET or by template")
      .singleElement().asString()
      .startsWith("Not a browser job lists TEST_CLASSES without running a browser suite of a known engine");
  }

  @Test
  void shouldReportAClassWithoutASourceInTheTestApplicationOfItsEngine() {
    String pipeline = """
      .playwright-angularjs-chromium:
        extends: .playwright-chromium-testing
        variables:
          TARGET: chromium-angularjs
      E2E · AngularJS · Chromium · CRUD · Matrix:
        extends: .playwright-angularjs-chromium
        variables:
          TEST_CLASSES: MatricesTestsIT
      E2E · React · Chromium · CRUD · Matrix:
        extends:
          - .playwright-chromium-testing
          - .react-testing
        variables:
          TARGET: chromium-react
          TEST_CLASSES: MatrixTestsIT,MatricesTestsIT
      """;

    assertThat(classSelectionProblems(pipeline)).hasSize(2)
      .anyMatch(problem -> problem.startsWith("E2E · AngularJS · Chromium · CRUD · Matrix lists classes of TEST_CLASSES"
        + " without a source in " + ANGULAR_TESTS) && problem.contains("MatricesTestsIT"))
      .anyMatch(problem -> problem.startsWith("E2E · React · Chromium · CRUD · Matrix lists classes of TEST_CLASSES"
        + " without a source in " + SELENIUM_TESTS) && problem.contains("MatricesTestsIT"));
  }

  @Test
  void shouldKeepTheQuarantineJobsFromBlockingThePipeline() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI quarantine check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(quarantineJobs(pipeline)).as("Quarantine jobs of %s", PIPELINE).isNotEmpty();
    assertThat(quarantineProblems(pipeline)).isEmpty();
  }

  @Test
  void shouldRetryTheBrowserJobsOnlyWhenTheRunnerFails() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI retry check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(retriesOnTestFailure(pipeline))
      .as("%s retries the whole job when a test fails: a flaky test is rerun alone by failsafe (it.rerun-count), and a job"
        + " retry would run every test again and hide the flaky ones", BROWSER_TEMPLATE)
      .isFalse();
    assertThat(jobs(pipeline).get(BROWSER_TEMPLATE)).contains("runner_system_failure");
  }

  @Test
  void shouldDetectAJobRetryOnTestFailure() {
    String retrying = """
      .browser-testing:
        retry:
          max: 1
          when:
            - script_failure
            - runner_system_failure
      """;
    String runnerOnly = """
      .browser-testing:
        # script_failure is not retried
        retry:
          max: 1
          when:
            - runner_system_failure
      """;

    assertThat(retriesOnTestFailure(retrying)).isTrue();
    assertThat(retriesOnTestFailure(runnerOnly)).isFalse();
  }

  @Test
  void shouldReportQuarantineJobsThatCouldBlockThePipeline() {
    String pipeline = """
      .quarantine-testing:
        retry: 0
      Selenium quarantine · AngularJS · Chrome:
        extends:
          - .chrome-testing
          - .quarantine-testing
      E2E quarantine · AngularJS · Chromium:
        extends: .playwright-chromium-testing
        allow_failure: false
      """;

    assertThat(quarantineProblems(pipeline)).hasSize(3)
      .anyMatch(problem -> problem.contains(QUARANTINE_TEMPLATE) && problem.contains("allow_failure: true"))
      .anyMatch(problem -> problem.contains("E2E quarantine · AngularJS · Chromium") && problem.contains(QUARANTINE_TEMPLATE))
      .anyMatch(problem -> problem.contains("E2E quarantine · AngularJS · Chromium") && problem.contains("allow_failure"));
  }

  @Test
  void shouldRetryTheWholeJobOnlyWhereADependentChainRuns() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI chain retry check skipped");
    assumeTrue(Files.isDirectory(ANGULAR_TESTS), ANGULAR_TESTS + " is not reachable from this module: CI chain retry check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(chainRetryProblems(pipeline, chainTags(ANGULAR_TESTS), chainClasses(SELENIUM_TESTS)))
      .as("The jobs that run a @DependentChain class retry the whole job on a test failure (a chain is never rerun test by"
        + " test), the rest only when the runner fails")
      .isEmpty();
  }

  @Test
  void shouldReportAChainJobWithoutRetryAndAJobWithRetryWithoutChain() {
    String pipeline = """
      .chain-retry:
        retry:
          max: 1
          when:
            - script_failure
            - runner_system_failure
      Chrome IT:
        extends:
          - .chrome-testing
        parallel:
          matrix:
            - TEST_TAGS: CrudIT
      Firefox IT:
        extends:
          - .firefox-testing
          - .chain-retry
        parallel:
          matrix:
            - TEST_TAGS: PlainIT
      Chrome IT React:
        extends:
          - .chrome-testing
          - .chain-retry
          - .react-testing
        parallel:
          matrix:
            - TEST_CLASSES: CRUDTestsIT,OtherIT
      """;

    assertThat(chainRetryProblems(pipeline, Set.of("CrudIT"), Set.of("CRUDTestsIT"))).hasSize(2)
      .anyMatch(problem -> problem.contains("Chrome IT:") && problem.contains("must extend"))
      .anyMatch(problem -> problem.contains("Firefox IT") && problem.contains("must not extend"));
    assertThat(chainRetryProblems(".chain-retry:\n  retry: 1\n", Set.of(), Set.of()))
      .singleElement().asString().contains(CHAIN_RETRY_TEMPLATE).contains("script_failure");
  }

  @Test
  void shouldReadTheTemplatesThatAJobExtendsFromItsOwnKey() {
    assertThat(extendsOf("  extends: .a")).containsExactly(".a");
    assertThat(extendsOf("  extends: [.a, .b]")).containsExactly(".a", ".b");
    assertThat(extendsOf("  extends:\n    - .a\n    - .b # not .chain-retry\n  rules: *rules")).containsExactly(".a", ".b");
    assertThat(extendsOf("  variables:\n    NOTE: .chain-retry\n  extends:\n    - .a")).containsExactly(".a");
  }

  @Test
  void shouldNotTakeACommentOrAnotherKeyForTheRetryTemplate() {
    String pipeline = """
      .chain-retry:
        retry:
          max: 1
          when:
            - script_failure
            - runner_system_failure
      Chrome IT:
        extends:
          - .chrome-testing # .chain-retry would be wrong here
        variables:
          NOTE: .chain-retry
        parallel:
          matrix:
            - TEST_TAGS: CrudIT
      Firefox IT:
        extends:
          - .firefox-testing
          - .chain-retry
        parallel:
          matrix:
            - TEST_TAGS: PlainIT
      """;

    assertThat(chainRetryProblems(pipeline, Set.of("CrudIT"), Set.of())).hasSize(2)
      .anyMatch(problem -> problem.contains("Chrome IT") && problem.contains("must extend"))
      .anyMatch(problem -> problem.contains("Firefox IT") && problem.contains("must not extend"));
  }

  @Test
  void shouldRunTheQuarantineGroupThroughTheSelectionOfTheBrowserJobs() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI quarantine check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(quarantineSelectionProblems(pipeline)).isEmpty();
    for (Path pom : List.of(BASEDIR.resolve("pom.xml"), BASEDIR.resolve("../awe-boot/pom.xml").normalize())) {
      assumeTrue(Files.isRegularFile(pom), pom + " is not reachable from this module: pom check skipped");
      assertThat(Files.readString(pom)).as("%s defines the properties that the quarantine job sets", pom)
        .contains("<it.excluded-groups>").contains("<it.rerun-count>");
    }
  }

  @Test
  void shouldReportAQuarantineJobThatDoesNotSelectTheQuarantineGroup() {
    String pipeline = """
      .browser-testing:
        script:
          - mvn verify -Dawe.test.browser=${BROWSER}
      .quarantine-testing:
        allow_failure: true
        variables:
          IT_SELECTION: -Dgroups=quarantine -Dit.excluded-groups=quarantine
        script:
          - mvn verify
      """;

    assertThat(quarantineSelectionProblems(pipeline)).hasSize(4)
      .anyMatch(problem -> problem.contains(BROWSER_TEMPLATE) && problem.contains("IT_SELECTION"))
      .anyMatch(problem -> problem.contains("-Dit.excluded-groups="))
      .anyMatch(problem -> problem.contains("-Dit.rerun-count=0"))
      .anyMatch(problem -> problem.contains("!reference"));
  }

  @Test
  void shouldDetectEveryFormOfTheQuarantineAnnotationInTheSources(@TempDir Path sources) throws IOException, InterruptedException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI quarantine check skipped");
    assumeTrue(grepExists(), "grep is not available: quarantine detection check skipped");

    String[] command = quarantineSearch(Files.readString(PIPELINE));
    Map<String, String> forms = Map.of(
      "OwnLineIT.java", "  @Quarantine(issue = \"#1\", reason = \"r\")\n  void test() {}\n",
      "WithOtherAnnotationsIT.java", "  @Test @Quarantine(issue = \"#1\", reason = \"r\") void test() {}\n",
      "SpaceBeforeParenthesisIT.java", "  @Quarantine (issue = \"#1\", reason = \"r\")\n  void test() {}\n",
      "QualifiedIT.java", "  @com.almis.awe.testing.annotations.Quarantine(issue = \"#1\", reason = \"r\")\n  void test() {}\n",
      "ParenthesisOnTheNextLineIT.java", "  @Quarantine\n  (issue = \"#1\", reason = \"r\")\n  void test() {}\n");

    for (Map.Entry<String, String> form : forms.entrySet()) {
      Path directory = Files.createDirectory(sources.resolve(form.getKey().replace(".java", "")));
      Files.writeString(directory.resolve(form.getKey()), form.getValue());
      assertThat(grep(command, directory)).as("The form in %s is detected", form.getKey()).isTrue();
    }
    Path none = Files.createDirectory(sources.resolve("none"));
    Files.writeString(none.resolve("PlainIT.java"), "  @Test\n  void test() {}\n");
    assertThat(grep(command, none)).as("A source without the annotation is not detected").isFalse();
  }

  @Test
  void shouldNotStartTheQuarantineJobsBecauseOfTheClassesThatMentionTheAnnotation(@TempDir Path sources)
    throws IOException, InterruptedException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI quarantine check skipped");
    assumeTrue(grepExists(), "grep is not available: quarantine detection check skipped");
    String[] command = quarantineSearch(Files.readString(PIPELINE));

    // This very class, the guard of the declarations and a helper mention the annotation in strings and comments
    Path guard = BASEDIR.resolve("src/test/java/com/almis/awe/test/selenium/CiBrowserClassesGuardTest.java");
    assumeTrue(Files.isRegularFile(guard), guard + " is not reachable: quarantine detection check skipped");
    Files.copy(guard, sources.resolve("CiBrowserClassesGuardTest.java"));
    Files.writeString(sources.resolve("AbstractHelper.java"), "// the browser tests use @Quarantine(issue = \"#1\", reason = \"r\")\n");

    assertThat(Files.readString(sources.resolve("CiBrowserClassesGuardTest.java"))).contains("@Quarantine");
    assertThat(grep(command, sources)).as("Only the browser test classes (*IT.java) are searched").isFalse();
  }

  @Test
  void shouldNameTheBrowserJobsByTheirSuiteAndGateSonarWithEveryOne() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI job names check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(browserJobs(pipeline)).as("Browser jobs of %s", PIPELINE).hasSize(30);
    assertThat(browserJobProblems(pipeline)).isEmpty();
  }

  @Test
  void shouldKeepTheFirefoxPlaywrightJobsOutOfMergeRequests() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI rules check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(firefoxRuleProblems(pipeline)).isEmpty();
    assertThat(jobs(pipeline).keySet()).contains(FIREFOX_CACHE_JOB, "E2E · AngularJS · Firefox · Regression", "E2E · React · Firefox · Scheduler");
  }

  @Test
  void shouldRunTheChromiumPlaywrightJobsInTheMergeRequestsOfTheirEngine() throws IOException {
    assumeTrue(Files.isRegularFile(PIPELINE), PIPELINE + " is not reachable from this module: CI rules check skipped");

    String pipeline = Files.readString(PIPELINE);

    assertThat(chromiumRuleProblems(pipeline)).isEmpty();
    assertThat(jobs(pipeline).keySet()).contains("E2E · AngularJS · Chromium · Regression", "E2E · React · Chromium · Scheduler",
      "E2E quarantine · AngularJS · Chromium", "E2E quarantine · React · Chromium");
  }

  @Test
  void shouldReportChromiumPlaywrightJobsThatDoNotFollowTheRulesOfTheirEngine() {
    String pipeline = """
      .group-angularjs:
        extends:
          - .playwright-chromium-testing
        rules: *rules-playwright-angularjs
      .group-angularjs-any-code:
        extends:
          - .playwright-chromium-testing
        rules: *rules-playwright
      .group-react:
        extends:
          - .playwright-chromium-testing
          - .react-testing
        rules: *rules-playwright-react
      AngularJS ok:
        extends: .group-angularjs
      React ok:
        extends: .group-react
      AngularJS on any code change:
        extends: .group-angularjs-any-code
      E2E quarantine · React · Chromium:
        extends:
          - .playwright-chromium-testing
          - .quarantine-testing
        rules: *rules-playwright-angularjs
        variables:
          IT_APP_MODULE: awe-tests/awe-boot-react
      """;

    assertThat(chromiumRuleProblems(pipeline))
      .anyMatch(problem -> problem.startsWith("AngularJS on any code change") && problem.contains("*rules-playwright-angularjs"))
      .anyMatch(problem -> problem.startsWith("E2E quarantine · React · Chromium") && problem.contains("*rules-playwright-react"))
      .noneMatch(problem -> problem.startsWith("AngularJS ok"))
      .noneMatch(problem -> problem.startsWith("React ok"))
      .noneMatch(problem -> problem.startsWith(".group"));
  }

  @Test
  void shouldReportFirefoxPlaywrightJobsThatRunInMergeRequestsAndChromiumJobsThatDoNot() {
    String pipeline = """
      Build · Firefox cache:
        rules: *rules-playwright
      .group-firefox:
        extends:
          - .playwright-firefox-testing
        rules: *rules-playwright-firefox
      .group-chromium:
        extends:
          - .playwright-chromium-testing
        rules: *rules-playwright-firefox
      .group-firefox-react:
        extends:
          - .playwright-firefox-testing
        rules: *rules-playwright-react
      Firefox ok:
        extends: .group-firefox
      Chromium job:
        extends: .group-chromium
      Firefox in merge requests:
        extends: .group-firefox-react
      """;

    assertThat(firefoxRuleProblems(pipeline))
      .anyMatch(problem -> problem.startsWith(FIREFOX_CACHE_JOB))
      .anyMatch(problem -> problem.startsWith("Chromium job"))
      .anyMatch(problem -> problem.startsWith("Firefox in merge requests"))
      .noneMatch(problem -> problem.startsWith("Firefox ok"));
  }

  @Test
  void shouldReportBrowserJobsThatAreNotReadableOrDoNotGateSonar() {
    String pipeline = """
      .selenium-chrome:
        extends: .chrome-testing
        variables:
          TARGET: chrome-angularjs
      Selenium IT 1/2:
        extends: .selenium-chrome
        variables:
          TEST_TAGS: A
          TEST_PORT: "1"
          TEST_NAME: a
      Selenium · AngularJS · Chrome · Matrix job:
        extends: .chrome-testing
        parallel:
          matrix:
            - TARGET: chrome-angularjs
              TEST_TAGS: B
      E2E · AngularJS · Chromium · Scheduler:
        extends: .selenium-chrome
        variables:
          TEST_TAGS: C
          TEST_PORT: "1"
          TEST_NAME: c
      Analysis · Sonar:
        needs:
          - job: Selenium IT 1/2
      """;

    assertThat(browserJobProblems(pipeline))
      .anyMatch(problem -> problem.contains("Selenium IT 1/2") && problem.contains("must be named"))
      .anyMatch(problem -> problem.contains("Matrix job") && problem.contains("parallel"))
      .anyMatch(problem -> problem.startsWith("E2E · AngularJS · Chromium · Scheduler must be named \"Selenium · AngularJS · Chrome · <suite>\""))
      .anyMatch(problem -> problem.contains("E2E · AngularJS · Chromium · Scheduler") && problem.contains(SONAR_JOB))
      .anyMatch(problem -> problem.contains("TEST_PORT") && problem.contains("share"));
  }

  @Test
  void shouldNotTakeAQuarantineJobForANeedOfSonarBecauseOfItsPrefix() {
    String pipeline = """
      Selenium quarantine · React · Chrome:
        extends:
          - .chrome-testing
          - .quarantine-testing
        variables:
          IT_APP_MODULE: awe-tests/awe-boot-react
          TEST_PORT: "1"
          TEST_NAME: a
      Analysis · Sonar:
        needs:
          - job: Selenium quarantine · React · Chrome · Scheduler
      """;

    assertThat(needsJob(jobs(pipeline).get(SONAR_JOB), "Selenium quarantine · React · Chrome")).isFalse();
    assertThat(needsJob(jobs(pipeline).get(SONAR_JOB), "Selenium quarantine · React · Chrome · Scheduler")).isTrue();
    assertThat(browserJobProblems(pipeline)).isEmpty();
  }

  @Test
  void shouldAcceptReadableBrowserJobsThatGateSonar() {
    String pipeline = """
      .playwright-react-firefox:
        extends:
          - .playwright-firefox-testing
          - .react-testing
        rules: *rules-playwright-firefox
        variables:
          TARGET: firefox-react
      E2E · React · Firefox · Scheduler:
        extends: .playwright-react-firefox
        variables:
          TEST_CLASSES: SchedulerTestsIT
          TEST_PORT: "6332"
          TEST_NAME: playwright-react-firefox-scheduler
      E2E quarantine · React · Chromium:
        extends:
          - .playwright-chromium-testing
          - .quarantine-testing
        variables:
          IT_APP_MODULE: awe-tests/awe-boot-react
          TEST_PORT: "6334"
          TEST_NAME: quarantine
      Analysis · Sonar:
        needs:
          - job: E2E · React · Firefox · Scheduler
      """;

    assertThat(browserJobProblems(pipeline)).isEmpty();
  }

  @Test
  void shouldReportAQuarantineJobWhoseNameContradictsItsToolOrEngine() {
    String pipeline = """
      E2E quarantine · React · Chromium:
        extends:
          - .chrome-testing
          - .quarantine-testing
        variables:
          IT_APP_MODULE: awe-tests/awe-boot
          TEST_PORT: "1"
          TEST_NAME: a
      Quarantine · React:
        extends:
          - .playwright-chromium-testing
          - .quarantine-testing
        variables:
          IT_APP_MODULE: awe-tests/awe-boot-react
          TEST_PORT: "2"
          TEST_NAME: b
      """;

    assertThat(browserJobProblems(pipeline)).hasSize(2)
      .anyMatch(problem -> problem.equals("E2E quarantine · React · Chromium must be named \"Selenium quarantine · AngularJS · Chrome\""))
      .anyMatch(problem -> problem.equals("Quarantine · React must be named \"E2E quarantine · React · Chromium\""));
  }

  @Test
  void shouldReportAJobWhoseNameContradictsItsBrowserOrEngine() {
    String pipeline = """
      .group:
        extends:
          - .playwright-firefox-testing
        variables:
          TARGET: firefox-angularjs
      E2E · React · Chromium · Scheduler:
        extends: .group
        variables:
          TEST_TAGS: SchedulerIT
          TEST_PORT: "1"
          TEST_NAME: a
      Analysis · Sonar:
        needs:
          - job: E2E · React · Chromium · Scheduler
      """;

    assertThat(browserJobProblems(pipeline)).singleElement().asString()
      .startsWith("E2E · React · Chromium · Scheduler must be named \"E2E · AngularJS · Firefox · <suite>\"");
  }

  @Test
  void shouldReadTheClassesOfEveryMatrixEntryWithoutQuotes() {
    String pipeline = """
      parallel:
        matrix:
          - TEST_CLASSES: ApplicationSettingsTestsIT,IntegrationTestsIT
            TEST_PORT: "6309"
          - TEST_CLASSES: SchedulerTestsIT # comment
          - TEST_CLASSES: "QuotedTestsIT,'SingleQuotedTestsIT'"
          - TEST_CLASSES: 'OtherQuotedTestsIT'
      """;

    assertThat(listedClasses(pipeline)).containsExactlyInAnyOrder("ApplicationSettingsTestsIT", "IntegrationTestsIT",
      "SchedulerTestsIT", "QuotedTestsIT", "SingleQuotedTestsIT", "OtherQuotedTestsIT");
  }

  @Test
  void shouldSplitThePipelineInJobs() {
    String pipeline = """
      # comment
      Chrome IT:
        extends:
          - .chrome-testing
        variables:
          TEST_TAGS: A
      Chrome IT React:
        extends:
          - .react-testing
        parallel:
          matrix:
            - TEST_CLASSES: AIT
      # the comment of the next job mentions .react-testing
      Other IT:
        variables:
          TEST_TAGS: B
      """;

    Map<String, String> jobs = jobs(pipeline);

    assertThat(jobs).containsOnlyKeys("Chrome IT", "Chrome IT React", "Other IT");
    assertThat(jobs.get("Chrome IT React")).contains("TEST_CLASSES").contains(REACT_TEMPLATE);
    assertThat(jobs.get("Chrome IT")).doesNotContain("TEST_CLASSES");
    assertThat(jobs.get("Chrome IT React")).doesNotContain("comment");
  }

  /**
   * The browser suites of the pipeline: the jobs that select tests with TEST_TAGS or TEST_CLASSES, except the quarantine jobs
   */
  private static Map<String, String> browserJobs(String pipeline) {
    return jobs(pipeline).entrySet().stream()
      .filter(job -> !isQuarantineJob(job.getKey(), job.getValue()))
      .filter(job -> TEST_TAGS.matcher(job.getValue()).find() || TEST_CLASSES.matcher(job.getValue()).find())
      .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (first, second) -> first, LinkedHashMap::new));
  }

  /**
   * Merge requests run only the Chromium Playwright suites: the Firefox suites and the job that caches the Firefox browser use the
   * rules without a merge request rule (the nightly schedule of develop and master), and the Chromium jobs must keep a merge request rule (not the Firefox one).
   * The jobs take their rules from their group template, so the templates they extend are followed.
   */
  private static List<String> firefoxRuleProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    jobs.forEach((name, job) -> {
      Set<String> templates = allExtends(jobs, name);
      boolean firefox = name.equals(FIREFOX_CACHE_JOB) || templates.contains(".playwright-firefox-testing");
      boolean chromium = templates.contains(".playwright-chromium-testing");
      boolean firefoxRules = effective(jobs, name, RULES).filter("*rules-playwright-firefox"::equals).isPresent();
      if (firefox && !firefoxRules) {
        problems.add(name + " runs Firefox, so it must use *rules-playwright-firefox: Firefox never runs in a merge request");
      }
      if (chromium && firefoxRules) {
        problems.add(name + " runs Chromium, so it must keep a merge request rule (not *rules-playwright-firefox)");
      }
    });
    return problems;
  }

  /**
   * The Chromium Playwright suites run in the merge requests of their engine only: the AngularJS ones (and their quarantine job)
   * use *rules-playwright-angularjs, which leaves out a change limited to the React client, and the React ones
   * *rules-playwright-react, which leaves out a change limited to the AngularJS client. The engine of a job is the React test
   * application (.react-testing, or IT_APP_MODULE for a quarantine job) or else AngularJS. Templates (names that start with a dot)
   * are only checked through the jobs that extend them.
   */
  private static List<String> chromiumRuleProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    jobs.forEach((name, job) -> {
      Set<String> templates = allExtends(jobs, name);
      if (name.startsWith(".") || !templates.contains(".playwright-chromium-testing")) {
        return;
      }
      boolean react = templates.contains(REACT_TEMPLATE)
        || effective(jobs, name, IT_APP_MODULE).filter("awe-tests/awe-boot-react"::equals).isPresent();
      String expected = react ? "*rules-playwright-react" : "*rules-playwright-angularjs";
      Optional<String> rules = effective(jobs, name, RULES);
      if (rules.filter(expected::equals).isEmpty()) {
        problems.add(name + " runs the " + (react ? "React" : "AngularJS") + " suites in Chromium, so it must use " + expected
          + " (merge requests that change only the other client skip it), found " + rules.orElse("none"));
      }
    });
    return problems;
  }

  /**
   * Every template that a job extends, directly or through the templates it extends
   */
  private static Set<String> allExtends(Map<String, String> jobs, String name) {
    Set<String> all = new TreeSet<>();
    for (String template : extendsOf(jobs.getOrDefault(name, ""))) {
      if (all.add(template)) {
        all.addAll(allExtends(jobs, template));
      }
    }
    return all;
  }

  /**
   * The value that a job ends up with: its own definition, or the one of the last template that sets it, as GitLab merges them
   */
  private static Optional<String> effective(Map<String, String> jobs, String name, Pattern key) {
    String job = jobs.getOrDefault(name, "");
    Matcher own = key.matcher(job);
    if (own.find()) {
      return Optional.of(own.group(1));
    }
    List<String> templates = new ArrayList<>(extendsOf(job));
    Collections.reverse(templates);
    return templates.stream().map(template -> effective(jobs, template, key)).flatMap(Optional::stream).findFirst();
  }

  /**
   * Browser jobs are explicit jobs (no parallel matrix, whose name GitLab builds from the values of its variables) with a readable
   * name: "E2E · engine · Chromium|Firefox · suite" for the Playwright suites and "Selenium · engine · Chrome|Firefox · suite" for
   * the Selenium ones. The quarantine jobs are named "E2E quarantine · engine · Chromium" and "Selenium quarantine · engine · Chrome"
   * (tool, engine and browser of the job). Each browser job gates "Analysis · Sonar", and the quarantine jobs do not. The ports and
   * the test names (which name the coverage and evidence files) are never shared.
   */
  private static List<String> browserJobProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    String sonar = jobs.getOrDefault(SONAR_JOB, "");
    Map<String, String> ports = new LinkedHashMap<>();
    Map<String, String> testNames = new LinkedHashMap<>();
    browserJobs(pipeline).forEach((name, job) -> {
      if (MATRIX.matcher(job).find()) {
        problems.add(name + " must not use parallel: one job per suite, so that its name says what it runs");
      }
      Set<String> templates = allExtends(jobs, name);
      String engine = engineOf(jobs, name, templates);
      String prefix = toolOf(templates) + " · " + engine + " · " + browserOf(templates) + " · ";
      if (!BROWSER_JOB_NAME.matcher(name).matches() || !name.startsWith(prefix)) {
        problems.add(name + " must be named \"" + prefix + "<suite>\" (tool, engine and browser of the job)");
      }
      Optional<String> target = effective(jobs, name, TARGET);
      if (target.isEmpty() || !target.get().endsWith("-" + engine.toLowerCase())) {
        problems.add(name + " must set TARGET (browser and engine) ending in -" + engine.toLowerCase() + ", found " + target.orElse("none"));
      }
      if (!needsJob(sonar, name)) {
        problems.add(name + " must be listed in the needs of " + SONAR_JOB + ": it gates Sonar and the release jobs");
      }
      collect(ports, name, effective(jobs, name, TEST_PORT), "TEST_PORT", problems);
      collect(testNames, name, effective(jobs, name, TEST_NAME), "TEST_NAME", problems);
    });
    quarantineJobs(pipeline).forEach((name, job) -> {
      Set<String> templates = allExtends(jobs, name);
      String expected = toolOf(templates) + " quarantine · " + engineOf(jobs, name, templates) + " · " + browserOf(templates);
      if (!name.equals(expected)) {
        problems.add(name + " must be named \"" + expected + "\"");
      }
      collect(ports, name, effective(jobs, name, TEST_PORT), "TEST_PORT", problems);
      collect(testNames, name, effective(jobs, name, TEST_NAME), "TEST_NAME", problems);
      if (needsJob(sonar, name)) {
        problems.add(name + " must not be listed in the needs of " + SONAR_JOB + ": a quarantine job never gates anything");
      }
    });
    return problems;
  }

  /**
   * Whether the needs of a job list exactly this job (a whole line, so a name that is the prefix of another does not match it)
   */
  private static boolean needsJob(String job, String name) {
    return Pattern.compile("^ {4}- job: " + Pattern.quote(name) + "[ \\t]*+$", Pattern.MULTILINE).matcher(job).find();
  }

  /**
   * The engine of a job: React when it runs the React test application (.react-testing, or IT_APP_MODULE for a quarantine job)
   */
  private static String engineOf(Map<String, String> jobs, String name, Set<String> templates) {
    boolean react = templates.contains(REACT_TEMPLATE)
      || effective(jobs, name, IT_APP_MODULE).filter("awe-tests/awe-boot-react"::equals).isPresent();
    return react ? "React" : "AngularJS";
  }

  /**
   * The tool of a job: E2E for the Playwright jobs, Selenium for the jobs that drive a Selenoid browser
   */
  private static String toolOf(Set<String> templates) {
    if (templates.contains(".playwright-firefox-testing") || templates.contains(".playwright-chromium-testing")) {
      return "E2E";
    }
    return templates.contains(".firefox-testing") || templates.contains(".chrome-testing") ? "Selenium" : "?";
  }

  private static String browserOf(Set<String> templates) {
    if (templates.contains(".playwright-firefox-testing") || templates.contains(".firefox-testing")) {
      return "Firefox";
    }
    if (templates.contains(".playwright-chromium-testing")) {
      return "Chromium";
    }
    return templates.contains(".chrome-testing") ? "Chrome" : "?";
  }

  private static void collect(Map<String, String> seen, String job, Optional<String> value, String variable, List<String> problems) {
    if (value.isEmpty()) {
      problems.add(job + " must set " + variable);
      return;
    }
    String previous = seen.putIfAbsent(value.get(), job);
    if (previous != null) {
      problems.add(job + " and " + previous + " share " + variable + " " + value.get() + ": each job needs its own");
    }
  }

  /**
   * A test failure is a script failure, so a job retry on script_failure (or on any failure) runs the whole job again
   */
  private static boolean retriesOnTestFailure(String pipeline) {
    String template = jobs(pipeline).getOrDefault(BROWSER_TEMPLATE, "");
    return template.contains("script_failure") || template.contains("- always");
  }

  /**
   * The templates that a job extends, read from its own "extends" key: a single name, a flow list or a block list (a comment
   * that mentions a template, or another key that does, does not count)
   */
  private static List<String> extendsOf(String job) {
    List<String> templates = new ArrayList<>();
    List<String> lines = job.lines().toList();
    for (int index = 0; index < lines.size(); index++) {
      Matcher key = EXTENDS_KEY.matcher(lines.get(index));
      if (!key.matches()) {
        continue;
      }
      String inline = withoutTrailingComment(key.group(1)).replaceAll("[\\[\\]]", "");
      for (String name : inline.split(",")) {
        if (!name.isBlank()) {
          templates.add(name.trim());
        }
      }
      for (int next = index + 1; next < lines.size(); next++) {
        Matcher item = LIST_ITEM.matcher(lines.get(next));
        if (!item.matches()) {
          break;
        }
        templates.add(withoutTrailingComment(item.group(1)).trim());
      }
    }
    return templates;
  }

  private static String withoutTrailingComment(String value) {
    int comment = value.indexOf(" #");
    return comment < 0 ? value : value.substring(0, comment);
  }

  /**
   * The jobs that run the quarantined tests: named as one, or extending the quarantine template whatever their name, so that a
   * job that misses either one is still checked
   */
  private static Map<String, String> quarantineJobs(String pipeline) {
    return jobs(pipeline).entrySet().stream()
      .filter(job -> isQuarantineJob(job.getKey(), job.getValue()))
      .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (first, second) -> first, LinkedHashMap::new));
  }

  private static boolean isQuarantineJob(String name, String job) {
    return !name.startsWith(".") && (QUARANTINE_JOB.matcher(name).matches() || extendsOf(job).contains(QUARANTINE_TEMPLATE));
  }

  /**
   * The quarantine jobs run tests that fail by definition, so they must never block the pipeline: the shared template
   * sets allow_failure and no job of the family may skip the template or set it back
   */
  private static List<String> quarantineProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    String template = jobs(pipeline).get(QUARANTINE_TEMPLATE);
    if (template == null || !template.contains("allow_failure: true")) {
      problems.add(QUARANTINE_TEMPLATE + " must set allow_failure: true so that a quarantined test never blocks the pipeline");
    }
    quarantineJobs(pipeline).forEach((name, job) -> {
      if (!extendsOf(job).contains(QUARANTINE_TEMPLATE)) {
        problems.add(name + " must extend " + QUARANTINE_TEMPLATE);
      }
      if (job.contains("allow_failure: false")) {
        problems.add(name + " sets allow_failure: false: a quarantine job never blocks the pipeline");
      }
    });
    return problems;
  }

  /**
   * The classes of a test application that are a {@code @DependentChain}
   */
  private static Set<String> chainClasses(Path sources) throws IOException {
    try (Stream<Path> files = Files.list(sources)) {
      return files.filter(file -> file.getFileName().toString().endsWith("IT.java"))
        .filter(file -> read(file).contains("@DependentChain("))
        .map(file -> file.getFileName().toString().replace(".java", ""))
        .collect(Collectors.toCollection(TreeSet::new));
    }
  }

  /**
   * The JUnit tags of the {@code @DependentChain} classes of a test application: the jobs of the AngularJS application select
   * their classes by tag
   */
  private static Set<String> chainTags(Path sources) throws IOException {
    Set<String> tags = new TreeSet<>();
    for (String chain : chainClasses(sources)) {
      Matcher matcher = TAG.matcher(read(sources.resolve(chain + ".java")));
      while (matcher.find()) {
        tags.add(matcher.group(1));
      }
    }
    return tags;
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  /**
   * Whole-job retry is the way to run a chain again (a chain is never rerun test by test), and GitLab retries a job, not an
   * entry of its matrix: the jobs that run a chain class extend the retry template and the others must not
   */
  private static List<String> chainRetryProblems(String pipeline, Set<String> chainTags, Set<String> chainClasses) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    String template = jobs.get(CHAIN_RETRY_TEMPLATE);
    if (template == null || !template.contains("script_failure") || !template.contains("runner_system_failure")) {
      problems.add(CHAIN_RETRY_TEMPLATE + " must retry the job on script_failure and runner_system_failure");
    }
    jobs.forEach((name, job) -> {
      Matcher tags = TEST_TAGS.matcher(job);
      boolean runsChain = listedClasses(job).stream().anyMatch(chainClasses::contains);
      while (tags.find()) {
        runsChain |= chainTags.contains(tags.group(1));
      }
      boolean selects = TEST_CLASSES.matcher(job).find() || TEST_TAGS.matcher(job).find();
      if (selects && !isQuarantineJob(name, job)) {
        boolean retries = extendsOf(job).contains(CHAIN_RETRY_TEMPLATE);
        if (runsChain && !retries) {
          problems.add(name + ": runs a @DependentChain class, so it must extend " + CHAIN_RETRY_TEMPLATE);
        } else if (!runsChain && retries) {
          problems.add(name + ": runs no @DependentChain class, so it must not extend " + CHAIN_RETRY_TEMPLATE);
        }
      }
    });
    return problems;
  }

  /**
   * The quarantine job selects the quarantined tests through the same command as every browser job: the command consumes
   * IT_SELECTION and the quarantine template sets it, so a template that stops setting it would run the whole suite
   */
  private static List<String> quarantineSelectionProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    String browser = jobs.getOrDefault(BROWSER_TEMPLATE, "");
    if (!browser.contains("${IT_SELECTION}") && !browser.contains("$IT_SELECTION")) {
      problems.add(BROWSER_TEMPLATE + " must consume IT_SELECTION in its script: the quarantine job selects its tests with it");
    }
    String quarantine = jobs.getOrDefault(QUARANTINE_TEMPLATE, "");
    if (!quarantine.contains("-Dgroups=quarantine")) {
      problems.add(QUARANTINE_TEMPLATE + " must select the quarantine group with -Dgroups=quarantine");
    }
    if (!EMPTY_EXCLUDED_GROUPS.matcher(quarantine).find()) {
      problems.add(QUARANTINE_TEMPLATE + " must empty the excluded groups with -Dit.excluded-groups=, or it excludes what it runs");
    }
    if (!quarantine.contains("-Dit.rerun-count=0")) {
      problems.add(QUARANTINE_TEMPLATE + " must run without per-test rerun with -Dit.rerun-count=0");
    }
    if (!quarantine.contains("!reference [.browser-testing, script]")) {
      problems.add(QUARANTINE_TEMPLATE + " must run the script of " + BROWSER_TEMPLATE + " with !reference [.browser-testing, script]");
    }
    return problems;
  }

  /**
   * The search that the quarantine job makes in the sources, read from the template that defines it: the grep options and the
   * pattern of QUARANTINE_ANNOTATION (the directory is added by the caller)
   */
  private static String[] quarantineSearch(String pipeline) {
    String template = jobs(pipeline).getOrDefault(QUARANTINE_TEMPLATE, "");
    Matcher pattern = QUARANTINE_ANNOTATION.matcher(template);
    assertThat(pattern.find()).as("%s defines QUARANTINE_ANNOTATION between single quotes", QUARANTINE_TEMPLATE).isTrue();
    Matcher search = QUARANTINE_GREP.matcher(template);
    assertThat(search.find())
      .as("%s searches the sources with grep -rqE --include='*IT.java' \"$QUARANTINE_ANNOTATION\": only the browser test classes", QUARANTINE_TEMPLATE)
      .isTrue();
    return new String[]{"grep", "-rqE", "--include=" + search.group(1), pattern.group(1)};
  }

  private static boolean grepExists() throws InterruptedException {
    try {
      return new ProcessBuilder("grep", "-V").redirectErrorStream(true).start().waitFor() == 0;
    } catch (IOException exception) {
      return false;
    }
  }

  /**
   * The same command as the job: grep succeeds when the pattern is found
   */
  private static boolean grep(String[] command, Path directory) throws IOException, InterruptedException {
    List<String> arguments = new ArrayList<>(List.of(command));
    arguments.add(directory.toString());
    return new ProcessBuilder(arguments).start().waitFor() == 0;
  }

  /**
   * Split the pipeline in its top level blocks: the jobs and the templates
   */
  private static Map<String, String> jobs(String pipeline) {
    Map<String, String> jobs = new LinkedHashMap<>();
    Matcher matcher = JOB.matcher(pipeline);
    String name = null;
    int start = 0;
    while (matcher.find()) {
      if (name != null) {
        jobs.put(name, withoutComments(pipeline.substring(start, matcher.start())));
      }
      name = matcher.group(1);
      start = matcher.end();
    }
    if (name != null) {
      jobs.put(name, withoutComments(pipeline.substring(start)));
    }
    return jobs;
  }

  /**
   * Drop the comment lines: the comments that precede a job mention the templates of the next one
   */
  private static String withoutComments(String block) {
    return block.lines().filter(line -> !line.stripLeading().startsWith("#")).collect(Collectors.joining("\n"));
  }

  private static Set<String> listedClasses(String pipeline) {
    return new TreeSet<>(classesIn(pipeline));
  }

  /**
   * The classes tagged {@code CRUDCriteriaMatrixIT} in a test application: the CRUD suite of its engine
   */
  private static Set<String> crudTaggedClasses(Path sources) {
    try (Stream<Path> files = Files.list(sources)) {
      return files.filter(file -> file.getFileName().toString().endsWith("IT.java"))
        .filter(file -> read(file).contains("@Tag(\"CRUDCriteriaMatrixIT\")"))
        .map(file -> file.getFileName().toString().replace(".java", ""))
        .collect(Collectors.toCollection(TreeSet::new));
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  /**
   * The Chromium CRUD jobs that the pipeline splits by class ("E2E · <engine> · Chromium · CRUD · <part>") must run every
   * class tagged CRUDCriteriaMatrixIT of their engine exactly once: a class left out would silently lose its browser coverage,
   * and one run by two jobs would spend the time twice
   */
  private static List<String> crudSplitProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    for (String engine : List.of("AngularJS", "React")) {
      Path sources = "AngularJS".equals(engine) ? ANGULAR_TESTS : SELENIUM_TESTS;
      Set<String> expected = crudTaggedClasses(sources);
      Set<String> covered = new TreeSet<>();
      jobs.forEach((name, job) -> {
        if (!name.startsWith("E2E · " + engine + " · Chromium · CRUD · ")) {
          return;
        }
        for (String className : classesIn(job)) {
          if (!covered.add(className)) {
            problems.add(name + " runs " + className + " a second time: every class of the CRUD suite belongs to one job");
          }
        }
      });
      Set<String> missing = new TreeSet<>(expected);
      missing.removeAll(covered);
      Set<String> extra = new TreeSet<>(covered);
      extra.removeAll(expected);
      if (!missing.isEmpty()) {
        problems.add("The Chromium CRUD jobs of " + engine + " do not run: " + String.join(", ", missing));
      }
      if (!extra.isEmpty()) {
        problems.add("The Chromium CRUD jobs of " + engine + " run classes outside the CRUDCriteriaMatrixIT tag: "
          + String.join(", ", extra));
      }
    }
    return problems;
  }

  private static List<String> classesIn(String job) {
    List<String> classes = new ArrayList<>();
    Matcher matcher = TEST_CLASSES.matcher(job);
    while (matcher.find()) {
      for (String name : matcher.group(1).split(",")) {
        String clean = name.replaceAll("[\"']", "").trim();
        if (!clean.isEmpty()) {
          classes.add(clean);
        }
      }
    }
    return classes;
  }

  /**
   * The jobs that list {@code TEST_CLASSES} must run a browser suite of one of the two engines: the effective TARGET of the
   * job ends in {@code -react} or {@code -angularjs}, or it extends {@code .react-testing} (or points IT_APP_MODULE at the
   * React application, as the quarantine jobs do). Every class that such a job lists must have its source in the test
   * application of that engine: {@code awe-tests/awe-boot-react} for the React jobs, {@code awe-tests/awe-boot} for the
   * AngularJS ones. A misspelled or removed class would make the job run fewer tests (or none) without failing, and a job
   * that lists classes without running a browser suite of a known engine is reported with its own message.
   */
  private static List<String> classSelectionProblems(String pipeline) {
    List<String> problems = new ArrayList<>();
    Map<String, String> jobs = jobs(pipeline);
    jobs.forEach((name, job) -> {
      List<String> classes = classesIn(job);
      if (classes.isEmpty()) {
        return;
      }
      Set<String> templates = allExtends(jobs, name);
      Optional<String> target = effective(jobs, name, TARGET);
      boolean react = templates.contains(REACT_TEMPLATE)
        || effective(jobs, name, IT_APP_MODULE).filter(REACT_APP_MODULE::equals).isPresent()
        || target.filter(value -> value.endsWith(REACT_TARGET_SUFFIX)).isPresent();
      boolean angularjs = target.filter(value -> value.endsWith(ANGULAR_TARGET_SUFFIX)).isPresent();
      if (react && angularjs) {
        problems.add(name + " mixes the React and AngularJS engine signals (a React template or IT_APP_MODULE with a "
          + ANGULAR_TARGET_SUFFIX + " TARGET): the class list cannot be checked against either application");
        return;
      }
      if (!react && !angularjs) {
        problems.add(name + " lists TEST_CLASSES without running a browser suite of a known engine (no TARGET ending in "
          + REACT_TARGET_SUFFIX + " or " + ANGULAR_TARGET_SUFFIX + ", no " + REACT_TEMPLATE + " and no " + REACT_APP_MODULE
          + "): extend the template of a browser suite of one of the two engines, or drop the classes");
        return;
      }
      Path sources = react ? SELENIUM_TESTS : ANGULAR_TESTS;
      List<String> missing = classes.stream()
        .filter(className -> !Files.isRegularFile(sources.resolve(className + ".java")))
        .toList();
      if (!missing.isEmpty()) {
        problems.add(name + " lists classes of TEST_CLASSES without a source in " + sources + " (a misspelled or removed"
          + " class is silently not run): " + String.join(", ", missing));
      }
    });
    return problems;
  }
}
