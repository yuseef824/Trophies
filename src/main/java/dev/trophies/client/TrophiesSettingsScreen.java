package dev.trophies.client;

import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySettings;
import dev.trophies.progress.TrophySnapshot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import java.util.*;

public final class TrophiesSettingsScreen extends Screen {
    private final Screen parent;private final List<ClickableWidget> entries=new ArrayList<>();private final List<Integer> baseY=new ArrayList<>();private int scroll;
    public TrophiesSettingsScreen(Screen parent){super(Text.translatable("screen.trophies.settings"));this.parent=parent;}
    private Text state(String id){boolean off="all".equals(id)?TrophySettings.isDisabledAll():TrophySettings.isDisabled(id);return Text.literal(off?"OFF":"ON");}
    private Text global(){return Text.literal("ALL TROPHIES  •  "+state("all").getString());}
    private Text label(TrophyDefinition t){return Text.literal((t.title==null?t.id:t.title)+"   •   "+state(t.id).getString());}
    @Override protected void init(){
        clearChildren();entries.clear();baseY.clear();int l=TrophyUi.left(this),w=TrophyUi.panelWidth(this),inner=w-40;
        addDrawableChild(TrophyButtonWidget.trophyBuilder(global(),b->{TrophySettings.toggleAll();b.setMessage(global());refresh();}).dimensions(l+20,70,inner,27).build());
        TrophySnapshot d=TrophyClientData.get();if(d!=null&&d.trophies!=null){
            int gap=8,cw=(inner-gap)/2,top=119;
            for(int i=0;i<d.trophies.size();i++){TrophyDefinition t=d.trophies.get(i);int x=l+20+(i%2)*(cw+gap),y=top+(i/2)*34;
                var b=TrophyButtonWidget.trophyBuilder(label(t),btn->{TrophySettings.toggle(t.id);btn.setMessage(label(t));}).dimensions(x,y,cw,27).build();
                addDrawableChild(b);entries.add(b);baseY.add(y);
            }
        }
        addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.done"),b->close()).dimensions(width/2-65,height-34,130,23).build());
    }
    private void refresh(){TrophySnapshot d=TrophyClientData.get();if(d==null||d.trophies==null)return;for(int i=0;i<Math.min(entries.size(),d.trophies.size());i++)((TrophyButtonWidget)entries.get(i)).setMessage(label(d.trophies.get(i)));}
    @Override public void render(DrawContext c,int mx,int my,float delta){
        renderBackground(c,mx,my,delta);TrophyUi.frame(this,c,"TROPHY SETTINGS","Manage the full collection or toggle individual trophies");
        int top=119,bottom=height-48;int l=TrophyUi.left(this),w=TrophyUi.panelWidth(this);c.drawTextWithShadow(textRenderer,"INDIVIDUAL TROPHIES",l+20,105,TrophyUi.GOLD);
        int max=Math.max(0,((entries.size()+1)/2)*34-(bottom-top));scroll=Math.max(0,Math.min(scroll,max));
        c.enableScissor(l+12,top,l+w-12,bottom);
        for(int i=0;i<entries.size();i++){var b=entries.get(i);int y=baseY.get(i)-scroll;b.setY(y);b.visible=y>=top&&y+b.getHeight()<=bottom;}
        super.render(c,mx,my,delta);c.disableScissor();
    }
    @Override public boolean mouseScrolled(double x,double y,double h,double amount){if(y>=119&&y<height-45){scroll=Math.max(0,scroll+(amount<0?12:-12));return true;}return super.mouseScrolled(x,y,h,amount);}
    @Override public void close(){if(client!=null)client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
}
