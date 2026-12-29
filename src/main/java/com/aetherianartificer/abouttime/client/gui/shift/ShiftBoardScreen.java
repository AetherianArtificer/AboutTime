package com.aetherianartificer.abouttime.client.gui.shift;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.api.v1.ShiftsApi;
import com.aetherianartificer.abouttime.block.CalendarPaper;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import com.aetherianartificer.abouttime.client.gui.calendar.CalendarTheme;
import com.aetherianartificer.abouttime.shift.ShiftBoardActionC2SPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardActionC2SPayload.Action;
import com.aetherianartificer.abouttime.shift.ShiftBoardPayload;
import com.aetherianartificer.abouttime.shift.ShiftBoardPayload.Lock;
import com.aetherianartificer.abouttime.shift.Shifts;
import com.aetherianartificer.abouttime.time.DayPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import org.jetbrains.annotations.Nullable;
//? if neoforge {
import net.neoforged.neoforge.network.PacketDistributor;
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ShiftBoardScreen extends Screen {
    private static final int PAD = 10, NAME_W = 104, CELL = 9, STRIP_W = CELL * Shifts.HOURS, PRESET_W = 74, GAP = 6;
    private static final int TITLE_H = 26, RULER_H = 13, ROW_H = 22, ROWS = 7, FOOT_H = 26;
    private static final int INNER_W = NAME_W + STRIP_W + PRESET_W + GAP * 2;
    private static final int PAPER_W = INNER_W + PAD * 2, PAPER_H = TITLE_H + RULER_H + ROW_H * ROWS + FOOT_H + PAD;
    private static final int BUTTON_H = 16;

    private static final int[] COLORS = { 0xFFF6E9C6, 0xFF3F7C9C, 0xFFD9912F, 0xFF453B63 };
    private static final String[] ACTIVITIES = { "idle", "work", "meet", "rest" };
    private static final int[] BRUSHES = { ShiftsApi.WORK, ShiftsApi.MEET, ShiftsApi.REST, ShiftsApi.IDLE };
    private static final UUID NOBODY = new UUID(0, 0);

    private record Hit(int x, int y, int w, int h, Runnable left, @Nullable Runnable right) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private final List<Component> tooltip = new ArrayList<>();
    private ShiftBoardPayload board;
    private int brush = ShiftsApi.WORK;
    private int scroll;
    private boolean sharing;
    @Nullable private UUID painting;
    private int lastHour;
    private float uiScale = 1;
    private int left, top;

    private ShiftBoardScreen(ShiftBoardPayload board) {
        super(Component.translatable("gui.abouttime.shifts.title"));
        this.board = board;
    }

    public static void receive(ShiftBoardPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ShiftBoardScreen screen && screen.board.pos().equals(payload.pos())) screen.update(payload);
        else if (payload.open()) mc.setScreen(new ShiftBoardScreen(payload));
    }

    private void update(ShiftBoardPayload next) {
        ShiftBoardPayload.Row held = painting == null ? null : row(painting);
        board = next;
        ShiftBoardPayload.Row fresh = painting == null ? null : row(painting);
        if (held != null && fresh != null) System.arraycopy(held.hours(), 0, fresh.hours(), 0, Shifts.HOURS);
        sharing &= next.mayShare();
        scrollBy(0);
    }

    @Nullable
    private ShiftBoardPayload.Row row(UUID id) {
        for (ShiftBoardPayload.Row row : board.rows()) {
            if (row.id().equals(id)) return row;
        }
        return null;
    }

    @Override
    protected void init() {
        int w = PAPER_W + CalendarTheme.WOOD_FRAME * 2, h = PAPER_H + CalendarTheme.WOOD_FRAME * 2;
        uiScale = Math.min(1F, Math.min((width - 4F) / w, (height - 4F) / h));
        left = Math.round((width / uiScale - PAPER_W) / 2);
        top = Math.round((height / uiScale - PAPER_H) / 2);
        CalendarTheme.setActiveStyle(CalendarStyle.DEFAULT);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        //? if <1.21 {
        /*renderBackground(g);
        *///?}
        super.render(g, mouseX, mouseY, partialTick);
        hits.clear();
        tooltip.clear();
        int mx = (int) (mouseX / uiScale), my = (int) (mouseY / uiScale);

        g.pose().pushPose();
        g.pose().scale(uiScale, uiScale, 1F);
        int frame = CalendarTheme.WOOD_FRAME;
        CalendarTheme.drawPlankBox(g, uiScale, left - frame, top - frame, PAPER_W + frame * 2, PAPER_H + frame * 2);
        CalendarTheme.drawPaperSurface(g, uiScale, left, top, PAPER_W, PAPER_H);
        renderTitle(g, mx, my);
        if (sharing) renderPeople(g, mx, my);
        else renderShifts(g, mx, my);
        g.pose().popPose();

        if (!tooltip.isEmpty()) g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
    }

    private void renderTitle(GuiGraphics g, int mx, int my) {
        CalendarPaper paper = CalendarTheme.paper();
        int x = left + PAD, y = top + 9, end = left + PAPER_W - PAD;
        g.drawString(font, title, x, y + 1, paper.guiTextHeader, false);
        if (board.maySign()) {
            end = button(g, end, y - 4, Component.translatable("gui.abouttime.shifts.sign"), mx, my, false, () -> send(Action.SIGN, NOBODY));
            if (over(mx, my, end, y - 4, left + PAPER_W - PAD - end, BUTTON_H)) tooltip.add(Component.translatable("gui.abouttime.shifts.sign.tooltip"));
        }
        if (board.mayShare()) {
            Component label = Component.translatable(sharing ? "gui.abouttime.shifts.share.done" : "gui.abouttime.shifts.share");
            end = button(g, end, y - 4, label, mx, my, sharing, () -> {
                sharing = !sharing;
                scroll = 0;
            });
        }
        Component keeper = board.keeper().isEmpty() ? Component.translatable("gui.abouttime.shifts.nobody")
                : Component.translatable("gui.abouttime.shifts.keeper", board.keeper());
        String text = cut(keeper, end - x - font.width(title) - 16);
        g.drawString(font, text, end - 4 - font.width(text), y + 1, paper.guiTextDayDim, false);
    }

    private int button(GuiGraphics g, int end, int y, Component label, int mx, int my, boolean active, Runnable action) {
        int w = font.width(label) + 12;
        CalendarTheme.drawParchmentButton(g, font, end - w, y, w, BUTTON_H, label.getString(), mx, my, active);
        hits.add(new Hit(end - w, y, w, BUTTON_H, action, null));
        return end - w - 4;
    }

    private void renderShifts(GuiGraphics g, int mx, int my) {
        CalendarPaper paper = CalendarTheme.paper();
        int strip = stripX(), y = top + TITLE_H;
        for (int hour = 0; hour < Shifts.HOURS; hour += 3) {
            CalendarTheme.drawCentered(g, font, clock(hour, true), strip + hour * CELL, y + 2, paper.guiTextWeekday);
        }
        y += RULER_H;
        if (board.rows().isEmpty()) {
            CalendarTheme.drawCentered(g, font, Component.translatable("gui.abouttime.shifts.empty"),
                    left + PAPER_W / 2, y + ROW_H * ROWS / 2 - 4, paper.guiTextDayDim);
        }
        for (int i = scroll; i < Math.min(board.rows().size(), scroll + ROWS); i++) {
            renderRow(g, board.rows().get(i), y + (i - scroll) * ROW_H, mx, my);
        }
        renderNow(g, y);
        renderScrollbar(g, y, board.rows().size());

        int footY = top + PAPER_H - FOOT_H + 2;
        if (!board.mayChange()) {
            Component why = board.maySign() ? Component.translatable("gui.abouttime.shifts.read_only.unkept")
                    : Component.translatable("gui.abouttime.shifts.read_only", board.keeper());
            CalendarTheme.drawCentered(g, font, cut(why, INNER_W), left + PAPER_W / 2, footY + 4, paper.guiTextDayDim);
            return;
        }
        int x = left + PAD;
        for (int activity : BRUSHES) {
            Component label = activity(activity);
            int w = font.width(label) + 25;
            boolean active = brush == activity;
            CalendarTheme.drawParchmentButton(g, font, x, footY, w, BUTTON_H, "", mx, my, active);
            g.fill(x + 5, footY + 4, x + 13, footY + 12, COLORS[activity]);
            CalendarTheme.drawRectBorder(g, x + 4, footY + 3, 10, 10, paper.guiCellBorder);
            g.drawString(font, label, x + 18, footY + 4, active ? paper.guiTextToday : paper.guiTextNav, false);
            hits.add(new Hit(x, footY, w, BUTTON_H, () -> brush = activity, null));
            x += w + 4;
        }
        String hint = cut(Component.translatable("gui.abouttime.shifts.hint"), left + PAPER_W - PAD - x - 4);
        g.drawString(font, hint, left + PAPER_W - PAD - font.width(hint), footY + 4, paper.guiTextDayDim, false);
    }

    private void renderRow(GuiGraphics g, ShiftBoardPayload.Row row, int y, int mx, int my) {
        CalendarPaper paper = CalendarTheme.paper();
        int x = left + PAD, strip = stripX(), h = ROW_H - 4;
        boolean open = board.mayChange() && row.lock() == Lock.NONE;

        Entity entity = minecraft == null || minecraft.level == null ? null : minecraft.level.getEntity(row.entity());
        Component name = entity == null ? Component.literal(row.name()) : entity.getDisplayName();
        Component job = job(entity);
        boolean overName = over(mx, my, x, y, NAME_W, h);
        if (overName) g.fill(x - 2, y, x + NAME_W, y + h, paper.guiCellHover);
        boolean two = job != null && !job.getString().equals(name.getString());
        g.drawString(font, cut(name, NAME_W - 4), x, y + (two ? 0 : 5), paper.guiTextDay, false);
        if (two) g.drawString(font, cut(job, NAME_W - 4), x, y + 9, paper.guiTextDayDim, false);
        hits.add(new Hit(x, y, NAME_W, h, () -> send(Action.FIND, row.id()), null));
        if (overName) tooltip.add(Component.translatable("gui.abouttime.shifts.find", name));

        for (int hour = 0; hour < Shifts.HOURS; hour++) {
            int cx = strip + hour * CELL;
            g.fill(cx, y + 1, cx + CELL, y + h - 1, COLORS[row.hours()[hour]]);
            if (hour > 0) g.fill(cx, y + 1, cx + 1, y + h - 1, 0x30000000);
        }
        if (!open) g.fill(strip, y + 1, strip + STRIP_W, y + h - 1, (paper.guiBg & 0xFFFFFF) | 0x80000000);
        CalendarTheme.drawRectBorder(g, strip - 1, y, STRIP_W + 2, h, paper.guiNavBorder);
        if (over(mx, my, strip, y, STRIP_W, h)) {
            int hour = (mx - strip) / CELL;
            if (open) CalendarTheme.drawRectBorder(g, strip + hour * CELL, y, CELL + 1, h, paper.guiTextHeader);
            tooltip.add(Component.translatable("gui.abouttime.shifts.hour", clock(hour, false), clock(hour + 1, false), activity(row.hours()[hour])));
            why(row);
        }

        int px = strip + STRIP_W + GAP;
        Shifts.Preset preset = Shifts.Preset.of(row.hours());
        Component label = Component.translatable(row.lock() == Lock.WEEKLY ? "gui.abouttime.shifts.preset.weekly"
                : preset == null ? "gui.abouttime.shifts.preset.own" : preset.key());
        if (open) {
            CalendarTheme.drawParchmentButton(g, font, px, y + 1, PRESET_W, h - 2, cut(label, PRESET_W - 6), mx, my, false);
            hits.add(new Hit(px, y + 1, PRESET_W, h - 2, () -> preset(row, 1), () -> preset(row, -1)));
            if (over(mx, my, px, y + 1, PRESET_W, h - 2)) tooltip.add(Component.translatable("gui.abouttime.shifts.preset.tooltip"));
        } else {
            CalendarTheme.drawCentered(g, font, cut(label, PRESET_W), px + PRESET_W / 2, y + 5, paper.guiTextDayDim);
            if (over(mx, my, px, y, PRESET_W, h)) why(row);
        }
    }

    private void why(ShiftBoardPayload.Row row) {
        if (!board.mayChange()) return;
        Component reason = switch (row.lock()) {
            case NONE -> null;
            case WEEKLY -> Component.translatable("gui.abouttime.shifts.locked.weekly");
            case OTHER_BOARD -> Component.translatable("gui.abouttime.shifts.locked.other_board", row.boss());
            case REFUSED -> Component.translatable("gui.abouttime.shifts.locked.refused");
        };
        if (reason != null) tooltip.add(reason.copy().withStyle(ChatFormatting.GRAY));
    }

    private void renderNow(GuiGraphics g, int y) {
        if (minecraft == null || minecraft.level == null || board.rows().isEmpty()) return;
        int x = stripX() + (int) (Math.floorMod(minecraft.level.getDayTime(), 24000L) * STRIP_W / 24000L);
        int bottom = y + Math.min(ROWS, board.rows().size()) * ROW_H - 4;
        g.fill(x - 2, y - 3, x + 3, y - 2, 0xFFA33A24);
        g.fill(x - 1, y - 2, x + 2, y - 1, 0xFFA33A24);
        g.fill(x, y - 1, x + 1, bottom, 0xFFA33A24);
    }

    private void renderPeople(GuiGraphics g, int mx, int my) {
        CalendarPaper paper = CalendarTheme.paper();
        int x = left + PAD, y = top + TITLE_H;
        g.drawString(font, cut(Component.translatable("gui.abouttime.shifts.share.intro"), INNER_W), x, y + 2, paper.guiTextDayDim, false);
        y += RULER_H + 2;
        if (board.people().isEmpty()) {
            CalendarTheme.drawCentered(g, font, Component.translatable("gui.abouttime.shifts.share.empty"),
                    left + PAPER_W / 2, y + ROW_H * ROWS / 2 - 4, paper.guiTextDayDim);
        }
        for (int i = scroll; i < Math.min(board.people().size(), scroll + ROWS); i++) {
            ShiftBoardPayload.Person person = board.people().get(i);
            int rowY = y + (i - scroll) * ROW_H;
            g.drawString(font, person.name(), x, rowY + 5, paper.guiTextDay, false);
            button(g, left + PAPER_W - PAD, rowY + 1, Component.translatable(person.helps() ? "gui.abouttime.shifts.share.remove" : "gui.abouttime.shifts.share.add"),
                    mx, my, false, () -> send(person.helps() ? Action.REMOVE_HELPER : Action.ADD_HELPER, person.id()));
        }
        renderScrollbar(g, y, board.people().size());
    }

    private void renderScrollbar(GuiGraphics g, int y, int size) {
        if (size <= ROWS) return;
        CalendarPaper paper = CalendarTheme.paper();
        int x = left + PAPER_W - 6, track = ROWS * ROW_H - 4, thumb = Math.max(8, track * ROWS / size);
        int at = y + (track - thumb) * scroll / (size - ROWS);
        g.fill(x, y, x + 2, y + track, paper.guiCellOther);
        g.fill(x, at, x + 2, at + thumb, paper.guiNavBorder);
    }

    private void preset(ShiftBoardPayload.Row row, int step) {
        Shifts.Preset[] all = Shifts.Preset.values();
        Shifts.Preset now = Shifts.Preset.of(row.hours());
        Shifts.Preset next = now == null ? Shifts.Preset.USUAL : all[Math.floorMod(now.ordinal() + step, all.length)];
        System.arraycopy(next.hours(), 0, row.hours(), 0, Shifts.HOURS);
        save(row);
    }

    private void save(ShiftBoardPayload.Row row) {
        boolean usual = Shifts.Preset.of(row.hours()) == Shifts.Preset.USUAL;
        send(new ShiftBoardActionC2SPayload(board.pos(), usual ? Action.CLEAR : Action.SET, row.id(), row.hours().clone()));
    }

    private void send(Action action, UUID who) {
        send(new ShiftBoardActionC2SPayload(board.pos(), action, who, new int[0]));
    }

    private static void send(ShiftBoardActionC2SPayload payload) {
        //? if neoforge {
        PacketDistributor.sendToServer(payload);
        //?} else if forge {
        /*com.aetherianartificer.abouttime.AboutTimeNetwork.sendToServer(payload);
        *///?}
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX / uiScale, my = mouseY / uiScale;
        for (Hit hit : List.copyOf(hits)) {
            if (!hit.contains(mx, my)) continue;
            Runnable action = button == 0 ? hit.left() : button == 1 ? hit.right() : null;
            if (action == null) continue;
            action.run();
            return true;
        }
        if (button == 0 && !sharing && board.mayChange() && mx >= stripX() && mx < stripX() + STRIP_W) {
            int index = (int) Math.floor((my - rowsY()) / ROW_H);
            if (index >= 0 && index < ROWS && index + scroll < board.rows().size()) {
                ShiftBoardPayload.Row row = board.rows().get(index + scroll);
                if (row.lock() == Lock.NONE) {
                    painting = row.id();
                    lastHour = hourAt(mx);
                    paint(mx);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (painting == null) return super.mouseDragged(mouseX, mouseY, button, dx, dy);
        paint(mouseX / uiScale);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (painting == null || button != 0) return super.mouseReleased(mouseX, mouseY, button);
        finishPainting();
        return true;
    }

    @Override
    public void removed() {
        finishPainting();
        super.removed();
    }

    private void finishPainting() {
        ShiftBoardPayload.Row row = painting == null ? null : row(painting);
        painting = null;
        if (row != null) save(row);
    }

    private void paint(double mx) {
        ShiftBoardPayload.Row row = row(painting);
        if (row == null) return;
        int hour = hourAt(mx);
        for (int i = Math.min(hour, lastHour); i <= Math.max(hour, lastHour); i++) row.hours()[i] = brush;
        lastHour = hour;
    }

    //? if >=1.21 {
    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double delta) {
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mx, double my, double delta) {
    *///?}
        scrollBy(delta > 0 ? -1 : 1);
        return true;
    }

    private void scrollBy(int rows) {
        int size = sharing ? board.people().size() : board.rows().size();
        scroll = Math.max(0, Math.min(scroll + rows, size - ROWS));
    }

    private int stripX() {
        return left + PAD + NAME_W + GAP;
    }

    private int rowsY() {
        return top + TITLE_H + RULER_H;
    }

    private int hourAt(double mx) {
        return Math.max(0, Math.min(Shifts.HOURS - 1, (int) ((mx - stripX()) / CELL)));
    }

    private static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static Component activity(int id) {
        return Component.translatable("gui.abouttime.shifts.activity." + ACTIVITIES[id]);
    }

    private static String clock(int hour, boolean brief) {
        String time = DayPhase.formatClock((long) hour * Shifts.TICKS_PER_HOUR, AboutTimeConfig.isHud24HourClock());
        return brief ? time.replace(":00", "").replace(" ", "") : time;
    }

    @Nullable
    private static Component job(@Nullable Entity entity) {
        if (!(entity instanceof Villager villager)) return null;
        VillagerProfession profession = villager.getVillagerData().getProfession();
        ResourceLocation id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession);
        String path = "minecraft".equals(id.getNamespace()) ? id.getPath() : id.getNamespace() + "." + id.getPath();
        return Component.translatable("entity.minecraft.villager." + path);
    }

    private String cut(FormattedText text, int width) {
        if (font.width(text) <= width) return text.getString();
        return font.plainSubstrByWidth(text.getString(), Math.max(0, width - font.width("…"))) + "…";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
