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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.openhab.binding.megad.internal.MegaDBindingConstants;
import org.openhab.binding.megad.internal.MegaDHttpHelpers;
import org.openhab.binding.megad.internal.handler.MegaDDeviceHandler;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Channel;
import org.openhab.core.thing.Thing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link MegaDWBMAP6S} is responsible for rs485/modbus feature of megad
 *
 * @author Petr Shatsillo - Initial contribution
 */

@NonNullByDefault
public class MegaDWBMAP6S implements MegaDModbusPowermeterInterface {
    final Logger logger = LoggerFactory.getLogger(MegaDWBMAP6S.class);
    String address;
    MegaDDeviceHandler bridgeHandler;
    private final MegaDHttpHelpers httpHelper = new MegaDHttpHelpers();

    public MegaDWBMAP6S(MegaDDeviceHandler bridgeHandler, String address, HttpClientFactory httpClientFactory) {
        this.address = address;
        this.bridgeHandler = bridgeHandler;
        httpHelper.setHttpClient(httpClientFactory.getCommonHttpClient());
    }

    private String getValueFromWBMAP6S(String valueByte, int registersCount) {
        String result = "http://" + bridgeHandler.getThing().getConfiguration().get("hostname").toString() + "/"
                + bridgeHandler.getThing().getConfiguration().get("password").toString() + "/?uart_tx="
                + Integer.toHexString(Integer.parseInt(address)) + "04" + valueByte + "000" + registersCount
                + "&mode=rs485";
        String response = httpHelper.request(result).getResponseResult();
        logger.debug("rs485 response is {} ", response);
        try {
            Thread.sleep(200);
        } catch (InterruptedException ignored) {
        }
        result = "http://" + bridgeHandler.getThing().getConfiguration().get("hostname").toString() + "/"
                + bridgeHandler.getThing().getConfiguration().get("password").toString() + "/?uart_rx=1&mode=rs485";
        String updateRequest = httpHelper.request(result).getResponseResult();
        logger.debug("WB-MAP6S answer: {}", updateRequest);
        try {
            String[] answer = updateRequest.split("[|]");
            StringBuilder parse = new StringBuilder();
            int bytesCnt = Integer.parseInt(answer[2]);
            if (registersCount != 4) {
                for (int i = 1; i <= bytesCnt; i++) {
                    parse.append(answer[i + 2]);
                }
            } else {
                parse = new StringBuilder(
                        answer[9] + answer[10] + answer[7] + answer[8] + answer[5] + answer[6] + answer[3] + answer[4]);
            }
            logger.debug("WB-MAP6S hex answer: {}", parse);

            return parse.toString();
        } catch (Exception ignored) {
            return "ERROR";
        }
    }

    @Override
    public String getVoltage() {
        String value = getValueFromWBMAP6S("10D9", 1);
        int n = (int) Long.parseLong(value, 16);
        float voltage = (float) (n * 0.01);
        return String.format("%.2f", voltage).replace(",", ".");
    }

    @Override
    public void updateValues() {
    }

