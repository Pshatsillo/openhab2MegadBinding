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
package org.openhab.binding.megad.internal.rs485;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.binding.megad.internal.MegaDBindingConstants;
import org.openhab.binding.megad.internal.MegaDHttpHelpers;
import org.openhab.binding.megad.internal.MegaDTranslator;
import org.openhab.binding.megad.internal.handler.MegaDDeviceHandler;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Channel;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.binding.builder.ChannelBuilder;
import org.openhab.core.thing.type.ChannelTypeUID;

/**
 * The {@link MegaDGLTHTempHum} is responsible for rs485/modbus feature of megad
 *
 * @author Petr Shatsillo - Initial contribution
 */
@NonNullByDefault
public class MegaDGLTHTempHum implements MegaDRS485Interface {
    String address;
    MegaDDeviceHandler bridgeHandler;
    private final MegaDHttpHelpers httpHelper = new MegaDHttpHelpers();
    private final MegaDTranslator translator;

    public MegaDGLTHTempHum(MegaDDeviceHandler bridgeHandler, String address, HttpClientFactory httpClientFactory,
            MegaDTranslator translator) {
        this.address = address;
        this.bridgeHandler = bridgeHandler;
        this.translator = translator;
        httpHelper.setHttpClient(httpClientFactory.getCommonHttpClient());
    }

    @Override
    public String[] getValueFromRS485(MegaDDeviceHandler bridgeHandler) {
        String result = "http://"
                + Objects.requireNonNull(bridgeHandler).getThing().getConfiguration().get("hostname").toString() + "/"
                + Objects.requireNonNull(bridgeHandler).getThing().getConfiguration().get("password").toString()
                + "/?uart_tx=" + address + "0300000002&mode=rs485";
        httpHelper.request(result);
        try {
            Thread.sleep(200);
        } catch (InterruptedException ignored) {
        }
        result = "http://"
                + Objects.requireNonNull(bridgeHandler).getThing().getConfiguration().get("hostname").toString() + "/"
                + Objects.requireNonNull(bridgeHandler).getThing().getConfiguration().get("password").toString()
                + "/?uart_rx=1&mode=rs485";
        String updateRequest = httpHelper.request(result).getResponseResult();
        String[] response = updateRequest.split("[|]");
        return response;
    }

    @Override
    public void setValuesToRS485(MegaDDeviceHandler bridgeHandler, String channelUID, String command) {
    }

    @Override
    public List<Channel> getChannelsList(Thing thing) {
        List<Channel> channelList = new ArrayList<>();
        ChannelUID temperature = new ChannelUID(thing.getUID(), MegaDBindingConstants.CHANNEL_TEMP);
        Channel temperatureCH = ChannelBuilder.create(temperature)
                .withType(new ChannelTypeUID(MegaDBindingConstants.BINDING_ID, MegaDBindingConstants.CHANNEL_TEMP))
                .withLabel(translator.get("channel-type.megad.temp.label", "Temperature"))
                .withAcceptedItemType("Number:Temperature").build();
        ChannelUID humidity = new ChannelUID(thing.getUID(), MegaDBindingConstants.CHANNEL_HUM);
        Channel humidityCH = ChannelBuilder.create(humidity)
                .withType(new ChannelTypeUID(MegaDBindingConstants.BINDING_ID, MegaDBindingConstants.CHANNEL_HUM))
                .withLabel(translator.get("channel-type.megad.humidity.label", "Humidity"))
                .withAcceptedItemType("Number").build();
        channelList.add(temperatureCH);
        channelList.add(humidityCH);
        return channelList;
    }
}
