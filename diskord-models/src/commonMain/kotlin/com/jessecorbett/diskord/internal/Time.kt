package com.jessecorbett.diskord.internal

import com.jessecorbett.diskord.util.DiskordInternals
import kotlin.time.Clock

@DiskordInternals
public fun epochSecondNow(): Long = Clock.System.now().epochSeconds

@DiskordInternals
public fun epochMillisNow(): Long = Clock.System.now().toEpochMilliseconds()

