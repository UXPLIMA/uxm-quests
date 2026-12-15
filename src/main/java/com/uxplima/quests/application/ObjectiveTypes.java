package com.uxplima.quests.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.quests.domain.QuestSpec;
import com.uxplima.quests.domain.TaskSpec;

public final class ObjectiveTypes {

    private final Set<String> names;

    private ObjectiveTypes(Set<String> names) {
        this.names = names;
    }

    public static ObjectiveTypes of(Iterable<String> names) {
        Objects.requireNonNull(names, "names");
        Set<String> known = new LinkedHashSet<>();
        for (String name : names) {
            known.add(name.trim().toLowerCase(Locale.ROOT));
        }
        return new ObjectiveTypes(Set.copyOf(known));
    }

    public boolean knows(String type) {
        return names.contains(Objects.requireNonNull(type, "type").toLowerCase(Locale.ROOT));
    }

    public List<String> names() {
        return names.stream().sorted().toList();
    }

    public List<String> problemsIn(GroupSpec group) {
        Objects.requireNonNull(group, "group");
        List<String> problems = new ArrayList<>();
        for (QuestSpec quest : group.quests()) {
            for (TaskSpec task : quest.tasks()) {
                if (!knows(task.type())) {
                    problems.add("The task " + task.id() + " of the quest " + quest.id() + " in the group " + group.id()
                            + " has the type " + task.type() + ", which nothing on this server feeds.");
                }
            }
        }
        return problems;
    }
}
