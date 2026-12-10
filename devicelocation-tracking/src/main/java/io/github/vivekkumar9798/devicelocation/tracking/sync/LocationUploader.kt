package io.github.vivekkumar9798.devicelocation.tracking.sync

import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint

fun interface LocationUploader {
    suspend fun upload(points: List<TripPoint>): Boolean
}
