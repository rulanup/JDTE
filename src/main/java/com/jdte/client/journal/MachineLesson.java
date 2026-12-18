package com.jdte.client.journal;

import com.jdte.client.screens.CreativeEnergyCellScreen;
import com.jdte.common.journal.MachineCourse;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.Locale;
import static com.jdte.client.screens.util.AutoIoConfigPanelHelper.*;
import static com.jdte.common.journal.MachineCourse.POS;
import static com.jdte.common.journal.MachineCourse.Task.*;

final class MachineLesson {
    enum Phase { SELECT, PLACE, CORNER, SAMPLE, FILL, EMPTY, OPEN, PICK, INSERT, SWITCH, MODE, BREED, LINK_CARD, ROUTE, BARREL, WIRE, CHECK, DONE }
    final MachineCourse course;
    private final BrushLesson host;
    private final Runnable restoreSelection;
    Phase phase = Phase.SELECT;
    int age, index;
    private AbstractContainerScreen<?> menu;
    private net.minecraft.client.gui.screens.Screen console;
    private int dragX, dragY, cardSlot;
    private int originAge;
    private boolean openRequested;

    MachineLesson(BrushLesson host, MachineCourse course) {
        this.course = course;
        this.host = host;
        restoreSelection = course.usesWrench() ? com.jdte.client.WrenchAreaSelectionClient.beginLesson() : null;
    }

    void close() {
        if (restoreSelection != null) restoreSelection.run();
    }

    String stage() { return phase.name() + "/" + index; }

    int checkpoint() {
        return course.task() != SOLAR && host.mc.level.getBlockState(POS).is(course.block())
                ? com.jdte.common.network.data.WorkshopPayload.PLACED : 1;
    }

    private void next(Phase p) { phase = p; age = 0; }

    static Component goal(MachineCourse course) {
        return Component.translatable("jdte.journal.live.goal." +
                (course.card() ? "card" : course.task().name().toLowerCase(Locale.ROOT)),course.material(0).getDescription());
    }

    BlockPos target() {
        if (host.manual()) return host.mc.level.getBlockState(POS).is(course.block()) ? POS : POS.below();
        if (phase == Phase.BARREL) return course.task() == SEND ? POS.west() : POS.east(2);
        if (phase == Phase.FILL) return switch (course.task()) {
            case DRAW -> POS.west();
            case MILK, COLLECT -> POS.west(2).below();
            case SENSE, SWAP -> POS.west().below();
            default -> POS;
        };
        if (phase == Phase.OPEN && course.task() == SMELT) return POS.west();
        if (phase == Phase.OPEN && course.task() == CHARGE) return POS.west(2);
        if (phase == Phase.CORNER) return index == 0 ? MachineCourse.FIRST_CORNER
                : index == 1 ? MachineCourse.SECOND_CORNER : POS;
        if (phase == Phase.SAMPLE) return POS.north().below();
        return phase == Phase.PLACE || phase == Phase.SELECT ? POS.below() : POS;
    }

    private boolean aim(BlockPos pos) {
        var mc = host.mc;
        host.input.look(mc.player,pos,age,26);
        return age >= 42 && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(pos) && (pos.getY() == POS.getY() || hit.getDirection() == Direction.UP);
    }

    private void fail() {
        host.mc.player.displayClientMessage(Component.translatable("jdte.journal.live.timeout",course.id()+" / "+phase),false);
        host.stop();
    }

