package com.almis.awe.developer.descriptor;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Loads the descriptors of the awe-developer module (and the core locales) as DOM documents for the descriptor tests
 */
final class DeveloperDescriptors {

  static final String MODULE = "application/awe-developer/";
  static final String CORE = "application/awe/";

  private DeveloperDescriptors() {
  }

  static Document load(String base, String path) throws Exception {
    try (InputStream stream = DeveloperDescriptors.class.getClassLoader().getResourceAsStream(base + path)) {
      assertThat(stream).as(base + path).isNotNull();
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      return factory.newDocumentBuilder().parse(stream);
    }
  }

  static Document module(String path) throws Exception {
    return load(MODULE, path);
  }

  static List<Element> elements(Document document, String... tags) {
    List<Element> elements = new ArrayList<>();
    for (String tag : tags) {
      NodeList nodes = document.getElementsByTagName(tag);
      for (int i = 0; i < nodes.getLength(); i++) {
        elements.add((Element) nodes.item(i));
      }
    }
    return elements;
  }

  /**
   * Names of the screens of the module (without extension)
   */
  static List<String> screens() throws Exception {
    URL root = DeveloperDescriptors.class.getClassLoader().getResource(MODULE + "screen");
    assertThat(root).isNotNull();
    try (Stream<Path> files = Files.list(Path.of(root.toURI()))) {
      return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".xml")).sorted()
        .map(name -> name.replace(".xml", "")).toList();
    }
  }

  /**
   * Locales (name to text) of a language of the module or of the core
   */
  static Map<String, String> locales(String base, String language) throws Exception {
    Map<String, String> locales = new LinkedHashMap<>();
    for (Element entry : elements(load(base, "locale/Locale-" + language + ".xml"), "locale")) {
      locales.put(entry.getAttribute("name"), entry.getTextContent().isBlank() ? entry.getAttribute("value") : entry.getTextContent());
    }
    return locales;
  }
}
