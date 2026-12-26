package dev.nightshade.client;

public class Module {
 public enum Category { COMBAT, RENDER, MOVEMENT, PLAYER, WORLD, MISC }
 private final String name, description; private final Category category; private boolean enabled;
 public Module(String name,String description,Category category){this.name=name;this.description=description;this.category=category;}
 public String name(){return name;} public String description(){return description;} public Category category(){return category;} public boolean enabled(){return enabled;}
 public void toggle(){setEnabled(!enabled);} public void setEnabled(boolean value){if(enabled==value)return;enabled=value;if(value)onEnable();else onDisable();}
 protected void onEnable(){} protected void onDisable(){}
}