    @Override
    public String getCurrent(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("141A", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 2.44141E-07)).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("1418", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 2.44141E-07)).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("1416", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 2.44141E-07)).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("241A", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 2.44141E-07)).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("2418", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 2.44141E-07)).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("2416", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 2.44141E-07)).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getActivePower(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("1306", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("1304", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("1302", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("2306", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("2304", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("2302", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getApparentPower(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("1316", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("1314", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("1312", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("2316", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("2314", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("2312", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getReactivePower(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("130E", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("130C", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("130A", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("230E", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("230C", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("230A", 2);
                yield String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.000244141)).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getPowerFactor(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("10BF", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.001)).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("10BE", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.001)).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("10BD", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.001)).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("20BF", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.001)).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("20BE", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.001)).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("20BD", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.001)).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getPhaseAngle(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("10FB", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.1)).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("10FA", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.1)).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("10F9", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.1)).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("20FB", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.1)).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("20FA", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.1)).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("20F9", 1);
                yield String.format("%.2f", (float) ((short) Integer.parseInt(value, 16) * 0.1)).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getFrequency() {
        String value = getValueFromWBMAP6S("10F8", 1);
        return String.format("%.2f", (float) ((int) Long.parseLong(value, 16) * 0.01)).replace(",", ".");
    }

    @Override
    public String getImportActiveEnergy() {
        return " ";
    }

    @Override
    public String getExportActiveEnergy() {
        return " ";
    }

    @Override
    public String getImportReactiveEnergy() {
        return " ";
    }

    @Override
    public String getExportReactiveEnergy() {
        return " ";
    }

    @Override
    public String getTotalSystemPowerDemand() {
        return " ";
    }

    @Override
    public String getMaxTotalSystemPowerDemand() {
        return " ";
    }

    @Override
    public String getImportSystemPowerDemand() {
        return " ";
    }

    @Override
    public String getMaxImportSystemPowerDemand() {
        return " ";
    }

    @Override
    public String getExportSystemPowerDemand() {
        return " ";
    }

    @Override
    public String getMaxExportSystemPowerDemand() {
        return " ";
    }

    @Override
    public String getCurrentDemand() {
        return " ";
    }

    @Override
    public String getMaxCurrentDemand() {
        return " ";
    }

    @Override
    public String getTotalActiveEnergy() {
        return " ";
    }

    @Override
    public String getActiveEnergy(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                value = getValueFromWBMAP6S("120C", 4);
                yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
            }
            case 2 -> {
                value = getValueFromWBMAP6S("1208", 4);
                yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
            }
            case 3 -> {
                value = getValueFromWBMAP6S("1204", 4);
                yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
            }
            case 4 -> {
                value = getValueFromWBMAP6S("220C", 4);
                yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
            }
            case 5 -> {
                value = getValueFromWBMAP6S("2208", 4);
                yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
            }
            case 6 -> {
                value = getValueFromWBMAP6S("2204", 4);
                yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
            }
            default -> "ERR";
        };
    }

    @Override
    public String getTotalReactiveActiveEnergy(int line) {
        String value;
        return switch (line) {
            case 1 -> {
                try {
                    value = getValueFromWBMAP6S("122C", 4);
                    yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
                } catch (Exception e) {
                    yield "ERR";
                }

            }
            case 2 -> {
                try {
                    value = getValueFromWBMAP6S("1228", 4);
                    yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
                } catch (Exception e) {
                    yield "ERR";
                }

            }
            case 3 -> {
                try {
                    value = getValueFromWBMAP6S("1224", 4);
                    yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
                } catch (Exception e) {
                    yield "ERR";
                }

            }
            case 4 -> {
                try {
                    value = getValueFromWBMAP6S("222C", 4);
                    yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
                } catch (Exception e) {
                    yield "ERR";
                }

            }
            case 5 -> {
                try {
                    value = getValueFromWBMAP6S("2228", 4);
                    yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
                } catch (Exception e) {
                    yield "ERR";
                }

            }
            case 6 -> {
                try {
                    value = getValueFromWBMAP6S("2224", 4);
                    yield String.format("%.2f", (float) Long.parseLong(value, 16) * 0.00001).replace(",", ".");
                } catch (Exception e) {
                    yield "ERR";
                }

            }
            default -> "ERR";
        };
    }

    @Override
    public List<Channel> getChannelsList(Thing thing) {
        List<Channel> channelList = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            List<Channel> lineList = thing.getChannelsOfGroup("line" + i);
            channelList.addAll(lineList);
        }
        List<Channel> cmn = new ArrayList<>();
        for (Channel chn : thing.getChannelsOfGroup("cmn")) {
            if (chn.getUID().getId().contains(MegaDBindingConstants.CHANNEL_VOLTAGE)
                    || chn.getUID().getId().contains(MegaDBindingConstants.CHANNEL_FREQUENCY)) {
                cmn.add(chn);
            }
        }
        channelList.addAll(cmn);
        return channelList;
    }
}
