package com.roiguri.burstalarm.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.roiguri.burstalarm.model.AlarmStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {

    @Transaction
    @Query("SELECT * FROM alarm_clusters ORDER BY createdAtMillis DESC")
    fun observeAllClusters(): Flow<List<ClusterWithInstances>>

    @Transaction
    @Query("SELECT * FROM alarm_clusters ORDER BY createdAtMillis DESC")
    suspend fun getAllClustersOnce(): List<ClusterWithInstances>

    @Transaction
    @Query("SELECT * FROM alarm_clusters WHERE id = :clusterId LIMIT 1")
    suspend fun getClusterById(clusterId: Long): ClusterWithInstances?

    @Query("SELECT COUNT(*) FROM alarm_clusters")
    suspend fun countClusters(): Int

    @Insert
    suspend fun insertCluster(cluster: AlarmClusterEntity): Long

    @Insert
    suspend fun insertInstances(instances: List<AlarmInstanceEntity>)

    @Transaction
    suspend fun insertClusterWithInstances(
        cluster: AlarmClusterEntity,
        minutes: List<Int>,
        statuses: List<AlarmStatus> = emptyList(),
        enabledFlags: List<Boolean> = emptyList()
    ): Long {
        val clusterId = insertCluster(cluster)
        val entities = minutes.mapIndexed { idx, min ->
            AlarmInstanceEntity(
                clusterId = clusterId,
                minuteOfDay = min,
                isEnabled = enabledFlags.getOrNull(idx) ?: true,
                status = (statuses.getOrNull(idx) ?: AlarmStatus.PENDING).name,
                orderIndex = idx
            )
        }
        insertInstances(entities)
        return clusterId
    }

    @Query("UPDATE alarm_clusters SET isEnabled = :enabled WHERE id = :clusterId")
    suspend fun setClusterEnabled(clusterId: Long, enabled: Boolean)

    @Query("UPDATE alarm_instances SET isEnabled = :enabled WHERE id = :instanceId")
    suspend fun setInstanceEnabled(instanceId: Long, enabled: Boolean)

    @Query("UPDATE alarm_instances SET isEnabled = :enabled, status = :status WHERE clusterId = :clusterId")
    suspend fun resetInstancesForCluster(clusterId: Long, enabled: Boolean, status: String)

    @Query("UPDATE alarm_instances SET status = :status WHERE id = :instanceId")
    suspend fun setInstanceStatus(instanceId: Long, status: String)

    @Query("UPDATE alarm_clusters SET repeatDaysMask = :mask WHERE id = :clusterId")
    suspend fun setRepeatDaysMask(clusterId: Long, mask: Int)

    @Query("UPDATE alarm_clusters SET label = :label WHERE id = :clusterId")
    suspend fun setClusterLabel(clusterId: Long, label: String)

    @Query("UPDATE alarm_clusters SET autoCancelRemaining = :autoCancel WHERE id = :clusterId")
    suspend fun setAutoCancel(clusterId: Long, autoCancel: Boolean)

    @Query("UPDATE alarm_clusters SET startTimeMinutes = :newStartMin WHERE id = :clusterId")
    suspend fun setClusterStartTime(clusterId: Long, newStartMin: Int)

    @Query("UPDATE alarm_instances SET minuteOfDay = :minuteOfDay WHERE id = :instanceId")
    suspend fun setInstanceMinute(instanceId: Long, minuteOfDay: Int)

    @Transaction
    suspend fun updateClusterStartTime(
        clusterId: Long,
        newStartMin: Int,
        updatedInstances: List<Pair<Long, Int>>
    ) {
        setClusterStartTime(clusterId, newStartMin)
        for ((instId, min) in updatedInstances) {
            setInstanceMinute(instId, min)
        }
    }

    @Query("UPDATE alarm_clusters SET startTimeMinutes = :startMin, intervalMinutes = :intervalMin, isEnabled = 1 WHERE id = :clusterId")
    suspend fun updateClusterScheduleFields(clusterId: Long, startMin: Int, intervalMin: Int)

    @Query("DELETE FROM alarm_instances WHERE clusterId = :clusterId")
    suspend fun deleteInstancesForCluster(clusterId: Long)

    @Transaction
    suspend fun updateClusterSchedule(
        clusterId: Long,
        startMin: Int,
        intervalMin: Int,
        minutes: List<Int>,
        enabledFlags: List<Boolean> = emptyList()
    ) {
        updateClusterScheduleFields(clusterId, startMin, intervalMin)
        deleteInstancesForCluster(clusterId)
        val entities = minutes.mapIndexed { idx, min ->
            AlarmInstanceEntity(
                clusterId = clusterId,
                minuteOfDay = min,
                isEnabled = enabledFlags.getOrNull(idx) ?: true,
                status = AlarmStatus.PENDING.name,
                orderIndex = idx
            )
        }
        insertInstances(entities)
    }

    @Query("UPDATE alarm_clusters SET isArchived = 1, isEnabled = 0, archiveReason = :reason WHERE id = :clusterId")
    suspend fun archiveCluster(clusterId: Long, reason: String)

    @Query("UPDATE alarm_clusters SET isArchived = 0, isEnabled = 1, archiveReason = NULL WHERE id = :clusterId")
    suspend fun unarchiveAndEnableCluster(clusterId: Long)

    @Transaction
    suspend fun rearmCluster(clusterId: Long) {
        unarchiveAndEnableCluster(clusterId)
        resetInstancesForCluster(clusterId, enabled = true, status = AlarmStatus.PENDING.name)
    }

    @Transaction
    suspend fun reenableCluster(clusterId: Long) {
        setClusterEnabled(clusterId, true)
        resetInstancesForCluster(clusterId, enabled = true, status = AlarmStatus.PENDING.name)
    }

    @Transaction
    suspend fun completeClusterWithStatuses(
        clusterId: Long,
        reason: String,
        statusUpdates: List<Pair<Long, AlarmStatus>>
    ) {
        archiveCluster(clusterId, reason)
        for ((instId, st) in statusUpdates) {
            setInstanceStatus(instId, st.name)
        }
    }

    @Query("DELETE FROM alarm_clusters WHERE id IN (:clusterIds)")
    suspend fun deleteClustersByIds(clusterIds: List<Long>)

    @Transaction
    suspend fun replaceClustersWithNew(
        replaceIds: List<Long>,
        newCluster: AlarmClusterEntity,
        minutes: List<Int>
    ): Long {
        if (replaceIds.isNotEmpty()) {
            deleteClustersByIds(replaceIds)
        }
        return insertClusterWithInstances(newCluster, minutes)
    }
}
