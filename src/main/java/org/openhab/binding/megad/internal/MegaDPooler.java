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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.megad.internal.handler.MegaDDeviceHandler;
import org.openhab.binding.megad.internal.handler.MegaDPortsHandler;
import org.openhab.binding.megad.internal.handler.MegaDRs485Handler;

/**
 * The {@link MegaDPooler} is responsible for ports pooling
 *
 * @author Petr Shatsillo - Initial contribution
 */
@NonNullByDefault
public class MegaDPooler {
    @Nullable
    public MegaDPortsHandler megaDPortsHandler;
    @Nullable
    public MegaDDeviceHandler megaDDeviceHandler;
    @Nullable
    public MegaDRs485Handler megaDRs485Handler;

    public MegaDPooler() {
        megaDPortsHandler = null;
        megaDDeviceHandler = null;
        megaDRs485Handler = null;
    }
}
