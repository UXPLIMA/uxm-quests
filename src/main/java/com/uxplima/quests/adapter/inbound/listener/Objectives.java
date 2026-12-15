package com.uxplima.quests.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.List;

public final class Objectives {

    public static final String BLOCK_BREAK = "block-break";

    public static final String BLOCK_PLACE = "block-place";

    public static final String BLOCK_CHANGE = "block-change";

    public static final String BLOCK_FERTILIZE = "block-fertilize";

    public static final String BLOCK_DROP = "block-drop";

    public static final String BLOCK_LOOT = "block-loot";

    public static final String BLOCK_SHEAR = "block-shear";

    public static final String BLOCK_COMPOST = "block-compost";

    public static final String BLOCK_HARVEST = "block-harvest";

    public static final String BLOCK_INTERACT = "block-interact";

    public static final String BLOCK_LOOK = "block-look";

    public static final String CRAFT = "craft";

    public static final String SMELT = "smelt";

    public static final String FISH = "fish";

    public static final String ITEM_ENCHANT = "item-enchant";

    public static final String ITEM_BREW = "item-brew";

    public static final String ITEM_CONSUME = "item-consume";

    public static final String ITEM_PICKUP = "item-pickup";

    public static final String ITEM_DROP = "item-drop";

    public static final String ITEM_BREAK = "item-break";

    public static final String ITEM_DAMAGE = "item-damage";

    public static final String ITEM_MEND = "item-mend";

    public static final String ITEM_LAUNCH = "item-launch";

    public static final String ITEM_TRADE = "item-trade";

    public static final String ITEM_BARTER = "item-barter";

    public static final String GET = "get";

    public static final String MOB_KILL = "mob-kill";

    public static final String ENTITY_BREED = "entity-breed";

    public static final String ENTITY_TAME = "entity-tame";

    public static final String ENTITY_SHEAR = "entity-shear";

    public static final String ENTITY_MILK = "entity-milk";

    public static final String ENTITY_FISH = "entity-fish";

    public static final String ENTITY_CURE = "entity-cure";

    public static final String ENTITY_BUCKET = "entity-bucket";

    public static final String ENTITY_HATCH = "entity-hatch";

    public static final String ENTITY_DAMAGE_DEAL = "entity-damage-deal";

    public static final String ENTITY_DAMAGE_TAKE = "entity-damage-take";

    public static final String ENTITY_TOTEM = "entity-totem";

    public static final String PLAYER_DEATH = "player-death";

    public static final String PLAYER_XP = "player-xp";

    public static final String PLAYER_LEVEL = "player-level";

    public static final String PLAYER_WALK = "player-walk";

    public static final String PLAYER_SWIM = "player-swim";

    public static final String PLAYER_JUMP = "player-jump";

    public static final String PLAYER_RIDE = "player-ride";

    public static final String PLAYER_PLAYTIME = "player-playtime";

    public static final String PLAYER_CHAT = "player-chat";

    public static final String PLAYER_COMMAND = "player-command";

    public static final String PLAYER_PERMISSION = "player-permission";

    public static final String LOCATION = "location";

    public static final String PLACEHOLDER = "placeholder";

    public static final String TRIGGER = "trigger";

    public static final String SHOP_BUY = "shop-buy";

    public static final String SHOP_SELL = "shop-sell";

    public static List<String> blocks() {
        return List.of(
                BLOCK_BREAK,
                BLOCK_PLACE,
                BLOCK_CHANGE,
                BLOCK_FERTILIZE,
                BLOCK_DROP,
                BLOCK_LOOT,
                BLOCK_SHEAR,
                BLOCK_COMPOST,
                BLOCK_HARVEST,
                BLOCK_INTERACT,
                BLOCK_LOOK);
    }

    public static List<String> items() {
        return List.of(
                CRAFT,
                SMELT,
                FISH,
                ITEM_ENCHANT,
                ITEM_BREW,
                ITEM_CONSUME,
                ITEM_PICKUP,
                ITEM_DROP,
                ITEM_BREAK,
                ITEM_DAMAGE,
                ITEM_MEND,
                ITEM_LAUNCH,
                ITEM_TRADE,
                ITEM_BARTER,
                GET);
    }

    public static List<String> entities() {
        return List.of(
                MOB_KILL,
                ENTITY_BREED,
                ENTITY_TAME,
                ENTITY_SHEAR,
                ENTITY_MILK,
                ENTITY_FISH,
                ENTITY_CURE,
                ENTITY_BUCKET,
                ENTITY_HATCH,
                ENTITY_DAMAGE_DEAL,
                ENTITY_DAMAGE_TAKE,
                ENTITY_TOTEM);
    }

    public static List<String> players() {
        return List.of(
                PLAYER_DEATH,
                PLAYER_XP,
                PLAYER_LEVEL,
                PLAYER_WALK,
                PLAYER_SWIM,
                PLAYER_JUMP,
                PLAYER_RIDE,
                PLAYER_PLAYTIME,
                PLAYER_CHAT,
                PLAYER_COMMAND,
                PLAYER_PERMISSION,
                LOCATION,
                PLACEHOLDER,
                TRIGGER);
    }

    public static List<String> shop() {
        return List.of(SHOP_BUY, SHOP_SELL);
    }

    public static List<String> all() {
        List<String> every = new ArrayList<>();
        every.addAll(blocks());
        every.addAll(items());
        every.addAll(entities());
        every.addAll(players());
        every.addAll(shop());
        return List.copyOf(every);
    }

    private Objectives() {}
}
