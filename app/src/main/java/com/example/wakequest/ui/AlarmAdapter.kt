package com.example.wakequest.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.wakequest.data.Alarm
import com.example.wakequest.data.Day
import com.example.wakequest.databinding.ItemAlarmCardBinding
import java.util.Locale

class AlarmAdapter(
    private var alarmList: List<Alarm> = emptyList(),
    private val onToggleAlarm: (Alarm, Boolean) -> Unit = { _, _ -> },
    private val onClickAlarm: ((Alarm) -> Unit)? = null,
    private val onDeleteAlarm: ((Alarm) -> Unit)? = null
) : RecyclerView.Adapter<AlarmAdapter.AlarmViewHolder>() {

    fun submitList(newList: List<Alarm>) {
        alarmList = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlarmViewHolder {
        val binding = ItemAlarmCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AlarmViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlarmViewHolder, position: Int) {
        holder.bind(alarmList[position])
    }

    override fun getItemCount(): Int = alarmList.size

    inner class AlarmViewHolder(
        private val binding: ItemAlarmCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(alarm: Alarm) {
            // 1. Format Time & AM/PM
            val displayHour = if (alarm.hour % 12 == 0) 12 else alarm.hour % 12
            val timeText = String.format(Locale.getDefault(), "%02d:%02d", displayHour, alarm.minute)
            binding.textTime.text = timeText

            val amPmText = if (alarm.isPm || alarm.hour >= 12) "PM" else "AM"
            binding.textAmPm.text = amPmText

            // 2. Format Days & Label
            val daysString = formatDays(alarm.repeatDays)
            val daysLabelText = if (alarm.alarmName.isNotEmpty()) {
                "$daysString • ${alarm.alarmName}"
            } else {
                daysString
            }
            binding.textDaysLabel.text = daysLabelText

            // 3. Format Mission Badge (Map ID to readable name)
            binding.textMissionName.text = when(alarm.missionType) {
                "SHAKE" -> "Shake phone"
                "WALK" -> "Walk steps"
                "LIGHT" -> "Catch the light"
                "FLIP" -> "Flip face-down"
                else -> alarm.missionType
            }

            // 4. Set Switch listener safely without recursive triggers
            binding.switchAlarm.setOnCheckedChangeListener(null)
            binding.switchAlarm.isChecked = alarm.isEnabled
            binding.switchAlarm.setOnCheckedChangeListener { _, isChecked ->
                onToggleAlarm(alarm, isChecked)
            }

            // Click row to edit
            binding.root.setOnClickListener {
                onClickAlarm?.invoke(alarm)
            }

            // Long click to delete if callback provided
            binding.root.setOnLongClickListener {
                onDeleteAlarm?.invoke(alarm)
                true
            }
        }

        private fun formatDays(days: Set<Day>): String {
            if (days.isEmpty()) return "Once"
            if (days.size == 7) return "Everyday"
            
            // Order days Mon..Sun
            val sortedDays = Day.entries.filter { days.contains(it) }
            return sortedDays.joinToString(", ") { it.label }
        }
    }
}
