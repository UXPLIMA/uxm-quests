package com.uxplima.quests.application.message;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.quests.domain.feedback.Channel;
import com.uxplima.quests.domain.feedback.Feedback;
import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    PASS_TIER_REACHED("pass.tier.reached", "<tag:'QUESTS'> <body>Tier <value>{tier}<body>."),
    PASS_TIER_PREMIUM("pass.tier.premium", "<tag:'QUESTS'> <body>Tier <value>{tier}<body>, premium."),
    USAGE("admin.usage", "<tag:'QUESTS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'QUESTS'> <body>uxmQuests <value><version>"),
    RELOADED("admin.reloaded", "<tag:'QUESTS'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    BOARD_HEADER("board.header", "<h:'Quests'> <dim>(<value><name><dim>)"),
    BOARD_EMPTY("board.empty", "<tag:'QUESTS'> <body>This server has no quests yet."),
    BOARD_NOTHING("board.nothing", "<tag:'QUESTS'> <body>This group has no quest for you right now."),
    BOARD_LINE("board.line", "<value><name> <dim>: <body><done><dim>/<body><needed>"),
    BOARD_LINE_DONE("board.line-done", "<value><name> <dim>: <body>done"),
    BOARD_LINE_CLAIMED("board.line-claimed", "<subtext><name> <dim>: <subtext>claimed"),
    BOARD_LINE_OFFERED("board.line-offered", "<subtext><name> <dim>: <subtext>not started"),
    BOARD_RESET("board.reset", "<subtext>The board is drawn again in <value><time><subtext>."),

    START_DONE("start.done", "<tag:'QUESTS'> <body>You started <value><quest><body>."),
    START_ALREADY("start.already", "<etag:'ERROR'> <body>You are already working on <value><quest><body>."),
    START_NOT_YOURS("start.not-yours", "<etag:'ERROR'> <body>This group is not offering <value><quest><body>."),
    START_LOCKED("start.locked", "<etag:'ERROR'> <body>Finish <value><needed><body> before you take this one."),
    START_COOLDOWN(
            "start.cooldown", "<etag:'ERROR'> <body>You may take <value><quest><body> again in <value><time><body>."),

    CLAIM_PAID("claim.paid", "<tag:'QUESTS'> <body>You claimed <value><quest><body>."),
    CLAIM_NOT_FINISHED("claim.not-finished", "<etag:'ERROR'> <body>You have not finished <value><quest><body> yet."),
    CLAIM_ALREADY("claim.already", "<etag:'ERROR'> <body>You already claimed <value><quest><body>."),
    CLAIM_NOT_YOURS("claim.not-yours", "<etag:'ERROR'> <body>You do not have <value><quest><body>."),

    REROLL_DONE("reroll.done", "<tag:'QUESTS'> <body>You swapped <value><quest><body> for <value><replacement><body>."),
    REROLL_NONE_LEFT(
            "reroll.none-left", "<etag:'ERROR'> <body>You have used all <value><allowance><body> of your swaps."),
    REROLL_FINISHED("reroll.finished", "<etag:'ERROR'> <body>A finished quest cannot be swapped."),
    REROLL_NOT_YOURS("reroll.not-yours", "<etag:'ERROR'> <body>You do not have <value><quest><body>."),

    ADMIN_BOARD_RESET(
            "admin.board-reset",
            "<tag:'QUESTS'> <body>The board of <value><player><body> in <value><group><body> is thrown away."),
    ADMIN_TOTALS_RESET("admin.totals-reset", "<tag:'QUESTS'> <body>The totals of <value><player><body> are forgotten."),
    ADMIN_TOTALS(
            "admin.totals", "<tag:'QUESTS'> <body><value><player><body> has finished <value><total><body> quests."),
    ADMIN_FINISHED(
            "admin.finished", "<tag:'QUESTS'> <body><value><quest><body> is finished for <value><player><body>."),
    ADMIN_NOT_ON_THE_BOARD(
            "admin.not-on-the-board", "<etag:'ERROR'> <body><value><player><body> does not have <value><quest><body>."),
    ADMIN_UNKNOWN_PLAYER(
            "admin.unknown-player", "<etag:'ERROR'> <body>This server has never seen <value><player><body>."),
    PASS_NONE("pass.none", "<tag:'QUESTS'> <body>This server runs no battle pass."),
    PASS_UNKNOWN("pass.unknown", "<etag:'ERROR'> <body>This server has no pass named <value><pass><body>."),
    PASS_HEADER("pass.header", "<h:'Battle pass'>"),
    PASS_LINE("pass.line", "<value><pass> <dim>: <body>tier <value><tier><dim>/<value><tiers> <dim>(<value><xp><dim>)"),
    PASS_TRACK_FREE("pass.track-free", "<subtext>free track"),
    PASS_TRACK_PREMIUM("pass.track-premium", "<good>premium track"),
    PASS_CLAIMED(
            "pass.claimed", "<tag:'QUESTS'> <body>You took <value><tiers><body> rewards from <value><pass><body>."),
    PASS_NOTHING_OWED("pass.nothing-owed", "<etag:'ERROR'> <body>You have taken everything you have reached."),
    PASS_TOP_HEADER("pass.top-header", "<h:'Top'> <dim>(<value><pass><dim>)"),
    PASS_TOP_LINE("pass.top-line", "<value><place><dim>. <body><player> <dim>: <value><amount>"),
    PASS_TOP_EMPTY("pass.top-empty", "<tag:'QUESTS'> <body>Nobody has earned anything in this pass yet."),
    ADMIN_PASS_XP(
            "admin.pass-xp",
            "<tag:'QUESTS'> <body><value><player><body> was given <value><amount><body> pass experience."),
    ADMIN_PASS_BOOSTER(
            "admin.pass-booster",
            "<tag:'QUESTS'> <body>A <value><multiplier><body> booster runs for <value><time><body>."),
    ADMIN_TRIGGERED(
            "admin.triggered",
            "<tag:'QUESTS'> <body>The trigger <value><trigger><body> counted <value><amount><body> for <value><player><body>."),
    ADMIN_TYPES_HEADER("admin.types-header", "<h:'Objective types'> <dim>(<value><count><dim>)"),
    ADMIN_TYPES_LINE("admin.types-line", "<value><type>"),
    ADMIN_PROBLEMS_NONE("admin.problems-none", "<tag:'QUESTS'> <body>Every file this server runs was read."),
    ADMIN_PROBLEMS_HEADER("admin.problems-header", "<h:'Problems':bad> <dim>(<value><count><dim>)"),
    ADMIN_PROBLEMS_LINE("admin.problems-line", "<subtext><problem>"),
    ADMIN_GROUPS_KEPT(
            "admin.groups-kept",
            "<etag:'ERROR'> <body>A group file did not read. The groups did not change. Run <value>problems<body>."),

    MENU_MISSING(
            "error.menu-missing",
            "<etag:'ERROR'> <body>The <value><menu><body> window could not be read. The console holds the reason."),
    MENU_STATE_OFFERED("menu.board.state.offered", "Not started"),
    MENU_STATE_OPEN("menu.board.state.open", "In progress"),
    MENU_STATE_DONE("menu.board.state.done", "Finished"),
    MENU_STATE_CLAIMED("menu.board.state.claimed", "Claimed"),
    MENU_QUEST_ABOUT("menu.board.quest.about", "What this quest asks of you."),
    MENU_GROUP_ABOUT("menu.quests.group.about", "The quests of this group."),

    MENU_PASS_STATE_CLAIMED("menu.pass.state.claimed", "Taken"),
    MENU_PASS_STATE_READY("menu.pass.state.ready", "Ready"),
    MENU_PASS_STATE_LOCKED("menu.pass.state.locked", "Locked"),
    MENU_PASS_STATE_PREMIUM("menu.pass.state.premium", "Premium only"),
    MENU_PASS_TRACK_FREE("menu.pass.track.free", "Free"),
    MENU_PASS_TRACK_PREMIUM("menu.pass.track.premium", "Premium"),
    MENU_PASS_BOOSTER_NONE("menu.pass.booster.none", "None"),
    MENU_PASS_REWARD_NONE("menu.pass.reward.none", "Nothing"),
    MENU_PASS_REWARD_UNNAMED("menu.pass.reward.unnamed", "A reward of this tier"),

    GROUP_UNKNOWN("group.unknown", "<etag:'ERROR'> <body>This server has no group named <value><group><body>."),

    INVALID_NAME(
            "error.invalid-name", "<etag:'ERROR'> <body>A name holds lower-case letters, digits and hyphens only."),

    FEEDBACK_STARTED_TITLE("feedback.started.title", "<value><quest>"),
    FEEDBACK_STARTED_SUBTITLE("feedback.started.subtitle", "<subtext>Quest started"),
    FEEDBACK_STARTED_ACTION_BAR("feedback.started.action-bar", "<subtext>Started <value><quest>"),
    FEEDBACK_STARTED_BOSS_BAR(
            "feedback.started.boss-bar", "<subtext><quest> <dim>(<value><done><dim>/<value><needed><dim>)"),
    FEEDBACK_STARTED_TOAST("feedback.started.toast", "<value><quest>"),
    FEEDBACK_STARTED_CHAT("feedback.started.chat", "<tag:'QUESTS'> <body>You started <value><quest><body>."),
    FEEDBACK_PROGRESSED_TITLE("feedback.progressed.title", "<value><quest>"),
    FEEDBACK_PROGRESSED_SUBTITLE("feedback.progressed.subtitle", "<subtext><done> of <needed>"),
    FEEDBACK_PROGRESSED_ACTION_BAR(
            "feedback.progressed.action-bar", "<subtext><quest> <dim>: <value><done><dim>/<value><needed>"),
    FEEDBACK_PROGRESSED_BOSS_BAR("feedback.progressed.boss-bar", "<subtext><quest> <dim>(<value><percent><dim>%)"),
    FEEDBACK_PROGRESSED_TOAST("feedback.progressed.toast", "<value><quest>"),
    FEEDBACK_PROGRESSED_CHAT(
            "feedback.progressed.chat",
            "<tag:'QUESTS'> <body><value><quest><body> is at <value><done><body> of <value><needed><body>."),
    FEEDBACK_COMPLETED_TITLE("feedback.completed.title", "<value><quest>"),
    FEEDBACK_COMPLETED_SUBTITLE("feedback.completed.subtitle", "<good>Finished"),
    FEEDBACK_COMPLETED_ACTION_BAR("feedback.completed.action-bar", "<good>Finished <value><quest>"),
    FEEDBACK_COMPLETED_BOSS_BAR("feedback.completed.boss-bar", "<good><quest>"),
    FEEDBACK_COMPLETED_TOAST("feedback.completed.toast", "<value><quest>"),
    FEEDBACK_COMPLETED_CHAT("feedback.completed.chat", "<tag:'QUESTS'> <body>You finished <value><quest><body>."),
    FEEDBACK_PAID_TITLE("feedback.paid.title", "<value><quest>"),
    FEEDBACK_PAID_SUBTITLE("feedback.paid.subtitle", "<good>Reward paid"),
    FEEDBACK_PAID_ACTION_BAR("feedback.paid.action-bar", "<good>Reward paid for <value><quest>"),
    FEEDBACK_PAID_BOSS_BAR("feedback.paid.boss-bar", "<good><quest>"),
    FEEDBACK_PAID_TOAST("feedback.paid.toast", "<value><quest>"),
    FEEDBACK_PAID_CHAT("feedback.paid.chat", "<tag:'QUESTS'> <body>Your reward for <value><quest><body> is paid."),

    LANGUAGE_CURRENT("language.current", "<tag:'QUESTS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'QUESTS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'QUESTS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'QUESTS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'QUESTS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'QUESTS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'QUESTS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'QUESTS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'QUESTS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'QUESTS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'QUESTS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so quests and pass levels are not saved"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read");
    private static final Map<String, Keys> FEEDBACK = feedbackKeys();

    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    public static Keys feedback(Feedback.Moment moment, Channel channel) {
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(channel, "channel");
        Keys found = FEEDBACK.get(moment.key() + "." + channel.key());
        if (found == null) {
            throw new IllegalArgumentException("the " + channel.key() + " channel carries no words");
        }
        return found;
    }

    private static Map<String, Keys> feedbackKeys() {
        String prefix = "feedback.";
        Map<String, Keys> found = new LinkedHashMap<>();
        for (Keys key : values()) {
            if (key.path.startsWith(prefix)) {
                found.put(key.path.substring(prefix.length()), key);
            }
        }
        return Map.copyOf(found);
    }

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
