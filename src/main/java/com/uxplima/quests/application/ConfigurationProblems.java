package com.uxplima.quests.application;

import java.util.List;
import java.util.Objects;

public final class ConfigurationProblems {

    public record Report(List<String> problems, boolean groupsKept) {

        public Report {
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }

        public static Report clean() {
            return new Report(List.of(), false);
        }
    }

    private volatile Report last = Report.clean();

    public void replace(Report report) {
        this.last = Objects.requireNonNull(report, "report");
    }

    public List<String> all() {
        return last.problems();
    }

    public boolean clean() {
        return last.problems().isEmpty();
    }

    public boolean groupsKept() {
        return last.groupsKept();
    }
}
