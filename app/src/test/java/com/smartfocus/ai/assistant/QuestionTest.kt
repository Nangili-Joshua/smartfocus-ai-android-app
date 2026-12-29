package com.smartfocus.ai.assistant

import com.smartfocus.ai.data.report.Period
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionTest {
    private val apps = listOf("YouTube", "YouTube Music", "X", "Chrome")

    private fun check(text: String, topic: Topic, period: Period, app: String? = null) =
        assertEquals(text, Question(topic, period, app), understand(text, apps))

    @Test
    fun understandsTheSuggestedQuestions() {
        check("How was my day?", Topic.Review, Period.Today)
        check("How can I improve?", Topic.Tips, Period.Week)
        check("When am I most distracted?", Topic.PeakTime, Period.Week)
        check("Which apps took the most time?", Topic.TopApps, Period.Today)
        check("Compare my week", Topic.Compare, Period.Week)
        check("How many short videos today?", Topic.Distractions, Period.Today)
    }

    @Test
    fun understandsPeriods() {
        check("screen time yesterday", Topic.Time, Period.Yesterday)
        check("What was my score this month?", Topic.Score, Period.Month)
        check("yesterday?", Topic.Review, Period.Yesterday)
        check("compare today", Topic.Compare, Period.Week)
    }

    @Test
    fun findsAppsByTheirWholeName() {
        check("How long did I use youtube music this week", Topic.App, Period.Week, "YouTube Music")
        check("youtube", Topic.App, Period.Today, "YouTube")
        check("time in X", Topic.App, Period.Today, "X")
        check("explain my screen time", Topic.Time, Period.Today)
    }

    @Test
    fun saysWhenItDoesNotUnderstand() {
        check("Write a poem", Topic.Unknown, Period.Today)
        check("", Topic.Unknown, Period.Today)
    }
}
