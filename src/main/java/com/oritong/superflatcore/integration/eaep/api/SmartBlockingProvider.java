/* Adapted from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.integration.eaep.api;

public interface SmartBlockingProvider {
    boolean superflatcore$isSmartBlocking();
    void superflatcore$setSmartBlocking(boolean enabled);
}
