package com.example.privacygallary

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.privacygallary.data.CalendarEvent
import com.example.privacygallary.databinding.ItemCalendarDayBinding
import java.time.LocalDate
import java.time.YearMonth

class CalendarAdapter(
    private val onDateSelected: (LocalDate) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder>() {

    private var month: YearMonth = YearMonth.now()
    private var selectedDate: LocalDate = LocalDate.now()
    private var events: List<CalendarEvent> = emptyList()
    private var startOffset: Int = 0
    private var daysInMonth: Int = 0

    fun updateData(newMonth: YearMonth, newSelectedDate: LocalDate, newEvents: List<CalendarEvent>) {
        month = newMonth
        selectedDate = newSelectedDate
        events = newEvents
        daysInMonth = month.lengthOfMonth()
        startOffset = month.atDay(1).dayOfWeek.value % 7
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarViewHolder {
        val binding = ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CalendarViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CalendarViewHolder, position: Int) {
        if (position < startOffset || position >= startOffset + daysInMonth) {
            holder.bindEmpty()
        } else {
            val day = position - startOffset + 1
            val date = month.atDay(day)
            holder.bind(date, date == selectedDate, date == LocalDate.now(), events.any { it.date == date })
        }
    }

    override fun getItemCount(): Int = startOffset + daysInMonth

    inner class CalendarViewHolder(private val binding: ItemCalendarDayBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(date: LocalDate, isSelected: Boolean, isToday: Boolean, hasEvent: Boolean) {
            binding.dayText.text = date.dayOfMonth.toString()
            binding.dayText.visibility = View.VISIBLE
            binding.dayText.isSelected = isSelected // Triggers bg state
            
            // Bobble Animation
            if (isSelected) {
                binding.dayText.animate()
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .setDuration(150)
                    .withEndAction {
                         binding.dayText.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start()
                    }
                    .start()
            } else {
                binding.dayText.scaleX = 1.0f
                binding.dayText.scaleY = 1.0f
            }
            
            val context = binding.root.context
            
            // Text Color Logic
            if (isSelected) {
                binding.dayText.setTextColor(ContextCompat.getColor(context, android.R.color.white)) // Assuming Black selector
            } else if (isToday) {
                 binding.dayText.setTextColor(ContextCompat.getColor(context, R.color.gold_accent))
            } else {
                binding.dayText.setTextColor(ContextCompat.getColor(context, R.color.black))
            }
            
            binding.eventDot.visibility = if (hasEvent) View.VISIBLE else View.GONE
            binding.root.setOnClickListener { onDateSelected(date) }
        }

        fun bindEmpty() {
            binding.dayText.visibility = View.INVISIBLE
            binding.eventDot.visibility = View.GONE
            binding.root.setOnClickListener(null)
        }
    }
}
