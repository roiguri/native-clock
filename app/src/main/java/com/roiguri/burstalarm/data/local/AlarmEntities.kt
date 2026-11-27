package com.roiguri.burstalarm.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.roiguri.burstalarm.model.AlarmCluster
import com.roiguri.burstalarm.model.AlarmInstance
import com.roiguri.burstalarm.model.AlarmStatus

object RepeatDaysMask {
    /**
     * Encodes a set of Calendar day-of-week values (Calendar.SUNDAY=1 .. Calendar.SATURDAY=7)
     * into a 7-bit integer bitmask.
     */
    fun toMask(days: Set<Int>): Int {
        var mask = 0
        for (d in days) {
            if (d in 1..7) {
                mask = mask or (1 shl (d - 1))
            }
        }
        return mask
    }

    /**
     * Decodes a 7-bit integer bitmask back into a set of Calendar day-of-week values (1..7).
     */
    fun fromMask(mask: Int): Set<Int> {
        if (mask == 0) return emptySet()
        val result = mutableSetOf<Int>()
        for (d in 1..7) {
            if ((mask and (1 shl (d - 1))) != 0) {
                result.add(d)
            }
        }
        return result
    }
}

@Entity(tableName = "alarm_clusters")
data class AlarmClusterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTimeMinutes: Int,
    val intervalMinutes: Int,
    val isEnabled: Boolean = true,
    val autoCancelRemaining: Boolean = false,
    val repeatDaysMask: Int = 0,
    val isArchived: Boolean = false,
    val archiveReason: String? = null,
    val label: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "alarm_instances",
    foreignKeys = [
        ForeignKey(
            entity = AlarmClusterEntity::class,
            parentColumns = ["id"],
            childColumns = ["clusterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["clusterId"])]
)
data class AlarmInstanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val clusterId: Long,
    val minuteOfDay: Int,
    val isEnabled: Boolean = true,
    val status: String = AlarmStatus.PENDING.name,
    val orderIndex: Int = 0
)

data class ClusterWithInstances(
    @Embedded val cluster: AlarmClusterEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "clusterId"
    )
    val instances: List<AlarmInstanceEntity>
) {
    fun toDomain(): AlarmCluster = AlarmCluster(
        id = cluster.id,
        startTimeMinutes = cluster.startTimeMinutes,
        intervalMinutes = cluster.intervalMinutes,
        isEnabled = cluster.isEnabled,
        autoCancelRemaining = cluster.autoCancelRemaining,
        repeatDays = RepeatDaysMask.fromMask(cluster.repeatDaysMask),
        isArchived = cluster.isArchived,
        archiveReason = cluster.archiveReason,
        label = cluster.label,
        instances = instances
            .sortedBy { it.orderIndex }
            .map { inst ->
                AlarmInstance(
                    id = inst.id,
                    minuteOfDay = inst.minuteOfDay,
                    isEnabled = inst.isEnabled,
                    status = runCatching { AlarmStatus.valueOf(inst.status) }
                        .getOrDefault(AlarmStatus.PENDING)
                )
            },
        createdAtMillis = cluster.createdAtMillis
    )
}
