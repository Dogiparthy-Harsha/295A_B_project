import SwiftUI

struct ProfileView: View {
    @StateObject private var viewModel = ProfileViewModel()
    @EnvironmentObject var authVM: AuthViewModel
    
    var body: some View {
        NavigationView {
            Form {
                Section(header: Text("Account Details")) {
                    if viewModel.isLoading {
                        ProgressView()
                    } else if let profile = viewModel.profile {
                        HStack {
                            Text("Username")
                            Spacer()
                            Text(profile.username)
                                .foregroundColor(.secondary)
                        }
                        
                        if let email = profile.email {
                            HStack {
                                Text("Email")
                                Spacer()
                                Text(email)
                                    .foregroundColor(.secondary)
                            }
                        }
                        
                        if let phone = profile.phone_number {
                            HStack {
                                Text("Phone")
                                Spacer()
                                Text(phone)
                                    .foregroundColor(.secondary)
                            }
                        }
                    } else {
                        Text(viewModel.errorMessage ?? "Could not load profile.")
                            .foregroundColor(.red)
                    }
                }
                
                if let stats = viewModel.stats {
                    Section(header: Text("Statistics")) {
                        HStack {
                            Text("Total Searches")
                            Spacer()
                            Text("\(stats.total_searches)")
                                .foregroundColor(.secondary)
                        }
                        HStack {
                            Text("Saved Items")
                            Spacer()
                            Text("\(stats.wishlist_count)")
                                .foregroundColor(.secondary)
                        }
                        if let fav = stats.favorite_platform {
                            HStack {
                                Text("Favorite Platform")
                                Spacer()
                                Text(fav.capitalized)
                                    .foregroundColor(.secondary)
                            }
                        }
                        if let since = stats.member_since {
                            HStack {
                                Text("Member Since")
                                Spacer()
                                Text(formatDate(since))
                                    .foregroundColor(.secondary)
                            }
                        }
                    }
                }
                
                Section(header: Text("Settings")) {
                    NavigationLink(destination: PreferencesView(viewModel: viewModel)) {
                        Text("Shopping Preferences")
                    }
                    NavigationLink(destination: GlassesSettingsView()) {
                        Text("Meta Smart Glasses")
                    }
                    NavigationLink(destination: PasswordResetView(viewModel: viewModel)) {
                        Text("Change Password")
                    }
                }
                
                Section {
                    Button(action: {
                        authVM.logout()
                    }) {
                        Text("Log Out")
                            .foregroundColor(.red)
                            .frame(maxWidth: .infinity, alignment: .center)
                    }
                }
            }
            .navigationTitle("Profile")
            .onAppear {
                Task {
                    await viewModel.fetchProfile()
                    await viewModel.fetchStats()
                    await viewModel.fetchPreferences()
                }
            }
        }
    }
    
    private func formatDate(_ dateString: String) -> String {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = formatter.date(from: dateString) {
            let displayFormatter = DateFormatter()
            displayFormatter.dateStyle = .medium
            return displayFormatter.string(from: date)
        }
        return dateString.prefix(10).description
    }
}
