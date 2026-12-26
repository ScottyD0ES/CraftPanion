package com.scottydoes.craftpanion.mixin;

import com.scottydoes.craftpanion.config.CraftPanionConfig;
import com.scottydoes.craftpanion.worker.WorkerController;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityWorkerMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void craftpanion$invulnerableWorker(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (CraftPanionConfig.get().workersInvulnerable && WorkerController.isWorker(self)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void craftpanion$pacifyWorkerCombat(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (WorkerController.isWorker(self) || WorkerController.isWorker(target)) {
			cir.setReturnValue(false);
		}
	}
}
