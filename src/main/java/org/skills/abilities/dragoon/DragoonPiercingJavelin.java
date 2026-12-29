package org.skills.abilities.dragoon;

import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.particles.ParticleDisplay;
import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.skills.abilities.AbilityContext;
import org.skills.abilities.InstantActiveAbility;
import org.skills.main.SkillsPro;
import org.skills.managers.DamageManager;
import org.skills.utils.EntityUtil;

import java.util.HashSet;
import java.util.Set;

public class DragoonPiercingJavelin extends InstantActiveAbility {

    public DragoonPiercingJavelin() {
        super("Dragoon", "piercing_javelin");
        setPvPBased(true);
    }

    @Override
    public void useSkill(AbilityContext context) {
        Player player = context.getPlayer();
        double rawDmg = context.getScaling("damage");
        final double damage = (rawDmg > 0 ? rawDmg : 7.0) * DragoonPassive.getMomentumDamageMultiplier(player);
        double rawRange = context.getScaling("range");
        final double range = rawRange > 0 ? rawRange : 28.0;
        double rawPierce = context.getScaling("pierce");
        final int maxPierce = (int) Math.max(1, rawPierce > 0 ? rawPierce : 3);

        Location eye = player.getEyeLocation();
        final Vector dir = eye.getDirection().normalize();
        Location spawnLoc = eye.clone().add(dir.clone().multiply(0.8));
        spawnLoc.setDirection(dir);

        ItemDisplay javelin = (ItemDisplay) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.ITEM_DISPLAY);
        ItemStack spearItem = XMaterial.DIAMOND_SPEAR.parseItem();
        if (spearItem != null) javelin.setItemStack(spearItem);
        javelin.setGlowing(true);
        javelin.setGlowColorOverride(Color.fromRGB(255, 215, 90));
        javelin.setBrightness(new Display.Brightness(15, 15));
        javelin.setTeleportDuration(1);
        javelin.setTransformation(new Transformation(
                new Vector3f(0f, 0f, 0f),
                new AxisAngle4f((float) (Math.PI / 4.0), 1f, 0f, 0f),
                new Vector3f(1.1f, 1.1f, 1.1f),
                new AxisAngle4f(0f, 0f, 1f, 0f)
        ));

        XSound.ITEM_TRIDENT_THROW.record().withPitch(1.3f).soundPlayer().atLocation(spawnLoc).play();
        ParticleDisplay trail = ParticleDisplay.of(XParticle.END_ROD).withCount(1).withExtra(0.01);
        ParticleDisplay crit = ParticleDisplay.of(XParticle.CRIT).withCount(6).offset(0.3).withExtra(0.1);

        final double stepSize = 1.45;
        final int maxSteps = (int) Math.ceil(range / stepSize);
        final Set<Integer> hitIds = new HashSet<>();

        new BukkitRunnable() {
            int step = 0;
            final Location current = spawnLoc.clone();

            @Override
            public void run() {
                if (!javelin.isValid() || javelin.isDead() || step >= maxSteps || hitIds.size() >= maxPierce) {
                    if (javelin.isValid()) javelin.remove();
                    cancel();
                    return;
                }

                current.add(dir.clone().multiply(stepSize));
                if (current.getBlock().getType().isSolid()) {
                    crit.spawn(current);
                    XSound.ITEM_TRIDENT_HIT_GROUND.record().withPitch(1.2f).soundPlayer().atLocation(current).play();
                    javelin.remove();
                    cancel();
                    return;
                }

                javelin.teleport(current);
                trail.spawn(current);

                World world = current.getWorld();
                if (world != null) {
                    for (Entity entity : world.getNearbyEntities(current, 1.1, 1.1, 1.1)) {
                        if (EntityUtil.filterEntity(player, entity)) continue;
                        if (!hitIds.add(entity.getEntityId())) continue;

                        LivingEntity living = (LivingEntity) entity;
                        DamageManager.damage(living, player, damage);
                        if (XPotion.SLOWNESS.isSupported()) {
                            PotionEffect slow = XPotion.SLOWNESS.buildPotionEffect(40, 1);
                            if (slow != null) living.addPotionEffect(slow);
                        }
                        crit.spawn(current);
                        XSound.ITEM_TRIDENT_HIT.record().withPitch(1.25f).soundPlayer().atLocation(current).play();
                        DragoonPassive.addMomentum(player, 10.0);

                        if (hitIds.size() >= maxPierce) {
                            javelin.remove();
                            cancel();
                            return;
                        }
                    }
                }
                step++;
            }
        }.runTaskTimer(SkillsPro.get(), 1L, 1L);
    }
}
