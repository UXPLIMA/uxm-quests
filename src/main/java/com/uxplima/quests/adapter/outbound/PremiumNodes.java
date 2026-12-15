package com.uxplima.quests.adapter.outbound;

import java.util.Collection;
import java.util.Objects;

import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

import com.uxplima.quests.domain.pass.PassSpec;

public final class PremiumNodes {

    private PremiumNodes() {}

    public static void declare(PluginManager manager, Collection<PassSpec> passes) {
        Objects.requireNonNull(manager, "manager");
        Objects.requireNonNull(passes, "passes");
        for (PassSpec pass : passes) {
            if (pass.sellsPremium() && manager.getPermission(pass.premium()) == null) {
                manager.addPermission(new Permission(
                        pass.premium(),
                        "The premium track of the " + pass.id().value() + " pass",
                        PermissionDefault.FALSE));
            }
        }
    }
}
