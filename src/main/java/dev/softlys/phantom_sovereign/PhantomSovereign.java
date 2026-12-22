package dev.softlys.phantom_sovereign;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.*;

@Mod(PhantomSovereign.ID)
@GameTestHolder(PhantomSovereign.ID)
@PrefixGameTestTemplate(false)
public final class PhantomSovereign {
    public static final String ID = "phantom_sovereign";
    private static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS =
        DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    private static final RegistryObject<net.minecraft.sounds.SoundEvent> SIGNAL =
        SOUNDS.register("signal", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID, "signal")));

    private static void signal(Entity source) {
        source.level().playSound(null, source.blockPosition(), SIGNAL.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, .65f, 1f);
    }

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final RegistryObject<Item> WRAITH_SIGIL = ITEMS.register("wraith_sigil", () -> new Item(new Item.Properties()));
    static final RegistryObject<Item> SOULBOUND_CORE = ITEMS.register("soulbound_core", () -> new Item(new Item.Properties().stacksTo(1)));

    public PhantomSovereign(FMLJavaModLoadingContext context) {
        ITEMS.register(context.getModEventBus());
        SOUNDS.register(context.getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
    }

    static final String STAGE=ID+"_stage", RESUME=ID+"_resume";
    static final int[] HEALTH={0,150,220,400};
    static final String[] NAMES={"","Guardian Wraith","Mighty Spirit","Phantom Sovereign"};

    static void phase(WitherSkeleton boss,int stage){
        var world=boss.level();
        boss.getPersistentData().putInt(STAGE,stage);
        boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(HEALTH[stage]);
        boss.setHealth(HEALTH[stage]);
        boss.setCustomName(Component.literal(NAMES[stage]));
        boss.setCustomNameVisible(true);
        boss.setPersistenceRequired();
        boss.removeEffect(MobEffects.INVISIBILITY);
        signal(boss);
        if(stage==1)return;
        boss.setInvulnerable(true);
        boss.setNoAi(true);
        boss.getPersistentData().putLong(RESUME,world.getGameTime()+200);
        for(Player p:world.getEntitiesOfClass(Player.class,boss.getBoundingBox().inflate(16))){
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,200,1));
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,1));
            p.displayClientMessage(Component.literal(NAMES[stage]+" awakens in ten seconds"),true);
        }
    }

    static boolean rite(ServerLevel world,BlockPos center){
        if(!world.getBlockState(center).is(Blocks.CHISELED_STONE_BRICKS))return false;
        for(int dx:new int[]{-3,3})for(int dz:new int[]{-3,3})
            if(!world.getBlockState(center.offset(dx,1,dz)).is(Blocks.SOUL_LANTERN))return false;
        return true;
    }

    @SubscribeEvent
    public void invoke(PlayerInteractEvent.RightClickBlock e){
        if(!e.getItemStack().is(WRAITH_SIGIL.get()))return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        ServerLevel world=p.serverLevel();
        BlockPos center=e.getPos();
        if(!p.mayBuild() || !world.mayInteract(p,center) || world.getDifficulty()==Difficulty.PEACEFUL)return;
        if(world.dimension()!=net.minecraft.world.level.Level.OVERWORLD || !world.isNight()
            || world.getMoonPhase()!=0 || !rite(world,center)){
            p.displayClientMessage(Component.literal("Requires a full moon and four corner soul lanterns."),true);
            return;
        }
        if(!world.getEntitiesOfClass(WitherSkeleton.class,p.getBoundingBox().inflate(32),
            b->b.getPersistentData().contains(STAGE)).isEmpty())return;
        WitherSkeleton boss=EntityType.WITHER_SKELETON.create(world);
        if(boss==null)return;
        boss.moveTo(center.above(),0,0);
        if(!world.noCollision(boss))return;
        boss.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.STONE_SWORD));
        phase(boss,1);
        if(world.addFreshEntity(boss) && !p.isCreative()) e.getItemStack().shrink(1);
    }

    @SubscribeEvent
    public void defeat(LivingDeathEvent e){
        if(!(e.getEntity() instanceof WitherSkeleton boss) || boss.level().isClientSide)return;
        int stage=boss.getPersistentData().getInt(STAGE);
        if(stage==0 || e.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL))return;
        if(stage<3){
            e.setCanceled(true);
            phase(boss,stage+1);
        }else boss.spawnAtLocation(SOULBOUND_CORE.get());
    }

    @SubscribeEvent
    public void repel(LivingHurtEvent e){
        if(e.getSource().getDirectEntity() instanceof WitherSkeleton w && w.getPersistentData().getInt(STAGE)==1){
            LivingEntity v=e.getEntity();
            v.knockback(1,w.getX()-v.getX(),w.getZ()-v.getZ());
        }
    }

    @SubscribeEvent
    public void encounter(LivingEvent.LivingTickEvent e){
        if(!(e.getEntity() instanceof WitherSkeleton b) || !(b.level() instanceof ServerLevel w) || !b.isAlive())return;
        int stage=b.getPersistentData().getInt(STAGE);
        if(stage==0)return;
        if(b.getPersistentData().contains(RESUME)){
            if(w.getGameTime()<b.getPersistentData().getLong(RESUME)){
                if(b.tickCount%5==0)w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,b.getX(),b.getY()+1,b.getZ(),8,.6,.8,.6,.01);
                return;
            }
            b.setInvulnerable(false);
            b.setNoAi(false);
            b.getPersistentData().remove(RESUME);
        }
        LivingEntity target=b.getTarget();
        if(target==null)return;
        if(stage==2 && b.tickCount%200==0){
            b.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,40));
            if(b.tickCount%400==0)for(int side:new int[]{-1,1}){
                Vex v=EntityType.VEX.create(w);
                if(v!=null){
                    v.setPos(b.getX()+side,b.getY()+1,b.getZ());
                    v.setLimitedLife(200);
                    v.setTarget(target);
                    v.setOwner(b);
                    w.addFreshEntity(v);
                }
            }
        }
        if(stage==3 && b.tickCount%300==260){
            signal(b);
            b.getPersistentData().putLong(ID+"_mark",w.getGameTime()+40);
            for(ServerPlayer p:w.getEntitiesOfClass(ServerPlayer.class,b.getBoundingBox().inflate(10)))
                if(!p.isSpectator() && !p.isCreative() && p.distanceToSqr(b)<=100 && b.hasLineOfSight(p))
                    p.displayClientMessage(Component.literal("Soul mark in 2s | Raise shield or break sight"),true);
        }
        if(stage==3 && b.tickCount%100==0){
            var jump=target.position().subtract(b.position()).normalize();
            b.setDeltaMovement(jump.x*.75,.55,jump.z*.75);
            b.hurtMarked=true;
            if(b.tickCount%300==0 && b.getPersistentData().getLong(ID+"_mark")==w.getGameTime())for(ServerPlayer p:w.getEntitiesOfClass(ServerPlayer.class,b.getBoundingBox().inflate(10))){
                if(!p.isBlocking() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(b)<=100 && b.hasLineOfSight(p))
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,200,2));
            }
        }
    }

    @SubscribeEvent
    public void core(TickEvent.PlayerTickEvent e){
        if(e.phase==TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount%20==0
            && p.getOffhandItem().is(SOULBOUND_CORE.get()) && p.getHealth()<p.getMaxHealth()/2)
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,50));
    }

    @GameTest(template = "empty")
    public static void phaseTransitions(GameTestHelper test) {
        WitherSkeleton b=test.spawn(EntityType.WITHER_SKELETON,2,1,2);
        phase(b,1);
        test.assertTrue(b.getHealth()==150,"Initial health");
        for(int expected:new int[]{220,400}){
            var event=new LivingDeathEvent(b,b.damageSources().generic());
            MinecraftForge.EVENT_BUS.post(event);
            test.assertTrue(event.isCanceled() && b.getHealth()==expected && b.isInvulnerable(),"Recovery window");
        }
        var end=new LivingDeathEvent(b,b.damageSources().generic());
        MinecraftForge.EVENT_BUS.post(end);
        test.assertTrue(!end.isCanceled(),"Boss cannot die");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void rejectIncompleteRitual(GameTestHelper test) {
        BlockPos center=test.absolutePos(new BlockPos(2,1,2));
        test.getLevel().setBlockAndUpdate(center,Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        test.assertTrue(!rite(test.getLevel(),center),"Missing lanterns accepted");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void adminRemoval(GameTestHelper test) {
        WitherSkeleton b=test.spawn(EntityType.WITHER_SKELETON,2,1,2);
        phase(b,1);
        var event=new LivingDeathEvent(b,b.damageSources().genericKill());
        MinecraftForge.EVENT_BUS.post(event);
        test.assertTrue(!event.isCanceled(),"Administrative removal restarted the fight");
        test.succeed();
    }
}
