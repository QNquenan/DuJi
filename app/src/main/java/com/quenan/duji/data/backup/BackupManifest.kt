package com.quenan.duji.data.backup

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.quenan.duji.calendar.DayCalendar
import com.quenan.duji.data.checkin.CheckInItem
import com.quenan.duji.data.checkin.CheckInRecord
import com.quenan.duji.data.day.DayAppearanceEffects
import com.quenan.duji.data.day.DayDraft
import com.quenan.duji.data.day.DayEvent
import com.quenan.duji.data.day.DayRepeat
import com.quenan.duji.data.day.DayRepository
import com.quenan.duji.data.people.Person
import com.quenan.duji.data.pomodoro.PomodoroFocusDay
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.time.LocalDate

internal enum class BackupFormat(val version: Int) { JSON(5), ZIP(1) }

internal const val MaxItems = 100_000
internal const val MaxRecords = 500_000
private const val MaxTextLength = 256 * 1024

internal class BackupManifest(
    val createdAt: Long?,
    val days: List<DayEvent>,
    val people: List<Person>,
    val items: List<CheckInItem>,
    val records: List<CheckInRecord>,
    val focus: List<PomodoroFocusDay>,
    val legacy: LegacyBackupInfo? = null,
) {
    val images = buildMap {
        days.forEach { day -> day.backgroundPath?.let { put("days/${day.id}.webp", it) } }
        people.forEach { person -> person.avatarPath?.let { put("people/${person.id}.webp", it) } }
    }
    val summary = BackupSummary(
        RecordCounts(days.size, people.size, items.size, records.size, images.size), focus.size,
    )

    init {
        require(!summary.empty && (legacy != null || (createdAt ?: 0) > 0))
        if (days.size + people.size + items.size > MaxItems || records.size > MaxRecords) throw BackupTooLarge()
        require(days.uniqueIds { it.id } && people.uniqueIds { it.id } && items.uniqueIds { it.id })
        if (days.any { it.draft.name.length + it.draft.emoji.orEmpty().length > MaxTextLength } ||
            items.any { it.name.length > MaxTextLength } || people.any { it.textLength() > MaxTextLength }
        ) throw BackupTooLarge()
        val itemIds = items.mapTo(hashSetOf()) { it.id }
        require(records.all { it.itemId in itemIds && validDate(it.epochDay) })
        require(focus.size <= MaxItems && focus.map { it.epochDay }.distinct().size == focus.size)
        require(focus.all { validDate(it.epochDay) && it.minutes in 1..100_000 && it.rounds in 1..100_000 })
    }

    fun write(output: OutputStream, format: BackupFormat) {
        val dayIds = days.mapTo(hashSetOf()) { it.id }
        val includeImages = format == BackupFormat.ZIP
        val json = JsonWriter(output.bufferedWriter())
        with(json) {
            beginObject()
            name("version").value(format.version)
            name("createdAt").value(requireNotNull(createdAt))
            array("days", days) { writeDay(it, includeImages) }
            array("people", people) { writePerson(it, it.linkedBirthdayId?.takeIf(dayIds::contains), includeImages) }
            array("items", items) {
                beginObject()
                name("id").value(it.id)
                name("name").value(it.name)
                name("pinned").value(it.pinned)
                name("sortOrder").value(it.sortOrder)
                endObject()
            }
            array("records", records) { beginArray().value(it.itemId).value(it.epochDay).endArray() }
            array("focus", focus) { beginArray().value(it.epochDay).value(it.minutes).value(it.rounds).endArray() }
            endObject()
            flush()
        }
    }
}

private inline fun <T> List<T>.uniqueIds(id: (T) -> Long): Boolean {
    val seen = hashSetOf<Long>()
    return all { id(it) > 0 && seen.add(id(it)) }
}

private fun validDate(epoch: Long) = epoch in DayCalendar.minimum.toEpochDay()..DayCalendar.maximum.toEpochDay()

private fun Person.textLength() = name.length + phone.length + address.length + appellation.length +
    website.length + relationship.length + notes.length + favoriteFoods.length + dietaryRestrictions.length + hobbies.length

private inline fun <T> JsonWriter.array(key: String, rows: List<T>, write: JsonWriter.(T) -> Unit) {
    name(key).beginArray()
    rows.forEach { write(it) }
    endArray()
}

