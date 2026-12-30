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

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openhab.binding.megad.internal.dto.MegaDHardware;
import org.openhab.binding.megad.internal.handler.MegaDDeviceHandler;
import org.openhab.binding.megad.internal.handler.MegaDPortsHandler;
import org.openhab.core.config.core.Configuration;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.ThingUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Tests HTTP callback routing from MegaD controllers to port handlers.
 *
 * @author Petr Shatsillo - Initial contribution
 */
@NonNullByDefault
class MegaDHTTPCallbackTest {
    private static final String DEVICE_IP = "192.168.1.10";

    private final List<MegaDPortsHandler> registeredHandlers = new ArrayList<>();
    private final MegaDHTTPCallback callback = new MegaDHTTPCallback();

    @AfterEach
    void unregisterHandlers() {
        registeredHandlers.forEach(MegaDHTTPCallback::unregisterPortHandler);
        registeredHandlers.clear();
    }

    @Test
    void routesPortUpdateToHandlerOfMatchingDevice() {
        RegisteredHandler registered = registerHandler(DEVICE_IP, "5", mock(MegaDHardware.class));
        HttpServletResponse response = mock(HttpServletResponse.class);

        callback.doGet(request(DEVICE_IP, "pt=5&m=1"), response);

        verify(registered.handler()).updatePort("pt=5&m=1");
        verify(response).setStatus(HttpServletResponse.SC_OK);
        verify(response).setContentType("text/html");
        verify(response).setContentLength(0);
        verify(response, never()).setHeader("Connection", "close");
    }

    @Test
    void resolvesVirtualPortMappingToPhysicalPort() {
        MegaDHardware hardware = mock(MegaDHardware.class);
        when(hardware.getInt(10)).thenReturn(5);
        RegisteredHandler registered = registerHandler(DEVICE_IP, "5", hardware);

        callback.doGet(request(DEVICE_IP, "pt=10"), mock(HttpServletResponse.class));

        verify(registered.handler()).updatePort("pt=10");
    }

    @Test
    void ignoresCallbackFromUnknownDevice() {
        RegisteredHandler registered = registerHandler(DEVICE_IP, "5", mock(MegaDHardware.class));
        clearInvocations(registered.handler());

        callback.doGet(request("192.168.1.99", "pt=5"), mock(HttpServletResponse.class));

        verify(registered.handler(), never()).updatePort(anyString());
    }

    @Test
    void updatesPortFromAllParameter() {
        RegisteredHandler registered = registerHandler(DEVICE_IP, "1", mock(MegaDHardware.class));

        callback.doGet(request(DEVICE_IP, "all=1;0;1"), mock(HttpServletResponse.class));

        verify(registered.handler()).updatePort("0");
    }

    @Test
    void triggersBridgeStartFromStartParameter() {
        RegisteredHandler registered = registerHandler(DEVICE_IP, "5", mock(MegaDHardware.class));

        callback.doGet(request(DEVICE_IP, "st=1"), mock(HttpServletResponse.class));

        verify(registered.bridge()).started();
    }

    @Test
    void returnsEmptySuccessResponseWithoutQueryString() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getQueryString()).thenReturn(null);
        HttpServletResponse response = mock(HttpServletResponse.class);

        callback.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        verify(response).setContentType("text/html");
        verify(response).setContentLength(0);
        verify(response, never()).setHeader("Connection", "close");
    }

    @Test
    void returnsInternalServerErrorWhenCallbackProcessingFails() {
        RegisteredHandler registered = registerHandler(DEVICE_IP, "5", mock(MegaDHardware.class));
        doThrow(new IllegalStateException("processing failed")).when(registered.handler()).updatePort(anyString());
        HttpServletResponse response = mock(HttpServletResponse.class);

        callback.doGet(request(DEVICE_IP, "pt=5"), response);

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response, never()).setStatus(HttpServletResponse.SC_OK);
    }

    private static HttpServletRequest request(String remoteAddress, String query) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn(remoteAddress);
        when(request.getQueryString()).thenReturn(query);
        return request;
    }

    private RegisteredHandler registerHandler(String hostname, String port, MegaDHardware hardware) {
        MegaDDeviceHandler bridge = mock(MegaDDeviceHandler.class);
        Bridge bridgeThing = mock(Bridge.class);
        when(bridgeThing.getConfiguration()).thenReturn(configuration("hostname", hostname));
        when(bridge.getThing()).thenReturn(bridgeThing);
        bridge.megaDHardware = hardware;

        ThingUID bridgeUid = new ThingUID(new ThingTypeUID("megad", "device"), "controller");
        ThingUID portUid = new ThingUID(new ThingTypeUID("megad", "port"), bridgeUid, port);

        MegaDPortsHandler handler = mock(MegaDPortsHandler.class);
        Thing portThing = mock(Thing.class);
        when(portThing.getUID()).thenReturn(portUid);
        when(portThing.getConfiguration()).thenReturn(configuration("port", port));
        when(handler.getThing()).thenReturn(portThing);
        when(handler.getBridgeDeviceHandler()).thenReturn(bridge);

        MegaDHTTPCallback.registerPortHandler(handler);
        registeredHandlers.add(handler);
        return new RegisteredHandler(handler, bridge);
    }

    private static Configuration configuration(String key, String value) {
        Configuration configuration = new Configuration();
        configuration.put(key, value);
        return configuration;
    }

    private record RegisteredHandler(MegaDPortsHandler handler, MegaDDeviceHandler bridge) {
    }
}
