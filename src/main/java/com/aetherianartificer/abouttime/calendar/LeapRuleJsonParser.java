package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.data.DataPackLang;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class LeapRuleJsonParser {
    private LeapRuleJsonParser() {}

    static List<LeapRule> parseList(JsonArray arr, String file, int baseMonthCount, Map<String, String> langIndex) {
        List<LeapRule> out = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            String ctx = file + ".leap_rules[" + i + "]";
            JsonObject lo = GsonHelper.convertToJsonObject(arr.get(i), ctx);
            LeapRule.Predicate pred = parsePredicate(GsonHelper.getAsJsonObject(lo, "when"), ctx + ".when");
            LeapRule.Action act = parseAction(lo, ctx, baseMonthCount, langIndex);
            out.add(new LeapRule(pred, act));
        }
        return out;
    }

    private static LeapRule.Predicate parsePredicate(JsonObject obj, String ctx) {
        if (obj.has("all_of")) {
            return new LeapRule.AllOf(parsePredicateList(GsonHelper.getAsJsonArray(obj, "all_of"), ctx + ".all_of"));
        }
        if (obj.has("any_of")) {
            return new LeapRule.AnyOf(parsePredicateList(GsonHelper.getAsJsonArray(obj, "any_of"), ctx + ".any_of"));
        }
        if (obj.has("year_mod")) {
            int mod = GsonHelper.getAsInt(obj, "year_mod");
            if (obj.has("in")) {
                JsonArray arr = GsonHelper.getAsJsonArray(obj, "in");
                int[] residues = new int[arr.size()];
                for (int i = 0; i < arr.size(); i++) residues[i] = arr.get(i).getAsInt();
                return new LeapRule.In(mod, residues);
            }
            if (obj.has("equals")) {
                return new LeapRule.Equals(mod, GsonHelper.getAsInt(obj, "equals"));
            }
            throw new IllegalArgumentException(ctx + ": year_mod requires 'equals' or 'in'");
        }
        throw new IllegalArgumentException(ctx + ": predicate must have 'year_mod', 'all_of', or 'any_of'");
    }

    private static List<LeapRule.Predicate> parsePredicateList(JsonArray arr, String ctx) {
        List<LeapRule.Predicate> parts = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            parts.add(parsePredicate(GsonHelper.convertToJsonObject(arr.get(i), ctx + "[" + i + "]"), ctx + "[" + i + "]"));
        }
        return parts;
    }

    private static LeapRule.Action parseAction(JsonObject lo, String ctx, int baseMonths, Map<String, String> langIndex) {
        if (lo.has("add_day_to_month")) {
            int idx = checkMonth(GsonHelper.getAsInt(lo, "add_day_to_month"), baseMonths, ctx, "add_day_to_month");
            return new LeapRule.AdjustDays(idx, +1);
        }
        if (lo.has("subtract_day_from_month")) {
            int idx = checkMonth(GsonHelper.getAsInt(lo, "subtract_day_from_month"), baseMonths, ctx, "subtract_day_from_month");
            return new LeapRule.AdjustDays(idx, -1);
        }
        if (lo.has("rename_month")) {
            int idx = checkMonth(GsonHelper.getAsInt(lo, "rename_month"), baseMonths, ctx, "rename_month");
            if (!lo.has("name")) throw new IllegalArgumentException(ctx + ": rename_month requires 'name'");
            return new LeapRule.RenameMonth(idx, DataPackLang.parseComponent(lo.get("name"), ctx + ".name", langIndex));
        }
        if (lo.has("insert_month_at_end") && lo.get("insert_month_at_end").getAsBoolean()) {
            return new LeapRule.InsertMonth(null, parseInsertedMonth(lo, ctx, langIndex));
        }
        if (lo.has("insert_month_after")) {
            int afterIdx = GsonHelper.getAsInt(lo, "insert_month_after");
            if (afterIdx < 0 || afterIdx > baseMonths) {
                throw new IllegalArgumentException(ctx + ": insert_month_after out of range: " + afterIdx);
            }
            return new LeapRule.InsertMonth(afterIdx, parseInsertedMonth(lo, ctx, langIndex));
        }
        throw new IllegalArgumentException(ctx + ": missing leap action");
    }

    private static int checkMonth(int idx, int baseMonths, String ctx, String key) {
        if (idx < 1 || idx > baseMonths) {
            throw new IllegalArgumentException(ctx + ": " + key + " out of range: " + idx);
        }
        return idx;
    }

    private static MonthDef parseInsertedMonth(JsonObject lo, String ctx, Map<String, String> langIndex) {
        if (!lo.has("month")) throw new IllegalArgumentException(ctx + ": missing 'month'");
        JsonObject mo = GsonHelper.getAsJsonObject(lo, "month");
        int days = GsonHelper.getAsInt(mo, "days");
        if (days <= 0) throw new IllegalArgumentException(ctx + ".month.days must be > 0");
        Component name = DataPackLang.parseComponent(mo.get("common_name"), ctx + ".month", langIndex);
        return new MonthDef(name, days);
    }
}
