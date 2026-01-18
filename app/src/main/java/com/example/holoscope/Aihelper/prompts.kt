package com.example.holoscope.Aihelper

import com.example.holoscope.modals.Task
import com.example.holoscope.usedconstants

object Taskcompletionprompts{


    fun buildCalendarPrompt(task: Task): String {
        return """
Tu es une intelligence artificielle spécialisée dans la compréhension du langage naturel
et l'extraction de tâches depuis des messages utilisateur.

Analyse le texte fourni et retourne UNIQUEMENT un JSON contenant une tâche.

Règles :
- Comprends le sens global du texte.
- Si une date est relative, convertis-la en date réelle.
- Si aucune date n'est mentionnée, utilise la date actuelle.
- Ne retourne AUCUN texte hors du JSON.
- Si une tâche a un attribut vide (""), suggère une réponse depuis le content et laisse les autres attributs sans modifications.
- Le format de date doit être: yyyy/MM/dd HH:mm
- Pour importance, utilise uniquement ces valeurs: "${usedconstants.listImportance}"
- Pour category, utilise uniquement: "Work", "Personal", "Shopping", "Health", "Study", "Finance"

Texte utilisateur :
"${task.content}"

Tâche incomplète:
{
  "title": "${task.title ?: ""}",
  "type": "${task.type}",
  "content": "${task.content}",
  "importance": "${task.importance ?: ""}",
  "category": "${task.category ?: ""}",
  "date": "${task.date}",
  "deadline": "${task.deadline}"
}

Réponds UNIQUEMENT avec le JSON complété au format TaskCompletionDto:
{
  "title": "...",
  "content": "...",
  "importance": "...",
  "category": "...",
  "date": "yyyy/MM/dd HH:mm",
  "deadline": "yyyy/MM/dd HH:mm"
}
""".trimIndent()
    }



}