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

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.core.events.Event;
import org.openhab.core.events.EventPublisher;
import org.openhab.core.events.EventSubscriber;
import org.openhab.core.items.events.ItemStateEvent;
import org.openhab.core.net.HttpServiceUtil;
import org.ops4j.pax.web.service.http.HttpService;
import org.ops4j.pax.web.service.http.NamespaceException;
import org.osgi.framework.Constants;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.ServletException;

/**
 * HTTP Service for Megad
 *
 * @author Petr Shatsillo - Initial contribution
 *
 */
@NonNullByDefault
@Component(service = { MegaDService.class,
        EventSubscriber.class }, configurationPid = "org.openhab.megad", property = Constants.SERVICE_PID
                + "=org.openhab.megad")
public class MegaDService implements EventSubscriber {
    protected static @Nullable EventPublisher eventPublisher;
    public static List<InetAddress> interfacesAddresses = new ArrayList<>();
    public static int port = 0;

    @Activate
    public MegaDService(final @Reference EventPublisher eventPublisher, final @Reference HttpService httpService,
            ComponentContext context) {
        MegaDService.eventPublisher = eventPublisher;
        MegaDHTTPCallback megaDHTTPCallback = new MegaDHTTPCallback();
        try {
            httpService.registerServlet("/megad", megaDHTTPCallback, null, httpService.createDefaultHttpContext());
        } catch (ServletException | NamespaceException ignored) {
        }

        Enumeration<NetworkInterface> networkInterfaces = null;
        Logger logger = LoggerFactory.getLogger(MegaDService.class);
        try {
            networkInterfaces = NetworkInterface.getNetworkInterfaces();
        } catch (SocketException e) {
            logger.debug("Exception while getting network interfaces: '{}'", e.getMessage());
        }

        if (networkInterfaces != null) {
            while (networkInterfaces.hasMoreElements()) {
                @Nullable
                NetworkInterface iface = networkInterfaces.nextElement();
                try {
                    if (iface.isUp() && !iface.isLoopback()) {
                        for (InterfaceAddress ifaceAddr : iface.getInterfaceAddresses()) {
                            if (ifaceAddr.getAddress() instanceof Inet4Address) {
                                interfacesAddresses.add(ifaceAddr.getAddress());
                            }
                        }
                    }
                } catch (SocketException e) {
                    logger.debug("Exception while getting information for network interface '{}': '{}'",
                            iface.getName(), e.getMessage());
                }
            }
            port = HttpServiceUtil.getHttpServicePort(context.getBundleContext());
        }
        // Thread incomingServer = new Thread(new MegaDIncomingServer(), "Incoming server");
        // incomingServer.start();
    }

    @Override
    public Set<String> getSubscribedEventTypes() {
        return Set.of(ItemStateEvent.TYPE);
    }

    @Override
    public void receive(Event event) {
    }
}
