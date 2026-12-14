package com.quenan.duji.data.day

internal enum class DaySortField { NAME, DATE }

internal enum class DaySortDirection { ASCENDING, DESCENDING }

internal data class DaySort(
    val field: DaySortField = DaySortField.DATE,
    val direction: DaySortDirection = DaySortDirection.ASCENDING,
)
