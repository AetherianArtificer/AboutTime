package com.aetherianartificer.abouttime.commands;

import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.switchboard.AboutTimeStage;
import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.CalendarProfileChoices;
import com.aetherianartificer.abouttime.calendar.WeekdayDef;
import com.aetherianartificer.abouttime.calendar.WorldCalendarSavedData;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.List;

public final class CalendarCommands {
    private static final SuggestionProvider<CommandSourceStack> PROFILE_SUGGESTIONS = (ctx, builder) -> {
        for (String id : CalendarProfileChoices.listAll()) builder.suggest("\"" + id + "\"");
        return builder.buildFuture();
    };

    private CalendarCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext ctx) {
        dispatcher.register(buildRoot("abouttime"));
        dispatcher.register(buildRoot("calendar"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRoot(String literal) {
        return Commands.literal(literal)
                .then(Commands.literal("switchboard").executes(c -> openSwitchboard(c.getSource())))
                .then(Commands.literal("get").executes(c -> get(c.getSource())))
                .then(Commands.literal("events")
                        .executes(c -> listEvents(c.getSource(), false))
                        .then(Commands.literal("today").executes(c -> listEvents(c.getSource(), false)))
                        .then(Commands.literal("month").executes(c -> listEvents(c.getSource(), true))))
                .then(Commands.literal("set-year").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("year", IntegerArgumentType.integer())
                                .executes(c -> setYear(c.getSource(), IntegerArgumentType.getInteger(c, "year")))))
                .then(Commands.literal("set-profile").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", StringArgumentType.greedyString()).suggests(PROFILE_SUGGESTIONS)
                                .executes(c -> setProfile(c.getSource(), StringArgumentType.getString(c, "id")))))
                .then(Commands.literal("set-day").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("worldDay", IntegerArgumentType.integer())
                                .executes(c -> setDay(c.getSource(), IntegerArgumentType.getInteger(c, "worldDay")))))
                .then(Commands.literal("set-date").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("year", IntegerArgumentType.integer())
                                .then(Commands.argument("month", IntegerArgumentType.integer(1))
                                        .then(Commands.argument("day", IntegerArgumentType.integer(1))
                                                .executes(c -> setDate(c.getSource(),
                                                        IntegerArgumentType.getInteger(c, "year"),
                                                        IntegerArgumentType.getInteger(c, "month"),
                                                        IntegerArgumentType.getInteger(c, "day")))))))
                .then(Commands.literal("match-today").requires(s -> s.hasPermission(2))
                        .executes(c -> matchToday(c.getSource())))
                .then(Commands.literal("time-mode")
                        .executes(c -> getTimeMode(c.getSource()))
                        .then(Commands.literal("normal").requires(s -> s.hasPermission(2))
                                .executes(c -> setTimeMode(c.getSource(), "normal")))
                        .then(Commands.literal("real_clock").requires(s -> s.hasPermission(2))
                                .executes(c -> setTimeMode(c.getSource(), "real_clock")))
                        .then(Commands.literal("default").requires(s -> s.hasPermission(2))
                                .executes(c -> setTimeMode(c.getSource(), null))));
    }

    private static int get(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        WorldCalendarSavedData data = WorldCalendarSavedData.get(server);
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        CalendarDate today = AboutTimeCalendar.today(server);
        Component profileId = profile != null ? Component.literal(profile.id().toString())
                : Component.translatableWithFallback("abouttime.command.calendar.none_loaded", "none");
        Component season = today.season() == null ? Component.empty()
                : Component.translatableWithFallback("abouttime.command.calendar.status.season",
                        " [%s]", today.season().name().toLowerCase());
        source.sendSuccess(() -> Component.translatableWithFallback(
                "abouttime.command.calendar.status",
                "Calendar (%s): Year %s, Month %s, Day %s (doy=%s, dow=%s)%s | worldDay=%s, epoch=%s",
                profileId, today.year(), today.monthIndex(), today.dayOfMonth(), today.dayOfYear(),
                today.dayOfWeek(), season, data.worldDayCounter(), data.epochYearOffset()), false);
        return 1;
    }

    private static int listEvents(CommandSourceStack source, boolean wholeMonth) {
        MinecraftServer server = source.getServer();
        CalendarDate today = AboutTimeCalendar.today(server);
        List<CalendarMarker> markers = wholeMonth
                ? CalendarMarkers.forMonth(server, today.year(), today.monthIndex())
                : CalendarMarkers.forDay(server, today.year(), today.monthIndex(), today.dayOfMonth());
        if (markers.isEmpty()) {
            source.sendSuccess(() -> Component.translatableWithFallback(
                    wholeMonth ? "abouttime.command.calendar.events.none_month" : "abouttime.command.calendar.events.none_today",
                    wholeMonth ? "No events scheduled this month." : "No events today."), false);
            return 1;
        }
        for (CalendarMarker m : markers) {
            String prefix = wholeMonth ? ("Day " + m.dayOfMonth() + ": ") : "";
            source.sendSuccess(() -> Component.literal(prefix)
                    .append(m.titleComponent().copy().withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(" [" + m.category() + "]").withStyle(ChatFormatting.GRAY)), false);
        }
        return markers.size();
    }

    private static int setYear(CommandSourceStack source, int displayYear) {
        AboutTimeCalendar.rebaseToDisplayYear(source.getServer(), displayYear);
        AboutTimeAdvancements.onCalendarCommandModified(source);
        CalendarDate today = AboutTimeCalendar.today(source.getServer());
        source.sendSuccess(() -> Component.translatableWithFallback(
                "abouttime.command.calendar.set_year", "Calendar year set to %s.", today.year()), true);
        return 1;
    }

    private static int setProfile(CommandSourceStack source, String rawId) {
        String idString = rawId == null ? "" : rawId.trim();
        if (idString.length() >= 2 && idString.startsWith("\"") && idString.endsWith("\"")) {
            idString = idString.substring(1, idString.length() - 1).trim();
        }
        MinecraftServer server = source.getServer();
        if (idString.equalsIgnoreCase("auto")) {
            AboutTimeCalendar.setProfileOverride(server, null);
            AboutTimeAdvancements.onCalendarCommandModified(source);
            CalendarProfile p = AboutTimeCalendar.activeProfile(server);
            Component resolved = p != null ? Component.literal(p.id().toString())
                    : Component.translatableWithFallback("abouttime.command.calendar.none_loaded", "none");
            source.sendSuccess(() -> Component.translatableWithFallback(
                    "abouttime.command.calendar.profile.cleared", "Calendar profile reset to auto (%s).", resolved), true);
            return 1;
        }
        ResourceLocation id = DataPackLang.parseId(idString);
        if (id == null) {
            source.sendFailure(Component.translatableWithFallback(
                    "abouttime.command.calendar.profile.invalid", "Invalid profile id: %s", idString));
            return 0;
        }
        if (AboutTimeCalendar.resolveProfileById(id) == null) {
            source.sendFailure(Component.translatableWithFallback(
                    "abouttime.command.calendar.profile.unknown",
                    "Unknown calendar profile: %s (available: %s)",
                    id.toString(), String.join(", ", CalendarProfileChoices.listAll())));
            return 0;
        }
        AboutTimeCalendar.setProfileOverride(server, id);
        AboutTimeAdvancements.onCalendarCommandModified(source);
        source.sendSuccess(() -> Component.translatableWithFallback(
                "abouttime.command.calendar.profile.set", "Calendar profile set to %s.", id.toString()), true);
        return 1;
    }

    private static int setDay(CommandSourceStack source, int worldDay) {
        AboutTimeCalendar.setWorldDay(source.getServer(), worldDay);
        AboutTimeAdvancements.onCalendarCommandModified(source);
        CalendarDate today = AboutTimeCalendar.today(source.getServer());
        source.sendSuccess(() -> Component.translatableWithFallback(
                "abouttime.command.calendar.set_day", "World day set to %s (%s).",
                worldDay, shortDate(today)), true);
        return 1;
    }

    private static int setDate(CommandSourceStack source, int year, int month, int day) {
        CalendarDate result = AboutTimeCalendar.setToDate(source.getServer(), year, month, day);
        if (result == null) {
            source.sendFailure(Component.translatableWithFallback(
                    "abouttime.command.calendar.set_date.invalid", "Invalid date: %s", year + "-" + month + "-" + day));
            return 0;
        }
        AboutTimeAdvancements.onCalendarCommandModified(source);
        source.sendSuccess(() -> Component.translatableWithFallback(
                "abouttime.command.calendar.set_date", "Calendar date set to %s%s.",
                shortDate(result), weekdaySuffix(source.getServer(), result)), true);
        return 1;
    }

    private static int matchToday(CommandSourceStack source) {
        CalendarDate result = AboutTimeCalendar.matchToday(source.getServer());
        AboutTimeAdvancements.onCalendarCommandModified(source);
        source.sendSuccess(() -> Component.translatableWithFallback(
                "abouttime.command.calendar.match_today", "Calendar matched to real-world date: %s%s.",
                shortDate(result), weekdaySuffix(source.getServer(), result)), true);
        return 1;
    }

    /** Opens the shared Switchboard setup wizard at About Time's step. */
    private static int openSwitchboard(CommandSourceStack source) {
        if (source.getPlayer() == null
                || !com.aetherianartificer.switchboard.api.v1.Switchboard.openFor(source.getPlayer().getUUID(), AboutTimeStage.ID)) {
            source.sendFailure(Component.translatableWithFallback("abouttime.command.switchboard.denied",
                    "Only a player who may configure this world can open its setup."));
            return 0;
        }
        return 1;
    }

    private static int getTimeMode(CommandSourceStack source) {
        String override = WorldCalendarSavedData.get(source.getServer()).timeModeOverride();
        String configMode = AboutTimeSettings.calendarTimeMode();
        source.sendSuccess(() -> override != null
                ? Component.translatableWithFallback("abouttime.command.calendar.time_mode.override",
                        "Time mode: %s (world override; config default: %s)", override, configMode)
                : Component.translatableWithFallback("abouttime.command.calendar.time_mode.config",
                        "Time mode: %s (from config)", configMode), false);
        return 1;
    }

    private static int setTimeMode(CommandSourceStack source, String mode) {
        AboutTimeCalendar.setTimeModeOverride(source.getServer(), mode);
        AboutTimeAdvancements.onCalendarCommandModified(source);
        source.sendSuccess(() -> mode == null
                ? Component.translatableWithFallback("abouttime.command.calendar.time_mode.cleared",
                        "Cleared time mode override (using config: %s).", AboutTimeSettings.calendarTimeMode())
                : Component.translatableWithFallback("abouttime.command.calendar.time_mode.set",
                        "Time mode set to %s.", mode), true);
        return 1;
    }

    private static Component weekdaySuffix(MinecraftServer server, CalendarDate date) {
        CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
        if (profile == null || profile.weekdays() == null) return Component.empty();
        List<WeekdayDef> weekdays = profile.weekdays();
        int idx = date.dayOfWeek();
        if (idx < 0 || idx >= weekdays.size()) return Component.empty();
        return Component.translatableWithFallback("abouttime.command.calendar.weekday_suffix",
                " (%s)", weekdays.get(idx).longName());
    }

    private static String shortDate(CalendarDate d) {
        return d.year() + "-" + d.monthIndex() + "-" + d.dayOfMonth();
    }
}
