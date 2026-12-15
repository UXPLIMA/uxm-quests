package com.uxplima.quests.adapter.outbound;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.quests.application.message.Keys;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestId;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.TaskSpec;
import com.uxplima.quests.domain.TaskState;
import com.uxplima.quests.domain.Wording;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class Words {

    private static final Pattern UNDERSCORE = Pattern.compile("_");

    private static final String TASK = "task.";

    private static final String ANY_TASK = "task-any.";

    private final Messages messages;

    public Words(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public String coloured(Player viewer, String line) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        if (!line.startsWith("@")) {
            return line;
        }
        String path = line.substring(1);
        return MiniMessage.miniMessage().serialize(messages.render(viewer, MessageKey.of(path, path)));
    }

    public String of(Player viewer, String line) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        if (!line.startsWith("@")) {
            return line;
        }
        String path = line.substring(1);
        return plain(viewer, MessageKey.of(path, path));
    }

    public String nameOf(Player viewer, GroupSpec group) {
        Objects.requireNonNull(group, "group");
        return of(viewer, group.words().name());
    }

    public String descriptionOf(Player viewer, GroupSpec group) {
        Objects.requireNonNull(group, "group");
        Wording written = group.words();
        return written.hasDescription() ? of(viewer, written.description()) : plain(viewer, Keys.MENU_GROUP_ABOUT);
    }

    public String nameOf(Player viewer, GroupSpec group, QuestId quest) {
        return of(viewer, words(group, quest).name());
    }

    public String descriptionOf(Player viewer, GroupSpec group, QuestId quest) {
        Wording written = words(group, quest);
        return written.hasDescription() ? of(viewer, written.description()) : plain(viewer, Keys.MENU_QUEST_ABOUT);
    }

    public String vanilla(Player viewer, String kind, String name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(name, "name");
        String path = "vanilla." + kind + "." + name.trim().toUpperCase(Locale.ROOT);
        String read = of(viewer, "@" + path);
        return read.equals(path) ? spelledOut(name) : read;
    }

    public String objectiveLine(Player viewer, TaskSpec task, TaskState state) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(state, "state");
        if (task.describes()) {
            return of(viewer, task.description());
        }
        String target = targetOf(viewer, task, state);
        String path = target.isEmpty() ? untargeted(viewer, task.type()) : TASK + task.type();
        return PlainTextComponentSerializer.plainText()
                .serialize(messages.render(
                        viewer,
                        MessageKey.of(path, path),
                        Text.placeholder(
                                "amount", String.valueOf(state.progress().required())),
                        Text.placeholder("target", target)));
    }

    private String untargeted(Player viewer, String type) {
        String path = ANY_TASK + type;
        return messages.catalog()
                        .find(MessageKey.of(path, path), messages.localeOf(viewer))
                        .isPresent()
                ? path
                : TASK + type;
    }

    private String targetOf(Player viewer, TaskSpec task, TaskState state) {
        for (String option : List.of("block", "item", "mob")) {
            String drawn = state.targets().get(option);
            if (drawn != null) {
                return vanilla(viewer, option.equals("mob") ? "mob" : "material", drawn);
            }
            List<String> written = task.option(option);
            if (!written.isEmpty()) {
                return vanilla(viewer, option.equals("mob") ? "mob" : "material", written.get(0));
            }
        }
        return "";
    }

    private static String spelledOut(String name) {
        StringBuilder written = new StringBuilder(name.length());
        UNDERSCORE
                .splitAsStream(name.trim().toLowerCase(Locale.ROOT))
                .filter(word -> !word.isEmpty())
                .forEach(word -> {
                    if (written.length() > 0) {
                        written.append(' ');
                    }
                    written.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                });
        return written.toString();
    }

    private static Wording words(GroupSpec group, QuestId quest) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(quest, "quest");
        return group.quest(quest).map(QuestSpec::words).orElseGet(() -> Wording.of(quest));
    }

    private String plain(Player viewer, MessageKey key) {
        return PlainTextComponentSerializer.plainText().serialize(messages.render(viewer, key));
    }

    public Locale localeOf(Player viewer) {
        return messages.localeOf(viewer);
    }
}
