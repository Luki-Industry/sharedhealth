package dev.neddslayer.sharedhealth.mixin;

import com.mojang.authlib.GameProfile;
import dev.neddslayer.sharedhealth.components.SharedHealthComponent;
import dev.neddslayer.sharedhealth.networking.DamageNoticePayload;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static dev.neddslayer.sharedhealth.components.SharedComponentsInitializer.*;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin extends PlayerEntity {

	@Unique
	private final Deque<Float> sharedhealth$healthBeforeDamage = new ArrayDeque<>();

    @Shadow
    public abstract boolean damage(DamageSource source, float amount);

    @Shadow
    public abstract ServerWorld getServerWorld();

	public ServerPlayerEntityMixin(World world, BlockPos pos, float yaw, GameProfile gameProfile) {
        super(world, pos, yaw, gameProfile);
    }

	@Inject(method = "damage", at = @At("HEAD"))
	private void sharedhealth$recordHealthBeforeDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		this.sharedhealth$healthBeforeDamage.push(this.getHealth() + this.getAbsorptionAmount());
	}

    @Inject(method = "damage", at = @At("RETURN"))
    public void damageListener(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		float healthBeforeDamage = this.sharedhealth$healthBeforeDamage.pop();
		float healthAfterDamage = this.getHealth() + this.getAbsorptionAmount();
		float heartsLost = Math.min(Math.max(healthBeforeDamage - healthAfterDamage, 0.0f), amount) / 2.0f;

		if (cir.getReturnValue() && heartsLost > 0.0f && !"genericKill".equals(source.getName())) {
			String formattedHearts = formatHearts(heartsLost);
			this.getServer().getPlayerManager().getPlayerList().forEach(player -> {
				if (ServerPlayNetworking.canSend(player, DamageNoticePayload.ID)) {
					ServerPlayNetworking.send(player, createDamageNotice(source, formattedHearts));
				}
			});
		}

		// ensure that damage is only taken if the damage listener is handled; you shouldn't be able to punch invulnerable players, etc.
		if (cir.getReturnValue() && this.isAlive()) {
			float currentHealth = this.getHealth();
			SharedHealthComponent component = SHARED_HEALTH.get(this.getScoreboard());
			float knownHealth = component.getHealth();
			if (currentHealth != knownHealth) {
				component.setHealth(currentHealth);
			}
		}
    }

	private DamageNoticePayload createDamageNotice(DamageSource source, String heartsLost) {
		return new DamageNoticePayload(this.getDisplayName().getString(), heartsLost, getDamageCause(source));
	}

	private String formatHearts(float hearts) {
		String formatted = String.format(Locale.ROOT, "%.1f", hearts);
		return formatted.endsWith(".0") ? formatted.substring(0, formatted.length() - 2) : formatted;
	}

	private Text getDamageCause(DamageSource source) {
		if (source.getAttacker() != null) {
			return source.getAttacker().getDisplayName();
		}

		String translationKey = getDamageCauseTranslationKey(source);
		if (!translationKey.isEmpty()) {
			return Text.translatable(translationKey);
		}
		return Text.literal(source.getName().replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' '));
	}

	private String getDamageCauseTranslationKey(DamageSource source) {
		return switch (source.getName()) {
			case "inFire", "onFire" -> "sharedhealth.damage.cause.fire";
			case "lava" -> "sharedhealth.damage.cause.lava";
			case "fall" -> "sharedhealth.damage.cause.fall";
			case "drown" -> "sharedhealth.damage.cause.drowning";
			case "starve" -> "sharedhealth.damage.cause.starvation";
			case "cactus" -> "sharedhealth.damage.cause.cactus";
			case "freeze" -> "sharedhealth.damage.cause.freezing";
			case "inWall" -> "sharedhealth.damage.cause.suffocation";
			case "explosion", "playerExplosion" -> "sharedhealth.damage.cause.explosion";
			default -> "";
		};
	}

    @Inject(method = "onDeath", at = @At("TAIL"))
    public void killEveryoneOnDeath(DamageSource damageSource, CallbackInfo ci) {
        this.getServer().getPlayerManager().getPlayerList().forEach(LivingEntity::kill);
        SHARED_HEALTH.get(this.getScoreboard()).setHealth(20.0f);
        SHARED_HUNGER.get(this.getScoreboard()).setHunger(20);
		SHARED_SATURATION.get(this.getScoreboard()).setSaturation(20.0f);
    }
}
