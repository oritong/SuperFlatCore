/* Adapted from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.integration.eaep.compat;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import java.util.Collections;
import java.util.Set;
import java.util.function.Predicate;

public final class SmartBlockingRules {
    private SmartBlockingRules() {}

    public static boolean fullyMatches(IPatternDetails pattern, Predicate<Set<AEKey>> contains) {
        // Preserve upstream semantics: match input kinds, not quantities or secondary data.
        for (var input : pattern.getInputs()) {
            boolean matched = false;
            for (var candidate : input.getPossibleInputs()) {
                if (contains.test(Collections.singleton(candidate.what().dropSecondary()))) {
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }
        return true;
    }
}
