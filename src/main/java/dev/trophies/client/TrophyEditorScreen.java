package dev.trophies.client;
import com.google.gson.Gson;
import dev.trophies.network.TrophyCreatePayload;
import dev.trophies.progress.TrophyCondition;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
public final class TrophyEditorScreen extends Screen {
 private static final Gson GSON=new Gson();private static final String[] EVENTS={"block_break","entity_kill","world_join"},EVENT_LABELS={"Blocks Mined","Mobs Defeated","World Joined"},RARITIES={"BRONZE","SILVER","GOLD","PLATINUM"},RARITY_LABELS={"Bronze","Silver","Gold","Platinum"};
 private final Screen parent;private final List<ClickableWidget> scrolling=new ArrayList<>();private final List<Integer> baseY=new ArrayList<>();
 private TextFieldWidget title,description,reward,target1,goal1,target2,goal2;private ButtonWidget event1Button,event2Button,target1Button,target2Button,rarityButton,modeButton,addConditionButton;private int event1Index,event2Index,rarityIndex,modeIndex,scroll,contentHeight;private boolean secondCondition;
 public TrophyEditorScreen(Screen parent){super(Text.translatable("screen.trophies.editor"));this.parent=parent;}
 private int panelWidth(){return Math.min(1480,width-40);}
 private <T extends ClickableWidget>T addScroll(T w,int y){addDrawableChild(w);scrolling.add(w);baseY.add(y);return w;}
 private TextFieldWidget field(int x,int y,int w,String hint,int max){TextFieldWidget f=new TextFieldWidget(textRenderer,x,y,w,30,Text.literal(hint));f.setPlaceholder(Text.literal(hint));f.setMaxLength(max);return addScroll(f,y);}
 private Text eventText(int i){int e=i==0?event1Index:event2Index;return Text.literal((i==0?"CONDITION 01 / ":"CONDITION 02 / ")+EVENT_LABELS[e]);}
 private Text rarityText(){return Text.literal("RARITY / "+RARITY_LABELS[rarityIndex]);}
 private Text modeText(){return Text.literal("LOGIC / "+(modeIndex==0?"ALL CONDITIONS (AND)":"ANY CONDITION (OR)"));}
 @Override protected void init(){scrolling.clear();baseY.clear();int panel=panelWidth(),left=(width-panel)/2,inner=panel-64,gap=34,col=(inner-gap)/2,x1=left+32,x2=x1+col+gap,y=126;
 title=field(x1,y,col,"Trophy name",48);description=field(x1,y+76,col,"Short description",160);
 rarityButton=addScroll(TrophyButtonWidget.trophyBuilder(rarityText(),b->{rarityIndex=(rarityIndex+1)%4;b.setMessage(rarityText());}).dimensions(x1,y+152,col,38).build(),y+152);
 reward=field(x1,y+228,col,"XP Reward (0 - 10000)",6);reward.setText("25");
 event1Button=addScroll(TrophyButtonWidget.trophyBuilder(eventText(0),b->{event1Index=(event1Index+1)%3;b.setMessage(eventText(0));updateTargetVisibility();}).dimensions(x2,y,col,38).build(),y);
 target1=field(x2,y+52,col-132,"Selected block / mob",100);target1.setEditable(false);
 target1Button=addScroll(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.open"),b->openPicker(0)).dimensions(x2+col-122,y+52,122,30).build(),y+52);
 goal1=field(x2,y+96,col,"Goal",7);goal1.setText("1");
 modeButton=addScroll(TrophyButtonWidget.trophyBuilder(modeText(),b->{modeIndex=1-modeIndex;b.setMessage(modeText());}).dimensions(x2,y+146,col,38).build(),y+146);
 addConditionButton=addScroll(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.add_condition"),b->{secondCondition=!secondCondition;updateTargetVisibility();}).dimensions(x2,y+196,col,38).build(),y+196);
 event2Button=addScroll(TrophyButtonWidget.trophyBuilder(eventText(1),b->{event2Index=(event2Index+1)%3;b.setMessage(eventText(1));updateTargetVisibility();}).dimensions(x2,y+258,col,38).build(),y+258);
 target2=field(x2,y+310,col-132,"Selected block / mob",100);target2.setEditable(false);
 target2Button=addScroll(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.picker.open"),b->openPicker(1)).dimensions(x2+col-122,y+310,122,30).build(),y+310);
 goal2=field(x2,y+354,col,"Goal",7);goal2.setText("1");
 int fy=height-44;addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("screen.trophies.editor.create"),b->create()).dimensions(left+32,fy,col,32).build());addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.back"),b->close()).dimensions(x2,fy,col,32).build());updateTargetVisibility();}
 private void updateTargetVisibility(){if(target1==null)return;boolean first=event1Index!=2;target1.visible=first;target1Button.visible=first;if(event2Button!=null){event2Button.visible=secondCondition;boolean second=secondCondition&&event2Index!=2;target2.visible=second;target2Button.visible=second;goal2.visible=secondCondition;}if(addConditionButton!=null)addConditionButton.setMessage(Text.translatable(secondCondition?"screen.trophies.editor.remove_condition":"screen.trophies.editor.add_condition"));contentHeight=secondCondition?394:268;}
 private void openPicker(int i){if(client==null)return;TextFieldWidget f=i==0?target1:target2;client.setScreen(new TrophyTargetPickerScreen(this,f.getText(),id->f.setText(id)));}
 private TrophyCondition condition(int i){TrophyCondition c=new TrophyCondition();int e=i==0?event1Index:event2Index;c.event=EVENTS[e];c.target=e==2?"any":(i==0?target1:target2).getText().trim();c.goal=Integer.parseInt((i==0?goal1:goal2).getText().trim());return c;}
 private void create(){try{if(title.getText().isBlank()||description.getText().isBlank())throw new IllegalArgumentException();int xp=Integer.parseInt(reward.getText().trim());if(xp<0||xp>10000)throw new IllegalArgumentException();List<TrophyCondition> cs=new ArrayList<>();cs.add(condition(0));if(secondCondition)cs.add(condition(1));for(TrophyCondition c:cs)if(c.goal<1||c.goal>100000||(!c.event.equals("world_join")&&c.target.isBlank()))throw new IllegalArgumentException();ClientPlayNetworking.send(new TrophyCreatePayload(title.getText().trim(),description.getText().trim(),RARITIES[rarityIndex],xp,modeIndex==0?"AND":"OR",GSON.toJson(cs)));if(client!=null)client.setScreen(parent);}catch(RuntimeException ex){if(client!=null&&client.player!=null)client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"),false);}}
 @Override public void render(DrawContext c,int mx,int my,float delta){renderBackground(c,mx,my,delta);int panel=panelWidth(),left=(width-panel)/2;c.fill(left,14,left+panel,height-10,0xF0101723);c.fill(left,14,left+panel,18,0xFFFFC857);c.drawCenteredTextWithShadow(textRenderer,Text.literal("CreateCustomTrophy"),width/2,30,0xFFFFD36B);c.drawTextWithShadow(textRenderer,Text.literal("TROPHY DETAILS"),left+32,92,0xFFB8C4D3);c.drawTextWithShadow(textRenderer,Text.literal("CONDITIONS"),left+panel/2+20,92,0xFFB8C4D3);
 int top=116,bottom=height-56,max=Math.max(0,contentHeight-(bottom-top));scroll=Math.max(0,Math.min(scroll,max));for(int i=0;i<scrolling.size();i++){ClickableWidget w=scrolling.get(i);int y=baseY.get(i)-scroll;w.setY(y);w.visible=y>=top&&y+w.getHeight()<=bottom;}super.render(c,mx,my,delta);}
 @Override public boolean mouseScrolled(double x,double y,double h,double amount){int panel=panelWidth(),left=(width-panel)/2;if(x>=left&&x<=left+panel&&y>=110&&y<=height-56){scroll=Math.max(0,scroll+(amount<0?32:-32));return true;}return super.mouseScrolled(x,y,h,amount);}
 @Override public void close(){if(client!=null)client.setScreen(parent);}@Override public boolean shouldPause(){return false;}
}