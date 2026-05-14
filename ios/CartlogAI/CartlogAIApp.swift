import SwiftUI

@main
struct CartlogAIApp: App {
    @StateObject private var authVM = AuthViewModel()
    @StateObject private var glassesCoordinator = GlassesFeatureCoordinator()
    
    var body: some Scene {
        WindowGroup {
            if authVM.isAuthenticated {
                ContentView()
                    .environmentObject(authVM)
                    .environmentObject(glassesCoordinator)
            } else {
                LoginView()
                    .environmentObject(authVM)
            }
        }
    }
}
