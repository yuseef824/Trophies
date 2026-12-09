package dev.trophies.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.*;
import java.util.function.Consumer;

public final class TrophyTargetPickerScreen extends Screen {
    private enum Category{BLOCKS,MOBS,ITEMS}
    private record Entry(String id,String label,ItemStack icon,EntityType<?> type){}
    private final Screen parent;private final Consumer<String> selection;private Category category=Category.BLOCKS;
    private TextFieldWidget search;private String selectedId;private int scrollPx,gridX,gridY,tileW,cols,tileH;private List<Entry> current=List.of();
    private final Map<String,LivingEntity> models=new HashMap<>();
    public TrophyTargetPickerScreen(Screen parent,String initial,Consumer<String> selection){super(Text.translatable("screen.trophies.picker.title"));this.parent=parent;this.selectedId=initial==null?"":initial;this.selection=selection;}
    @Override protected void init(){
        clearChildren();int l=TrophyUi.left(this),w=TrophyUi.panelWidth(this),inner=w-40;
        search=new TextFieldWidget(textRenderer,l+20,62,inner,25,Text.translatable("screen.trophies.picker.search"));search.setPlaceholder(Text.translatable("screen.trophies.picker.search_hint"));search.setChangedListener(s->{scrollPx=0;rebuild();});addDrawableChild(search);
        int gap=8,bw=(inner-gap*2)/3,y=94;
        tab(l+20,y,bw,"BLOCKS",Category.BLOCKS);tab(l+20+bw+gap,y,bw,"MOBS",Category.MOBS);tab(l+20+2*(bw+gap),y,bw,"ITEMS",Category.ITEMS);
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.cancel"),b->back()).dimensions(width/2-135,height-33,112,23).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.select"),b->choose()).dimensions(width/2+23,height-33,112,23).build());
        rebuild();
    }
    private void tab(int x,int y,int w,String label,Category cat){addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.literal(label),b->setCategory(cat)).dimensions(x,y,w,23).build());}
    private void setCategory(Category c){category=c;scrollPx=0;models.clear();rebuild();}
    private boolean matches(Identifier id,String label,String q){return q.isEmpty()||id.toString().toLowerCase(Locale.ROOT).contains(q)||id.getPath().toLowerCase(Locale.ROOT).contains(q)||label.toLowerCase(Locale.ROOT).contains(q);}
    private void rebuild(){
        String q=search==null?"":search.getText().toLowerCase(Locale.ROOT).trim();List<Entry> out=new ArrayList<>();
        if(category==Category.BLOCKS){for(Identifier id:Registries.BLOCK.getIds()){var b=Registries.BLOCK.get(id);Item i=b.asItem();if(i==Items.AIR)continue;String n=b.getName().getString();if(matches(id,n,q))out.add(new Entry(id.toString(),n,new ItemStack(i),null));}}
        else if(category==Category.ITEMS){for(Identifier id:Registries.ITEM.getIds()){Item i=Registries.ITEM.get(id);if(i==Items.AIR)continue;String n=i.getName().getString();if(matches(id,n,q))out.add(new Entry(id.toString(),n,new ItemStack(i),null));}}
        else{for(Identifier id:Registries.ENTITY_TYPE.getIds()){EntityType<?> t=Registries.ENTITY_TYPE.get(id);if(t.getSpawnGroup()==SpawnGroup.MISC)continue;String n=t.getName().getString();if(matches(id,n,q))out.add(new Entry(id.toString(),n,ItemStack.EMPTY,t));}}
        out.sort(Comparator.comparing(Entry::label,String.CASE_INSENSITIVE_ORDER));current=out;
    }
    private void choose(){if(selectedId!=null&&!selectedId.isBlank()){selection.accept(selectedId);back();}}
    private void back(){if(client!=null)client.setScreen(parent);}
    private LivingEntity model(Entry e){
        if(models.containsKey(e.id))return models.get(e.id);if(client==null||client.world==null)return null;
        try{Entity raw=e.type.create(client.world,SpawnReason.COMMAND);if(raw instanceof LivingEntity living){living.setYaw(0);living.setPitch(0);living.setHeadYaw(0);models.put(e.id,living);return living;}}catch(Throwable ignored){}return null;
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        renderBackground(c,mx,my,delta);TrophyUi.frame(this,c,"CHOOSE TARGET","Search by part of a name • Select a block, mob or item");super.render(c,mx,my,delta);
        int l=TrophyUi.left(this),w=TrophyUi.panelWidth(this),inner=w-40;cols=Math.max(2,Math.min(8,inner/142));int gap=7;tileW=(inner-gap*(cols-1))/cols;gridX=l+20;gridY=129;tileH=51;int rowStep=tileH+gap,bottom=height-43;
        int rows=(current.size()+cols-1)/cols,max=Math.max(0,rows*rowStep-(bottom-gridY));scrollPx=Math.max(0,Math.min(scrollPx,max));
        c.enableScissor(l+12,gridY,l+w-12,bottom);
        for(int i=0;i<current.size();i++){Entry e=current.get(i);int row=i/cols,col=i%cols,x=gridX+col*(tileW+gap),y=gridY+row*rowStep-scrollPx;if(y+tileH<gridY||y>bottom)continue;
            boolean selected=e.id.equals(selectedId);c.fill(x,y,x+tileW,y+tileH,selected?0xFF344A60:TrophyUi.CARD);c.fill(x,y,x+tileW,y+2,selected?TrophyUi.GOLD:TrophyUi.EDGE);
            c.fill(x+5,y+5,x+43,y+tileH-5,0xFF111A26);
            if(category==Category.MOBS){LivingEntity mob=model(e);if(mob!=null){c.enableScissor(x+5,y+4,x+43,y+tileH-4);InventoryScreen.drawEntity(c,x+5,y+3,x+43,y+tileH-3,38,0.0F,mx,my,mob);c.disableScissor();}
                else{SpawnEggItem egg=SpawnEggItem.forEntity(e.type);c.drawItem(egg==null?new ItemStack(Items.PLAYER_HEAD):new ItemStack(egg),x+16,y+17);}}
            else c.drawItem(e.icon,x+16,y+17);
            String label=textRenderer.trimToWidth(e.label,Math.max(24,tileW-55));c.drawTextWithShadow(textRenderer,label,x+49,y+22,selected?TrophyUi.GOLD:TrophyUi.TEXT);
            if(selected)c.drawText(textRenderer,"✓",x+tileW-10,y+5,TrophyUi.GOLD,false);
        }
        c.disableScissor();if(current.isEmpty())c.drawCenteredTextWithShadow(textRenderer,"No results",width/2,(gridY+bottom)/2,TrophyUi.MUTED);
        c.drawText(textRenderer,current.size()+" results",l+20,height-28,TrophyUi.MUTED,false);
        if(selectedId!=null&&!selectedId.isBlank())c.drawText(textRenderer,textRenderer.trimToWidth("Selected: "+selectedId,Math.max(60,w/2)),width/2-55,height-28,TrophyUi.GOLD,false);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button==0&&tileW>0){int gap=7,rowStep=tileH+gap;for(int i=0;i<current.size();i++){int row=i/cols,col=i%cols,x=gridX+col*(tileW+gap),y=gridY+row*rowStep-scrollPx;if(mx>=x&&mx<=x+tileW&&my>=y&&my<=y+tileH){selectedId=current.get(i).id;return true;}}}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double h,double amount){if(y>=gridY&&y<height-40){int rows=(current.size()+Math.max(1,cols)-1)/Math.max(1,cols),max=Math.max(0,rows*(tileH+7)-(height-43-gridY));scrollPx=Math.max(0,Math.min(max,scrollPx+(amount<0?12:-12)));return true;}return super.mouseScrolled(x,y,h,amount);}
    @Override public boolean shouldPause(){return false;}
}
