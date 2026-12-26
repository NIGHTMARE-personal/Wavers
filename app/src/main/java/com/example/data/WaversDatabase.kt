package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.AncMode
import com.example.domain.DspMasterControls
import com.example.domain.EqBand
import com.example.domain.FxMacroEnabled
import com.example.domain.FxMacroSet
import com.example.domain.FxPreset
import com.example.domain.GestureAction
import com.example.domain.GestureMap
import com.example.domain.GestureSideMap
import com.example.domain.OutputSource
import com.example.domain.PresetSource
import com.example.domain.TranslateLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "device_profiles")
data class DeviceProfileEntity(
    @PrimaryKey val deviceId: String,
    val activePresetId: String,
    val bandsJson: String,
    val macrosJson: String,
    val savedBalance: Int,
    val lastMeasuredLeftDb: Float?,
    val lastMeasuredRightDb: Float?,
    val calibrationNote: String,
    val outputSource: String,
    val ancMode: String,
    val ancDepth: Int,
    val gesturesJson: String,
    val masterGainDb: Float = 0.0f,
    val volumeLevelingDb: Float = 0.0f,
    val filterQ: Float = 1.0f,
    val savedVolumePercent: Int? = null,
    val autoRestoreVolume: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bandsJson: String,
    val macrosJson: String,
    val masterGainDb: Float,
    val volumeLevelingDb: Float,
    val filterQ: Float,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "transcript_lines")
data class TranscriptEntity(
    @PrimaryKey val id: String,
    val timestamp: String,
    val speaker: String,
    val sourceLang: String,
    val sourceText: String,
    val translatedLang: String,
    val translatedText: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface DeviceProfileDao {
    @Query("SELECT * FROM device_profiles WHERE deviceId = :deviceId")
    fun observeProfile(deviceId: String): Flow<DeviceProfileEntity?>

    @Query("SELECT * FROM device_profiles")
    fun observeAllProfiles(): Flow<List<DeviceProfileEntity>>

    @Query("SELECT * FROM device_profiles WHERE deviceId = :deviceId")
    suspend fun getProfile(deviceId: String): DeviceProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: DeviceProfileEntity)
}

@Dao
interface TranscriptDao {
    @Query("SELECT * FROM transcript_lines ORDER BY createdAt DESC LIMIT 60")
    fun observeTranscript(): Flow<List<TranscriptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLine(line: TranscriptEntity)

    @Query("DELETE FROM transcript_lines")
    suspend fun clearAll()
}

@Dao
interface CustomPresetDao {
    @Query("SELECT * FROM custom_presets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomPresetEntity>>

    @Query("SELECT * FROM custom_presets WHERE id = :id")
    suspend fun getById(id: String): CustomPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: CustomPresetEntity)

    @Query("UPDATE custom_presets SET name = :newName WHERE id = :id")
    suspend fun rename(id: String, newName: String)

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [DeviceProfileEntity::class, TranscriptEntity::class, CustomPresetEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class WaversDatabase : RoomDatabase() {
    abstract fun deviceProfileDao(): DeviceProfileDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun customPresetDao(): CustomPresetDao

    companion object {
        @Volatile
        private var INSTANCE: WaversDatabase? = null

        fun getInstance(context: Context): WaversDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WaversDatabase::class.java,
                    "wavers_profiles.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
    }
}

object ProfileCodec {
    fun encodeBands(bands: List<EqBand>): String {
        val arr = JSONArray()
        bands.forEach { b ->
            arr.put(
                JSONObject()
                    .put("f", b.frequency.toDouble())
                    .put("g", b.gain.toDouble())
                    .put("q", b.q.toDouble()),
            )
        }
        return arr.toString()
    }

    fun decodeBands(json: String, fallback: List<EqBand>): List<EqBand> = try {
        val arr = JSONArray(json)
        val out = ArrayList<EqBand>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            out.add(
                EqBand(
                    frequency = obj.getDouble("f").toFloat(),
                    gain = obj.getDouble("g").toFloat(),
                    q = obj.optDouble("q", 1.0).toFloat().coerceIn(0.4f, 4.0f),
                ),
            )
        }
        if (out.isEmpty()) fallback else out
    } catch (_: Exception) {
        fallback
    }

    fun encodeMacros(macros: FxMacroSet): String {
        val mains = JSONArray()
        macros.rawMains.forEach { mains.put(it) }
        return JSONObject()
            .put("clarity", macros.clarity.toDouble())
            .put("ambience", macros.ambience.toDouble())
            .put("surround", macros.surround.toDouble())
            .put("dynamicBoost", macros.dynamicBoost.toDouble())
            .put("bassBoost", macros.bassBoost.toDouble())
            .put(
                "enabled",
                JSONObject()
                    .put("clarity", macros.enabled.clarity)
                    .put("ambience", macros.enabled.ambience)
                    .put("surround", macros.enabled.surround)
                    .put("dynamicBoost", macros.enabled.dynamicBoost)
                    .put("bassBoost", macros.enabled.bassBoost),
            )
            .put("rawMains", mains)
            .toString()
    }

    fun decodeMacros(json: String, fallback: FxMacroSet): FxMacroSet = try {
        val obj = JSONObject(json)
        val en = obj.getJSONObject("enabled")
        val mainsArr = obj.getJSONArray("rawMains")
        val mains = (0 until mainsArr.length()).map { mainsArr.getInt(it) }
        FxMacroSet(
            clarity = obj.getDouble("clarity").toFloat(),
            ambience = obj.getDouble("ambience").toFloat(),
            surround = obj.getDouble("surround").toFloat(),
            dynamicBoost = obj.getDouble("dynamicBoost").toFloat(),
            bassBoost = obj.getDouble("bassBoost").toFloat(),
            enabled = FxMacroEnabled(
                clarity = en.optBoolean("clarity", true),
                ambience = en.optBoolean("ambience", true),
                surround = en.optBoolean("surround", true),
                dynamicBoost = en.optBoolean("dynamicBoost", true),
                bassBoost = en.optBoolean("bassBoost", true),
            ),
            rawMains = if (mains.size >= 6) mains else fallback.rawMains,
        )
    } catch (_: Exception) {
        fallback
    }

    fun encodeGestures(gestures: GestureMap): String = JSONObject()
        .put(
            "left",
            JSONObject()
                .put("doubleTap", gestures.left.doubleTap.name)
                .put("tripleTap", gestures.left.tripleTap.name)
                .put("pressHold", gestures.left.pressHold.name),
        )
        .put(
            "right",
            JSONObject()
                .put("doubleTap", gestures.right.doubleTap.name)
                .put("tripleTap", gestures.right.tripleTap.name)
                .put("pressHold", gestures.right.pressHold.name),
        )
        .toString()

    fun decodeGestures(json: String, fallback: GestureMap): GestureMap = try {
        val root = JSONObject(json)
        val l = root.getJSONObject("left")
        val r = root.getJSONObject("right")
        fun parseAction(name: String, def: GestureAction) =
            GestureAction.entries.firstOrNull { it.name == name } ?: def
        GestureMap(
            left = GestureSideMap(
                parseAction(l.optString("doubleTap"), fallback.left.doubleTap),
                parseAction(l.optString("tripleTap"), fallback.left.tripleTap),
                parseAction(l.optString("pressHold"), fallback.left.pressHold),
            ),
            right = GestureSideMap(
                parseAction(r.optString("doubleTap"), fallback.right.doubleTap),
                parseAction(r.optString("tripleTap"), fallback.right.tripleTap),
                parseAction(r.optString("pressHold"), fallback.right.pressHold),
            ),
        )
    } catch (_: Exception) {
        fallback
    }

    fun parseOutputSource(raw: String): OutputSource =
        OutputSource.entries.firstOrNull { it.name == raw } ?: OutputSource.EARBUDS

    fun parseAncMode(raw: String): AncMode =
        AncMode.entries.firstOrNull { it.name == raw } ?: AncMode.OFF
}

class WaversRepository(database: WaversDatabase) {
    private val profileDao = database.deviceProfileDao()
    private val transcriptDao = database.transcriptDao()
    private val customPresetDao = database.customPresetDao()

