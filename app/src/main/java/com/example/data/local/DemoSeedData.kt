package com.example.data.local

import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityMember
import com.example.domain.model.EnergyLevel
import com.example.domain.model.JoinRequest
import com.example.domain.model.JoinRequestStatus
import com.example.domain.model.NotificationType
import com.example.domain.model.OutsyActivity
import com.example.domain.model.OutsyNotification
import com.example.domain.model.SkillLevel
import com.example.domain.model.UserProfile

/**
 * Clearly labeled demo dataset used ONLY when Outsy runs in local Demo Mode
 * (e.g., before Supabase credentials are configured). Every seeded activity has
 * [OutsyActivity.isDemo] = true so the UI never presents sample data as live events.
 */
object DemoSeedData {

    val supportedCities = listOf(
        "All Cities",
        "Lahore",
        "Karachi",
        "Islamabad",
        "Rawalpindi",
        "Faisalabad",
        "Multan",
        "Peshawar",
        "Quetta",
        "Sialkot",
        "Gujranwala",
        "Hyderabad",
        "Bahawalpur",
        "Sargodha",
        "Abbottabad",
        "Mardan",
        "Swat",
        "Muzaffarabad",
        "Gilgit",
        "Skardu"
    )

    val availableInterests = listOf(
        "Cricket", "Badminton", "Football", "Running", "Hiking", "Yoga",
        "Board Games", "Cafe Meetups", "Food Exploration", "Photography",
        "Sketching", "Music", "Book Clubs", "Coding Meetups", "City Exploration"
    )

    val demoCurrentUser = UserProfile(
        id = "demo_user_me",
        name = "Ayaan Tariq",
        username = "ayaan_outsy",
        email = "ayaan@outsy.app",
        city = "Lahore",
        bio = "Product designer exploring parks, weekend tape-ball cricket, and specialty coffee spots.",
        interests = listOf("Cricket", "Badminton", "Photography", "Cafe Meetups", "Coding Meetups"),
        shareLocation = false,
        profilePublic = true,
        hostedCount = 2,
        joinedCount = 3
    )

    val demoProfiles = listOf(
        demoCurrentUser,
        UserProfile(
            id = "host_zain",
            name = "Zainab Raza",
            username = "zainab_r",
            city = "Lahore",
            bio = "Weekend shutterbug & sunrise trail runner. Always down for photo walks and chai.",
            interests = listOf("Photography", "Running", "City Exploration", "Cafe Meetups"),
            hostedCount = 5,
            joinedCount = 8
        ),
        UserProfile(
            id = "host_hamza",
            name = "Hamza Khalid",
            username = "hamza_k",
            city = "Lahore",
            bio = "Software engineer, avid Catan strategist, and casual badminton doubles player.",
            interests = listOf("Board Games", "Badminton", "Coding Meetups"),
            hostedCount = 4,
            joinedCount = 6
        ),
        UserProfile(
            id = "host_sara",
            name = "Sara Ahmed",
            username = "sara_reads",
            city = "Islamabad",
            bio = "Architect who loves Trail 5 hikes, sketching cafes, and indie book clubs.",
            interests = listOf("Hiking", "Sketching", "Book Clubs", "Yoga"),
            hostedCount = 3,
            joinedCount = 7
        ),
        UserProfile(
            id = "host_omar",
            name = "Omar Farooq",
            username = "omar_cricket",
            city = "Karachi",
            bio = "Evening cricket organizer and Clifton coastal runner.",
            interests = listOf("Cricket", "Football", "Running", "Food Exploration"),
            hostedCount = 6,
            joinedCount = 4
        )
    )

