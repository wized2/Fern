package com.endroid.fern.ui

import com.endroid.fern.monitor.SystemSnapshot
import java.util.Locale

/** Plain-text summary of one metric, for the "Copy summary" button in the detail sheets. */
internal fun detailSummary(kind: DetailKind, s: SystemSnapshot): String = buildString {
    fun line(label: String, value: String?) {
        if (!value.isNullOrBlank()) append(label).append(": ").append(value).append('\n')
    }
    fun pct(v: Float) = String.format(Locale.US, "%.0f%%", v)
    append("Fern · ").append(s.deviceModel).append(" · Android ").append(s.androidVersion).append('\n')
    when (kind) {
        DetailKind.Cpu -> {
            line(if (s.cpuAvailable) "CPU load" else "Clock speed (not load)", pct(s.cpuPercent))
            line("Source", s.cpuSource)
            line("Hardware", s.cpuHardware)
            line("Cores", s.cpuCores.toString())
            line("Max clock", s.cpuMaxMhz?.let { "$it MHz" })
            line("Governor", s.cpuGovernor)
            if (s.cpuCoreMhz.isNotEmpty()) line("Per core", s.cpuCoreMhz.joinToString(", ") { "$it MHz" })
        }
        DetailKind.Ram -> {
            line("RAM used", pct(s.ramPercent))
            line("In use", "${s.ramUsedMb} / ${s.ramTotalMb} MiB")
            line("Free", "${s.freeRamMb} MiB")
            line("Low memory", if (s.lowMemory) "yes" else "no")
        }
        DetailKind.Thermal -> {
            line("Thermal status", s.thermalLabel)
            line("Battery temperature", s.batteryTempC?.let { String.format(Locale.US, "%.1f °C", it) })
        }
        DetailKind.Storage -> {
            line("Data storage", String.format(Locale.US, "%.1f / %.1f GB (%s)", s.storageUsedGb, s.storageTotalGb, pct(s.storagePercent)))
            line("System partition", s.systemUsedGb?.let { String.format(Locale.US, "%.1f GB used", it) })
        }
        DetailKind.Battery -> {
            line("Battery", "${s.batteryPercent}%" + if (s.batteryCharging) " (charging)" else "")
            line("Health", s.batteryHealth)
            line("Temperature", s.batteryTempC?.let { String.format(Locale.US, "%.1f °C", it) })
            line("Voltage", s.batteryVoltageMv?.let { "$it mV" })
            line("Power", s.batteryPowerMw?.let { String.format(Locale.US, "%.2f W", kotlin.math.abs(it) / 1000f) })
            line("Cycles", s.batteryCycleCount?.toString())
        }
        DetailKind.Network -> {
            line("Connection", s.networkLabel)
            line("Carrier", s.networkName)
            line("Live speed", String.format(Locale.US, "%.0f KB/s", s.networkKBps))
        }
    }
}.trimEnd()
