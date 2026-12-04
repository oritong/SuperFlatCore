package com.oritong.superflatcore.integration.eaep.compat;

import java.util.ArrayDeque;

/** Associates a provider push with its executing CPU and completes after AE2 updates its task counters. */
public final class VirtualCraftingExecution {
    private static final ThreadLocal<ArrayDeque<Execution>> ACTIVE = ThreadLocal.withInitial(ArrayDeque::new);
    private VirtualCraftingExecution() {}

    public static void begin(Object logic, Object job) { ACTIVE.get().push(new Execution(logic, job)); }
    public static Object currentLogic() {
        var current = ACTIVE.get().peek();
        return current == null ? null : current.logic;
    }
    public static void request(Object logic, Object job) {
        var current = ACTIVE.get().peek();
        if (current != null && current.logic == logic && current.job == job) current.requested = true;
    }
    public static boolean end(Object logic, Object job) {
        var stack = ACTIVE.get();
        var current = stack.poll();
        if (stack.isEmpty()) ACTIVE.remove();
        return current != null && current.logic == logic && current.job == job && job != null && current.requested;
    }
    private static final class Execution {
        final Object logic;
        final Object job;
        boolean requested;
        Execution(Object logic, Object job) { this.logic = logic; this.job = job; }
    }
}
