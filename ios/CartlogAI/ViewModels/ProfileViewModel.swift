import Foundation
import SwiftUI

@MainActor
class ProfileViewModel: ObservableObject {
    @Published var profile: UserProfile?
    @Published var stats: ProfileStats?
    @Published var preferences: ProfilePreferences?
    
    @Published var isLoading = false
    @Published var isSaving = false
    @Published var errorMessage: String? = nil
    @Published var successMessage: String? = nil
    
    func fetchProfile() async {
        isLoading = true
        errorMessage = nil
        do {
            let data = try await NetworkManager.shared.request(endpoint: "/me", method: "GET")
            let decoded = try JSONDecoder().decode(UserProfile.self, from: data)
            profile = decoded
        } catch {
            errorMessage = "Failed to load profile."
        }
        isLoading = false
    }
    
    func fetchStats() async {
        do {
            let data = try await NetworkManager.shared.request(endpoint: "/me/stats", method: "GET")
            let decoded = try JSONDecoder().decode(ProfileStats.self, from: data)
            stats = decoded
        } catch {
            print("Failed to load stats: \(error)")
        }
    }
    
    func fetchPreferences() async {
        do {
            let data = try await NetworkManager.shared.request(endpoint: "/me/preferences", method: "GET")
            let decoded = try JSONDecoder().decode(ProfilePreferences.self, from: data)
            preferences = decoded
        } catch {
            print("Failed to load preferences: \(error)")
        }
    }
    
    func updatePreferences(prefs: ProfilePreferences) async {
        isSaving = true
        errorMessage = nil
        successMessage = nil
        do {
            let encoder = JSONEncoder()
            let data = try encoder.encode(prefs)
            if let jsonObject = try JSONSerialization.jsonObject(with: data, options: []) as? [String: Any] {
                let responseData = try await NetworkManager.shared.request(endpoint: "/me/preferences", method: "PUT", body: jsonObject)
                let decoded = try JSONDecoder().decode(ProfilePreferences.self, from: responseData)
                preferences = decoded
                successMessage = "Preferences saved successfully!"
            }
        } catch {
            errorMessage = "Failed to update preferences."
        }
        isSaving = false
    }
    
    func changePassword(current: String, new: String) async -> Bool {
        isSaving = true
        errorMessage = nil
        successMessage = nil
        do {
            let body = ["current_password": current, "new_password": new]
            _ = try await NetworkManager.shared.request(endpoint: "/me/password", method: "PUT", body: body)
            successMessage = "Password updated successfully!"
            isSaving = false
            return true
        } catch {
            errorMessage = "Failed to update password. Please check requirements."
            isSaving = false
            return false
        }
    }
}
