package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.lang.reflect.Method;
import java.util.*;

final class CuriosCompat {
    private static final String API="top.theillusivec4.curios.api.CuriosApi";
    private static final String HANDLER="top.theillusivec4.curios.api.type.capability.ICuriosItemHandler";
    private static final String STACKS="top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler";
    private static final String ITEM_HANDLER="net.minecraftforge.items.IItemHandler";
    private static final String MODIFIABLE="net.minecraftforge.items.IItemHandlerModifiable";
    private CuriosCompat(){}
    private static Object invoke(String type,Object target,String method,Class<?>[] signature,Object... args)throws Exception{
        return Class.forName(type).getMethod(method,signature).invoke(target,args);
    }
    private static Object handler(LivingEntity entity){
        try{
            Object lazy=Class.forName(API).getMethod("getCuriosInventory",LivingEntity.class).invoke(null,entity);
            Object optional=invoke("net.minecraftforge.common.util.LazyOptional",lazy,"resolve",new Class<?>[0]);
            return ((Optional<?>)optional).orElse(null);
        }catch(Throwable ignored){return null;}
    }
    private static Object stacks(Object root,String slot)throws Exception{
        Object optional=invoke(HANDLER,root,"getStacksHandler",new Class<?>[]{String.class},slot);
        Object sh=((Optional<?>)optional).orElse(null);
        return sh==null?null:invoke(STACKS,sh,"getStacks",new Class<?>[0]);
    }
    static int countItem(LivingEntity entity,String slot,net.minecraft.world.item.Item item){
        Object root=handler(entity);if(root==null)return 0;
        try{
            Object inv=stacks(root,slot);if(inv==null)return 0;
            int n=(int)invoke(ITEM_HANDLER,inv,"getSlots",new Class<?>[0]);
            int count=0;
            for(int i=0;i<n;i++){
                ItemStack stack=(ItemStack)invoke(ITEM_HANDLER,inv,"getStackInSlot",new Class<?>[]{int.class},i);
                if(stack.is(item))count+=stack.getCount();
            }
            return count;
        }catch(Throwable ignored){return 0;}
    }
    static boolean hasItem(LivingEntity entity,String slot,net.minecraft.world.item.Item item){
        return countItem(entity,slot,item)>0;
    }
    static List<CompoundTag> saveAll(LivingEntity entity){
        List<CompoundTag> out=new ArrayList<>();Object root=handler(entity);if(root==null)return out;
        try{
            Object curios=invoke(HANDLER,root,"getCurios",new Class<?>[0]);
            if(!(curios instanceof Map<?,?> map))return out;
            for(var entry:map.entrySet()){
                String id=String.valueOf(entry.getKey());Object inv=invoke(STACKS,entry.getValue(),"getStacks",new Class<?>[0]);
                int n=(int)invoke(ITEM_HANDLER,inv,"getSlots",new Class<?>[0]);
                for(int i=0;i<n;i++){ItemStack s=(ItemStack)invoke(ITEM_HANDLER,inv,"getStackInSlot",new Class<?>[]{int.class},i);if(!s.isEmpty()){
                    CompoundTag t=new CompoundTag();t.putString("Identifier",id);t.putInt("Slot",i);t.put("Stack",s.save(new CompoundTag()));out.add(t);
                }}
            }
        }catch(Throwable ignored){}return out;
    }
    static void restore(LivingEntity entity,List<CompoundTag> saved){
        Object root=handler(entity);if(root==null)return;
        for(CompoundTag t:saved)try{
            Object inv=stacks(root,t.getString("Identifier"));if(inv==null)continue;int i=t.getInt("Slot");
            int n=(int)invoke(ITEM_HANDLER,inv,"getSlots",new Class<?>[0]);
            if(i>=0&&i<n)invoke(MODIFIABLE,inv,"setStackInSlot",new Class<?>[]{int.class,ItemStack.class},i,ItemStack.of(t.getCompound("Stack")));
        }catch(Throwable ignored){}
    }
}