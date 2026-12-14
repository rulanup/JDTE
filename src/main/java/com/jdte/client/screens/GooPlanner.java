package com.jdte.client.screens;

import com.jdte.common.blockentities.*;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.recipes.FluidMixerRecipe;
import com.jdte.common.recipes.InfusionRecipe;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/** A bounded dependency graph, distinct from the live router. No inventory writes. */
final class GooPlanner {
    record Key(Medium medium, ResourceLocation id) {
        static Key item(ItemStack s) { return new Key(Medium.ITEM,BuiltInRegistries.ITEM.getKey(s.getItem())); }
        static Key fluid(FluidStack s) { return new Key(Medium.FLUID,BuiltInRegistries.FLUID.getKey(s.getFluid())); }
    }
    record Input(List<Key> alternatives) {
        static Input items(ItemStack[] stacks) {
            return new Input(Arrays.stream(stacks).filter(s->!s.isEmpty()).map(Key::item).distinct().toList());
        }
        static Input fluid(FluidStack s) { return new Input(List.of(Key.fluid(s))); }
    }
    record Step(ResourceLocation recipe, String machines, List<Input> inputs, List<Key> outputs) {
        boolean matches(Row row) {
            var id=BuiltInRegistries.BLOCK.getKey(row.block()).toString();
            for (var name:machines.split(" ")) {
                if (name.equals(id)) return true;
                if (name.startsWith("*") && id.startsWith("mekanism:") && id.endsWith(name.substring(1))) return true;
            }
            return false;
        }
    }

    static final class Index {
        private final Map<Key,List<Step>> recipes=new HashMap<>();
        final RecipeManager manager;
        final int generation=GooPlanScreen.generation();
        Index(Level level) {
            manager=level.getRecipeManager();
            boolean mek=ModList.get().isLoaded("mekanism");
            for (var holder:manager.getRecipes()) {
                var r=holder.value();
                if (r instanceof SmeltingRecipe smelt) {
                    add(new Step(holder.id(),"minecraft:furnace mekanism:energized_smelter *_smelting_factory",
                            List.of(Input.items(smelt.getIngredients().getFirst().getItems())),
                            List.of(Key.item(smelt.getResultItem(level.registryAccess())))));
                } else if (r instanceof InfusionRecipe infusion) {
                    add(new Step(holder.id(),"jdte:advanced_infusion_machine jdte:extended_infusion_machine",
                            List.of(Input.items(infusion.getIngredient().getItems()),Input.fluid(infusion.getFluidInput())),
                            List.of(Key.item(infusion.getOutput()))));
                } else if (r instanceof FluidMixerRecipe mixer) {
                    var needs=new ArrayList<Input>();
                    needs.add(Input.fluid(mixer.fluidInputA()));
                    if (!mixer.fluidInputB().isEmpty()) needs.add(Input.fluid(mixer.fluidInputB()));
                    mixer.itemInput().ifPresent(v->needs.add(Input.items(v.ingredient().getItems())));
                    add(new Step(holder.id(),"jdte:advanced_fluid_mixer jdte:extended_fluid_mixer",needs,
                            List.of(Key.fluid(mixer.output()))));
                } else if (mek) MekanismPlanRecipes.collect(holder,this);
            }
            recipes.values().forEach(list->list.sort(Comparator.comparing(Step::recipe)));
        }
        void add(Step step) {
            if (step.inputs.stream().anyMatch(in->in.alternatives.isEmpty())) return;
            // Exclude recycling loops, e.g. an exchange that requires its own substrate.
            if (step.inputs.stream().anyMatch(in->in.alternatives.stream().anyMatch(step.outputs::contains))) return;
            for (var key:step.outputs) recipes.computeIfAbsent(key,k->new ArrayList<>()).add(step);
        }
    }

    static final class Node {
        final Key product;
        final Step step;
        final List<Row> candidates;
        final boolean sink;
        Row row;
        Node(Key product, Step step,List<Row> candidates,boolean sink) {
            this.product=product; this.step=step; this.candidates=candidates; this.sink=sink;
        }
        void cycle(int delta) {
            int index=row==null?-1:candidates.indexOf(row);
            row=candidates.isEmpty()?null:candidates.get(Math.floorMod(index+delta,candidates.size()));
        }
    }
    record Edge(Node from,Node to,Key product) {}
    final List<Node> nodes=new ArrayList<>();
    final List<Edge> edges=new ArrayList<>();
    final Set<Key> available=new HashSet<>();
    private final Map<Key,Node> producers=new HashMap<>();
    private final Set<Key> visiting=new HashSet<>();
    private final Set<BlockPos> assigned=new HashSet<>();
    private final List<Row> rows;
    private final Index index;
    final List<Step> options;
    final int choice;
    boolean overflow;

    GooPlanner(Index index, Collection<Row> rows, Key target,int choice) {
        this.index=index;
        this.rows=List.copyOf(rows);
        for (var row:rows) for (var m:row.profile().samples()) available.add(new Key(m.medium(),m.id()));
        options=options(target);
        this.choice=options.isEmpty()?0:Math.floorMod(choice,options.size());
        if (options.isEmpty()) return;
        var source=resolve(target,options.get(this.choice),0);
        var sink=new Node(target,null,this.rows.stream().filter(r->allowed(r,target,false)!=0 && !assigned.contains(r.pos())).toList(),true);
        for (var row:sink.candidates) if ((row.block() instanceof net.minecraft.world.level.block.BarrelBlock || row.block() instanceof net.minecraft.world.level.block.ChestBlock)
                && nodes.stream().noneMatch(n->row.equals(n.row))) { sink.row=row; break; }
        nodes.add(sink);
        edges.add(new Edge(source,sink,target));
    }

