package com.smartfocus.ai.classifier

import android.app.Application
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The app must prepare titles exactly as the training program did, or the model would be useless. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TitleFeaturesTest {
    @Test
    fun matchesTheTrainingProgram() {
        val file = javaClass.getResource("/title_cases.json")!!.readText()
        val cases = JSONArray(file)
        assertEquals(50, cases.length())
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val expected = case.getJSONArray("slots").let { list -> List(list.length()) { list.getInt(it) } }
            assertEquals(case.getString("title"), expected, titleSlots(case.getString("title")).sorted())
        }
    }
}
