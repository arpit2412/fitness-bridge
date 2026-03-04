import Foundation
import HealthKit

class WorkoutDetectionService {
    private let healthStore = HKHealthStore()
    private var observerQuery: HKObserverQuery?

    var onWorkoutDetected: ((WorkoutType) -> Void)?

    var isHealthKitAvailable: Bool {
        HKHealthStore.isHealthDataAvailable()
    }

    func requestAuthorization(completion: @escaping (Bool) -> Void) {
        guard isHealthKitAvailable else {
            completion(false)
            return
        }

        let typesToRead: Set<HKObjectType> = [
            HKObjectType.workoutType()
        ]

        healthStore.requestAuthorization(toShare: nil, read: typesToRead) { success, error in
            if let error = error {
                print("HealthKit auth error: \(error)")
            }
            completion(success)
        }
    }

    func startObserving() {
        guard isHealthKitAvailable else { return }

        let workoutType = HKObjectType.workoutType()

        observerQuery = HKObserverQuery(sampleType: workoutType, predicate: nil) { [weak self] _, completionHandler, error in
            if let error = error {
                print("Observer query error: \(error)")
                completionHandler()
                return
            }

            self?.fetchLatestWorkout()
            completionHandler()
        }

        if let query = observerQuery {
            healthStore.execute(query)

            healthStore.enableBackgroundDelivery(for: workoutType, frequency: .immediate) { success, error in
                if let error = error {
                    print("Background delivery error: \(error)")
                }
            }
        }
    }

    func stopObserving() {
        if let query = observerQuery {
            healthStore.stop(query)
            observerQuery = nil
        }
    }

    private func fetchLatestWorkout() {
        let workoutType = HKObjectType.workoutType()
        let sortDescriptor = NSSortDescriptor(key: HKSampleSortIdentifierStartDate, ascending: false)
        let predicate = HKQuery.predicateForSamples(
            withStart: Date().addingTimeInterval(-10),
            end: nil,
            options: .strictStartDate
        )

        let query = HKSampleQuery(
            sampleType: workoutType,
            predicate: predicate,
            limit: 1,
            sortDescriptors: [sortDescriptor]
        ) { [weak self] _, samples, error in
            guard let workout = samples?.first as? HKWorkout else { return }
            let bridgeType = WorkoutType.from(healthKit: workout.workoutActivityType)
            self?.onWorkoutDetected?(bridgeType)
        }

        healthStore.execute(query)
    }
}
