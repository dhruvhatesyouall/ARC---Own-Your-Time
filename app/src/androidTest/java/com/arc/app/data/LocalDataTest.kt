package com.arc.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arc.app.data.local.ArcDatabase
import com.arc.app.data.preferences.LocalPreferencesRepository
import com.arc.app.data.repository.LocalArcRepository
import com.arc.app.domain.data.AppTimeLimit
import com.arc.app.domain.data.RestrictedApp
import com.arc.app.domain.data.RestrictionMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalDataTest {
    @Test fun repositoryMapsAndPersistsRules() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ArcDatabase::class.java).build()
        try {
            val repo = LocalArcRepository(db)
            val limit = AppTimeLimit("example.app", 1_800_000, true, 123)
            repo.saveTimeLimit(limit)
            assertEquals(limit, repo.timeLimit("example.app"))
            repo.saveRestrictedApp(RestrictedApp("example.app", "Example", true, 123))
            assertEquals("example.app", repo.observeRestrictedApps().first().single().packageName)
            repo.saveRestrictedApp(RestrictedApp("example.app", "Example", false, 124))
            assertTrue(repo.observeRestrictedApps().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test fun preferencesSurviveStoreRecreation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "arc-preferences-test-${System.nanoTime()}.preferences_pb")
        val firstJob = SupervisorJob()
        val first = LocalPreferencesRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(firstJob + Dispatchers.IO), produceFile = { file }))
        try {
            assertEquals(RestrictionMode.GENTLE, first.preferences.first().mode)
            assertFalse(first.preferences.first().appBlockEnabled)
            first.setMode(RestrictionMode.FOCUS)
            first.setAppBlockEnabled(true)
            first.setTimeBlockEnabled(true)
        } finally {
            firstJob.cancelAndJoin()
        }
        val secondJob = SupervisorJob()
        try {
            val second = LocalPreferencesRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(secondJob + Dispatchers.IO), produceFile = { file }))
            val state = second.preferences.first()
            assertEquals(RestrictionMode.FOCUS, state.mode)
            assertTrue(state.appBlockEnabled)
            assertTrue(state.timeBlockEnabled)
        } finally {
            secondJob.cancelAndJoin()
            file.delete()
        }
    }
}
