package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.ActivityCategory
import com.example.ui.components.drawableForCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ActivityArtworkTest {
    @Test
    fun everyCategoryHasItsOwnPackagedPng() {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        for (category in ActivityCategory.entries) {
            val id = drawableForCategory(category)
            assertEquals("activity_" + category.name.lowercase(), resources.getResourceEntryName(id))
            DataInputStream(resources.openRawResource(id)).use { input ->
                assertEquals("PNG signature for " + category.name, 0x89504E47.toInt(), input.readInt())
            }
        }
    }
}
