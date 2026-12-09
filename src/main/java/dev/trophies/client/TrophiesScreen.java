package dev.trophies.client;

import dev.trophies.network.TrophyClaimPayload;
import dev.trophies.progress.PlayerTrophyProgress;
import dev.trophies.progress.TrophyCondition;
import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySnapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import java.util.*;
import java.util.Locale;

public final class TrophiesScreen extends Screen {
    private TextFieldWidget search;
    private int scrollPx;
    private boolean unlockedOnly;
    public TrophiesScreen() { super(Text.translatable("screen.trophies.title")); }
    private TrophySnapshot snapshot() { return TrophyClientData.get(); }
    private List<TrophyDefinition> visibleTrophies() {
        TrophySnapshot d=snapshot(); if(d==null||d.trophies==null)return List.of();
        String q=search==null?"":search.getText().toLowerCase(Locale.ROOT).trim();
        Set<String> done=d.progress==null||d.progress.unlocked==null?Set.of():d.progress.unlocked;
        List<TrophyDefinition> out=new ArrayList<>();
        for(TrophyDefinition t:d.trophies){
            if(unlockedOnly&&!done.contains(t.id))continue;
            String n=t.title==null?t.id:t.title, desc=t.description==null?"":t.description;
            if(!q.isEmpty()&&!n.toLowerCase(Locale.ROOT).contains(q)&&!desc.toLowerCase(Locale.ROOT).contains(q)&&!t.id.toLowerCase(Locale.ROOT).contains(q))continue;
            out.add(t);
        } return out;
    }
    private Item iconFor(TrophyDefinition t) {
        String id=t.id==null?"":t.id.toLowerCase(Locale.ROOT);
        if(id.contains("diamond"))return Items.DIAMOND;if(id.contains("iron"))return Items.IRON_INGOT;
        if(id.contains("gold"))return Items.GOLD_INGOT;if(id.contains("wood")||id.contains("log"))return Items.OAK_LOG;
        if(id.contains("stone"))return Items.COBBLESTONE;if(id.contains("zombie"))return Items.ZOMBIE_HEAD;
        if(id.contains("skeleton"))return Items.SKELETON_SKULL;if(id.contains("creeper"))return Items.CREEPER_HEAD;
        if(id.contains("dragon")||id.contains("end"))return Items.DRAGON_HEAD;if(id.contains("nether"))return Items.NETHER_STAR;
        if(id.contains("farm"))return Items.WHEAT;if(id.contains("craft"))return Items.CRAFTING_TABLE;
        if(id.contains("enchant"))return Items.ENCHANTING_TABLE;if(id.contains("build"))return Items.BRICKS;
        if(id.contains("explor"))return Items.COMPASS;return Items.TOTEM_OF_UNDYING;
    }
    private String progressLabel(TrophyDefinition t, PlayerTrophyProgress p) {
        if(t.conditions!=null&&!t.conditions.isEmpty()){
            int done=0;for(int i=0;i<t.conditions.size();i++){TrophyCondition c=t.conditions.get(i);if(c!=null&&p.counters.getOrDefault(t.id+":"+i,0)>=Math.max(1,c.goal))done++;}
            return done+"/"+t.conditions.size()+" conditions";
        }
        int goal=Math.max(1,t.goal);return Math.min(p.counters.getOrDefault(t.id,0),goal)+"/"+goal;
    }
    private void claim() {
        TrophySnapshot d=snapshot();if(d==null||d.progress==null||d.trophies==null||client==null||client.player==null)return;
        Set<String> claimed=d.progress.claimed==null?Set.of():d.progress.claimed;
        for(TrophyDefinition t:d.trophies)if(d.progress.unlocked!=null&&d.progress.unlocked.contains(t.id)&&!claimed.contains(t.id))ClientPlayNetworking.send(new TrophyClaimPayload(t.id));
    }
    @Override protected void init() {
        clearChildren();int l=TrophyUi.left(this),w=TrophyUi.panelWidth(this),inner=w-40;
        search=new TextFieldWidget(textRenderer,l+20,66,inner,25,Text.translatable("screen.trophies.search"));
        search.setPlaceholder(Text.translatable("screen.trophies.search_hint"));search.setMaxLength(80);search.setChangedListener(s->scrollPx=0);addDrawableChild(search);
        int gap=8,bw=(inner-gap*2)/3,y=99;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.settings"),b->{if(client!=null)client.setScreen(new TrophiesSettingsScreen(this));}).dimensions(l+20,y,bw,25).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.claim"),b->claim()).dimensions(l+20+bw+gap,y,bw,25).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.add"),b->{if(client!=null)client.setScreen(new TrophyEditorScreen(this));}).dimensions(l+20+2*(bw+gap),y,bw,25).build());
        int fw=(inner-gap)/2;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.all"),b->{unlockedOnly=false;scrollPx=0;}).dimensions(l+20,130,fw,23).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.unlocked"),b->{unlockedOnly=true;scrollPx=0;}).dimensions(l+20+fw+gap,130,fw,23).build());
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.done"),b->close()).dimensions(width/2-66,height-34,132,23).build());
    }
    @Override public void render(DrawContext c,int mx,int my,float delta) {
        renderBackground(c,mx,my,delta);TrophyUi.frame(this,c,"TROPHY COLLECTION","Track your milestones • Earn rewards • Build your collection");super.render(c,mx,my,delta);
        TrophySnapshot d=snapshot();if(d==null||d.trophies==null){c.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.trophies.waiting"),width/2,height/2,0xFFFFFFFF);return;}
        PlayerTrophyProgress p=d.progress==null?new PlayerTrophyProgress():d.progress;
        if(p.unlocked==null)p.unlocked=Set.of();if(p.claimed==null)p.claimed=Set.of();if(p.counters==null)p.counters=Map.of();
        List<TrophyDefinition> ts=visibleTrophies();int l=TrophyUi.left(this),w=TrophyUi.panelWidth(this),inner=w-40;
        int cols=width>=1450?5:width>=1050?4:width>=700?3:2,gap=8,cardW=(inner-gap*(cols-1))/cols,cardH=68,top=165,bottom=height-72,rowStep=cardH+gap;
        int rows=(ts.size()+cols-1)/cols,viewH=bottom-top,maxScroll=Math.max(0,rows*rowStep-viewH);scrollPx=Math.max(0,Math.min(scrollPx,maxScroll));
        c.enableScissor(l+12,top,l+w-12,bottom);
        for(int i=0;i<ts.size();i++){
            TrophyDefinition t=ts.get(i);int row=i/cols,col=i%cols,y=top+row*rowStep-scrollPx,x=l+20+col*(cardW+gap);
            if(y+cardH<top||y>bottom)continue;
            boolean unlocked=p.unlocked.contains(t.id);String rarity=t.rarity==null?"BRONZE":t.rarity.toUpperCase(Locale.ROOT);
            int rc=switch(rarity){case "SILVER"->0xFFC9D2DE;case "GOLD"->0xFFFFD36B;case "PLATINUM"->0xFF75DCE7;default->0xFFB77A45;};
            c.fill(x,y,x+cardW,y+cardH,unlocked?0xFF26394D:TrophyUi.CARD);c.fill(x,y,x+cardW,y+2,rc);
            c.fill(x+6,y+7,x+45,y+cardH-7,0xFF111A26);c.drawItem(new ItemStack(iconFor(t)),x+17,y+25);
            int tx=x+51,tw=cardW-60;c.drawTextWithShadow(textRenderer,textRenderer.trimToWidth(t.title==null?t.id:t.title,tw),tx,y+9,rc);
            c.drawText(textRenderer,textRenderer.trimToWidth(t.description==null?"":t.description,tw),tx,y+23,0xFFD0D8E3,false);
            c.drawText(textRenderer,rarity+" • "+progressLabel(t,p),tx,y+39,0xFF9EADBE,false);
            if(t.reward>0)c.drawText(textRenderer,"+"+t.reward+" XP",tx,y+53,0xFFFFD36B,false);
            c.drawText(textRenderer,unlocked?"✓":"○",x+cardW-12,y+7,unlocked?0xFF70E0A0:rc,false);
        }
        c.disableScissor();
        int count=p.unlocked.size(),total=d.trophies.size(),barX=l+20,barW=inner,barY=height-53;
        c.drawTextWithShadow(textRenderer,"WORLD PROGRESS",barX,barY-13,0xFFFFD36B);
        c.drawText(textRenderer,count+" / "+total+" unlocked",barX+Math.max(0,barW-105),barY-13,0xFFB8C4D3,false);
        c.fill(barX,barY,barX+barW,barY+5,0xFF344253);if(total>0)c.fill(barX,barY,barX+(int)(barW*Math.min(1f,count/(float)total)),barY+5,0xFFFFC857);
        if(ts.isEmpty())c.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.trophies.none"),width/2,(top+bottom)/2,0xFFD0D8E3);
    }
    @Override public boolean mouseScrolled(double x,double y,double h,double amount){
        int cols=width>=1450?5:width>=1050?4:width>=700?3:2;int rows=(visibleTrophies().size()+cols-1)/cols;
        int max=Math.max(0,rows*(76)-Math.max(1,height-237));scrollPx=Math.max(0,Math.min(max,scrollPx+(amount<0?18:-18)));return true;
    }
    @Override public boolean shouldPause(){return false;}
}
