/* Ported from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.integration.eaep.compat;

import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;

public interface PatternProviderLogicVirtualCompatBridge {
    boolean eap$compatIsVirtualCraftingEnabled();

    IGrid eap$compatGetGrid();

    IManagedGridNode eap$compatGetMainNode();
}
