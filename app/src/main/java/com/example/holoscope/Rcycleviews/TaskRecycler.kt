import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.example.holoscope.R
import com.example.holoscope.modals.Task
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.holoscope.modals.ImportanceEnum
import com.example.holoscope.modals.enumconverter
import com.example.holoscope.usedconstants

class TaskAdapter(
    private var tasks: List<Task> = emptyList(),
    private val onEdit: (Task) -> Unit,
    private val onDelete: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskVH>() {

    inner class TaskVH(view: View) : RecyclerView.ViewHolder(view) {

        val title: TextView = view.findViewById(R.id.titleText)
        val titlecard:com.google.android.material.card.MaterialCardView =view.findViewById(R.id.titlecard)

        val content: TextView = view.findViewById(R.id.contentTextPreview)
        val category: TextView = view.findViewById(R.id.categoryText)
        val importance: TextView = view.findViewById(R.id.importanceText)
        val date: TextView = view.findViewById(R.id.dateText)
        val deadline: TextView = view.findViewById(R.id.deadlineText)
        val expandLayout: LinearLayout = view.findViewById(R.id.expandLayout)
        val deletebtn: com.google.android.material.button.MaterialButton =
            view.findViewById(R.id.btnDelete)
        val editbtn: com.google.android.material.button.MaterialButton =
            view.findViewById(R.id.btnEdit)


    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskVH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.calendertaskitem, parent, false)
        return TaskVH(view)
    }

    override fun onBindViewHolder(holder: TaskVH, position: Int) {


        val task = tasks[position]

        holder.title.text = task.title
        if(task.importance==enumconverter.importanceconverter(ImportanceEnum.INSISTING.name)){
            holder.title.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.black))
        }
        holder.titlecard.setBackgroundColor(importanceColor(holder.itemView.context,task.importance))
        holder.content.text = task.content
        holder.category.text = task.category ?: "None"
        holder.importance.text = task.importance ?: "Normal"
        holder.date.text = format(task.date)
        holder.deadline.text = format(task.deadline)


        holder.expandLayout.visibility = View.GONE

        holder.editbtn.setOnClickListener { onEdit(task) }
        holder.deletebtn.setOnClickListener { onDelete(task) }

        holder.itemView.setOnClickListener {
            TransitionManager.beginDelayedTransition(holder.itemView as ViewGroup, AutoTransition())
            holder.expandLayout.visibility =
                if (holder.expandLayout.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
    }

    override fun getItemCount(): Int = tasks.size

    fun submitList(newTasks: List<Task>) {
        tasks = newTasks
        notifyDataSetChanged() // OK for small lists; consider DiffUtil for better perf
    }

    private fun format(time: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return sdf.format(java.util.Date(time))
    }

    fun importanceColor(context: Context, importance: String?): Int {
        return when (importance) {
            usedconstants.veryimportantstring -> ContextCompat.getColor(context, R.color.Red)

            usedconstants.importantstring -> ContextCompat.getColor(context, R.color.Red)

            usedconstants.insistingstring -> ContextCompat.getColor(context, R.color.Yellow)


            else ->
                ContextCompat.getColor(context, R.color.gray)
        }
    }


}
