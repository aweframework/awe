package com.almis.awe.notifier.descriptor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static com.almis.awe.notifier.descriptor.NotifierDescriptors.CORE;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.MODULE;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.elements;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.locales;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.module;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.screens;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The texts of the notifier screens are locale keys, every key exists, and every language carries every key
 */
@DisplayName("Notifier locales")
class NotifierLocaleParityTest {

  private static final Set<String> TEXT_ATTRIBUTES = Set.of("label", "help", "title", "message", "placeholder",
    "empty-title", "empty-text", "description");
  private static final Pattern KEY = Pattern.compile("[A-Z][A-Z0-9_]+");
  /** A text filled with a field of the row of a tag-list ("[title]") */
  private static final Pattern PLACEHOLDER = Pattern.compile("\\[[A-Za-z]+\\]");

  @ParameterizedTest
  @ValueSource(strings = {"es-ES", "fr-FR"})
  @DisplayName("Every language carries every English key, with a text")
  void everyLanguageCarriesEveryEnglishKey(String language) throws Exception {
    Map<String, String> other = locales(MODULE, language);
    List<String> missing = locales(MODULE, "en-GB").keySet().stream()
      .filter(key -> other.getOrDefault(key, "").isBlank()).toList();
    assertThat(missing).as("%s lacks these keys", language).isEmpty();
  }

  /**
   * Text attributes of the module screens, as "screen#attribute=value"
   */
  private static List<String> textAttributes() throws Exception {
    List<String> values = new ArrayList<>();
    for (String screen : screens()) {
      for (Element element : elements(module("screen/" + screen + ".xml"), "*")) {
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
          Node attribute = attributes.item(i);
          if (TEXT_ATTRIBUTES.contains(attribute.getNodeName()) && !attribute.getNodeValue().isBlank()) {
            values.add(screen + "#" + attribute.getNodeName() + "=" + attribute.getNodeValue());
          }
        }
      }
    }
    return values;
  }

  private static String valueOf(String attribute) {
    return attribute.substring(attribute.indexOf('=') + 1);
  }

  @Test
  @DisplayName("No text of a screen is a plain literal: they are locale keys")
  void everyTextIsAKey() throws Exception {
    assertThat(textAttributes()).isNotEmpty();
    assertThat(textAttributes().stream().filter(text -> !KEY.matcher(valueOf(text)).matches() && !PLACEHOLDER.matcher(valueOf(text)).matches()).toList())
      .as("texts that are not locale keys").isEmpty();
  }

  @Test
  @DisplayName("Every key of a screen exists in the module or the core English locales")
  void everyKeyExists() throws Exception {
    Map<String, String> module = locales(MODULE, "en-GB");
    Map<String, String> core = locales(CORE, "en-GB");
    assertThat(textAttributes().stream()
      .filter(text -> KEY.matcher(valueOf(text)).matches())
      .filter(text -> !module.containsKey(valueOf(text)) && !core.containsKey(valueOf(text))).toList())
      .as("keys without a locale").isEmpty();
  }
}