    void tick(int count) {
        var mc = host.mc;
        var player = mc.player;
        var inv = player.getInventory();
        var pointer = host.pointer;
        var task = course.task();
        age += count;
        host.keyAge++;
        if (age > (phase == Phase.CHECK ? 2400 : 600) || mc.getOverlay() != null || !mc.options.getCameraType().isFirstPerson()
                || mc.screen != null && mc.screen != menu && mc.screen != console && !(phase == Phase.WIRE && mc.screen instanceof com.jdte.client.screens.GooFilterScreen) && phase != Phase.OPEN && phase != Phase.BARREL
                || menu != null && mc.screen != menu) { fail(); return; }
        switch (phase) {
            case SELECT -> {
                if (age >= 30 && inv.getItem(1).is(course.block().asItem()) && mc.level.isLoaded(POS)) {
                    host.press(mc.options.keyHotbarSlots[1],false);
                    next(Phase.PLACE);
                }
            }
            case PLACE -> {
                if (inv.selected == 1 && player.getMainHandItem().is(course.block().asItem()) && aim(POS.below())) {
                    host.press(mc.options.keyUse,false);
                    next(switch (task) {
                        case WRENCH, PACK -> Phase.CORNER;
                        case SURVEY -> Phase.SAMPLE;
                        case STATION, POUR, DRAW, MILK, SMELT, CRYSTAL, AGE, COLLECT, SWAP, SENSE, SPRING -> Phase.FILL;
                        default -> Phase.EMPTY;
                    });
                }
            }
            case CORNER -> {
                if (!mc.level.getBlockState(POS).is(course.block())) return;
                if (inv.selected != 2) {
                    if (age >= 15) host.press(mc.options.keyHotbarSlots[2],false);
                } else if (player.getMainHandItem().is(course.material(0)) && aim(target())) {
                    host.press(mc.options.keyAttack,false);
                    next(++index == 3 ? Phase.CHECK : Phase.CORNER);
                }
            }
            case SAMPLE, FILL -> {
                if (!mc.level.getBlockState(POS).is(course.block())) return;
                if (inv.selected != 2) {
                    if (age >= 15) host.press(mc.options.keyHotbarSlots[2],false);
                } else if (aim(target())) {
                    host.press(mc.options.keyUse,false);
                    next(Phase.EMPTY);
                }
            }
            case EMPTY -> {
                if (age < 20 || !mc.level.getBlockState(POS).is(course.block())) return;
                if (task == SURVEY && !inv.getItem(2).has(JDTEDataComponents.MINERAL_SURVEY.get())) return;
                if ((task == STATION || task == POUR || task == DRAW || task == SMELT || task == CRYSTAL || task == AGE || task == SPRING) && !inv.getItem(2).is(net.minecraft.world.item.Items.BUCKET)) return;
                host.press(mc.options.keyHotbarSlots[0],false);
                next(task == SOLAR || task == AGE || task == SWAP || task == SENSE ? Phase.CHECK : Phase.OPEN);
            }
            case OPEN -> {
                if (task == NETWORK && mc.screen instanceof com.jdte.client.screens.GooControllerScreen screen) {
                    console = screen;
                    pointer.enter(screen);
                    index = 3;
                    next(Phase.WIRE);
                } else if (mc.screen instanceof AbstractContainerScreen<?> screen && screen.getMenu() == player.containerMenu
                        && player.containerMenu != player.inventoryMenu) {
                    menu = screen;
                    pointer.enter(menu);
                    next(switch (task) {
                        case LINK -> Phase.LINK_CARD;
                        case FEED -> Phase.BREED;
                        case HARVEST -> Phase.ROUTE;
                        case CELL -> Phase.SWITCH;
                        case SUPPRESS, SILENCE, FREEZE, ROD, CRUSH, EXTRACT, ORBS -> Phase.MODE;
                        case POUR, DRAW, RECEIVE, MILK, SMELT, CRYSTAL, CHARGE, COLLECT, SPRING, PUMP -> Phase.CHECK;
                        default -> Phase.PICK;
                    });
                } else if (mc.screen != null) fail();
                else if (player.getMainHandItem().isEmpty() && !openRequested && aim(target())) {
                    openRequested = true;
                    host.press(mc.options.keyUse,false);
                    if (task == STATION) next(Phase.CHECK);
                }
            }
            case PICK, INSERT -> {
                var carried = menu.getMenu().getCarried();
                boolean pick = phase == Phase.PICK;
                if (pick && !carried.isEmpty() || !pick && !carried.is(course.material(index))) return;
                // JDT uses InvWrapper for both inventory rows. Slot.container is a dummy there.
                Slot slot = menu.getMenu().slots.stream().filter(s -> s.isActive() && (pick
                        ? s.getItem() == inv.getItem(2+index) && s.getItem().is(course.material(index))
                        : task == BURN ? s instanceof com.direwolf20.justdirethings.common.containers.slots.FuelSlot
                        && !s.hasItem() && s.mayPlace(carried)
                        : s.container != inv && s instanceof SlotItemHandler itemSlot
                        && !(itemSlot.getItemHandler() instanceof InvWrapper)
                        && !(s instanceof com.jdte.common.containers.DynamicFilterSlot)
                        && course.inputSlot(index,itemSlot.getSlotIndex())
                        && (!course.card() || s instanceof com.jdte.common.upgrades.UpgradeSlot)
                        && !s.hasItem() && s.mayPlace(carried))).findFirst().orElse(null);
                if (slot == null) return;
                pointer.move(menu.getGuiLeft()+slot.x,menu.getGuiTop()+slot.y,16,16,Math.max(1,age-6),20);
                if (age < 38 || !pointer.settled()) return;
                pointer.click();
                if (pick) next(Phase.INSERT);
                else if (++index == course.inputs()) next(Phase.CHECK);
                else next(Phase.PICK);
            }
            case SWITCH -> {
                if (!(menu instanceof CreativeEnergyCellScreen screen)) { fail(); return; }
                if (index == 1 && !screen.getMenu().isInstantTransfer()) return;
                var button = screen.optionButton(index == 1);
                pointer.move(button.getX(),button.getY(),button.getWidth(),button.getHeight(),Math.max(1,age-6),20);
                if (age >= 40 && pointer.settled()) {
                    pointer.click();
                    next(++index == 2 ? Phase.CHECK : Phase.SWITCH);
                }
            }
            case LINK_CARD -> {
                // AE2 owns both link slots. Only interact with the displayed slots and wait for a real link.
                var slots = menu.getMenu().slots;
                var carried = menu.getMenu().getCarried();
                Slot slot = switch (index) {
                    case 0 -> slots.stream().filter(s -> s.getItem().is(course.material(0))).findFirst().orElse(null);
                    case 1 -> carried.is(course.material(0)) ? slots.stream()
                            .filter(s -> s.index < 3 && s.mayPlace(carried)).findFirst().orElse(null) : null;
                    case 2 -> slots.stream().filter(s -> s.getItem().is(course.material(0))
                            && com.jdte.common.integrations.ae2.AEOutputNetwork.isLinked(s.getItem())).findFirst().orElse(null);
                    default -> carried.is(course.material(0)) ? slots.get(cardSlot) : null;
                };
                if (slot == null || !slot.isActive()) return;
                pointer.move(menu.getGuiLeft()+slot.x,menu.getGuiTop()+slot.y,16,16,Math.max(1,age-6),20);
                if (age < 46 || !pointer.settled()) return;
                if (index == 0) cardSlot = slot.index;
                pointer.click();
                next(++index == 4 ? Phase.CHECK : Phase.LINK_CARD);
            }
            case MODE -> {
                if (task == CRUSH || task == EXTRACT) {
                    var rect = menu instanceof com.jdte.client.screens.BioCrusherScreen<?> crusher
                            ? crusher.modeBounds() : ((com.jdte.client.screens.LifeExtractorScreen<?>) menu).modeBounds();
                    pointer.move(rect.getX(),rect.getY(),rect.getWidth(),rect.getHeight(),Math.max(1,age-6),20);
                    if (age >= 50 && pointer.settled()) {
                        pointer.click();
                        next(Phase.CHECK);
                    }
                    return;
                }
                var button = switch (menu) {
                    case com.jdte.client.screens.EntitySuppressorScreen screen -> screen.modeButton();
                    case com.jdte.client.screens.ExtendedExperienceHolderScreen screen -> screen.collectButton();
                    case com.jdte.client.screens.RangeBlockerScreen screen -> screen.modeButton();
                    case com.jdte.client.screens.TimeFreezerScreenBase<?> screen -> screen.weatherButton();
                    case com.jdte.client.screens.ChargedLightningRodScreen screen -> screen.soundButton();
                    default -> null;
                };
                if (button == null) return;
                pointer.move(button.getX(),button.getY(),button.getWidth(),button.getHeight(),Math.max(1,age-6),20);
                if (age >= 50 && pointer.settled()) {
                    pointer.click();
                    next(task == SILENCE && ++index < 2 ? Phase.MODE : Phase.CHECK);
                }
            }
            case BREED -> {
                if (!(menu instanceof com.jdte.client.screens.LifeBreederScreen screen)) { fail(); return; }
                var button = screen.modeButton();
                pointer.move(button.getX(),button.getY(),button.getWidth(),button.getHeight(),Math.max(1,age-6),20);
                if (age >= 50 && pointer.settled()) {
                    pointer.click();
                    next(Phase.PICK);
                }
            }
            case ROUTE -> {
                if (!(menu instanceof com.jdte.client.MachineScreenAreaProvider provider)) { fail(); return; }
                var regions = provider.jdte$getAutoIoConfigExtraAreas();
                if (regions.isEmpty() || index > 0 && regions.size() < 2) return;
                var rect = regions.getFirst();
                int x = rect.getX(), y = rect.getY();
                if (index > 0) {
                    var panel = regions.get(1);
                    int side = index <= 3 ? SIDE_EAST : SIDE_WEST;
                    x = getSideX(panel.getX(),side);
                    y = getSideY(panel.getY(),side);
                }
                pointer.move(x,y,BUTTON_SIZE,BUTTON_SIZE,Math.max(1,age-6),20);
                if (age >= 40 && pointer.settled()) {
                    pointer.click();
                    next(++index == 6 ? Phase.CHECK : Phase.ROUTE);
                }
            }
            case BARREL -> {
                if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen screen) {
                    menu = screen;
                    pointer.enter(menu);
                    next(Phase.DONE);
                } else if (!openRequested && aim(target())) {
                    host.press(mc.options.keyUse,false);
                    openRequested = true;
                }
            }
            case WIRE -> wire();
            case CHECK -> {
                if (task == AGE) host.input.look(player,POS.west(2),age,24);
                pointer.clickAge++;
                if (host.verified && age >= 50) {
                    if (task == FEED || task == BREAK || task == PLACE_BLOCK || task == CLICK || task == EJECT || task == SPRING || task == WAKE || task == STABILIZE) {
                        menu.onClose();
                        pointer.screen = menu = null;
                        next(Phase.DONE);
                    } else if (task == HARVEST || task == SEND) {
                        menu.onClose();
                        pointer.screen = menu = null;
                        openRequested = false;
                        next(Phase.BARREL);
                    } else next(Phase.DONE);
                }
            }
            case DONE -> {
                if (task == BREAK || task == PLACE_BLOCK || task == CLICK || task == EJECT || task == SPRING || task == WAKE || task == STABILIZE)
                    host.input.look(player,task == SPRING || task == STABILIZE ? POS.west().below() : POS.west(),age,24);
                if (task == FEED) host.input.look(player,POS.east(2),age,24);
                if (age >= (task == FEED ? 100 : 60)) {
                    if (menu != null) menu.onClose();
                    if (console != null && console == mc.screen) console.onClose();
                    host.finish();
                }
            }
        }
    }

    private void wire() {
        var screen = host.mc.screen;
        var p = host.pointer;
        var rect = index <= 5 && screen == console
                ? ((com.jdte.client.screens.GooControllerScreen) console).lessonTarget(index,POS.east(),POS.west())
                : index >= 6 && screen instanceof com.jdte.client.screens.GooFilterScreen filter
                ? filter.lessonTarget(index == 7) : null;
        if (rect == null) return;
        if (p.screen != screen) p.enter(screen);
        if (originAge == 0) originAge = age;
        int t = age - originAge + 1;
        p.move(rect.getX(),rect.getY(),rect.getWidth(),rect.getHeight(),t,24);
        if (index == 4) {
            host.action = "drag 0";
            screen.mouseDragged(p.x,p.y,0,p.x-dragX,p.y-dragY);
            dragX = p.x;
            dragY = p.y;
        }
        if (t < 40) return;
        if (index == 3) {
            host.action = "down 0";
            screen.mouseClicked(p.x,p.y,0);
            dragX = p.x;
            dragY = p.y;
            p.clickAge = 0;
        } else if (index == 4) { host.action = "up 0"; screen.mouseReleased(p.x,p.y,0); }
        else p.click();
        originAge = age = 0;
        if (++index == 8) {
            p.enter(console);
            next(Phase.CHECK);
        }
    }

    void draw(GuiGraphics g) {
        var font = host.mc.font;
        String controls = host.manual() ? JournalScreen.tr("live.takeover.hud") :
                JournalScreen.tr("live.controls",host.paused() ? JournalScreen.tr("live.paused") : host.playbackSpeed()+"×");
        String hint = host.verified && (host.manual() || phase == Phase.DONE) ? JournalScreen.tr("live.checked") :
                host.manual() || phase == Phase.CHECK ? goal(course).getString() :
                phase == Phase.MODE || phase == Phase.OPEN && (course.task() == CHARGE || course.task() == SMELT)
                        || phase == Phase.FILL && course.task() != STATION ? goal(course).getString() :
                phase == Phase.BARREL && course.task() == SEND ? JournalScreen.tr("live.sent") :
                phase == Phase.LINK_CARD ? JournalScreen.tr("live.link."+index) :
                phase == Phase.ROUTE ? JournalScreen.tr("live.route."+index) :
                phase == Phase.CORNER && index == 2 && course.task() == PACK ? goal(course).getString() :
                phase == Phase.CORNER ? JournalScreen.tr("live.corner."+index) :
                phase == Phase.WIRE ? JournalScreen.tr("live.wire."+index) :
                JournalScreen.tr("live.phase."+phase.name().toLowerCase(Locale.ROOT),
                        course.material(index).getDescription(),index+1);
        String key = phase == Phase.WIRE && index == 4 ? JournalScreen.tr("live.hold")+" "+JournalScreen.tr("live.gui") :
                host.key != null && host.keyAge < 16 ? host.key.getTranslatedKeyMessage().getString()
                : host.pointer.clickAge < 12 ? JournalScreen.tr("live.gui") : "";
        int w = g.guiWidth(), h = g.guiHeight();
        var lines = font.split(Component.literal(hint),Math.min(350,w-20));
        int y = host.mc.screen == null ? h-62 : h-6;
        g.fill(2,2,Math.min(w-2,font.width(controls)+14),18,0xe0163040);
        g.drawString(font,font.plainSubstrByWidth(controls,w-12),7,6,0xffffe7a9,false);
        if (!host.manual() && !key.isEmpty()) g.drawString(font,"[ "+key+" ]",8,22,0xffffce70);
        for (int i=0;i<lines.size();i++) {
            int top = y-11*(lines.size()-i);
            int half = font.width(lines.get(i))/2+6;
            g.fill(w/2-half,top-2,w/2+half,top+9,0xee163040);
            g.drawCenteredString(font,lines.get(i),w/2,top,0xffffefd4);
        }
    }
}
