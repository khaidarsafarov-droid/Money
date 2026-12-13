package com.example.money.domain.sync

/**
 * Conflict choice that ignores wall-clock skew once both sides have a logical clock.
 * Equal clocks use the greater [origin] so both devices pick the same winner.
 */
object LogicalClock {
    fun keepLocal(
        localClock: Long,
        localOrigin: String,
        localUpdatedAt: Long,
        remoteClock: Long,
        remoteOrigin: String,
        remoteUpdatedAt: Long,
    ): Boolean {
        if (localClock > 0L && remoteClock > 0L) {
            if (localClock != remoteClock) return localClock > remoteClock
            if (localOrigin != remoteOrigin) return localOrigin > remoteOrigin
        }
        return localUpdatedAt > remoteUpdatedAt
    }
}
