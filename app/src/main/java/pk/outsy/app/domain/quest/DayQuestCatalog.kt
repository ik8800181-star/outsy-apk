package pk.outsy.app.domain.quest

/**
 * Small, transparent starter catalogue. The backend can later supply additional
 * quests without changing the recommendation engine.
 */
object DayQuestCatalog {
    val skills = listOf(
        SkillDefinition("communication", "Communication", SkillArea.COMMUNICATION, "Express ideas clearly and listen actively."),
        SkillDefinition("idea_structure", "Organising ideas", SkillArea.COMMUNICATION, "Arrange information into a clear, logical sequence."),
        SkillDefinition("presentation", "Presentation", SkillArea.PRESENTATION, "Present information confidently to an audience.", listOf("communication", "idea_structure")),
        SkillDefinition("logic", "Logical reasoning", SkillArea.PROBLEM_SOLVING, "Analyse evidence and solve problems step by step."),
        SkillDefinition("programming_basics", "Programming fundamentals", SkillArea.PROGRAMMING, "Understand basic programming concepts and instructions."),
        SkillDefinition("loops_conditions", "Loops and conditions", SkillArea.PROGRAMMING, "Use repetition and decisions in simple programs.", listOf("programming_basics")),
        SkillDefinition("creative_thinking", "Creative thinking", SkillArea.CREATIVITY, "Generate original ideas and practical alternatives."),
        SkillDefinition("digital_safety", "Digital safety", SkillArea.DIGITAL_SAFETY, "Recognise online risks and protect personal information.")
    )

    val assessmentQuestions = listOf(
        SkillAssessmentQuestion(
            id = "communication_1",
            skillId = "communication",
            prompt = "Which approach usually makes an explanation easier to follow?",
            options = listOf("Use one long sentence", "State the main idea, then give supporting points", "Avoid examples", "Change topic frequently"),
            correctOptionIndex = 1,
            explanation = "A clear main idea followed by supporting points gives the listener a structure."
        ),
        SkillAssessmentQuestion(
            id = "logic_1",
            skillId = "logic",
            prompt = "A task has three independent steps. If each step can be completed in any order, what should you do first?",
            options = listOf("Assume a fixed order", "Identify dependencies and constraints", "Skip the hardest step", "Repeat the same step"),
            correctOptionIndex = 1,
            explanation = "Checking dependencies helps you choose a valid and efficient order."
        ),
        SkillAssessmentQuestion(
            id = "programming_1",
            skillId = "programming_basics",
            prompt = "What is the main purpose of a variable in a program?",
            options = listOf("Store a value for later use", "Always repeat a loop", "Draw the user interface", "Connect to Wi-Fi"),
            correctOptionIndex = 0,
            explanation = "A variable names a value that a program can read or update."
        ),
        SkillAssessmentQuestion(
            id = "digital_safety_1",
            skillId = "digital_safety",
            prompt = "An unexpected message asks you to sign in through an unfamiliar link. What is the safest first response?",
            options = listOf("Open it quickly", "Forward it to everyone", "Avoid the link and verify through the official service", "Reply with your password"),
            correctOptionIndex = 2,
            explanation = "Verify requests through a known official channel rather than an unexpected link."
        )
    )

    val starterQuests = listOf(
        DayQuest(
            id = "speech_intro_30",
            title = "Your 30-second introduction",
            description = "Record or deliver a short introduction with your name, one interest and one goal.",
            skillIds = listOf("communication"),
            difficulty = QuestDifficulty.BEGINNER,
            estimatedMinutes = 10,
            submissionType = QuestSubmissionType.CHECKLIST,
            criteria = listOf(
                QuestEvaluationCriterion("clear", "Main message is clear", 5, "State your main message in one simple sentence."),
                QuestEvaluationCriterion("complete", "All requested points are included", 5, "Include an interest and a personal goal.")
            ),
            xpReward = 20
        ),
        DayQuest(
            id = "organise_one_minute",
            title = "Structure a one-minute explanation",
            description = "Explain a familiar topic using an introduction, two supporting points and a conclusion.",
            skillIds = listOf("communication", "idea_structure"),
            difficulty = QuestDifficulty.EASY,
            estimatedMinutes = 15,
            submissionType = QuestSubmissionType.TEXT,
            criteria = listOf(
                QuestEvaluationCriterion("opening", "Clear opening", 5, "Begin by stating the topic and purpose."),
                QuestEvaluationCriterion("points", "Two relevant supporting points", 10, "Organise two points in a logical order."),
                QuestEvaluationCriterion("ending", "Concluding sentence", 5, "Finish by summarising the main idea.")
            ),
            prerequisiteQuestIds = listOf("speech_intro_30"),
            xpReward = 30
        ),
        DayQuest(
            id = "loop_practice",
            title = "Solve a loop challenge",
            description = "Write a function that processes a list of values using a loop. Validate it with the supplied examples.",
            skillIds = listOf("programming_basics", "loops_conditions"),
            difficulty = QuestDifficulty.BEGINNER,
            estimatedMinutes = 25,
            submissionType = QuestSubmissionType.CODE,
            criteria = listOf(
                QuestEvaluationCriterion("correctness", "Required examples pass", 15, "Check loop bounds and update logic."),
                QuestEvaluationCriterion("readability", "Code is understandable", 5, "Use meaningful names and simple structure.")
            ),
            xpReward = 35
        ),
        DayQuest(
            id = "campus_problem",
            title = "Find one campus improvement",
            description = "Identify a small problem in a shared space, gather observations and propose a realistic improvement.",
            skillIds = listOf("logic", "creative_thinking", "communication"),
            difficulty = QuestDifficulty.INTERMEDIATE,
            estimatedMinutes = 45,
            submissionType = QuestSubmissionType.TEAM_DELIVERABLE,
            criteria = listOf(
                QuestEvaluationCriterion("problem", "Problem is clearly evidenced", 10, "Describe who is affected and what you observed."),
                QuestEvaluationCriterion("solution", "Solution is practical", 10, "Explain the steps, resources and likely limitations."),
                QuestEvaluationCriterion("impact", "Expected impact is explained", 5, "Describe how you would tell whether it worked.")
            ),
            isRealWorldMission = true,
            isCollaborative = true,
            xpReward = 75
        )
    )

    val starterTeamMission = TeamMission(
        id = "reduce_campus_waste",
        title = "Reduce waste on campus",
        brief = "Work as a team to propose a practical way to reduce avoidable waste in one campus location.",
        roles = listOf(
            TeamMissionRole("research", "Researcher", "Observe the issue and gather evidence.", listOf("logic")),
            TeamMissionRole("analyst", "Analyst", "Identify causes and compare possible solutions.", listOf("logic", "creative_thinking")),
            TeamMissionRole("designer", "Solution designer", "Create a practical proposal or prototype.", listOf("creative_thinking")),
            TeamMissionRole("presenter", "Presenter", "Explain the proposal and its expected impact.", listOf("communication", "presentation"))
        ),
        sharedRubric = listOf(
            QuestEvaluationCriterion("evidence", "Evidence of the problem", 10, "Support the problem statement with observations."),
            QuestEvaluationCriterion("feasibility", "Feasibility of the solution", 10, "Explain resources, cost and practical constraints."),
            QuestEvaluationCriterion("teamwork", "Clear individual contributions", 10, "Show how each role contributed to the shared result.")
        )
    )
}