private fun JsonWriter.writeDay(day: DayEvent, includeImages: Boolean) {
    beginObject()
    name("id").value(day.id)
    name("createdAt").value(day.createdAt)
    name("updatedAt").value(day.updatedAt)
    with(day.draft) {
        name("name").value(name)
        name("targetEpochDay").value(targetEpochDay)
        name("isLunar").value(isLunar)
        name("repeatRule").value(repeatRule.name)
        name("customCycleDays").value(customCycleDays)
        name("pinned").value(pinned)
        name("hideYear").value(hideYear)
        name("emoji").value(emoji)
        name("includeStartDay").value(includeStartDay)
        name("reminderLeadDays").value(reminderLeadDays)
        name("reminderMinutes").value(reminderMinutes)
        name("preciseTime").value(preciseTime)
        name("color").value(color)
        name("nameBackgroundColor").value(nameBackgroundColor)
    }
    with(day.appearance) {
        name("theme").value(theme)
        name("cardTextColor").value(cardTextColor)
        name("glass").value(glass)
        name("cardTint").value(cardTint)
        name("glassTint").value(glassTint)
        name("blur").value(blur)
        name("refraction").value(refraction)
        name("edge").value(edge)
        name("rim").value(rim)
    }
    name("hasBackground").value(includeImages && day.backgroundPath != null)
    name("scale").value(day.backgroundScale)
    name("offsetX").value(day.backgroundOffsetX)
    name("offsetY").value(day.backgroundOffsetY)
    name("brightness").value(day.backgroundBrightness)
    name("backgroundBlur").value(day.backgroundBlur)
    name("blurRadius").value(day.backgroundBlurRadius)
    endObject()
}

private fun JsonWriter.writePerson(person: Person, birthdayId: Long?, includeImages: Boolean) = with(person) {
    beginObject()
    name("id").value(id)
    name("name").value(name)
    name("gender").value(gender)
    name("color").value(color)
    name("hasAvatar").value(includeImages && avatarPath != null)
    name("phone").value(phone)
    name("address").value(address)
    name("appellation").value(appellation)
    name("website").value(website)
    name("birthdayEpochDay").value(birthdayEpochDay)
    name("birthdayLunar").value(birthdayLunar)
    name("birthdayHideYear").value(birthdayHideYear)
    name("relationship").value(relationship)
    name("notes").value(notes)
    name("favoriteFoods").value(favoriteFoods)
    name("dietaryRestrictions").value(dietaryRestrictions)
    name("hobbies").value(hobbies)
    name("createdAt").value(createdAt)
    name("linkedBirthdayId").value(birthdayId)
    name("pinned").value(pinned)
    endObject()
}

internal fun readManifest(input: InputStream, repository: DayRepository, format: BackupFormat): BackupManifest {
    val today = LocalDate.now()
    val json = JsonReader(InputStreamReader(input, Charsets.UTF_8.newDecoder()))
    return with(json) {
        beginObject()
        require(nextName() == "version")
        val version = nextInt()
        if (format == BackupFormat.JSON && version in 1..4) return readLegacyBackup(repository, version, today)
        require(version == format.version)
        require(nextName() == "createdAt")
        val createdAt = nextLong()
        val days = array("days", MaxItems) { Fields(this).day(repository, today) }
        val people = array("people", MaxItems - days.size) { Fields(this).person() }
        val dayIds = days.mapTo(hashSetOf()) { it.id }
        require(people.all { it.linkedBirthdayId == null || it.linkedBirthdayId in dayIds })
        val items = array("items", MaxItems - days.size - people.size) {
            with(Fields(this)) {
                CheckInItem(long("id"), text("name").also { require(it.isNotBlank()) }, optionalInt("sortOrder"), flag("pinned"))
            }
        }
        val records = array("records", MaxRecords) {
            beginArray()
            val record = CheckInRecord(nextLong(), nextLong())
            endArray()
            record
        }
        val focus = array("focus", MaxItems) {
            beginArray()
            val day = PomodoroFocusDay(nextLong(), nextInt(), nextInt())
            endArray()
            day
        }
        endObject()
        require(peek() == JsonToken.END_DOCUMENT)
        BackupManifest(createdAt, days, people, items, records, focus)
    }
}

private inline fun <T> JsonReader.array(key: String, limit: Int, read: JsonReader.() -> T): List<T> {
    require(nextName() == key)
    return rows(limit, read)
}

internal inline fun <T> JsonReader.rows(limit: Int, read: JsonReader.() -> T): List<T> {
    beginArray()
    val rows = buildList {
        while (hasNext()) {
            if (size >= limit) throw BackupTooLarge()
            add(read())
        }
    }
    endArray()
    return rows
}

