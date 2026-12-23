package net.sodiumzh.nff.girls.item.bauble;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.sodiumzh.nfu.function.UnaryOperatorOneArg;
import net.sodiumzh.nfu.item.bauble.*;
import net.sodiumzh.nfu.util.NFUMathStatics;
import net.sodiumzh.nfu.util.NFUResourceLocation;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Base class for NFF-Girls baubles that are their own dedicated {@link Item} class, implementing
 * {@link INFFGirlsBauble} on top of NFU-Library's {@link DedicatedBaubleItem}. The bauble's
 * {@link NFFGirlsBaubleProperties} are lazily loaded (since items are registered in the Forge registry
 * phase, while properties depend on NFU registries), on bauble registration in common setup on both sides.
 */
public class NFFGirlsDedicatedBaubleItem extends DedicatedBaubleItem implements INFFGirlsBauble
{
	private final ResourceLocation categoryKey;
	private final int tier;
	private final int rarityTier;
    // For lazy-loading properties. Items are registered on Forge registry phase,
    // and properties are loaded on bauble registration (common setup)
    private final Supplier<NFFGirlsBaubleProperties> propertiesProvider;
	@Nullable
    private NFFGirlsBaubleProperties propertiesInstance = null;

	/** additionalKey uses ResourceLocation format. */
	public NFFGirlsDedicatedBaubleItem(
		ResourceLocation categoryKey,
		int tier,
		int rarityTier,
		Item.Properties pProperties,
		Supplier<NFFGirlsBaubleProperties> propertiesProvider)
	{
		super(pProperties);
		if (tier <= 0)
			throw new IllegalArgumentException("NFFGirlsDedicatedBaubleItem tier must be positive (not supporting 0).");
		this.categoryKey = categoryKey;
		this.tier = tier;
		this.rarityTier = rarityTier;
        this.propertiesProvider = propertiesProvider;
	}

	/**
	 * Get the tier suffix (e.g. {@code "_ii"}) appended to the category name to build the registry name
	 * for this instance's {@link #getTier()}. Empty for tier 1.
	 */
	public String getTierSuffix()
	{
		if (this.getTier() == 1)
			return "";
		return "_" + NFUMathStatics.intToRoman(this.getTier()).toLowerCase(Locale.ENGLISH);
	}

	/**
	 * Get the tier suffix (e.g. {@code "_ii"}) appended to the category name to build the registry name
	 * for the given tier. Empty for tier 1.
	 */
	public static String getTierSuffix(int tier)
	{
		if (tier == 1)
			return "";
		return "_" + NFUMathStatics.intToRoman(tier).toLowerCase(Locale.ENGLISH);
	}

	@Override
	public ResourceLocation getCategoryKey() {
		return this.categoryKey;
	}

	@Override
	public int getTier() {
		return this.tier;
	}

	public int getRarityTier() {
		return this.rarityTier;
	}

    @Override
    public NFFGirlsBaubleProperties getProperties() {
		if (this.propertiesInstance == null)
			throw new IllegalStateException("NFFGirlsDedicatedBaubleItem not loaded.");
        return this.propertiesInstance;
    }

	/**
	 * Load bauble properties. Invoked on bauble registration in common setup (on both sides), before this item
	 * is registered to the NFU bauble registry. Properties are loaded only once.
	 */
    public void loadProperties() {
		if (this.propertiesInstance != null)
			return;
		this.propertiesInstance = propertiesProvider.get();
		if (this.propertiesInstance == null)
			throw new NullPointerException("NFFGirlsDedicatedBaubleItem properties supplier returned null.");
    }

    // IBaubleRegistryEntry interface //
    @Override
    public void slotTick(BaubleProcessingArgs args) {
        this.getProperties().getTickActionProperties(args)
			.forEach(prop -> prop.action().accept(args));
    }

    @Override
    public BaubleAttributeModifier[] getRepeatableModifiers(BaubleProcessingArgs baubleProcessingArgs) {
        // Applying conditions are checked by modifiers per tick
        return this.getProperties().getModifierProperties(null).stream()
			.filter(NFFGirlsBaubleProperties.ModifierProperty::repeatable)
            .map(NFFGirlsBaubleProperties.ModifierProperty::createModifier)
			.toArray(BaubleAttributeModifier[]::new);
    }

    @Override
    public BaubleAttributeModifier[] getUnrepeatableModifiers(Mob mob) {
		// Applying conditions are checked by modifiers per tick
		return this.getProperties().getModifierProperties(null).stream()
			.filter(prop -> !prop.repeatable())
			.map(NFFGirlsBaubleProperties.ModifierProperty::createModifier)
			.toArray(BaubleAttributeModifier[]::new);
    }

	@Override
	public ResourceLocation getBaubleRegistryKey() {
		return NFUResourceLocation.of(this.getCategoryKey().getNamespace(), this.getCategoryKey().getPath() + this.getTierSuffix());
	}

	/**
     * Delegates to {@link NFFGirlsBaubleProperties}'s configured equipping condition, defaulting to
     * {@code BaubleEquippingConditions.CONDITION_ALWAYS} if none was set.
     */
    @Nonnull
    @Override
    public BaubleEquippingCondition getEquippingCondition() {
        return Optional.ofNullable(this.getProperties().getEquippingCondition())
			.orElse(BaubleEquippingConditions.CONDITION_ALWAYS.get());
    }

	@javax.annotation.Nullable
	@Override
	public UnaryOperatorOneArg<MutableComponent, ItemStack> getNameStyle() {
		return (component, itemStack) -> {
			if (itemStack.getItem() instanceof NFFGirlsDedicatedBaubleItem item) {
				return component.withStyle(INFFGirlsBauble.getRarityStyle(this.getRarityTier()));
			}
			else return component;
		};
	}
}
