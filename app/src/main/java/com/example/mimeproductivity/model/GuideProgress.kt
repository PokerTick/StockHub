package com.example.mimeproductivity.model

data class GuideProgress(
    val completeSteps: Int,
    val totalSteps: Int,
    val percent: Int,
    val nextStep: GuideStep?,
) {
    val stepsLeft get() = totalSteps - completeSteps

    companion object {
        // Percent counts tasks, not steps, so each tick moves the bar.
        fun of(steps: List<GuideStep>, doneTasks: Set<String>): GuideProgress {
            val total = steps.sumOf { it.tasks.size }
            val done = steps.sumOf { step -> step.tasks.count { it.id in doneTasks } }
            val complete = steps.filter { step -> step.tasks.all { it.id in doneTasks } }
            return GuideProgress(
                completeSteps = complete.size,
                totalSteps = steps.size,
                percent = if (total == 0) 0 else done * 100 / total,
                nextStep = steps.firstOrNull { it !in complete },
            )
        }
    }
}