internal class Fields(reader: JsonReader, legacy: Boolean = false) {
    private val values = buildMap<String, Any?> {
        reader.beginObject()
        while (reader.hasNext()) {
            val key = reader.nextName()
            require(size < 48 && key.length <= 64 && key !in this)
            put(key, when (reader.peek()) {
                JsonToken.STRING -> reader.nextString().also { if (it.length > MaxTextLength) throw BackupTooLarge() }
                JsonToken.NUMBER -> reader.nextString().let { it.toLongOrNull() ?: it.toDouble() }
                JsonToken.BOOLEAN -> reader.nextBoolean()
                JsonToken.BEGIN_ARRAY -> {
                    require(legacy && (key == "weekDays" || key == "monthDays"))
                    reader.rows(if (key == "weekDays") 7 else 31) { nextInt() }
                }
                JsonToken.NULL -> {
                    reader.nextNull()
                    null
                }
                else -> error("Invalid field")
            })
        }
        reader.endObject()
    }

    fun text(key: String) = values.getValue(key) as String
    fun textOr(key: String, default: String) = values[key] as? String ?: default
    fun flagOrFalse(key: String) = values[key] as? Boolean ?: false
    fun longOr(key: String, default: Long) = values[key] as? Long ?: default
    fun numbers(key: String) = (values[key] as? List<*>)?.map { it as Int }.orEmpty()
    fun flag(key: String) = values.getValue(key) as Boolean
    fun long(key: String) = values.getValue(key) as Long
    fun optionalInt(key: String) = (values.getValue(key) as Long?)?.let(Math::toIntExact)
    private fun int(key: String) = Math.toIntExact(long(key))
    private fun float(key: String) = (values.getValue(key) as Number).toFloat().also { require(it.isFinite()) }

    fun day(repository: DayRepository, today: LocalDate): DayEvent {
        val id = long("id")
        val draft = DayDraft(
            name = text("name"), targetEpochDay = long("targetEpochDay"), isLunar = flag("isLunar"),
            repeatRule = DayRepeat.valueOf(text("repeatRule")), customCycleDays = optionalInt("customCycleDays"),
            pinned = flag("pinned"), hideYear = flag("hideYear"), emoji = values.getValue("emoji") as String?,
            includeStartDay = flag("includeStartDay"), reminderLeadDays = int("reminderLeadDays"),
            reminderMinutes = int("reminderMinutes"), preciseTime = flag("preciseTime"), color = optionalInt("color"),
            nameBackgroundColor = optionalInt("nameBackgroundColor"),
        )
        if (draft.repeatRule == DayRepeat.CUSTOM) {
            require(!draft.isLunar && draft.targetEpochDay in DayCalendar.minimum.toEpochDay()..
                DayCalendar.maximum.toEpochDay() + Int.MAX_VALUE)
        }
        val effects = DayAppearanceEffects(
            theme = int("theme"), cardTextColor = int("cardTextColor"), glass = flag("glass"),
            cardTint = float("cardTint"), glassTint = float("glassTint"), blur = float("blur"),
            refraction = int("refraction"), edge = int("edge"), rim = flag("rim"),
        )
        effects.validate()
        return repository.event(draft, today, long("createdAt")).copy(
            id = id, updatedAt = long("updatedAt"), appearance = effects,
            backgroundPath = if (flag("hasBackground")) "days/$id.webp" else null,
            backgroundScale = float("scale").also { require(it in 1f..5f) },
            backgroundOffsetX = float("offsetX"), backgroundOffsetY = float("offsetY"),
            backgroundBrightness = float("brightness").also { require(it in -50f..50f) },
            backgroundBlur = flag("backgroundBlur"),
            backgroundBlurRadius = float("blurRadius").also { require(it in 0f..80f) },
        )
    }

    fun person(): Person {
        val id = long("id")
        val birthday = values.getValue("birthdayEpochDay") as Long?
        require(birthday == null || validDate(birthday))
        return Person(
            id = id, name = text("name").also { require(it.isNotBlank()) },
            gender = int("gender").also { require(it in 0..2) }, color = optionalInt("color"),
            avatarPath = if (flag("hasAvatar")) "people/$id.webp" else null,
            phone = text("phone"), address = text("address"), appellation = text("appellation"),
            website = text("website"), birthdayEpochDay = birthday, birthdayLunar = flag("birthdayLunar"),
            birthdayHideYear = flag("birthdayHideYear"), relationship = text("relationship"), notes = text("notes"),
            favoriteFoods = text("favoriteFoods"), dietaryRestrictions = text("dietaryRestrictions"),
            hobbies = text("hobbies"), createdAt = long("createdAt"),
            linkedBirthdayId = values.getValue("linkedBirthdayId") as Long?, pinned = flag("pinned"),
        )
    }
}
