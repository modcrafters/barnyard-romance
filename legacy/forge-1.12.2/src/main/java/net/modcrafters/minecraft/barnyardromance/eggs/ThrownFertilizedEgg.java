package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

// A thrown fertilized egg. 1.12.2's thrown egg keeps no item, so this one carries the stack, for its parents and its
// species. It cracks like vanilla's, and only ThrownEggs decides whether a chick comes out.
public class ThrownFertilizedEgg extends EntityEgg {
    private ItemStack egg = ItemStack.EMPTY;

    public ThrownFertilizedEgg(World world) {
        super(world);
    }

    public ThrownFertilizedEgg(World world, EntityLivingBase thrower, ItemStack egg) {
        super(world, thrower);
        this.egg = egg;
    }

    public ItemStack egg() {
        return egg;
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (result.entityHit != null) {
            result.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()), 0.0F);
        }
        if (!world.isRemote) {
            ThrownEggs.land(world, posX, posY, posZ, egg, rand);
            world.setEntityState(this, (byte) 3);
            setDead();
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        if (!egg.isEmpty()) {
            compound.setTag("Item", egg.writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        egg = compound.hasKey("Item", 10) ? new ItemStack(compound.getCompoundTag("Item")) : ItemStack.EMPTY;
    }
}
