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

import java.text.MessageFormat;
import java.util.Locale;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.core.i18n.LocaleProvider;
import org.openhab.core.i18n.TranslationProvider;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * Resolves localized texts for labels created dynamically by the binding.
 *
 * @author Petr Shatsillo - Initial contribution
 */
@NonNullByDefault
public class MegaDTranslator {
    private final @Nullable Bundle bundle;
    private final TranslationProvider translationProvider;
    private final LocaleProvider localeProvider;

    public MegaDTranslator(Class<?> anchor, TranslationProvider translationProvider, LocaleProvider localeProvider) {
        this.bundle = FrameworkUtil.getBundle(anchor);
        this.translationProvider = translationProvider;
        this.localeProvider = localeProvider;
    }

    public String get(String key, String defaultText, Object... args) {
        Locale locale = localeProvider.getLocale();
        Bundle bundle = this.bundle;
        if (bundle != null) {
            String text = translationProvider.getText(bundle, key, defaultText, locale, args);
            if (text != null) {
                return text;
            }
        }
        return args.length == 0 ? defaultText : new MessageFormat(defaultText, locale).format(args);
    }
}
