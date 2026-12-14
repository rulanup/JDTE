package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.common.network.data.GooNetworkPayload.Plan;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import static com.jdte.client.screens.GooControllerScreen.*;

final class GooBlueprintScreen extends Screen {
    private final GooControllerContainer menu;
    private final GooControllerScreen.Overview editor;
    private final Set<BlockPos> selected;
    private final int revision;
    private List<GooBlueprint> library;
    private final List<List<Row>> options=new ArrayList<>();
    private final List<Row> chosen=new ArrayList<>();
    private int index,scroll,x,y,w,h,capacity;
    private Path file;
    private EditBox name;
    private Button apply,remove;
    private GooBlueprint.Mapping mapping;
    private boolean confirm,failed;
    private Component notice;
    private int waiting=-1;

    GooBlueprintScreen(GooControllerContainer menu,GooControllerScreen.Overview editor,Set<BlockPos> selected) {
        super(text("blueprints"));
        this.menu=menu;
        this.editor=editor;
        this.selected=Set.copyOf(selected);
        revision=menu.revision();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.popGuiLayer(); }
    private Button button(int dx,int dy,int width,String key,Runnable action) {
        return addRenderableWidget(Button.builder(text(key),b->action.run()).bounds(x+dx,y+dy,width,19).build());
    }

    @Override protected void init() {
        w=Math.min(366,width-12);
        capacity=Math.clamp((height-150)/21,2,9);
        h=142+21*capacity;
        x=(width-w)/2;
        y=(height-h)/2;
        if (library==null) {
            file=minecraft.gameDirectory.toPath().resolve("jdte/blueprints/"+minecraft.player.getUUID()+".nbt");
            try { library=GooBlueprint.load(file); }
            catch (IOException | RuntimeException e) { library=List.of(); failed=true; }
        }
        String old=name==null?"":name.getValue();
        name=addRenderableWidget(new EditBox(font,x+10,y+26,w-146,18,text("bp_name")));
        name.setMaxLength(24);
        name.setHint(text("bp_name"));
        name.setValue(old);
        button(w-132,25,60,"bp_fold",()->{
            editor.fold(titleText(),selected);
            onClose();
        }).active=selected.size()>1;
        button(w-69,25,60,"bp_save",this::save).active=!failed && !selected.isEmpty();
        button(9,51,25,"previous",()->pick(index-1)).setMessage(Component.literal("◀"));
        button(w-34,51,25,"next",()->pick(index+1)).setMessage(Component.literal("▶"));
        button(9,h-29,65,"back",this::onClose);
        remove=button(77,h-29,78,"bp_delete",this::delete);
        apply=button(158,h-29,w-167,"bp_apply",this::install);
        pick(index);
    }

