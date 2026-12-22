package pk.outsy.app.domain.quest

enum class CoachFocus(val label: String) {
    ANY("Anything"), MOVE("Fitness"), LEARN("Learning"), CREATE("Creativity"),
    RESET("Relaxation"), CONNECT("Social"), ORGANIZE("Productivity")
}

enum class CoachEnergy(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }
enum class CoachPlace(val label: String) { ANY("Anywhere"), INDOOR("Indoors"), OUTDOOR("Outdoors") }

data class CoachTask(
    val id: String, val title: String, val minutes: Int, val focus: CoachFocus,
    val energy: CoachEnergy, val place: CoachPlace, val steps: List<String>,
    val benefit: String
) {
    val points: Int get() = 10 + (minutes - 5).coerceIn(0, 20)
}

data class CoachRequest(
    val minutes: Int, val focus: CoachFocus = CoachFocus.ANY,
    val energy: CoachEnergy = CoachEnergy.MEDIUM, val place: CoachPlace = CoachPlace.ANY,
    val interests: Set<String> = emptySet(), val solo: Boolean = false
)

object FreeTimeCoach {
    private fun task(id: String, title: String, minutes: Int, focus: CoachFocus,
        energy: CoachEnergy, place: CoachPlace, benefit: String, vararg steps: String
    ) = CoachTask(id, title, minutes, focus, energy, place, steps.toList(), benefit)

    val tasks = with(CoachFocus.MOVE) { listOf(
        task("pushups", "Push-up practice", 5, this, CoachEnergy.MEDIUM, CoachPlace.ANY,
            "Practice upper-body movement at your own pace.",
            "Warm up your arms and shoulders", "Try 3–5 comfortable wall or incline push-ups; rest as needed", "Finish with gentle shoulder movement"),
        task("walk", "Take a short walk", 10, this, CoachEnergy.LOW, CoachPlace.ANY,
            "Take a movement break.", "Choose a safe, accessible route", "Walk at a comfortable pace for up to 10 minutes"),
        task("mobility", "Gentle movement break", 5, this, CoachEnergy.LOW, CoachPlace.ANY,
            "Change position after sitting.", "Stand or sit comfortably", "Gently move your shoulders and ankles", "Pause whenever you need"),
        task("sports", "Practice a sport skill", 15, this, CoachEnergy.HIGH, CoachPlace.OUTDOOR,
            "Build confidence before your next game.", "Find a safe space and use equipment you already have", "Practice a basic cricket, football or badminton skill at your pace", "Cool down"),
        task("walk-long", "Explore on foot", 25, this, CoachEnergy.MEDIUM, CoachPlace.OUTDOOR,
            "Get a change of scenery.", "Pick a familiar public route", "Walk comfortably and notice your surroundings", "Return before your free time ends")
    ) } + listOf(
        task("recall", "Five-minute memory challenge", 5, CoachFocus.LEARN, CoachEnergy.LOW, CoachPlace.ANY,
            "Practice active recall.", "Pick a topic you studied recently", "Write three facts from memory", "Check and correct them"),
        task("study", "Focused study sprint", 15, CoachFocus.LEARN, CoachEnergy.MEDIUM, CoachPlace.ANY,
            "Make progress on one subject.", "Choose a single concept", "Work on it without switching apps", "Summarize it in three sentences"),
        task("code", "Solve one coding problem", 30, CoachFocus.LEARN, CoachEnergy.HIGH, CoachPlace.INDOOR,
            "Strengthen problem solving.", "Choose a problem at your level", "Write and test a solution", "Note one thing you learned"),
        task("word", "Learn three useful words", 10, CoachFocus.LEARN, CoachEnergy.LOW, CoachPlace.ANY,
            "Build vocabulary.", "Choose a language", "Find three words in a dictionary", "Use each in a sentence"),
        task("sketch", "Sketch something nearby", 10, CoachFocus.CREATE, CoachEnergy.LOW, CoachPlace.ANY,
            "Make something without a big setup.", "Pick an object", "Sketch it with paper or a drawing app", "Save your sketch if you like"),
        task("photo", "Photo observation challenge", 15, CoachFocus.CREATE, CoachEnergy.MEDIUM, CoachPlace.ANY,
            "Practice noticing details.", "Choose a color or shape", "Photograph three examples; respect privacy", "Pick your favorite"),
        task("story", "Write a mini story", 20, CoachFocus.CREATE, CoachEnergy.MEDIUM, CoachPlace.ANY,
            "Exercise your imagination.", "Choose a character and setting", "Write a short scene", "Read it back and revise"),
        task("pause", "Quiet screen-free break", 5, CoachFocus.RESET, CoachEnergy.LOW, CoachPlace.ANY,
            "Make room for a pause.", "Put notifications aside", "Sit comfortably", "Rest quietly or look out a window"),
        task("journal", "Clear your head on paper", 10, CoachFocus.RESET, CoachEnergy.LOW, CoachPlace.ANY,
            "Reflect on your day.", "Write what is on your mind", "Note one thing that went well", "Choose a small next step"),
        task("music", "Listen to a favorite playlist", 15, CoachFocus.RESET, CoachEnergy.LOW, CoachPlace.ANY,
            "Enjoy a low-effort break.", "Choose music you already have access to", "Listen at a comfortable volume", "Put other apps aside"),
        task("check-in", "Check in with a friend", 5, CoachFocus.CONNECT, CoachEnergy.LOW, CoachPlace.ANY,
            "Keep in touch.", "Choose someone you know", "Send a friendly message", "Give them space to respond"),
        task("plan-match", "Plan a sports meetup", 10, CoachFocus.CONNECT, CoachEnergy.LOW, CoachPlace.ANY,
            "Make the first move toward a real activity.", "Pick a sport you enjoy", "Ask friends about availability and equipment", "If interested, create an activity in Outsy; wait for confirmations"),
        task("group-study", "Arrange a study session", 15, CoachFocus.CONNECT, CoachEnergy.MEDIUM, CoachPlace.ANY,
            "Make learning more social.", "Choose a topic", "Invite a classmate", "Agree on a time only if they confirm"),
        task("tidy", "Reset your space", 5, CoachFocus.ORGANIZE, CoachEnergy.LOW, CoachPlace.INDOOR,
            "Complete a small practical task.", "Select one reachable surface", "Put items back in place", "Stop after five minutes"),
        task("tomorrow", "Plan tomorrow", 10, CoachFocus.ORGANIZE, CoachEnergy.LOW, CoachPlace.ANY,
            "Prepare for your next day.", "Write your top three priorities", "Pick the first action for each", "Leave room for breaks"),
        task("files", "Organize your digital notes", 15, CoachFocus.ORGANIZE, CoachEnergy.MEDIUM, CoachPlace.ANY,
            "Make your study materials easier to find.", "Select one folder", "Rename and sort important files", "Back up important work; avoid deleting originals")
    )