    val allProfiles: Flow<List<DeviceProfileEntity>> = profileDao.observeAllProfiles()
    val transcriptFlow: Flow<List<TranscriptEntity>> = transcriptDao.observeTranscript()
    val customPresetsFlow: Flow<List<FxPreset>> = customPresetDao.observeAll().map { entities ->
        val fallback = FxSoundPresets.ALL.first()
        entities.map { entity ->
            FxPreset(
                id = entity.id,
                name = entity.name,
                source = PresetSource.CUSTOM,
                sourceFile = "User preset",
                description = "Saved custom tuning",
                macros = ProfileCodec.decodeMacros(entity.macrosJson, fallback.macros),
                bands = ProfileCodec.decodeBands(entity.bandsJson, fallback.bands),
                master = DspMasterControls(
                    masterGainDb = entity.masterGainDb,
                    volumeLevelingDb = entity.volumeLevelingDb,
                    filterQ = entity.filterQ,
                ),
            )
        }
    }

    suspend fun getProfile(deviceId: String): DeviceProfileEntity? = profileDao.getProfile(deviceId)

    suspend fun saveProfile(profile: DeviceProfileEntity) {
        profileDao.upsertProfile(profile.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveCustomPreset(
        name: String,
        bands: List<EqBand>,
        macros: FxMacroSet,
        master: DspMasterControls,
    ): FxPreset {
        val cleanName = name.trim().ifEmpty { "Custom Preset" }.take(28)
        val id = "custom-${System.currentTimeMillis()}"
        customPresetDao.upsert(
            CustomPresetEntity(
                id = id,
                name = cleanName,
                bandsJson = ProfileCodec.encodeBands(bands),
                macrosJson = ProfileCodec.encodeMacros(macros),
                masterGainDb = master.masterGainDb,
                volumeLevelingDb = master.volumeLevelingDb,
                filterQ = master.filterQ,
            ),
        )
        return FxPreset(
            id = id,
            name = cleanName,
            source = PresetSource.CUSTOM,
            sourceFile = "User preset",
            description = "Saved custom tuning",
            macros = macros,
            bands = bands,
            master = master,
        )
    }

    suspend fun renameCustomPreset(id: String, newName: String) {
        val cleanName = newName.trim().ifEmpty { return }.take(28)
        customPresetDao.rename(id, cleanName)
    }

    suspend fun deleteCustomPreset(id: String) {
        customPresetDao.deleteById(id)
    }

    suspend fun addTranscriptLine(line: TranslateLine) {
        transcriptDao.insertLine(
            TranscriptEntity(
                id = line.id,
                timestamp = line.timestamp,
                speaker = line.speaker,
                sourceLang = line.sourceLang,
                sourceText = line.sourceText,
                translatedLang = line.translatedLang,
                translatedText = line.translatedText,
            ),
        )
    }

    suspend fun clearTranscript() {
        transcriptDao.clearAll()
    }
}
