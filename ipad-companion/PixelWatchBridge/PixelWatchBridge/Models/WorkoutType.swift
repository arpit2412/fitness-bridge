import HealthKit

enum WorkoutType: String, CaseIterable, Identifiable {
    // Cardio
    case running = "RUNNING"
    case walking = "WALKING"
    case cycling = "CYCLING"
    case swimming = "SWIMMING_POOL"
    case openWaterSwimming = "SWIMMING_OPEN_WATER"
    case elliptical = "ELLIPTICAL"
    case rowing = "ROWING"
    case stairClimbing = "STAIR_CLIMBING"
    case jumpRope = "JUMP_ROPE"

    // Strength & Conditioning
    case strengthTraditional = "STRENGTH_TRADITIONAL"
    case functionalStrength = "FUNCTIONAL_STRENGTH"
    case coreTraining = "CORE_TRAINING"
    case hiit = "HIIT"
    case crossTraining = "CROSS_TRAINING"

    // Mind & Body
    case yoga = "YOGA"
    case pilates = "PILATES"
    case meditation = "MEDITATION"
    case cooldown = "COOLDOWN"

    // Dance & Fitness
    case dance = "DANCE"
    case kickboxing = "KICKBOXING"
    case boxing = "BOXING"
    case martialArts = "MARTIAL_ARTS"

    // Outdoor
    case hiking = "HIKING"
    case rockClimbing = "ROCK_CLIMBING"
    case skiing = "SKIING"
    case snowboarding = "SNOWBOARDING"
    case skateboarding = "SKATEBOARDING"
    case surfing = "SURFING"
    case paddleSports = "PADDLE_SPORTS"

    // Racquet Sports
    case tennis = "TENNIS"
    case badminton = "BADMINTON"
    case racquetball = "RACQUETBALL"
    case squash = "SQUASH"
    case tableTennis = "TABLE_TENNIS"
    case pickleball = "PICKLEBALL"

    // Team Sports
    case soccer = "SOCCER"
    case basketball = "BASKETBALL"
    case baseball = "BASEBALL"
    case volleyball = "VOLLEYBALL"
    case football = "FOOTBALL"
    case hockey = "HOCKEY"
    case rugby = "RUGBY"
    case cricket = "CRICKET"
    case lacrosse = "LACROSSE"
    case handball = "HANDBALL"

    // Water Sports
    case waterPolo = "WATER_POLO"

    // Golf & Bowling
    case golf = "GOLF"
    case bowling = "BOWLING"

    // Other
    case wheelchair = "WHEELCHAIR"
    case other = "OTHER"

    var id: String { rawValue }

    var bridgeType: String { rawValue }

    var displayName: String {
        switch self {
        case .running: return "Running"
        case .walking: return "Walking"
        case .cycling: return "Cycling"
        case .swimming: return "Swimming (Pool)"
        case .openWaterSwimming: return "Open Water Swimming"
        case .elliptical: return "Elliptical"
        case .rowing: return "Rowing"
        case .stairClimbing: return "Stair Climbing"
        case .jumpRope: return "Jump Rope"
        case .strengthTraditional: return "Strength Training"
        case .functionalStrength: return "Functional Strength"
        case .coreTraining: return "Core Training"
        case .hiit: return "HIIT"
        case .crossTraining: return "Cross Training"
        case .yoga: return "Yoga"
        case .pilates: return "Pilates"
        case .meditation: return "Meditation"
        case .cooldown: return "Cooldown"
        case .dance: return "Dance"
        case .kickboxing: return "Kickboxing"
        case .boxing: return "Boxing"
        case .martialArts: return "Martial Arts"
        case .hiking: return "Hiking"
        case .rockClimbing: return "Rock Climbing"
        case .skiing: return "Skiing"
        case .snowboarding: return "Snowboarding"
        case .skateboarding: return "Skateboarding"
        case .surfing: return "Surfing"
        case .paddleSports: return "Paddle Sports"
        case .tennis: return "Tennis"
        case .badminton: return "Badminton"
        case .racquetball: return "Racquetball"
        case .squash: return "Squash"
        case .tableTennis: return "Table Tennis"
        case .pickleball: return "Pickleball"
        case .soccer: return "Soccer"
        case .basketball: return "Basketball"
        case .baseball: return "Baseball"
        case .volleyball: return "Volleyball"
        case .football: return "Football"
        case .hockey: return "Hockey"
        case .rugby: return "Rugby"
        case .cricket: return "Cricket"
        case .lacrosse: return "Lacrosse"
        case .handball: return "Handball"
        case .waterPolo: return "Water Polo"
        case .golf: return "Golf"
        case .bowling: return "Bowling"
        case .wheelchair: return "Wheelchair"
        case .other: return "Other"
        }
    }

    /// Map from HKWorkoutActivityType to bridge WorkoutType
    static func from(healthKit type: HKWorkoutActivityType) -> WorkoutType {
        switch type {
        case .running: return .running
        case .walking: return .walking
        case .cycling: return .cycling
        case .swimming: return .swimming
        case .hiking: return .hiking
        case .yoga: return .yoga
        case .dance: return .dance
        case .elliptical: return .elliptical
        case .rowing: return .rowing
        case .stairClimbing: return .stairClimbing
        case .jumpRope: return .jumpRope
        case .traditionalStrengthTraining: return .strengthTraditional
        case .functionalStrengthTraining: return .functionalStrength
        case .coreTraining: return .coreTraining
        case .highIntensityIntervalTraining: return .hiit
        case .crossTraining: return .crossTraining
        case .pilates: return .pilates
        case .kickboxing: return .kickboxing
        case .boxing: return .boxing
        case .martialArts: return .martialArts
        case .climbing: return .rockClimbing
        case .downhillSkiing, .crossCountrySkiing: return .skiing
        case .snowboarding: return .snowboarding
        case .skatingSports: return .skateboarding
        case .surfingSports: return .surfing
        case .paddleSports: return .paddleSports
        case .tennis: return .tennis
        case .badminton: return .badminton
        case .racquetball: return .racquetball
        case .squash: return .squash
        case .tableTennis: return .tableTennis
        case .pickleball: return .pickleball
        case .soccer: return .soccer
        case .basketball: return .basketball
        case .baseball, .softball: return .baseball
        case .volleyball: return .volleyball
        case .americanFootball, .australianFootball: return .football
        case .hockey: return .hockey
        case .rugby: return .rugby
        case .cricket: return .cricket
        case .lacrosse: return .lacrosse
        case .handball: return .handball
        case .waterPolo: return .waterPolo
        case .golf: return .golf
        case .bowling: return .bowling
        case .wheelchairWalkPace, .wheelchairRunPace: return .wheelchair
        case .mindAndBody: return .meditation
        case .cooldown: return .cooldown
        default: return .other
        }
    }

    /// Workout types commonly available in Apple Fitness+
    static var fitnessPlus: [WorkoutType] {
        [.hiit, .yoga, .strengthTraditional, .cycling, .rowing, .running,
         .walking, .dance, .pilates, .coreTraining, .meditation, .cooldown,
         .kickboxing, .swimming]
    }
}
