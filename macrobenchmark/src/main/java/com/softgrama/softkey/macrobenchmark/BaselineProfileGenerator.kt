package com.softgrama.softkey.macrobenchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a baseline profile on a connected phone or emulator.
 * CI does not run this. After the run, copy the generated profile into
 * app/src/main/baselineProfiles/ if it is better than the hand-written one.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generate() = baselineProfileRule.collect(
        packageName = "com.softgrama.softkey",
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait()
    }
}
