package com.oritong.superflatcore.machine;

/**
 * Shared contract for non-electric multiblock machines that consume stored mana fluid
 * via {@link MultipleRecipesLogic} using {@value #MANA_DATA_KEY}.
 */
public interface IManaConsumerMachine {
    String MANA_DATA_KEY = "superflatcore:mana";

    long getStoredMana();
}
