package nomadictents;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NTSavedData extends SavedData {

    private static final String S_TENT_ID = "tentid";
    private static final String S_TENTS = "tents";
    private static final String S_ID = "id";
    private static final String S_UUID = "uuid";
    /** File name used by 1.21.1 and earlier, directly in {@code <world>/data/} */
    private static final String LEGACY_FILE_NAME = NomadicTents.MOD_ID + ".dat";

    private record Entry(int id, UUID uuid) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf(S_ID).forGetter(Entry::id),
                UUIDUtil.CODEC.fieldOf(S_UUID).forGetter(Entry::uuid)
        ).apply(instance, Entry::new));
    }

    public static final Codec<NTSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf(S_TENT_ID, 0).forGetter(data -> data.tentId),
            Entry.CODEC.listOf().optionalFieldOf(S_TENTS, List.of()).forGetter(data -> data.tentIdMap.entrySet().stream()
                    .map(e -> new Entry(e.getKey(), e.getValue())).toList())
    ).apply(instance, NTSavedData::new));

    public static final SavedDataType<NTSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(NomadicTents.MOD_ID, "tents"), NTSavedData::new, CODEC);

    private final Map<Integer, UUID> tentIdMap = new HashMap<>();
    private int tentId;
    /** Not saved: set once the legacy migration has been attempted for this instance */
    private boolean legacyChecked;

    public NTSavedData() {
    }

    private NTSavedData(int tentId, List<Entry> entries) {
        this.tentId = tentId;
        for (Entry entry : entries) {
            this.tentIdMap.put(entry.id(), entry.uuid());
        }
    }

    public static NTSavedData get(MinecraftServer server) {
        SavedDataStorage storage = server.overworld().getDataStorage();
        NTSavedData data = storage.get(TYPE);
        // Migrate when there is no data yet, or when the data is still empty, so that a failed attempt
        // (for example a read error) is retried later instead of being hidden by an empty file.
        // Never migrate over a new-format file that exists but failed to parse: that would reset tent IDs.
        boolean canMigrate = data != null ? data.isEmpty() : !Files.exists(newFile(server));
        if (canMigrate && (data == null || !data.legacyChecked)) {
            NTSavedData legacy = readLegacy(server, storage);
            if (legacy != null) {
                // cache the migrated data and mark it dirty so it is written to the new location on next save
                storage.set(TYPE, legacy);
                data = legacy;
            }
        }
        if (data == null) {
            data = storage.computeIfAbsent(TYPE);
        }
        // only attempt the migration once per server session
        data.legacyChecked = true;
        return data;
    }

    /** @return the file the overworld {@link SavedDataStorage} uses for {@link #TYPE} */
    private static Path newFile(MinecraftServer server) {
        Path dataFolder = DimensionType.getStorageFolder(Level.OVERWORLD, server.getWorldPath(LevelResource.ROOT)).resolve("data");
        return TYPE.id().withSuffix(".dat").resolveAgainst(dataFolder);
    }

    /** @return true if no tent has been created or mapped yet */
    private boolean isEmpty() {
        return tentId == 0 && tentIdMap.isEmpty();
    }

    /**
     * Reads tent data saved by 1.21.1 and earlier, which used {@code <world>/data/nomadictents.dat}.
     * The 26.1 world upgrade only relocates vanilla files, so that file is still in the world's root data folder.
     * The NBT layout is unchanged, so {@link #CODEC} can read it. The legacy file is left in place as a backup.
     *
     * @return the legacy data, or null if there is none or it cannot be read
     */
    @Nullable
    private static NTSavedData readLegacy(MinecraftServer server, SavedDataStorage storage) {
        Path legacyFile = server.getWorldPath(LevelResource.DATA).resolve(LEGACY_FILE_NAME);
        if (!Files.isRegularFile(legacyFile)) {
            return null;
        }
        try {
            CompoundTag root = storage.readTagFromDisk(legacyFile, null, 0);
            Tag dataTag = root.get("data");
            if (dataTag == null) {
                NomadicTents.LOGGER.error("Legacy tent data {} has no 'data' tag; not migrated", legacyFile);
                return null;
            }
            NTSavedData data = CODEC.parse(NbtOps.INSTANCE, dataTag)
                    .resultOrPartial(error -> NomadicTents.LOGGER.error("Failed to parse legacy tent data {}: {}", legacyFile, error))
                    .orElse(null);
            if (data != null) {
                NomadicTents.LOGGER.info("Migrated {} tent(s) from legacy {} (next tent id {})",
                        data.tentIdMap.size(), legacyFile, data.tentId + 1);
            }
            return data;
        } catch (IOException | RuntimeException e) {
            NomadicTents.LOGGER.error("Failed to read legacy tent data {}", legacyFile, e);
            return null;
        }
    }

    public UUID getOrCreateUuid(final MinecraftServer server, final int tentId) {
        // create UUID and add it to the map
        if (!tentIdMap.containsKey(tentId)) {
            // create world uuid that is not already in use
            UUID uuid;
            Identifier dimension;
            ResourceKey<Level> worldKey;
            do {
                uuid = UUID.randomUUID();
                dimension = Identifier.fromNamespaceAndPath(NomadicTents.MOD_ID, uuid.toString());
                worldKey = ResourceKey.create(Registries.DIMENSION, dimension);
            } while (server.levelKeys().contains(worldKey));
            // add uuid to the map
            tentIdMap.put(tentId, uuid);
            this.setDirty();
        }
        // fetch UUID from the map
        return tentIdMap.get(tentId);
    }

    public ResourceKey<Level> getOrCreateKey(final MinecraftServer server, final int tentId) {
        UUID uuid = getOrCreateUuid(server, tentId);
        Identifier dimension = Identifier.fromNamespaceAndPath(NomadicTents.MOD_ID, uuid.toString());
        return ResourceKey.create(Registries.DIMENSION, dimension);
    }

    public int getNextTentId() {
        this.setDirty();
        return ++tentId;
    }

    public int getCurrentTentId() {
        return tentId;
    }
}
