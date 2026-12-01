package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record LeapRule(Predicate when, Action action) {

    public LeapRule {
        if (when == null) throw new IllegalArgumentException("LeapRule.when must not be null");
        if (action == null) throw new IllegalArgumentException("LeapRule.action must not be null");
    }

    public interface Predicate {
        boolean test(int year);
    }

    public record Equals(int mod, int equalsValue) implements Predicate {
        public Equals {
            if (mod <= 0) throw new IllegalArgumentException("year_mod must be > 0");
        }
        @Override
        public boolean test(int year) {
            return Math.floorMod(year, mod) == Math.floorMod(equalsValue, mod);
        }
    }

    public record In(int mod, int[] residues) implements Predicate {
        public In {
            if (mod <= 0) throw new IllegalArgumentException("year_mod must be > 0");
            if (residues == null || residues.length == 0)
                throw new IllegalArgumentException("In.residues must not be empty");
            residues = residues.clone();
        }
        @Override
        public boolean test(int year) {
            int r = Math.floorMod(year, mod);
            for (int v : residues) if (Math.floorMod(v, mod) == r) return true;
            return false;
        }
    }

    public record AllOf(List<Predicate> parts) implements Predicate {
        public AllOf {
            if (parts == null || parts.isEmpty())
                throw new IllegalArgumentException("AllOf.parts must not be empty");
            parts = List.copyOf(parts);
        }
        @Override
        public boolean test(int year) {
            for (Predicate p : parts) if (!p.test(year)) return false;
            return true;
        }
    }

    public record AnyOf(List<Predicate> parts) implements Predicate {
        public AnyOf {
            if (parts == null || parts.isEmpty())
                throw new IllegalArgumentException("AnyOf.parts must not be empty");
            parts = List.copyOf(parts);
        }
        @Override
        public boolean test(int year) {
            for (Predicate p : parts) if (p.test(year)) return true;
            return false;
        }
    }

    public interface Action {}

    public record AdjustDays(int monthIndex, int delta) implements Action {
        public AdjustDays {
            if (monthIndex < 1) throw new IllegalArgumentException("monthIndex must be >= 1");
            if (delta == 0) throw new IllegalArgumentException("delta must not be 0");
        }
    }

    public record InsertMonth(@Nullable Integer afterMonthIndex, MonthDef month) implements Action {
        public InsertMonth {
            if (month == null) throw new IllegalArgumentException("InsertMonth.month must not be null");
            if (afterMonthIndex != null && afterMonthIndex < 0)
                throw new IllegalArgumentException("afterMonthIndex must be >= 0 (0 = before first)");
        }
    }

    public record RenameMonth(int monthIndex, Component newName) implements Action {
        public RenameMonth {
            if (monthIndex < 1) throw new IllegalArgumentException("monthIndex must be >= 1");
            if (newName == null) throw new IllegalArgumentException("RenameMonth.newName must not be null");
        }
    }
}
