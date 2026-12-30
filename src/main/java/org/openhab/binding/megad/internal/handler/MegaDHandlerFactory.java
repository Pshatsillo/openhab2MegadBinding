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
package org.openhab.binding.megad.internal.handler;

import static org.openhab.binding.megad.internal.MegaDBindingConstants.*;

import java.util.HashSet;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.megad.internal.MegaDEventSubscriber;
import org.openhab.core.i18n.LocaleProvider;
import org.openhab.core.i18n.TranslationProvider;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.binding.BaseThingHandlerFactory;
import org.openhab.core.thing.binding.ThingHandler;
import org.openhab.core.thing.binding.ThingHandlerFactory;
import org.openhab.core.thing.link.ItemChannelLinkRegistry;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link MegaDHandlerFactory} is responsible for creating things and thing
 * handlers.
 *
 * @author Petr Shatsillo - Initial contribution
 */

@Component(configurationPid = "binding.megad", service = ThingHandlerFactory.class)
@NonNullByDefault
public class MegaDHandlerFactory extends BaseThingHandlerFactory {

    private final Logger logger = LoggerFactory.getLogger(MegaDHandlerFactory.class);
    private final ItemChannelLinkRegistry link;
    private final HttpClientFactory httpClientFactory;
    private final MegaDEventSubscriber eventSubscriber;
    private final TranslationProvider translationProvider;
    private final LocaleProvider localeProvider;

    private static final Set<ThingTypeUID> SUPPORTED_THING_TYPES_UIDS = new HashSet<>();
    static {
        SUPPORTED_THING_TYPES_UIDS.add(THING_TYPE_DEVICE);
        SUPPORTED_THING_TYPES_UIDS.add(THING_TYPE_RS485);
        SUPPORTED_THING_TYPES_UIDS.add(THING_TYPE_PORT);
        SUPPORTED_THING_TYPES_UIDS.add(THING_TYPE_RGB);
    }

    @Activate
    public MegaDHandlerFactory(final @Reference ItemChannelLinkRegistry link,
            @Reference HttpClientFactory httpClientFactory, @Reference MegaDEventSubscriber eventSubscriber,
            @Reference TranslationProvider translationProvider, @Reference LocaleProvider localeProvider) {
        this.link = link;
        this.httpClientFactory = httpClientFactory;
        this.eventSubscriber = eventSubscriber;
        this.translationProvider = translationProvider;
        this.localeProvider = localeProvider;
    }

    @Override
    public boolean supportsThingType(ThingTypeUID thingTypeUID) {
        return SUPPORTED_THING_TYPES_UIDS.contains(thingTypeUID);
    }

    @Override
    protected @Nullable ThingHandler createHandler(Thing thing) {
        ThingTypeUID thingTypeUID = thing.getThingTypeUID();
        if (thingTypeUID.equals(THING_TYPE_DEVICE)) {
            return new MegaDDeviceHandler((Bridge) thing, httpClientFactory);
        } else if (thingTypeUID.equals(THING_TYPE_RS485)) {
            return new MegaDRs485Handler(thing, httpClientFactory, translationProvider, localeProvider);
        } else if (thingTypeUID.equals(THING_TYPE_PORT)) {
            return new MegaDPortsHandler(thing, link, httpClientFactory, eventSubscriber, translationProvider,
                    localeProvider);
        } else if (thingTypeUID.equals(THING_TYPE_RGB)) {
            return new MegaDRGBHandler(thing, httpClientFactory, link);
        }
        logger.error("createHandler for unknown thing type uid {}. Thing label was: {}", thing.getThingTypeUID(),
                thing.getLabel());
        return null;
    }
}
