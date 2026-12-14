package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.common.network.data.GooNetworkPayload.Plan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import static com.jdte.client.screens.GooControllerScreen.*;

public final class GooPlanScreen extends AbstractContainerScreen<GooControllerContainer> {
    private static int generation;
    public static void invalidateRecipes() { generation++; }
    static int generation() { return generation; }
    private int plannedGeneration;
    private final GooControllerScreen parent;
    private final int revision;
    private int scroll, capacity;
    private GooPlanner plan;
    private GooPlanner.Preview preview;
    private ItemStack target=ItemStack.EMPTY;
    private Component hint;
    private boolean sent;
    private int snapshot;

    GooPlanScreen(GooControllerScreen parent) {
        super(parent.getMenu(), Minecraft.getInstance().player.getInventory(), text("planner_plan"));
        this.parent=parent;
        revision=menu.revision();
    }

    @Override protected void init() {
        imageWidth=Math.min(308,width-16);
        capacity=Math.clamp((height-138)/24,2,10);
        imageHeight=capacity*24+120;
        super.init();
    }

    public Rect2i dropArea() { return new Rect2i(leftPos+9,topPos+8,imageWidth-75,26); }
    public void drop(ItemStack stack) {
        if (sent || stack.isEmpty() || menu.revision()!=revision) return;
        target=stack.copyWithCount(1);
        choose(0);
    }

    private void choose(int option) {
        scroll=0;
        plannedGeneration=generation;
        plan=new GooPlanner(parent.recipeIndex(),menu.rows(),GooPlanner.Key.item(target),option);
        preview=plan.preview(menu.wires());
    }

    private String name(GooPlanner.Key key) {
        return switch (key.medium()) {
            case ITEM -> BuiltInRegistries.ITEM.get(key.id()).getDescription().getString();
            case FLUID -> BuiltInRegistries.FLUID.get(key.id()).getFluidType().getDescription().getString();
            case CHEMICAL -> Component.translatableWithFallback(key.id().toLanguageKey("chemical"), key.id().getPath()).getString();
            case ENERGY -> "FE";
        };
    }

