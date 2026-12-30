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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.Test;
import org.openhab.core.config.core.Configuration;

/**
 * Tests MegaD thing configuration mapping and defaults.
 *
 * @author Petr Shatsillo - Initial contribution
 */
@NonNullByDefault
class MegaDConfigurationTest {

    @Test
    void mapsAllConfigurationOptions() {
        Configuration configuration = new Configuration();
        configuration.put("port", 7);
        configuration.put("discovery", false);
        configuration.put("hostname", "192.168.1.20");
        configuration.put("password", "secret");
        configuration.put("refresh", 15);
        configuration.put("ping", false);
        configuration.put("setup", false);
        configuration.put("timeout", 500);
        configuration.put("failLimit", 5);
        configuration.put("red", "1e2");
        configuration.put("green", "1e3");
        configuration.put("blue", "1e4");

        MegaDConfiguration result = configuration.as(MegaDConfiguration.class);

        assertEquals(7, result.port);
        assertFalse(result.discovery);
        assertEquals("192.168.1.20", result.hostname);
        assertEquals("secret", result.password);
        assertEquals(15, result.refresh);
        assertFalse(result.ping);
        assertFalse(result.setup);
        assertEquals(500, result.timeout);
        assertEquals(5, result.failLimit);
        assertEquals("1e2", result.red);
        assertEquals("1e3", result.green);
        assertEquals("1e4", result.blue);
    }

    @Test
    void defaultsMatchThingDescriptionDefaults() {
        MegaDConfiguration configuration = new MegaDConfiguration();

        assertEquals(0, configuration.port);
        assertEquals("localhost", configuration.hostname);
        assertEquals("sec", configuration.password);
        assertEquals(30, configuration.refresh);
        assertTrue(configuration.ping);
        assertTrue(configuration.setup);
        assertEquals(300, configuration.timeout);
        assertEquals(3, configuration.failLimit);
        assertEquals("0", configuration.red);
        assertEquals("0", configuration.green);
        assertEquals("0", configuration.blue);
    }
}
