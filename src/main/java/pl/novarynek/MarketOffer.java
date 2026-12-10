package pl.novarynek;

import net.minecraft.item.ItemStack;

public record MarketOffer(String seller, long price, ItemStack stack) { }
