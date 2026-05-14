import SwiftUI

struct PasswordResetView: View {
    @ObservedObject var viewModel: ProfileViewModel
    @State private var currentPassword = ""
    @State private var newPassword = ""
    @State private var confirmPassword = ""
    
    var body: some View {
        Form {
            if let msg = viewModel.successMessage {
                Text(msg).foregroundColor(.green).font(.caption)
            }
            if let err = viewModel.errorMessage {
                Text(err).foregroundColor(.red).font(.caption)
            }
            
            Section {
                SecureField("Current Password", text: $currentPassword)
                SecureField("New Password", text: $newPassword)
                SecureField("Confirm New Password", text: $confirmPassword)
            } footer: {
                Text("Password must be at least 8 characters long, contain an uppercase letter, a lowercase letter, a number, and a special character.")
            }
            
            Button(action: {
                if newPassword == confirmPassword {
                    Task {
                        let success = await viewModel.changePassword(current: currentPassword, new: newPassword)
                        if success {
                            currentPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                        }
                    }
                } else {
                    viewModel.errorMessage = "New passwords do not match."
                    viewModel.successMessage = nil
                }
            }) {
                if viewModel.isSaving {
                    ProgressView()
                } else {
                    Text("Change Password")
                        .frame(maxWidth: .infinity, alignment: .center)
                }
            }
            .disabled(viewModel.isSaving || currentPassword.isEmpty || newPassword.isEmpty)
        }
        .navigationTitle("Reset Password")
        .onTapGesture {
            hideKeyboard()
        }
    }
}