    private void title(GuiGraphics g,String value,int x,int y,int w,int color) {
        String s=font.plainSubstrByWidth(value,w-4);
        g.drawString(font,s,x+(w-font.width(s))/2,y,color,false);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {}
    @Override protected void renderBg(GuiGraphics g,float time,int mx,int my) {
        var pose=g.pose();
        pose.pushPose();
        pose.translate(leftPos,topPos,0);
        hint=null;
        int x=mx-leftPos,y=my-topPos,w=imageWidth,h=imageHeight;
        frame(g,0,0,w,h);
        g.fill(9,8,w-66,34,0xff293338);
        if (target.isEmpty()) title(g,text("plan_drop").getString(),9,17,w-75,-1);
        else {
            g.renderItem(target,14,13);
            g.drawString(font,font.plainSubstrByWidth(target.getHoverName().getString(),w-111),36,17,-1,false);
        }
        boolean more=plan!=null && plan.options.size()>1;
        tile(g,w-62,9,53,24,more?Skin.NORMAL:Skin.DISABLED);
        title(g,more?(plan.choice+1)+" / "+plan.options.size():text("recipe").getString(),w-62,17,53,0xff263038);
        if (more && x>w-64 && y<35) hint=Component.literal(plan.options.get(plan.choice).recipe().toString());
        int split=w/2;
        g.fill(9,39,w-9,h-81,0xff202527);
        if (plan==null) title(g,text("plan_hint").getString(),10,55,w-20,0xffe5ecf2);
        else for (int i=0;i<capacity && i+scroll<plan.nodes.size();i++) {
            var node=plan.nodes.get(i+scroll);
            int top=39+i*24;
            boolean hover=x>=9 && x<w-9 && y>=top && y<top+23;
            g.fill(10,top,w-10,top+23,hover?0xff475659:i%2==0?0xff32393b:0xff2a3032);
            String role=node.sink?text("destination").getString():node.step==null?text("supply").getString()
                    :BuiltInRegistries.BLOCK.get(ResourceLocation.parse(node.step.machines().split(" ")[0])).getName().getString();
            String product=name(node.product);
            if (node.product.medium()==Medium.ITEM)
                g.renderItem(BuiltInRegistries.ITEM.get(node.product.id()).getDefaultInstance(),13,top+3);
            else g.drawString(font,label(node.product.medium()),13,top+7,0xff85d7ff,false);
            g.drawString(font,font.plainSubstrByWidth(product,split-50),45,top+2,-1,false);
            g.drawString(font,font.plainSubstrByWidth(role,split-50),45,top+13,0xffb9ccd2,false);
            Row row=node.row;
            if (row==null) title(g,text(node.candidates.isEmpty()?"planner_missing":"planner_choose").getString(),split,top+7,split-10,0xffffb26b);
            else {
                g.renderItem(row.block().asItem().getDefaultInstance(),split,top+3);
                String machine=row.label().code()+" "+(row.label().alias().isEmpty()?row.block().getName().getString():row.label().alias());
                g.drawString(font,font.plainSubstrByWidth(machine,split-33),split+20,top+2,0xffb5ef8b,false);
                g.drawString(font,font.plainSubstrByWidth(row.pos().toShortString(),split-34),split+20,top+13,0xffb9ccd2,false);
            }
            if (hover) {
                var label=Component.literal(role+" · "+product);
                for (var e:plan.edges) if (e.from()==node && e.to().row!=null)
                    label.append(" → "+e.to().row.label().code()+" "+name(e.product()));
                hint=label;
            }
        }
        int bag=(w-162)/2;
        for (int i=0;i<9;i++) {
            g.fill(bag+i*18,h-78,bag+i*18+17,h-61,0xff727679);
            var stack=minecraft.player.getInventory().getItem(i);
            g.renderItem(stack,bag+i*18,h-77);
            if (x>=bag+i*18 && x<bag+i*18+18 && y>=h-78 && y<h-60 && !stack.isEmpty()) hint=stack.getHoverName();
        }
        String status=message();
        title(g,status,8,h-51,w-16,0xff233139);
        tile(g,9,h-33,66,23,Skin.NORMAL);
        title(g,text("back").getString(),9,h-26,66,0xff171819);
        tile(g,79,h-33,w-88,23,ready()?Skin.ACTIVE:Skin.DISABLED);
        title(g,text("install_plan",preview==null?0:preview.links().size()).getString(),79,h-26,w-88,ready()?-1:0xff424242);
        pose.popPose();
    }

    private boolean ready() { return !sent && plannedGeneration==generation && menu.revision()==revision && preview!=null && preview.issue().isEmpty(); }
    private String message() {
        if (menu.revision()!=revision || plan!=null && plannedGeneration!=generation) return text("stale").getString();
        if (sent) return text("plan_wait").getString();
        if (preview==null) return text("plan_pick").getString();
        return text(preview.issue().isEmpty()?"plan_ready":preview.issue()).getString()
                +"  "+Math.min(plan.nodes.size(),scroll+capacity)+"/"+plan.nodes.size();
    }

    @Override public void render(GuiGraphics g,int mx,int my,float time) {
        super.render(g,mx,my,time);
        if (hint!=null) g.renderTooltip(font,hint,mx,my);
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        int x=(int)mx-leftPos,y=(int)my-topPos,w=imageWidth,h=imageHeight;
        if (x<9 || x>=w-9 || sent) return false;
        if (y>=h-33 && y<h-10) {
            if (x<75) onClose();
            else if (x>=79 && ready()) {
                sent=true;
                snapshot=menu.snapshots();
                PacketDistributor.sendToServer(new Plan(menu.containerId,revision,preview.links()));
            }
        } else if (y>=h-78 && y<h-60 && x>=(w-162)/2 && x<(w-162)/2+162)
            drop(minecraft.player.getInventory().getItem((x-(w-162)/2)/18));
        else if (plan!=null && x>=w-62 && y>=8 && y<34 && plan.options.size()>1) choose(plan.choice+(button==1?-1:1));
        else if (plan!=null && y>=39 && y<h-81) {
            int i=scroll+(y-39)/24;
            if (i<plan.nodes.size()) {
                plan.nodes.get(i).cycle(button==1?-1:1);
                preview=plan.preview(menu.wires());
            }
        }
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if (plan!=null) scroll=Math.clamp(scroll-(int)Math.signum(dy),0,Math.max(0,plan.nodes.size()-capacity));
        return true;
    }
    @Override protected void containerTick() {
        if (sent && snapshot!=menu.snapshots()) {
            sent=false;
            if (preview.links().stream().allMatch(link->menu.wires().contains(link))) {
                onClose();
                parent.arrangePlan(plan.nodes.stream().map(n->n.row).toList());
            } else preview=new GooPlanner.Preview(java.util.List.of(),"stale");
        }
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
