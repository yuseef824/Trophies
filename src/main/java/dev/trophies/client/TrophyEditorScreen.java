package dev.trophies.client;

import com.google.gson.Gson;
import dev.trophies.network.TrophyCreatePayload;
import dev.trophies.progress.TrophyCondition;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;

public final class TrophyEditorScreen extends Screen {
    private static final Gson GSON=new Gson();
    private static final String[] EVENTS={"block_break","entity_kill","world_join"};
    private static final String[] EVENT_NAMES={"BLOCKS MINED","MOBS DEFEATED","WORLD JOINED"};
    private static final String[] RARITIES={"BRONZE","SILVER","GOLD","PLATINUM"};
    private final Screen parent;private final List<ClickableWidget> content=new ArrayList<>();private final List<Integer> baseY=new ArrayList<>();private final List<Boolean> baseVisible=new ArrayList<>();
    private TextFieldWidget title,description,reward,target1,goal1,target2,goal2;private ClickableWidget picker1,picker2,event2Button;private int event1,event2,rarity,logic,scroll,contentBottom;private boolean second;
    public TrophyEditorScreen(Screen parent){super(Text.translatable("screen.trophies.editor"));this.parent=parent;}
    private int left(){return TrophyUi.left(this);}private int panel(){return TrophyUi.panelWidth(this);}private int top(){return 92;}private int footer(){return height-43;}
    private <T extends ClickableWidget>T addContent(T w,int y,boolean visible){addDrawableChild(w);content.add(w);baseY.add(y);baseVisible.add(visible);return w;}
    private TextFieldWidget field(int x,int y,int w,String hint,int max){TextFieldWidget f=new TextFieldWidget(textRenderer,x,y,w,23,Text.literal(hint));f.setPlaceholder(Text.literal(hint));f.setMaxLength(max);return addContent(f,y,true);}
    private TrophyButtonWidget button(int x,int y,int w,String label,net.minecraft.client.gui.widget.ButtonWidget.PressAction a,boolean visible){return addContent(TrophyButtonWidget.trophyBuilder(Text.literal(label),a).dimensions(x,y,w,23).build(),y,visible);}
    @Override protected void init(){
        clearChildren();content.clear();baseY.clear();baseVisible.clear();
        int l=left(),inner=panel()-40,gap=12,cw=(inner-gap)/2,x1=l+20,x2=x1+cw+gap,y=top();
        title=field(x1,y,cw,"Trophy name",64);description=field(x1,y+37,cw,"Description",180);
        button(x1,y+74,cw,"RARITY  •  "+RARITIES[rarity],b->{rarity=(rarity+1)%4;b.setMessage(Text.literal("RARITY  •  "+RARITIES[rarity]));},true);
        reward=field(x1,y+111,cw,"XP reward (0–10000)",6);reward.setText("25");
        button(x1,y+148,cw,"CREATE TROPHY",b->create(),true);
        button(x1,y+185,cw,"CANCEL",b->close(),true);
        button(x2,y,cw,"EVENT  •  "+EVENT_NAMES[0],b->{event1=(event1+1)%3;b.setMessage(Text.literal("EVENT  •  "+EVENT_NAMES[event1]));update();},true);
        target1=field(x2,y+37,Math.max(60,cw-86),"Choose target",100);target1.setEditable(false);
        picker1=button(x2+cw-80,y+37,80,"BROWSE",b->openPicker(0),true);
        goal1=field(x2,y+74,cw,"Required amount",7);goal1.setText("1");
        button(x2,y+111,cw,"LOGIC  •  "+(logic==0?"ALL (AND)":"ANY (OR)"),b->{logic=1-logic;b.setMessage(Text.literal("LOGIC  •  "+(logic==0?"ALL (AND)":"ANY (OR)")));},true);
        button(x2,y+148,cw,"+ ADD CONDITION",b->{second=!second;b.setMessage(Text.literal(second?"− REMOVE CONDITION":"+ ADD CONDITION"));update();},true);
        event2Button=button(x2,y+185,cw,"EVENT  •  "+EVENT_NAMES[1],b->{event2=(event2+1)%3;b.setMessage(Text.literal("EVENT  •  "+EVENT_NAMES[event2]));update();},false);
        target2=field(x2,y+222,Math.max(60,cw-86),"Choose second target",100);target2.setEditable(false);
        picker2=button(x2+cw-80,y+222,80,"BROWSE",b->openPicker(1),false);
        goal2=field(x2,y+259,cw,"Second goal",7);goal2.setText("1");
        update();
    }
    private void setVisible(ClickableWidget w,boolean v){int i=content.indexOf(w);if(i>=0)baseVisible.set(i,v);}
    private void update(){
        if(target1==null)return;boolean first=event1!=2,secondTarget=second&&event2!=2;
        setVisible(target1,first);setVisible(picker1,first);setVisible(event2Button,second);setVisible(target2,secondTarget);setVisible(picker2,secondTarget);setVisible(goal2,second);
        contentBottom=top();for(int i=0;i<content.size();i++)if(baseVisible.get(i))contentBottom=Math.max(contentBottom,baseY.get(i)+content.get(i).getHeight());
    }
    private void openPicker(int index){if(client==null)return;TextFieldWidget f=index==0?target1:target2;client.setScreen(new TrophyTargetPickerScreen(this,f.getText(),f::setText));}
    private TrophyCondition condition(int i){TrophyCondition c=new TrophyCondition();int e=i==0?event1:event2;c.event=EVENTS[e];c.target=e==2?"any":(i==0?target1:target2).getText().trim();c.goal=Integer.parseInt((i==0?goal1:goal2).getText().trim());return c;}
    private void create(){
        try{
            if(title.getText().isBlank()||description.getText().isBlank())throw new IllegalArgumentException();
            int xp=Integer.parseInt(reward.getText().trim());if(xp<0||xp>10000)throw new IllegalArgumentException();
            List<TrophyCondition> cs=new ArrayList<>();cs.add(condition(0));if(second)cs.add(condition(1));
            for(TrophyCondition c:cs)if(c.goal<1||c.goal>100000||(!c.event.equals("world_join")&&c.target.isBlank()))throw new IllegalArgumentException();
            ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(),description.getText().trim(),RARITIES[rarity],xp,logic==0?"AND":"OR",GSON.toJson(cs)));
            if(client!=null)client.setScreen(parent);
        }catch(RuntimeException e){if(client!=null&&client.player!=null)client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"),false);}
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        renderBackground(c,mx,my,delta);TrophyUi.frame(this,c,"CREATE CUSTOM TROPHY","Compact form • Scroll to reach every field");
        int l=left(),w=panel(),inner=w-40,gap=12,cw=(inner-gap)/2,x1=l+20,x2=x1+cw+gap;
        c.fill(x1,top()-8,x1+cw,height-48,TrophyUi.CARD);c.fill(x2,top()-8,x2+cw,height-48,TrophyUi.CARD);
        c.drawTextWithShadow(textRenderer,"TROPHY DETAILS",x1+9,top()-1,TrophyUi.GOLD);c.drawTextWithShadow(textRenderer,"CONDITIONS",x2+9,top()-1,TrophyUi.GOLD);
        int bottom=footer()-5,max=Math.max(0,contentBottom-bottom);scroll=Math.max(0,Math.min(scroll,max));
        c.enableScissor(l+12,top()+18,l+w-12,bottom);
        for(int i=0;i<content.size();i++){ClickableWidget a=content.get(i);int yy=baseY.get(i)-scroll;a.setY(yy);a.visible=baseVisible.get(i)&&yy>=top()+18&&yy+a.getHeight()<=bottom;}
        super.render(c,mx,my,delta);c.disableScissor();
        c.fill(l+12,footer()-3,l+w-12,footer()-1,TrophyUi.EDGE);
    }
    @Override public boolean mouseScrolled(double x,double y,double h,double amount){if(x>=left()&&x<=left()+panel()&&y>=top()&&y<footer()){scroll=Math.max(0,scroll+(amount<0?12:-12));return true;}return super.mouseScrolled(x,y,h,amount);}
    @Override public void close(){if(client!=null)client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
}
