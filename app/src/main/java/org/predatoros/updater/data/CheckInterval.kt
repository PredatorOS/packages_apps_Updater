/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.data

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

enum class CheckInterval(val duration: Duration, val storageValue: String) {
    MINUTES_1(1.minutes, "1m"),
    MINUTES_5(5.minutes, "5m"),
    MINUTES_10(10.minutes, "10m"),
    MINUTES_15(15.minutes, "15m"),
    MINUTES_30(30.minutes, "30m"),
    HOURS_1(1.hours, "1h"),
    HOURS_6(6.hours, "6h"),
    HOURS_12(12.hours, "12h"),
    DAILY(1.days, "daily"),
    WEEKLY(7.days, "weekly");

    /**
     * WorkManager PeriodicWorkRequest enforces a 15-minute floor. Shorter intervals are scheduled
     * via self-chaining OneTimeWorkRequests instead.
     */
    val isShortInterval: Boolean
        get() = duration < 15.minutes

    companion object {
        val default = MINUTES_15

        fun fromStorageValue(value: String?): CheckInterval = when (value) {
            "monthly" -> WEEKLY
            else -> entries.find { it.storageValue == value } ?: default
        }
    }
}
