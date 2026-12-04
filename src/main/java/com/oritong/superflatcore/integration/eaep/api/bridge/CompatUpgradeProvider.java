/* Ported from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.integration.eaep.api.bridge;

import appeng.api.upgrades.IUpgradeInventory;

/** 为可选模组的机器提供本模组自带升级槽。 */
public interface CompatUpgradeProvider {
    IUpgradeInventory eap$getCompatUpgrades();
}