    private String titleText() {
        return name.getValue().isBlank()?text("bp_default",library.size()+1).getString():name.getValue().strip();
    }
    private boolean persist(List<GooBlueprint> next) {
        try { GooBlueprint.save(file,next); library=next; return true; }
        catch (IOException e) { notice=text("bp_error"); return false; }
    }
    private void save() {
        if (library.size()>=GooBlueprint.MAX_BOOK || selected.size()>GooBlueprint.MAX_PARTS) {
            notice=text("bp_limit"); return;
        }
        var next=new ArrayList<>(library);
        try { next.add(GooBlueprint.capture(titleText(),menu.rows(),menu.wires(),selected)); }
        catch (IllegalArgumentException e) { notice=text("bp_limit"); return; }
        if (persist(next)) {
            name.setValue("");
            pick(next.size()-1);
            notice=text("bp_saved");
        }
    }
    private void delete() {
        if (!confirm) { confirm=true; remove.setMessage(text("bp_confirm")); return; }
        var next=new ArrayList<>(library);
        next.remove(index);
        if (persist(next)) pick(0);
    }
    private void pick(int n) {
        if (waiting>=0) return;
        notice=failed?text("bp_error"):null;
        confirm=false;
        remove.setMessage(text("bp_delete"));
        scroll=0;
        options.clear();
        chosen.clear();
        mapping=null;
        remove.active=!library.isEmpty();
        apply.active=false;
        if (library.isEmpty()) return;
        index=Math.floorMod(n,library.size());
        var bp=library.get(index);
        var busy=new HashSet<BlockPos>();
        for (var wire:menu.wires()) { busy.add(wire.from()); busy.add(wire.to()); }
        var used=new HashSet<BlockPos>();
        for (var part:bp.parts()) {
            var candidates=menu.rows().stream().filter(r->!busy.contains(r.pos()) && r.route().equals(GooRoute.DEFAULT)
                    && part.block().equals(BuiltInRegistries.BLOCK.getKey(r.block())))
                    .sorted(Comparator.comparing((Row r)->!selected.contains(r.pos())).thenComparingInt(r->r.label().number())).toList();
            options.add(candidates);
            chosen.add(candidates.stream().filter(r->used.add(r.pos())).findFirst().orElse(null));
        }
        check();
    }
    private void check() {
        notice=null;
        mapping=library.get(index).map(chosen,menu.rows(),menu.wires());
        apply.active=mapping.issue().isEmpty() && menu.revision()==revision && waiting<0;
    }
    private void install() {
        if (waiting>=0 || revision!=menu.revision()) return;
        check();
        if (!apply.active) return;
        var packet=new Plan(menu.containerId,revision,mapping.links(),mapping.routes());
        if (!packet.fits(minecraft.level.registryAccess())) { notice=text("packet_limit"); return; }
        waiting=menu.snapshots();
        apply.active=false;
        remove.active=false;
        PacketDistributor.sendToServer(packet);
    }
    @Override public void tick() {
        if (minecraft.player==null || minecraft.player.containerMenu!=menu) { onClose(); return; }
        if (waiting>=0 && menu.snapshots()!=waiting) {
            waiting=-1;
            if (menu.revision()!=revision && mapping.links().stream().allMatch(w->menu.wires().stream()
                    .anyMatch(t->t.samePair(w)&&t.filter().equals(w.filter())))
                    && mapping.routes().entrySet().stream().allMatch(e->menu.row(e.getKey())!=null && menu.row(e.getKey()).route().equals(e.getValue()))) {
                editor.selectBlueprint(chosen);
                onClose();
            } else notice=text("stale");
        }
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {
        g.fill(0,0,width,height,0x95000000);
        frame(g,x,y,w,h);
        g.drawString(font,text("bp_header",selected.size()),x+10,y+10,0xff192127,false);
        if (library.isEmpty()) g.drawCenteredString(font,text("bp_empty"),x+w/2,y+84,0xff354044);
        else {
            var bp=library.get(index);
            String title=(index+1)+"/"+library.size()+"  "+bp.name()+" · "+bp.parts().size()+" / "+bp.wires().size();
            g.drawCenteredString(font,font.plainSubstrByWidth(title,w-76),x+w/2,y+56,0xff192127);
            for (int i=0;i<capacity && i+scroll<chosen.size();i++) {
                int k=i+scroll,top=y+75+i*21;
                var block=BuiltInRegistries.BLOCK.get(bp.parts().get(k).block());
                boolean over=mx>x+9 && mx<x+w-9 && my>=top && my<top+20;
                g.fill(x+9,top,x+w-9,top+20,over?0xff435a5e:0xff293237);
                g.renderItem(block.asItem().getDefaultInstance(),x+12,top+2);
                g.drawString(font,font.plainSubstrByWidth((k+1)+" "+block.getName().getString(),w/2-38),x+32,top+6,-1,false);
                Row row=chosen.get(k);
                String target=row==null?text("planner_missing").getString():row.label().code()+"  "+row.pos().toShortString();
                g.drawString(font,font.plainSubstrByWidth("→ "+target,w/2-13),x+w/2,top+6,row==null?0xffffaa79:0xffb2ef91,false);
            }
        }
        Component status=notice!=null?notice:revision!=menu.revision()?text("stale"):
                mapping==null || mapping.issue().isEmpty()?text("bp_hint"):text(mapping.issue());
        g.drawString(font,font.plainSubstrByWidth(status.getString(),w-20),x+10,y+h-47,0xff192127,false);
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        if (waiting>=0) return true;
        int line=((int)my-y-75)/21;
        if (mx>=x+9 && mx<x+w-9 && my>=y+75 && line<capacity && line+scroll<chosen.size()) {
            int k=line+scroll;
            var list=options.get(k);
            if (!list.isEmpty()) {
                int next=Math.floorMod(list.indexOf(chosen.get(k))+(button==1?-1:1),list.size());
                var row=list.get(next);
                int other=chosen.indexOf(row);
                if (other!=-1) chosen.set(other,chosen.get(k));
                chosen.set(k,row);
                check();
            }
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        scroll=Math.clamp(scroll-(int)Math.signum(dy),0,Math.max(0,chosen.size()-capacity));
        return true;
    }
}
