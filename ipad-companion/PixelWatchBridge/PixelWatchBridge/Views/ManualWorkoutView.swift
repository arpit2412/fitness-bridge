import SwiftUI

struct ManualWorkoutView: View {
    @EnvironmentObject var bridge: BridgeManager
    @Environment(\.dismiss) var dismiss
    @State private var searchText = ""

    var filteredTypes: [WorkoutType] {
        if searchText.isEmpty {
            return WorkoutType.allCases
        }
        return WorkoutType.allCases.filter {
            $0.displayName.localizedCaseInsensitiveContains(searchText)
        }
    }

    var body: some View {
        NavigationStack {
            List(filteredTypes) { type in
                Button {
                    bridge.startWorkout(type)
                    dismiss()
                } label: {
                    HStack {
                        Text(type.displayName)
                        Spacer()
                        Text(type.rawValue)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            .searchable(text: $searchText, prompt: "Search workout types")
            .navigationTitle("Select Workout")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
            }
        }
    }
}
