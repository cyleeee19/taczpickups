package com.cylee.taczpickups.client.tooltip;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunReloadData;
import com.tacz.guns.util.AttachmentDataUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dry-runs TaCZ gun Lua logic scripts (reload and manual bolt) against a side-effect-free
 * virtual {@link ModernKineticGunScriptAPI} so tooltip timings match actual in-game behavior.
 */
public final class GunLuaTimingSimulator {
    private static final long STEP_MS = 10L;
    private static final long MAX_RELOAD_SIM_MS = 60_000L;
    private static final long MAX_BOLT_SIM_MS = 15_000L;
    private static final int MAX_CACHE_ENTRIES = 512;

    private static final Map<String, ReloadTiming> RELOAD_CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ReloadTiming> eldest) {
            return size() > MAX_CACHE_ENTRIES;
        }
    };

    private static final Map<String, Double> BOLT_CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Double> eldest) {
            return size() > MAX_CACHE_ENTRIES;
        }
    };

    private GunLuaTimingSimulator() {
    }

    public record ReloadTiming(double emptySeconds, double tacticalSeconds, boolean shellByShell, double perShellSeconds) {
    }

    public static void clearCache() {
        RELOAD_CACHE.clear();
        BOLT_CACHE.clear();
    }

    public static ReloadTiming getReloadTiming(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        String key = buildCacheKey(gun, iGun, gunIndex);
        ReloadTiming cached = RELOAD_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        ReloadTiming computed = computeReloadTiming(gun, iGun, gunIndex);
        RELOAD_CACHE.put(key, computed);
        return computed;
    }

    public static double getBoltTimeSeconds(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        if (gunData.getBolt() != Bolt.MANUAL_ACTION) {
            return 0.0;
        }
        String key = buildCacheKey(gun, iGun, gunIndex);
        Double cached = BOLT_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        double computed = computeBoltTimeSeconds(gun, iGun, gunIndex);
        BOLT_CACHE.put(key, computed);
        return computed;
    }

    private static String buildCacheKey(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        StringBuilder sb = new StringBuilder();
        ResourceLocation gunId = iGun.getGunId(gun);
        sb.append(gunId).append('|').append(System.identityHashCode(gunIndex));
        for (AttachmentType type : AttachmentType.values()) {
            if (type == AttachmentType.NONE) {
                continue;
            }
            ResourceLocation attId = iGun.getAttachmentId(gun, type);
            if (!DefaultAssets.isEmptyAttachmentId(attId)) {
                sb.append('|').append(type.ordinal()).append('=').append(attId);
            }
        }
        return sb.toString();
    }

    private static ReloadTiming computeReloadTiming(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        LuaTable script = gunIndex.getScript();
        LuaFunction tickReload = getLuaFunction(script, "tick_reload");
        if (tickReload == null) {
            GunReloadData reloadData = gunData.getReloadData();
            double empty = reloadData.getCooldown().getEmptyTime();
            double tactical = reloadData.getCooldown().getTacticalTime();
            return new ReloadTiming(empty, tactical, false, 0.0);
        }

        LuaFunction startReload = getLuaFunction(script, "start_reload");
        int maxAmmo = Math.max(1, AttachmentDataUtils.getAmmoCountWithAttachment(gun, gunData));
        int magLevel = AttachmentDataUtils.getMagExtendLevel(gun, gunData);
        boolean openBolt = gunData.getBolt() == Bolt.OPEN_BOLT;

        try {
            // 1. Empty reload: 0 ammo, empty barrel
            SimResult emptyRes = runReloadSim(gun, iGun, gunIndex, maxAmmo, magLevel,
                    startReload, tickReload, 0, false, ReloadState.StateType.EMPTY_RELOAD_FEEDING);

            // 2. Tactical reload:
            //    Closed/manual bolt: 1 in chamber, 0 in mag (full tactical reload)
            //    Open bolt: 1 in mag, no chamber
            int tacStartMag = openBolt ? Math.min(1, maxAmmo - 1) : 0;
            boolean tacStartBarrel = !openBolt;
            SimResult tacRes = runReloadSim(gun, iGun, gunIndex, maxAmmo, magLevel,
                    startReload, tickReload, tacStartMag, tacStartBarrel, ReloadState.StateType.TACTICAL_RELOAD_FEEDING);

            // Detect shell-by-shell reload (multiple individual putAmmoInMagazine calls)
            boolean shellByShell = (emptyRes.putAmmoCalls > 1 || tacRes.putAmmoCalls > 1) && maxAmmo > 1;
            double perShellSeconds = 0.0;
            if (shellByShell) {
                // Compare full tactical reload vs 1-shell tactical reload to isolate per-shell loop duration
                int oneShellStartMag = Math.max(0, maxAmmo - 1);
                int fullTacShells = maxAmmo - tacStartMag;
                if (fullTacShells > 1) {
                    SimResult oneShellRes = runReloadSim(gun, iGun, gunIndex, maxAmmo, magLevel,
                            startReload, tickReload, oneShellStartMag, tacStartBarrel, ReloadState.StateType.TACTICAL_RELOAD_FEEDING);
                    double delta = tacRes.seconds - oneShellRes.seconds;
                    if (delta > 0.0) {
                        perShellSeconds = delta / (fullTacShells - 1);
                    }
                }
                // If tactical reload didn't differentiate (e.g., empty-only iterative), fall back to empty delta
                if (perShellSeconds <= 0.0 && emptyRes.putAmmoCalls > 1) {
                    SimResult oneEmptyRes = runReloadSim(gun, iGun, gunIndex, maxAmmo, magLevel,
                            startReload, tickReload, Math.max(0, maxAmmo - 1), false, ReloadState.StateType.EMPTY_RELOAD_FEEDING);
                    double delta = emptyRes.seconds - oneEmptyRes.seconds;
                    if (delta > 0.0) {
                        perShellSeconds = delta / Math.max(1, maxAmmo - 1);
                    }
                }
            }

            if (emptyRes.seconds > 0.0 || tacRes.seconds > 0.0) {
                return new ReloadTiming(emptyRes.seconds, tacRes.seconds, shellByShell && perShellSeconds > 0.0, perShellSeconds);
            }
        } catch (Exception ignored) {
            // Fall back to GunReloadData if a custom Lua script relies on unsupported runtime state
        }

        GunReloadData reloadData = gunData.getReloadData();
        return new ReloadTiming(
                reloadData.getCooldown().getEmptyTime(),
                reloadData.getCooldown().getTacticalTime(),
                false,
                0.0
        );
    }

    private static double computeBoltTimeSeconds(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        LuaTable script = gunIndex.getScript();
        LuaFunction tickBolt = getLuaFunction(script, "tick_bolt");
        if (tickBolt != null) {
            LuaFunction startBolt = getLuaFunction(script, "start_bolt");
            int maxAmmo = Math.max(1, AttachmentDataUtils.getAmmoCountWithAttachment(gun, gunData));
            int magLevel = AttachmentDataUtils.getMagExtendLevel(gun, gunData);
            try {
                SimulatedGunScriptAPI api = new SimulatedGunScriptAPI(
                        gun, iGun, gunIndex, maxAmmo, magLevel, maxAmmo, false, ReloadState.StateType.NOT_RELOADING
                );
                LuaValue luaApi = CoerceJavaToLua.coerce(api);
                if (startBolt != null) {
                    LuaValue started = startBolt.call(luaApi);
                    if (started.isboolean() && !started.checkboolean()) {
                        return gunData.getBoltActionTime();
                    }
                }
                for (long t = 0L; t <= MAX_BOLT_SIM_MS; t += STEP_MS) {
                    api.boltTimeMs = t;
                    LuaValue keepTicking = tickBolt.call(luaApi);
                    if (!keepTicking.toboolean()) {
                        return t / 1000.0;
                    }
                }
            } catch (Exception ignored) {
                // Fall back below
            }
        }

        // Check script_param.bolt_time if gunData.boltActionTime is unset
        double boltTime = gunData.getBoltActionTime();
        if (boltTime <= 0.0 && gunData.getScriptParam() != null) {
            Object raw = gunData.getScriptParam().get("bolt_time");
            if (raw instanceof Number number) {
                boltTime = number.doubleValue();
            }
        }
        return Math.max(0.0, boltTime);
    }

    private record SimResult(double seconds, int putAmmoCalls) {
    }

    private static SimResult runReloadSim(
            ItemStack gun,
            IGun iGun,
            CommonGunIndex gunIndex,
            int maxAmmo,
            int magLevel,
            @Nullable LuaFunction startReload,
            LuaFunction tickReload,
            int initialMagAmmo,
            boolean initialBarrel,
            ReloadState.StateType initialState
    ) {
        SimulatedGunScriptAPI api = new SimulatedGunScriptAPI(
                gun, iGun, gunIndex, maxAmmo, magLevel, initialMagAmmo, initialBarrel, initialState
        );
        LuaValue luaApi = CoerceJavaToLua.coerce(api);

        if (startReload != null) {
            LuaValue started = startReload.call(luaApi);
            if (started.isboolean() && !started.checkboolean()) {
                return new SimResult(0.0, 0);
            }
        }

        ReloadState.StateType[] states = ReloadState.StateType.values();
        for (long t = 0L; t <= MAX_RELOAD_SIM_MS; t += STEP_MS) {
            api.reloadTimeMs = t;
            Varargs result = tickReload.invoke(luaApi);
            int stateOrdinal = result.arg(1).checkint();
            ReloadState.StateType nextState = (stateOrdinal >= 0 && stateOrdinal < states.length)
                    ? states[stateOrdinal]
                    : ReloadState.StateType.NOT_RELOADING;
            api.reloadStateType = nextState;
            if (nextState == ReloadState.StateType.NOT_RELOADING) {
                return new SimResult(t / 1000.0, api.putAmmoCalls);
            }
        }
        return new SimResult(MAX_RELOAD_SIM_MS / 1000.0, api.putAmmoCalls);
    }

    @Nullable
    private static LuaFunction getLuaFunction(@Nullable LuaTable script, String name) {
        if (script == null) {
            return null;
        }
        LuaValue value = script.get(name);
        if (value == null || value.isnil() || !value.isfunction()) {
            return null;
        }
        return value.checkfunction();
    }

    /**
     * Virtual, side-effect-free subclass of {@link ModernKineticGunScriptAPI} used only for dry-run timing queries.
     */
    public static final class SimulatedGunScriptAPI extends ModernKineticGunScriptAPI {
        private final ItemStack gunStack;
        private final IGun iGun;
        private final CommonGunIndex gunIndex;
        private final int maxAmmo;
        private final int magExtentLevel;

        long reloadTimeMs = 0L;
        long boltTimeMs = 0L;
        int ammoInMag;
        boolean ammoInBarrel;
        ReloadState.StateType reloadStateType;
        LuaValue cachedScriptData = LuaValue.NIL;
        int putAmmoCalls = 0;

        SimulatedGunScriptAPI(
                ItemStack gunStack,
                IGun iGun,
                CommonGunIndex gunIndex,
                int maxAmmo,
                int magExtentLevel,
                int initialMagAmmo,
                boolean initialBarrel,
                ReloadState.StateType initialState
        ) {
            this.gunStack = gunStack;
            this.iGun = iGun;
            this.gunIndex = gunIndex;
            this.maxAmmo = maxAmmo;
            this.magExtentLevel = magExtentLevel;
            this.ammoInMag = initialMagAmmo;
            this.ammoInBarrel = initialBarrel;
            this.reloadStateType = initialState;
        }

        @Override
        public long getReloadTime() {
            return reloadTimeMs;
        }

        @Override
        public void adjustReloadTime(long time) {
            this.reloadTimeMs = Math.max(0L, this.reloadTimeMs + time);
        }

        @Override
        public long getBoltTime() {
            return boltTimeMs;
        }

        @Override
        public void adjustBoltTime(long time) {
            this.boltTimeMs = Math.max(0L, this.boltTimeMs + time);
        }

        @Override
        public int getReloadStateType() {
            return reloadStateType.ordinal();
        }

        @Override
        public int getFireMode() {
            return iGun.getFireMode(gunStack).ordinal();
        }

        @Override
        public boolean isShootingNeedConsumeAmmo() {
            return true;
        }

        @Override
        public boolean isReloadingNeedConsumeAmmo() {
            return true;
        }

        @Override
        public int getNeededAmmoAmount() {
            return Math.max(0, maxAmmo - ammoInMag);
        }

        @Override
        public int getAmmoAmount() {
            return ammoInMag;
        }

        @Override
        public int getAmmoCountInMagazine() {
            return ammoInMag;
        }

        @Override
        public int getMaxAmmoCount() {
            return maxAmmo;
        }

        @Override
        public int getMagExtentLevel() {
            return magExtentLevel;
        }

        @Override
        public int consumeAmmoFromPlayer(int neededAmount) {
            return Math.max(0, neededAmount);
        }

        @Override
        public boolean hasAmmoToConsume() {
            return true;
        }

        @Override
        public int putAmmoInMagazine(int amount) {
            if (amount <= 0) {
                return 0;
            }
            int added = Math.min(amount, Math.max(0, maxAmmo - ammoInMag));
            if (added > 0) {
                ammoInMag += added;
                putAmmoCalls++;
            }
            return added;
        }

        @Override
        public int removeAmmoFromMagazine(int amount) {
            if (amount <= 0) {
                return 0;
            }
            int removed = Math.min(amount, ammoInMag);
            ammoInMag -= removed;
            return removed;
        }

        @Override
        public int unloadAmmo(int amount, int mode) {
            return 0;
        }

        @Override
        public boolean hasAmmoInBarrel() {
            return ammoInBarrel;
        }

        @Override
        public void setAmmoInBarrel(boolean ammoInBarrel) {
            this.ammoInBarrel = ammoInBarrel;
        }

        @Override
        public void cacheScriptData(LuaValue value) {
            this.cachedScriptData = value == null ? LuaValue.NIL : value;
        }

        @Override
        public LuaValue getCachedScriptData() {
            return cachedScriptData;
        }

        @Override
        public LuaTable getScriptParams() {
            LuaTable param = gunIndex.getScriptParam();
            return param == null ? new LuaTable() : param;
        }

        @Override
        public String getAttachment(String type) {
            try {
                AttachmentType attachmentType = AttachmentType.valueOf(type);
                return iGun.getAttachmentId(gunStack, attachmentType).toString();
            } catch (IllegalArgumentException e) {
                return DefaultAssets.EMPTY_ATTACHMENT_ID.toString();
            }
        }

        @Override
        public Bolt getBolt() {
            return gunIndex.getGunData().getBolt();
        }

        @Override
        public int getBoltByInt() {
            return gunIndex.getGunData().getBolt().ordinal();
        }

        @Override
        public boolean useInventoryAmmo() {
            return iGun.useInventoryAmmo(gunStack);
        }

        @Override
        public CommonGunIndex getGunIndex() {
            return gunIndex;
        }

        @Override
        public ItemStack getItemStack() {
            return gunStack;
        }

        @Override
        public void shootOnce(boolean consumeAmmo) {
            // No-op in dry-run simulation
        }

        @Override
        public void safeAsyncTask(LuaValue value, long delayMs, long periodMs, int cycles) {
            // No-op in dry-run simulation
        }
    }
}