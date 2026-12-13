package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BwrCartDatabase
import com.example.data.local.SavedAddressEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AddressPersistenceTest {
    @Test fun editingPinPersistsAcrossReopenWithoutDuplicatingAddress() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val file = "address-test.db"
        fun open() = Room.databaseBuilder(context, BwrCartDatabase::class.java, file).build()
        val original = SavedAddressEntity("home", "HOME", "1", "Test Road", "", "284201",
            25.37, 78.73, true, 1)
        val updated = original.copy(pinCode = "284202", longitude = 78.74, updatedAtMillis = 2)
        val db = open()
        db.addressDao().upsertAddress(original)
        db.addressDao().upsertAddress(updated)
        db.close()
        val reopened = open()
        assertEquals(listOf(updated), reopened.addressDao().getAddressesSnapshot())
        reopened.close()
        context.deleteDatabase(file)
        Unit
    }
}
