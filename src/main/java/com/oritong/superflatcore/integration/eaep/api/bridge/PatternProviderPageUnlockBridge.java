/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.api.bridge;

/**
 * 暴露样板供应器当前已解锁的页数与槽位数。
 */
public interface PatternProviderPageUnlockBridge {
    boolean eap$isExtendedPatternProviderHost();

    int eap$getUnlockedPatternPages();

    int eap$getUnlockedPatternSlots();

    /** 返回旧倍率页迁移后保留的槽位数；新放置的供应器始终为 0。 */
    int eap$getLegacyUnlockedPatternSlots();
}
