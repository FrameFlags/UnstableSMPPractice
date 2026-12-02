package com.frameflags.unstablesmppractice.primebot.capability;

import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.Set;

public interface ItemCapabilityProvider {

    Identifier getId();

    int getPriority();

    boolean supports(ItemStack stack);

    Set<ItemCapability> getCapabilities(ItemStack stack, ItemDescriptorContext context);
}