    val demoActivities = listOf(
        OutsyActivity(
            id = "demo_act_1",
            title = "Evening Tape-Ball Cricket at Model Town Park",
            category = ActivityCategory.CRICKET,
            description = "Friendly 8-over tape-ball cricket match on the north pitch. Extra bats and balls provided — bring water and good energy!",
            date = "Today",
            time = "5:15 PM",
            venue = "Model Town Central Park Pitch",
            city = "Lahore",
            hostId = "host_hamza",
            hostName = "Hamza Khalid",
            hostUsername = "hamza_k",
            maxParticipants = 12,
            currentParticipants = 8,
            skillLevel = SkillLevel.ALL_LEVELS,
            estimatedCostPkr = 200,
            durationMinutes = 120,
            energyLevel = EnergyLevel.HIGH,
            isOutdoor = true,
            isSoloFriendly = false,
            isDemo = true,
            isPopular = true,
            isTrending = true
        ),
        OutsyActivity(
            id = "demo_act_2",
            title = "Golden Hour Walled City Photo Walk",
            category = ActivityCategory.PHOTOGRAPHY,
            description = "Walk from Delhi Gate to Wazir Khan Mosque capturing golden hour architecture, street portraits, and rooftop views. Phone or DSLR welcome.",
            date = "Tomorrow",
            time = "4:30 PM",
            venue = "Delhi Gate Entrance",
            city = "Lahore",
            hostId = "host_zain",
            hostName = "Zainab Raza",
            hostUsername = "zainab_r",
            maxParticipants = 10,
            currentParticipants = 6,
            skillLevel = SkillLevel.BEGINNER,
            estimatedCostPkr = 300,
            durationMinutes = 120,
            energyLevel = EnergyLevel.MEDIUM,
            isOutdoor = true,
            isSoloFriendly = true,
            isDemo = true,
            isTrending = true
        ),
        OutsyActivity(
            id = "demo_act_3",
            title = "Catan & Iced Matcha Board Game Night",
            category = ActivityCategory.BOARD_GAMES,
            description = "Casual strategy night featuring Catan, Codenames, and Splendor. Great way to meet new people after work without small-talk awkwardness.",
            date = "Friday",
            time = "7:00 PM",
            venue = "Third Culture Coffee, Gulberg",
            city = "Lahore",
            hostId = "demo_user_me",
            hostName = "Ayaan Tariq",
            hostUsername = "ayaan_outsy",
            maxParticipants = 8,
            currentParticipants = 5,
            skillLevel = SkillLevel.ALL_LEVELS,
            estimatedCostPkr = 500,
            durationMinutes = 150,
            energyLevel = EnergyLevel.LOW,
            isOutdoor = false,
            isSoloFriendly = false,
            isDemo = true,
            isPopular = true
        ),
        OutsyActivity(
            id = "demo_act_4",
            title = "Casual Park Badminton Doubles",
            category = ActivityCategory.BADMINTON,
            description = "Two portable nets set up on the flat lawn. Rotating doubles every 15 minutes so everyone gets plenty of court time.",
            date = "Today",
            time = "6:00 PM",
            venue = "Race Course Park Lawn 3",
            city = "Lahore",
            hostId = "host_hamza",
            hostName = "Hamza Khalid",
            hostUsername = "hamza_k",
            maxParticipants = 8,
            currentParticipants = 6,
            skillLevel = SkillLevel.INTERMEDIATE,
            estimatedCostPkr = 150,
            durationMinutes = 90,
            energyLevel = EnergyLevel.MEDIUM,
            isOutdoor = true,
            isSoloFriendly = false,
            isDemo = true,
            isPopular = true
        ),
        OutsyActivity(
            id = "demo_act_5",
            title = "Trail 5 Sunrise Hike & Chai",
            category = ActivityCategory.HIKING,
            description = "Moderate 6km morning hike up Margalla Trail 5 followed by hot chai at the base. Bring sturdy shoes and a refillable bottle.",
            date = "Saturday",
            time = "6:30 AM",
            venue = "Margalla Trail 5 Trailhead",
            city = "Islamabad",
            hostId = "host_sara",
            hostName = "Sara Ahmed",
            hostUsername = "sara_reads",
            maxParticipants = 14,
            currentParticipants = 9,
            skillLevel = SkillLevel.INTERMEDIATE,
            estimatedCostPkr = 250,
            durationMinutes = 180,
            energyLevel = EnergyLevel.HIGH,
            isOutdoor = true,
            isSoloFriendly = true,
            isDemo = true,
            isTrending = true
        ),
        OutsyActivity(
            id = "demo_act_6",
            title = "Quiet Sketching & Book Swap Cafe",
            category = ActivityCategory.SKETCHING,
            description = "Bring a sketchbook or your current paperback. First 45 minutes silent creative flow, then optional coffee chat and book swap.",
            date = "Sunday",
            time = "4:00 PM",
            venue = "Kaf Cafe, F-6 Markaz",
            city = "Islamabad",
            hostId = "host_sara",
            hostName = "Sara Ahmed",
            hostUsername = "sara_reads",
            maxParticipants = 10,
            currentParticipants = 4,
            skillLevel = SkillLevel.ALL_LEVELS,
            estimatedCostPkr = 450,
            durationMinutes = 120,
            energyLevel = EnergyLevel.LOW,
            isOutdoor = false,
            isSoloFriendly = true,
            isDemo = true
        ),
        OutsyActivity(
            id = "demo_act_7",
            title = "Kotlin & Coffee Indie Builders Meetup",
            category = ActivityCategory.CODING_MEETUPS,
            description = "Show and tell for mobile engineers, designers, and students shipping side projects. 10-minute lightning demos and peer feedback.",
            date = "Saturday",
            time = "3:00 PM",
            venue = "Daftarkhwan Downtown",
            city = "Lahore",
            hostId = "demo_user_me",
            hostName = "Ayaan Tariq",
            hostUsername = "ayaan_outsy",
            maxParticipants = 16,
            currentParticipants = 11,
            skillLevel = SkillLevel.ALL_LEVELS,
            estimatedCostPkr = 0,
            durationMinutes = 120,
            energyLevel = EnergyLevel.LOW,
            isOutdoor = false,
            isSoloFriendly = true,
            isDemo = true,
            isTrending = true
        ),
        OutsyActivity(
            id = "demo_act_8",
            title = "Clifton Sea-Breeze 5K Community Run",
            category = ActivityCategory.RUNNING,
            description = "No-drop social 5K pace group along Marine Promenade. Walkers and beginners welcome — stretching warmup starts 10 minutes prior.",
            date = "Sunday",
            time = "7:00 AM",
            venue = "Clifton Promenade Gate 2",
            city = "Karachi",
            hostId = "host_omar",
            hostName = "Omar Farooq",
            hostUsername = "omar_cricket",
            maxParticipants = 20,
            currentParticipants = 13,
            skillLevel = SkillLevel.BEGINNER,
            estimatedCostPkr = 0,
            durationMinutes = 60,
            energyLevel = EnergyLevel.HIGH,
            isOutdoor = true,
            isSoloFriendly = true,
            isDemo = true,
            isPopular = true
        ),
        OutsyActivity(
            id = "demo_act_9",
            title = "Street Food Discovery Walk — Burns Road",
            category = ActivityCategory.FOOD_EXPLORATION,
            description = "Sample bun kebabs, rabri, and nihari across 4 classic stalls while splitting plates together to try more dishes on a budget.",
            date = "Friday",
            time = "8:30 PM",
            venue = "Burns Road Clock Corner",
            city = "Karachi",
            hostId = "host_omar",
            hostName = "Omar Farooq",
            hostUsername = "omar_cricket",
            maxParticipants = 8,
            currentParticipants = 5,
            skillLevel = SkillLevel.ALL_LEVELS,
            estimatedCostPkr = 800,
            durationMinutes = 120,
            energyLevel = EnergyLevel.MEDIUM,
            isOutdoor = true,
            isSoloFriendly = false,
            isDemo = true
        ),
        OutsyActivity(
            id = "demo_act_10",
            title = "Hyde Park Sunset Yoga & Breathwork",
            category = ActivityCategory.YOGA,
            description = "45-minute restorative outdoor vinyasa flow near Serpentine. Bring a mat or towel.",
            date = "Tomorrow",
            time = "6:00 PM",
            venue = "Hyde Park South Lawn",
            city = "London",
            hostId = "host_sara",
            hostName = "Sara Ahmed",
            hostUsername = "sara_reads",
            maxParticipants = 15,
            currentParticipants = 9,
            skillLevel = SkillLevel.BEGINNER,
            estimatedCostPkr = 0,
            durationMinutes = 60,
            energyLevel = EnergyLevel.LOW,
            isOutdoor = true,
            isSoloFriendly = true,
            isDemo = true
        )
    )