    private val interestsByFocus = mapOf(
        CoachFocus.MOVE to setOf("Cricket", "Badminton", "Football", "Running", "Hiking", "Yoga"),
        CoachFocus.CONNECT to setOf("Board Games", "Cafe Meetups", "Food Exploration"),
        CoachFocus.LEARN to setOf("Coding Meetups", "Book Clubs"),
        CoachFocus.CREATE to setOf("Photography", "Sketching"),
        CoachFocus.RESET to setOf("Music")
    )

    fun interestFor(task: CoachTask, request: CoachRequest): String? =
        request.interests.sorted().firstOrNull { it in interestsByFocus[task.focus].orEmpty() }

    fun recommend(request: CoachRequest, completed: Set<String> = emptySet(), variation: Int = 0): List<CoachTask> {
        if (request.minutes <= 0) return emptyList()
        val eligible = tasks.filter {
            (!request.solo || it.focus != CoachFocus.CONNECT) &&
                it.id !in completed && it.minutes <= request.minutes &&
                (request.focus == CoachFocus.ANY || it.focus == request.focus) &&
                it.energy.ordinal <= request.energy.ordinal &&
                (request.place == CoachPlace.ANY || it.place == CoachPlace.ANY || it.place == request.place)
        }.sortedWith(compareByDescending<CoachTask> { interestFor(it, request) != null }
            .thenByDescending { it.energy == request.energy }
            .thenByDescending { it.minutes }.thenBy { it.id })
        if (eligible.isEmpty()) return emptyList()
        val offset = Math.floorMod(variation, eligible.size)
        val candidates = eligible.drop(offset) + eligible.take(offset)
        val plan = mutableListOf<CoachTask>()
        var remaining = request.minutes
        repeat(3) {
            val next = candidates.firstOrNull { candidate ->
                candidate.minutes <= remaining && candidate !in plan &&
                    (request.focus != CoachFocus.ANY || plan.none { it.focus == candidate.focus })
            } ?: return plan
            plan.add(next)
            remaining -= next.minutes
        }
        return plan
    }
}
