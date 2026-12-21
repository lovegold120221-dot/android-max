package com.maxos.app.skills

import java.time.LocalDateTime

data class Person(val name: String, val number: String, val kind: String)

data class Event(val title: String, val start: LocalDateTime, val end: LocalDateTime, val allDay: Boolean, val place: String)

/** The phone's own apps. Every call may throw [NeedsAccess]. */
interface PhoneApps {
    suspend fun people(name: String): List<Person>
    suspend fun events(from: LocalDateTime, to: LocalDateTime): List<Event>
    suspend fun addEvent(event: Event): Boolean

    /** True once the phone reports the message as sent. */
    suspend fun text(number: String, message: String): Boolean
    fun call(number: String)

    /** These open another app; false if Android wouldn't allow that now. */
    fun alarm(hour: Int, minute: Int, days: List<Int>, label: String): Boolean
    fun timer(seconds: Int, label: String): Boolean
    fun navigate(place: String, mode: String): Boolean
}
