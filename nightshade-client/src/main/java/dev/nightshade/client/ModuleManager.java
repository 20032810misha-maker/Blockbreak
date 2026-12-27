package dev.nightshade.client;
import java.util.*;
public final class ModuleManager {
 private final List<Module> modules=new ArrayList<>();
 public ModuleManager(){
  register(new Module("ESP","Entity highlighting and box overlay",Module.Category.RENDER));
  register(new Module("Tracers","Lines toward selected entities",Module.Category.RENDER));
  register(new BlockEspModule());
  register(new Module("Freecam","Detach camera from player",Module.Category.MOVEMENT));
  register(new Module("Mouse Tweaks","Improved inventory mouse interactions",Module.Category.MISC));
 }
 public void register(Module module){modules.add(Objects.requireNonNull(module));}
 public Optional<Module> find(String name){return modules.stream().filter(m->m.name().equalsIgnoreCase(name)).findFirst();}
 public List<Module> all(){return Collections.unmodifiableList(modules);}
 public List<Module> in(Module.Category category){return modules.stream().filter(m->m.category()==category).toList();}
}
