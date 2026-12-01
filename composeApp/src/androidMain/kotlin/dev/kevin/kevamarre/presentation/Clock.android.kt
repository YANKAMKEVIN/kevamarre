package dev.kevin.kevamarre.presentation

import java.time.LocalDate

actual fun localEpochDay(): Long = LocalDate.now().toEpochDay()
