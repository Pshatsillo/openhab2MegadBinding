/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.megad.internal;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Validates thing metadata, configuration descriptions, and i18n keys.
 *
 * @author Petr Shatsillo - Initial contribution
 */
@NonNullByDefault
class MegaDThingMetadataTest {
    private static final Path RESOURCES = Path.of("src", "main", "resources", "OH-INF");
    private static final Path THING_DIR = RESOURCES.resolve(Path.of("thing"));
    private static final Pattern TEXT_KEY = Pattern.compile("@text/([A-Za-z0-9_.-]+)");

    @Test
    void allReferencedChannelTypesAreDefined() throws Exception {
        Set<String> definedTypes = new HashSet<>();
        Document channelDescriptions = parse(THING_DIR.resolve("channels-description.xml"));
        for (Element channelType : elements(channelDescriptions, "channel-type")) {
            definedTypes.add(channelType.getAttribute("id"));
        }

        for (Path file : thingFiles()) {
            for (Element channel : elements(parse(file), "channel")) {
                String typeId = channel.getAttribute("typeId");
                if (!typeId.isEmpty() && !typeId.startsWith("system.")) {
                    assertTrue(definedTypes.contains(typeId),
                            () -> file.getFileName() + " references undefined channel type " + typeId);
                }
            }
        }
    }

    @Test
    void allConfigDescriptionReferencesAreDefined() throws Exception {
        Set<String> definedUris = new HashSet<>();
        for (Element description : elements(parse(RESOURCES.resolve(Path.of("config", "config.xml"))),
                "config-description")) {
            definedUris.add(description.getAttribute("uri"));
        }

        for (Path file : thingFiles()) {
            for (Element reference : elements(parse(file), "config-description-ref")) {
                String uri = reference.getAttribute("uri");
                assertTrue(definedUris.contains(uri),
                        () -> file.getFileName() + " references undefined config description " + uri);
            }
        }
    }

    @Test
    void refreshParametersAreNumericWithSafeMinimum() throws Exception {
        Document portDescriptions = parse(THING_DIR.resolve("thing-port.xml"));
        Document rgbDescriptions = parse(THING_DIR.resolve("thing-rgb.xml"));
        Document rs485Descriptions = parse(THING_DIR.resolve("thing-rs-485.xml"));

        Map<String, Document> documents = Map.of("port", portDescriptions, "rgb", rgbDescriptions, "rs485",
                rs485Descriptions);
        documents.forEach((thingTypeId, document) -> {
            Element thingType = findById(document, "thing-type", thingTypeId);
            Element refresh = Objects.requireNonNull(findParameter(thingType, "refresh"),
                    () -> thingTypeId + " is missing the refresh parameter");
            assertEquals("integer", refresh.getAttribute("type"));
            assertEquals("0", refresh.getAttribute("min"));
            assertEquals("30", childText(refresh, "default"));
        });
    }

    @Test
    void allTextKeysUsedInJavaExistInTranslations() throws IOException {
        Properties properties = loadTranslations();
        Set<String> usedKeys = new HashSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src", "main", "java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = TEXT_KEY.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find()) {
                    usedKeys.add(matcher.group(1));
                }
            }
        }

        assertFalse(usedKeys.isEmpty());
        for (String key : usedKeys) {
            String translation = properties.getProperty(key);
            assertNotNull(translation, () -> "Missing translation for @text/" + key);
            assertFalse(translation.isBlank(), () -> "Empty translation for @text/" + key);
        }
    }

    @Test
    void metadataTranslationsAreGenerated() throws IOException {
        Properties properties = loadTranslations();

        assertFalse(properties.getProperty("addon.megad.name", "").isBlank());
        assertFalse(properties.getProperty("addon.megad.description", "").isBlank());
        for (String thingType : Set.of("device", "port", "rgb", "rs485")) {
            assertFalse(properties.getProperty("thing-type.megad." + thingType + ".label", "").isBlank());
        }
        for (String thingType : Set.of("port", "rgb", "rs485")) {
            assertFalse(properties.getProperty("thing-type.config.megad." + thingType + ".refresh.description", "")
                    .isBlank());
        }
    }

    @Test
    void russianTranslationsCoverAllDefaultKeys() throws IOException {
        Properties defaults = loadTranslations();
        Properties russian = loadTranslations("megad_ru.properties");

        assertEquals(defaults.keySet(), russian.keySet());
        for (String key : defaults.stringPropertyNames()) {
            String translation = russian.getProperty(key);
            assertNotNull(translation, () -> "Missing Russian translation for " + key);
            assertFalse(translation.isBlank(), () -> "Empty Russian translation for " + key);
        }
        assertEquals("Привязка MegaD", russian.getProperty("addon.megad.name"));
    }

    private static Properties loadTranslations() throws IOException {
        return loadTranslations("megad.properties");
    }

    private static Properties loadTranslations(String fileName) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(RESOURCES.resolve(Path.of("i18n", fileName)),
                StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private static List<Path> thingFiles() throws IOException {
        try (Stream<Path> paths = Files.list(THING_DIR)) {
            return paths.filter(path -> path.toString().endsWith(".xml")).toList();
        }
    }

    private static Document parse(Path path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(path.toFile());
    }

    private static List<Element> elements(Document document, String localName) {
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        List<Element> result = new ArrayList<>(nodes.getLength());
        for (int i = 0; i < nodes.getLength(); i++) {
            result.add((Element) nodes.item(i));
        }
        return result;
    }

    private static Element findById(Document document, String localName, String id) {
        for (Element element : elements(document, localName)) {
            if (id.equals(element.getAttribute("id"))) {
                return element;
            }
        }
        throw new AssertionError("Missing " + localName + " with id " + id);
    }

    private static @Nullable Element findParameter(Element thingType, String name) {
        NodeList parameters = thingType.getElementsByTagNameNS("*", "parameter");
        for (int i = 0; i < parameters.getLength(); i++) {
            Element parameter = (Element) parameters.item(i);
            if (name.equals(parameter.getAttribute("name"))) {
                return parameter;
            }
        }
        return null;
    }

    private static String childText(Element parent, String localName) {
        NodeList children = parent.getElementsByTagNameNS("*", localName);
        assertTrue(children.getLength() > 0);
        return children.item(0).getTextContent().trim();
    }
}
