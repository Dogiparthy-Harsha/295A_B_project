import Foundation
import SwiftUI

@MainActor
class AuthViewModel: ObservableObject {
    @Published var isAuthenticated: Bool = false
    @Published var isLoading: Bool = false
    @Published var errorMessage: String? = nil
    
    init() {
        checkAuth()
    }
    
    func checkAuth() {
        if TokenManager.shared.getToken() != nil {
            isAuthenticated = true
        } else {
            isAuthenticated = false
        }
    }
    
    func login(username: String, password: String) async {
        isLoading = true
        errorMessage = nil
        
        do {
            let body = ["username": username, "password": password]
            let data = try await NetworkManager.shared.request(endpoint: "/login", method: "POST", body: body, requiresAuth: false, contentType: "application/x-www-form-urlencoded")
            
            let response = try JSONDecoder().decode(AuthResponse.self, from: data)
            TokenManager.shared.saveToken(response.access_token)
            isAuthenticated = true
        } catch {
            errorMessage = "Login failed. Please check your credentials."
        }
        
        isLoading = false
    }
    
    func register(username: String, password: String) async {
        isLoading = true
        errorMessage = nil
        
        do {
            let body = ["username": username, "password": password]
            _ = try await NetworkManager.shared.request(endpoint: "/register", method: "POST", body: body, requiresAuth: false)
            
            // Auto login after register
            await login(username: username, password: password)
        } catch {
            errorMessage = "Registration failed. Ensure password is 8+ chars, with an uppercase, lowercase, number, and special character."
            isLoading = false
        }
    }
    
    func logout() {
        TokenManager.shared.deleteToken()
        isAuthenticated = false
    }
}
