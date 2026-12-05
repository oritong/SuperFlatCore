/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: https://github.com/GaLicn/ExtendedAE_Plus commit 3a025757a3ec970ae35f34193b42a9738599ff4d (v1.5.5);
 * see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.api;

/**
 * Exposes client-side paging state for {@code GuiExPatternProvider}.
 */
public interface IExPatternPage {
    int eap$getCurrentPage();

    int eap$getMaxPageLocal();
}
