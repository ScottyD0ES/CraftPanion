package com.scottydoes.craftpanion.mixin;

import com.scottydoes.craftpanion.worker.WorkerController;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobWorkerMixin {
	@Shadow
	protected PathNavigation navigation;
	@Shadow
	protected MoveControl moveControl;
	@Shadow
	protected LookControl lookControl;
	@Shadow
	protected JumpControl jumpControl;

	@Shadow
	public abstract boolean isLookControlActive();

	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void craftpanion$runWorkerAi(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (!WorkerController.isWorker(self)) {
			return;
		}
		WorkerController.tickWorker(self);
		this.navigation.tick();
		this.moveControl.tick();
		if (this.isLookControlActive()) {
			this.lookControl.tick();
		}
		this.jumpControl.tick();
		ci.cancel();
	}

	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void craftpanion$preventWorkerTargeting(LivingEntity target, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (target == null) {
			return;
		}
		if (WorkerController.isWorker(self) || WorkerController.isWorker(target) || WorkerController.isInReleaseGrace(self, target)) {
			ci.cancel();
		}
	}
}
