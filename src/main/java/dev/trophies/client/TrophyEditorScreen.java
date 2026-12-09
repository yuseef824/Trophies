package dev.trophies.client;
import dev.trophies.network.TrophyCreatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
public final class TrophyEditorScreen extends Screen {
 private final Screen parent;
 private TextFieldWidget title,description,target1,goal1,target2,goal2,reward;
 private int event1Index,event2Index,rarityIndex,modeIndex;
 private boolean secondCondition;
 private static final String[] EVENTS={"block_break","entity_kill","world_join"};
 private static final String[] EVENT_LABELS={"Break block","Defeat mob","Join world"};
 private static final String[] RARITIES={"BRONZE","SILVER","GOLD","PLATINUM"};
 private static final String[] RARITY_LABELS={"Bronze","Silver","Gold","Platinum"};
 private ButtonWidget event1Button,event2Button,rarityButton,modeButton;
 public TrophyEditorScreen(Screen parent){super(Text.translatable("screen.trophies.editor"));this.parent=parent;}
 @Override protected void init(){
  int x=width/2-145,y=42;
  title=field(x,y,290,"Trophy title",40);y+=27;
  description=field(x,y,290,"Description",100);y+=34;
  event1Button=addDrawableChild(ButtonWidget.builder(eventText(0),b->{event1Index=(event1Index+1)%3;b.setMessage(eventText(0));}).dimensions(x,y,140,20).build());
  target1=field(x+150,y,140,"Target ID / any",80);y+=24;
  goal1=field(x,y,140,"Condition 1 count",6);goal1.setText("1");y+=29;
  addDrawableChild(ButtonWidget.builder(Text.literal("+ Add second condition"),b->{secondCondition=!secondCondition;b.setMessage(Text.literal(secondCondition?"− Remove second condition":"+ Add second condition"));updateSecondVisibility();}).dimensions(x,y,290,20).build());y+=27;
  event2Button=addDrawableChild(ButtonWidget.builder(eventText(1),b->{event2Index=(event2Index+1)%3;b.setMessage(eventText(1));}).dimensions(x,y,140,20).build());
  target2=field(x+150,y,140,"Target ID / any",80);y+=24;
  goal2=field(x,y,140,"Condition 2 count",6);goal2.setText("1");y+=28;updateSecondVisibility();
  reward=field(x,y,290,"XP reward (0-10000)",6);reward.setText("25");y+=27;
  rarityButton=addDrawableChild(ButtonWidget.builder(rarityText(),b->{rarityIndex=(rarityIndex+1)%4;b.setMessage(rarityText());}).dimensions(x,y,140,20).build());
  modeButton=addDrawableChild(ButtonWidget.builder(modeText(),b->{modeIndex=1-modeIndex;b.setMessage(modeText());}).dimensions(x+150,y,140,20).build());y+=27;
  addDrawableChild(ButtonWidget.builder(Text.translatable("screen.trophies.editor.create"),b->create()).dimensions(x,y,140,22).build());
  addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cancel"),b->close()).dimensions(x+150,y,140,22).build());
 }
 private TextFieldWidget field(int x,int y,int w,String hint,int max){TextFieldWidget f=new TextFieldWidget(textRenderer,x,y,w,20,Text.literal(hint));f.setPlaceholder(Text.literal(hint));f.setMaxLength(max);addDrawableChild(f);return f;}
 private Text eventText(int i){return Text.literal((i==0?"1. ":"2. ")+EVENT_LABELS[i==0?event1Index:event2Index]);}
 private Text rarityText(){return Text.literal("Rarity: "+RARITY_LABELS[rarityIndex]);}
 private Text modeText(){return Text.literal("Logic: "+(modeIndex==0?"AND":"OR"));}
 private void updateSecondVisibility(){if(event2Button==null)return;event2Button.visible=secondCondition;target2.visible=secondCondition;goal2.visible=secondCondition;}
 private String targetValue(int i){String v=(i==0?target1:target2).getText().trim();return EVENTS[i==0?event1Index:event2Index].equals("world_join")?"any":v;}
 private void create(){try{
  int xp=Integer.parseInt(reward.getText()),g1=Integer.parseInt(goal1.getText()),g2=secondCondition?Integer.parseInt(goal2.getText()):1;
  ClientPlayNetworking.send(new TrophyCreatePayload(title.getText(),description.getText(),RARITIES[rarityIndex],xp,modeIndex==0?"AND":"OR",
   EVENTS[event1Index],targetValue(0),g1,secondCondition?EVENTS[event2Index]:"",secondCondition?targetValue(1):"",g2));
  if(client!=null)client.setScreen(parent);
 }catch(NumberFormatException ignored){if(client!=null&&client.player!=null)client.player.sendMessage(Text.translatable("screen.trophies.editor.invalid_numbers"),false);}}
 @Override public void render(DrawContext c,int mx,int my,float d){renderBackground(c,mx,my,d);c.drawCenteredTextWithShadow(textRenderer,Text.translatable("screen.trophies.editor.heading"),width/2,20,0xFFFFD76A);c.drawTextWithShadow(textRenderer,Text.literal("Condition 1"),width/2-145,75,0xFF9ED8FF);if(secondCondition)c.drawTextWithShadow(textRenderer,Text.literal("Condition 2"),width/2-145,165,0xFF9ED8FF);super.render(c,mx,my,d);}
 @Override public void close(){if(client!=null)client.setScreen(parent);}
 @Override public boolean shouldPause(){return false;}
}