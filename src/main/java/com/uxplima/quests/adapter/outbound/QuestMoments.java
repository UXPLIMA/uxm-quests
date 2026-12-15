package com.uxplima.quests.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.quests.application.port.QuestFeedback;
import com.uxplima.quests.domain.feedback.Feedback;
import com.uxplima.uxmlib.advancement.AdvancementFrame;
import com.uxplima.uxmlib.advancement.Toasts;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.hud.BossBarMode;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.CatalogLine;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;

public final class QuestMoments implements QuestFeedback {

    private static final Material DEFAULT_ICON = Material.BOOK;

    private static final String TOAST = "[toast]";

    private static final String QUEST_BAR = "[questbar]";

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final BossBarManager bossBars;
    private final Toasts toasts;
    private final Material toastIcon;
    private final AdvancementFrame toastFrame;
    private final Wallet wallet;
    private final Styler styler;

    public QuestMoments(
            Server server,
            Scheduler scheduler,
            Messages messages,
            BossBarManager bossBars,
            Toasts toasts,
            String toastIcon,
            String toastFrame,
            Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.wallet = BridgedWallet.ofServer(Economies.vault(), System.getLogger("uxmQuests"));
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.bossBars = Objects.requireNonNull(bossBars, "bossBars");
        this.toasts = Objects.requireNonNull(toasts, "toasts");
        this.toastIcon = material(toastIcon);
        this.toastFrame = frame(toastFrame);
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void tell(UUID player, Feedback.Moment moment, List<String> lines, About about) {
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(about, "about");
        Player online = server.getPlayer(Objects.requireNonNull(player, "player"));
        if (online == null || lines.isEmpty()) {
            return;
        }
        scheduler.entity(online, () -> run(online, lines, about));
    }

    private void run(Player online, List<String> lines, About about) {
        ActionContext context = contextFor(online, about);
        for (String line : lines) {
            try {
                fire(online, line, context, about);
            } catch (RuntimeException failed) {
                server.getLogger().warning("This line of a feedback list did nothing: " + line + " (" + failed + ")");
            }
        }
    }

    private void fire(Player online, String line, ActionContext context, About about) {
        String head = verbOf(line);
        if (TOAST.equals(head)) {
            toast(online, textOf(online, payloadOf(line), about));
            return;
        }
        if (QUEST_BAR.equals(head)) {
            questBar(online, payloadOf(line), about);
            return;
        }
        ActionList.parse(List.of(line)).run(context);
    }

    private void toast(Player online, String words) {
        toasts.builder()
                .icon(toastIcon)
                .title(Text.mini(words))
                .frame(toastFrame)
                .show(online);
    }

    private void questBar(Player online, String payload, About about) {
        int pipe = payload.indexOf('|');
        if (pipe < 0) {
            throw new IllegalArgumentException(
                    "[questbar] needs a bar and a text with a pipe between them, got: " + payload);
        }
        List<String> head = List.of(payload.substring(0, pipe).strip().split("\\s+"));
        BossBar bar = BossBar.bossBar(
                Text.mini(textOf(online, payload.substring(pipe + 1), about)),
                about.share(),
                read(BossBar.Color.class, head.size() > 1 ? head.get(1) : null, BossBar.Color.BLUE),
                read(BossBar.Overlay.class, head.size() > 2 ? head.get(2) : null, BossBar.Overlay.PROGRESS));
        bossBars.show(online, bar, BossBarMode.PERMANENT, Duration.ofSeconds(seconds(head.get(0))));
    }

    private static long seconds(String written) {
        try {
            return Math.max(1L, Long.parseLong(written.strip()));
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException("[questbar] takes its time in whole seconds, got: " + written);
        }
    }

    private static String verbOf(String line) {
        String trimmed = line.strip();
        int close = trimmed.indexOf(']');
        return close < 0 || !trimmed.startsWith("[")
                ? ""
                : trimmed.substring(0, close + 1).toLowerCase(Locale.ROOT);
    }

    private static String payloadOf(String line) {
        String trimmed = line.strip();
        return trimmed.substring(trimmed.indexOf(']') + 1).strip();
    }

    private String textOf(Player online, String part, About about) {
        String written = part.strip();
        return CatalogLine.parse(written)
                .map(named -> named.fill(words(online, named.key(), about)))
                .orElse(written);
    }

    private String words(Player online, String path, About about) {
        Component rendered = messages.render(online, MessageKey.of(path, path), placeholders(online, about));
        return MiniMessage.miniMessage().serialize(rendered);
    }

    private ActionContext contextFor(Player online, About about) {
        return ActionContext.builder(Operands.standard())
                .player(online)
                .style(line -> styler.tokens(line, messages.localeOf(online)))
                .words(path -> words(online, path, about))
                .perReader(
                        (reader, path) -> MiniMessage.miniMessage()
                                .serialize(messages.render(
                                        reader, MessageKey.of(path, path), placeholders(reader, about))),
                        (reader, line) -> styler.tokens(line, messages.localeOf(reader)))
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast((Audience) server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(online, line))
                .later(takesTheBarDown(online))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }

    private String questName(Audience reader, About about) {
        String written = about.questName();
        if (!written.startsWith("@")) {
            return written;
        }
        String path = written.substring(1);
        return PlainTextComponentSerializer.plainText().serialize(messages.render(reader, MessageKey.of(path, path)));
    }

    private TagResolver[] placeholders(Audience reader, About about) {
        return new TagResolver[] {
            Text.placeholder("quest", questName(reader, about)),
            Text.placeholder("group", about.group().value()),
            Text.placeholder("done", String.valueOf(about.done())),
            Text.placeholder("needed", String.valueOf(about.required())),
            Text.placeholder("percent", String.valueOf(about.percent()))
        };
    }

    private static Material material(String written) {
        Material found = Material.matchMaterial(written.trim().toUpperCase(Locale.ROOT));
        return found == null ? DEFAULT_ICON : found;
    }

    private static AdvancementFrame frame(String written) {
        return read(AdvancementFrame.class, written, AdvancementFrame.TASK);
    }

    private static <T extends Enum<T>> T read(Class<T> type, @Nullable String written, T shipped) {
        if (written == null || written.isBlank()) {
            return shipped;
        }
        try {
            return Enum.valueOf(type, written.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException unknown) {
            return shipped;
        }
    }
}
