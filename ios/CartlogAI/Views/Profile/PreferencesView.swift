import SwiftUI

struct PreferencesView: View {
    @ObservedObject var viewModel: ProfileViewModel
    @State private var localPrefs: ProfilePreferences = ProfilePreferences()
    @Environment(\.presentationMode) var presentationMode
    
    var body: some View {
        Form {
            if let msg = viewModel.successMessage {
                Text(msg).foregroundColor(.green).font(.caption)
            }
            if let err = viewModel.errorMessage {
                Text(err).foregroundColor(.red).font(.caption)
            }
            
            Section(header: Text("Basic Info")) {
                TextField("Gender", text: Binding(
                    get: { localPrefs.gender ?? "" },
                    set: { localPrefs.gender = $0.isEmpty ? nil : $0 }
                ))
                TextField("Favorite Color", text: Binding(
                    get: { localPrefs.favorite_color ?? "" },
                    set: { localPrefs.favorite_color = $0.isEmpty ? nil : $0 }
                ))
            }
            
            Section(header: Text("Sizing")) {
                TextField("Clothing Size", text: Binding(
                    get: { localPrefs.clothing_size ?? "" },
                    set: { localPrefs.clothing_size = $0.isEmpty ? nil : $0 }
                ))
                TextField("Shoe Size", text: Binding(
                    get: { localPrefs.shoe_size ?? "" },
                    set: { localPrefs.shoe_size = $0.isEmpty ? nil : $0 }
                ))
            }
            
            Section(header: Text("Shopping Preferences")) {
                TextField("Condition (e.g. New, Used)", text: Binding(
                    get: { localPrefs.condition_preference ?? "" },
                    set: { localPrefs.condition_preference = $0.isEmpty ? nil : $0 }
                ))
                TextField("Budget Range", text: Binding(
                    get: { localPrefs.budget_range ?? "" },
                    set: { localPrefs.budget_range = $0.isEmpty ? nil : $0 }
                ))
                TextField("Device OS", text: Binding(
                    get: { localPrefs.device_os ?? "" },
                    set: { localPrefs.device_os = $0.isEmpty ? nil : $0 }
                ))
            }
            
            Section(header: Text("Additional Notes")) {
                TextEditor(text: Binding(
                    get: { localPrefs.custom_notes ?? "" },
                    set: { localPrefs.custom_notes = $0.isEmpty ? nil : $0 }
                ))
                .frame(height: 100)
            }
            
            Button(action: {
                Task {
                    await viewModel.updatePreferences(prefs: localPrefs)
                }
            }) {
                if viewModel.isSaving {
                    ProgressView()
                } else {
                    Text("Save Preferences")
                        .frame(maxWidth: .infinity, alignment: .center)
                }
            }
            .disabled(viewModel.isSaving)
        }
        .navigationTitle("Preferences")
        .onAppear {
            if let p = viewModel.preferences {
                localPrefs = p
            }
        }
        .onTapGesture {
            hideKeyboard()
        }
    }
}