    private List<Step> options(Key key) {
        var list=index.recipes.getOrDefault(key,List.of());
        if (list.size()<2) return list;
        var types=new HashSet<String>();
        for (var r:rows) types.add(BuiltInRegistries.BLOCK.getKey(r.block()).toString());
        return list.stream().sorted(Comparator.comparingInt((Step step)-> {
            int score=(types.contains(step.machines.split(" ")[0])?6:0) - step.inputs.size()*2;
            if (step.outputs.size()>1) score++;
            for (var input:step.inputs) if (input.alternatives.stream().anyMatch(available::contains)) score+=3;
            return -score;
        })).toList();
    }

    private Node resolve(Key key,Step step,int depth) {
        if (producers.containsKey(key)) return producers.get(key);
        if (depth>=10 || nodes.size()+visiting.size()>=48) { overflow=true; return null; }
        visiting.add(key);
        var candidates=rows.stream().filter(r->step==null?allowed(r,key,true)!=0:step.matches(r))
                .sorted(Comparator.comparing(r->!supplies(r,key))).toList();
        var node=new Node(key,step,candidates,false);
        for (var r:candidates) if (step==null?supplies(r,key):assigned.add(r.pos())) { node.row=r; break; }
        if (step!=null) {
            for (var input:step.inputs) {
                Key selected=input.alternatives.stream().filter(k->producers.containsKey(k)||available.contains(k))
                        .findFirst().orElse(input.alternatives.getFirst());
                if (visiting.contains(selected)) { overflow=true; break; }
                Step child=null;
                if (!available.contains(selected) && !producers.containsKey(selected) && !selected.id.toString().equals("minecraft:water")) {
                    var recipes=options(selected);
                    // A raw material with no matching machine remains an external feed.
                    for (var recipe:recipes) {
                        if (recipe.inputs.stream().flatMap(v->v.alternatives.stream()).anyMatch(visiting::contains)) continue;
                        if (rows.stream().anyMatch(recipe::matches) || recipe.outputs.size()>1 ||
                                selected.medium()!=Medium.ITEM || recipe.machines.contains("reaction_chamber")) {
                            child=recipe;
                            break;
                        }
                    }
                }
                var from=resolve(selected,child,depth+1);
                if (overflow) break;
                edges.add(new Edge(from,node,selected));
            }
            for (var out:step.outputs) producers.putIfAbsent(out,node);
        }
        producers.put(key,node);
        nodes.add(node);
        visiting.remove(key);
        return node;
    }

    private static boolean supplies(Row row,Key key) {
        return row.profile().samples().stream().anyMatch(s->s.medium()==key.medium && s.id().equals(key.id));
    }
    static int allowed(Row row,Key key,boolean out) {
        return row.profile().allowed(key.medium,row.faces(),out);
    }
    private static net.minecraft.core.Direction face(int mask) {
        return Integer.bitCount(mask)==1 ? net.minecraft.core.Direction.from3DDataValue(Integer.numberOfTrailingZeros(mask)):null;
    }

    record Preview(List<GooWire> links, String issue) {}
    Preview preview(List<GooWire> existing) {
        if (overflow) return new Preview(List.of(),"too_large");
        if (nodes.isEmpty()) return new Preview(List.of(),"no_recipe");
        var links=new ArrayList<GooWire>();
        var machines=new HashSet<BlockPos>();
        for (var node:nodes) {
            if (node.row==null) return new Preview(List.of(),"planner_choose");
            if (node.step!=null && !machines.add(node.row.pos())) return new Preview(List.of(),"duplicate");
        }
        for (var e:edges) {
            Row a=e.from.row,b=e.to.row;
            var key=e.product;
            int out=allowed(a,key,true),in=allowed(b,key,false);
            for (var s:a.profile().samples()) if (s.medium()==key.medium && s.id().equals(key.id)) out &= s.sides();
            if (out==0 || in==0 || a.pos().equals(b.pos())) return new Preview(List.of(),"bad_side");
            var filter=key.medium==Medium.ITEM?GooFilter.exact(List.of(key.id)):GooFilter.resource(key.id);
            var link=new GooWire(a.pos(),b.pos(),key.medium,face(out),face(in),filter);
            var old=existing.stream().filter(link::samePair).findFirst().orElse(null);
            if (old!=null) {
                if (old.filter().equals(filter) && (old.entry()==null || (in & 1<<old.entry().ordinal())!=0)
                        && (old.exit()==null || (out & 1<<old.exit().ordinal())!=0)) continue;
                return new Preview(List.of(),"planner_conflict");
            }
            if (links.stream().anyMatch(link::samePair)) return new Preview(List.of(),"planner_conflict");
            links.add(link);
        }
        return new Preview(links,links.isEmpty()?"installed":"");
    }
}