    val demoMembers = listOf(
        ActivityMember("demo_act_1", "host_hamza", "Hamza Khalid", "hamza_k", role = "host"),
        ActivityMember("demo_act_1", "demo_user_me", "Ayaan Tariq", "ayaan_outsy", role = "member"),
        ActivityMember("demo_act_1", "host_zain", "Zainab Raza", "zainab_r", role = "member"),
        ActivityMember("demo_act_3", "demo_user_me", "Ayaan Tariq", "ayaan_outsy", role = "host"),
        ActivityMember("demo_act_3", "host_hamza", "Hamza Khalid", "hamza_k", role = "member"),
        ActivityMember("demo_act_3", "host_zain", "Zainab Raza", "zainab_r", role = "member"),
        ActivityMember("demo_act_7", "demo_user_me", "Ayaan Tariq", "ayaan_outsy", role = "host"),
        ActivityMember("demo_act_4", "host_hamza", "Hamza Khalid", "hamza_k", role = "host"),
        ActivityMember("demo_act_4", "demo_user_me", "Ayaan Tariq", "ayaan_outsy", role = "member")
    )

    val demoJoinRequests = listOf(
        JoinRequest(
            id = "req_1",
            activityId = "demo_act_3",
            activityTitle = "Catan & Iced Matcha Board Game Night",
            requesterId = "host_sara",
            requesterName = "Sara Ahmed",
            requesterUsername = "sara_reads",
            note = "Visiting Lahore this Friday — would love to play Catan!",
            status = JoinRequestStatus.PENDING
        ),
        JoinRequest(
            id = "req_2",
            activityId = "demo_act_7",
            activityTitle = "Kotlin & Coffee Indie Builders Meetup",
            requesterId = "host_zain",
            requesterName = "Zainab Raza",
            requesterUsername = "zainab_r",
            note = "Working on a photography gear checklist app, excited to share.",
            status = JoinRequestStatus.PENDING
        )
    )

    val demoNotifications = listOf(
        OutsyNotification(
            id = "notif_1",
            type = NotificationType.JOIN_REQUEST_RECEIVED,
            title = "New Join Request",
            message = "Sara Ahmed requested to join Catan & Iced Matcha Board Game Night.",
            activityId = "demo_act_3",
            isRead = false,
            createdAtLabel = "12m ago"
        ),
        OutsyNotification(
            id = "notif_2",
            type = NotificationType.JOIN_REQUEST_ACCEPTED,
            title = "You're in!",
            message = "Hamza Khalid accepted you for Casual Park Badminton Doubles.",
            activityId = "demo_act_4",
            isRead = false,
            createdAtLabel = "1h ago"
        ),
        OutsyNotification(
            id = "notif_3",
            type = NotificationType.ACTIVITY_REMINDER,
            title = "Starts in 2 hours",
            message = "Evening Tape-Ball Cricket at Model Town Park starts at 5:15 PM.",
            activityId = "demo_act_1",
            isRead = true,
            createdAtLabel = "3h ago"
        )
    )
}
