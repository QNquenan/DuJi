package com.quenan.duji.data.people

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

internal data class PersonDraft(
    val name: String,
    val gender: Int,
    val color: Int?,
    val avatarPath: String?,
    val phone: String,
    val address: String,
    val appellation: String,
    val website: String,
    val birthdayEpochDay: Long?,
    val birthdayLunar: Boolean,
    val birthdayHideYear: Boolean,
    val linkBirthday: Boolean,
    val relationship: String,
    val notes: String,
    val favoriteFoods: List<String>,
    val dietaryRestrictions: List<String>,
    val hobbies: List<String>,
)

@Entity(
    tableName = "people",
    indices = [Index(value = ["name"]), Index(value = ["createdAt"])],
)
internal data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gender: Int,
    val color: Int?,
    val avatarPath: String?,
    val phone: String,
    val address: String,
    val appellation: String,
    val website: String,
    val birthdayEpochDay: Long?,
    val birthdayLunar: Boolean,
    val birthdayHideYear: Boolean,
    val relationship: String,
    val notes: String,
    val favoriteFoods: String,
    val dietaryRestrictions: String,
    val hobbies: String,
    val createdAt: Long,
    val linkedBirthdayId: Long? = null,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
)

internal fun Person.toDraft(): PersonDraft = PersonDraft(
    name = name,
    gender = gender,
    color = color,
    avatarPath = avatarPath,
    phone = phone,
    address = address,
    appellation = appellation,
    website = website,
    birthdayEpochDay = birthdayEpochDay,
    birthdayLunar = birthdayLunar,
    birthdayHideYear = birthdayHideYear,
    linkBirthday = linkedBirthdayId != null,
    relationship = relationship,
    notes = notes,
    favoriteFoods = favoriteFoods.lines().filter(String::isNotBlank),
    dietaryRestrictions = dietaryRestrictions.lines().filter(String::isNotBlank),
    hobbies = hobbies.lines().filter(String::isNotBlank),
)
