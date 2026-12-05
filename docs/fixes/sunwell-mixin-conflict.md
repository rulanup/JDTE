# Sunwell compatibility: duplicate `@Redirect` on `LightningBolt#tick`

## Symptom

JDTE and [Sunwell](https://www.curseforge.com/minecraft/mc-mods/sunwell) cannot be installed together.
Loading a world fails during mixin transformation with an injection failure against
`net.minecraft.world.entity.LightningBolt#tick`.

## Cause

Both mods redirected the **same instruction** in the same method:

| Mod | Mixin | Target |
|-----|-------|--------|
| JDTE | `LightningBoltEffectsMixin` | `@Redirect` on `Level#playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V` inside `LightningBolt#tick`, `require = 2` |
| Sunwell | `client.LightningBoltSoundMixin` | `@Redirect` on the **same** `Level#playLocalSound` invoke inside `LightningBolt#tick` |

`RedirectInjector#preInject` decorates the matched instruction node with its owning redirector.
The second redirector to reach that node finds it already claimed and skips, logging

```text
@Redirect conflict. Skipping <mixin> with priority 1000, already redirected by <other> with priority 1000
```

The skipped injector then reports fewer successful injections than its required count, which raises
`InjectionError: Critical injection failure ... failed injection check` and aborts class
transformation. Both mods declare `require`/default `require = 1`, so **either application order
crashes** — it is a mutual incompatibility, not one mod's bug.

JDTE used that redirect to honour the Charged Lightning Rod's sound toggle (a silent bolt must not
play thunder). Sunwell uses its redirect to retime thunder for bolts that fall through a Sunwell
lantern.

## Fix

JDTE no longer claims the call site. The sound gate moved to the **callee**:

- New `ClientLevelSoundMixin` injects at `HEAD` of
  `ClientLevel#playLocalSound(DDD SoundEvent SoundSource FF Z)`, cancels for
  `LIGHTNING_BOLT_THUNDER` / `LIGHTNING_BOLT_IMPACT` when the speaking bolt
  (selected by a tight box around the sound position, which vanilla sets to the bolt's own position)
  reports `isSilent()`.
- `LightningBoltEffectsMixin` keeps only `defineSynchedData`, `shouldRenderAtSqrDistance` and the
  `setSkyFlashTime` redirect.

Injecting at a method's own entry cannot collide with a call-site redirect, so the two mods now gate
the same sound independently: Sunwell decides *whether* to forward a bolt's sound, JDTE decides
whether a *silent* bolt's sound is dropped.

## Behaviour after the fix

| Scenario | Result |
|----------|--------|
| Sunwell lantern bolt | Sunwell renders and retimes its own thunder; JDTE is inert |
| Charged Lightning Rod bolt with sound disabled | JDTE cancels at `ClientLevel`, no thunder, no impact |
| Charged Lightning Rod bolt with sound enabled | Unchanged vanilla thunder/impact |
| Ordinary storm bolt | Unchanged |

## Verification

- `./gradlew compileJava` — passes.
- `./gradlew build` (includes unit tests and the `jdte-ae` subproject) — passes.
- Built jar contains `com/jdte/mixin/ClientLevelSoundMixin.class` and lists it under `client` in
  `mixins.jdte.json`.
- Static cross-check of every `@Redirect` in both mods: this was the only shared call site. Sunwell
  declares no other `@Redirect`; JDTE's remaining redirects target JDT / vanilla call sites Sunwell
  does not touch.

Runtime verification in a shared instance was not performed in this pass.
