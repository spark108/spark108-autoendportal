package ru.spark108.autoendportal.economy;

import java.util.UUID;

@FunctionalInterface
public interface EconomyProvider {
    /**
     * Credits a positive amount on the server thread. Returns true only if the deposit succeeded.
     */
    boolean deposit(UUID playerId, String playerName, double amount);
}
