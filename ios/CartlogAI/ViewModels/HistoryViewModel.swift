import Foundation
import SwiftUI

@MainActor
class HistoryViewModel: ObservableObject {
    @Published var conversations: [ConversationResponse] = []
    @Published var isLoading = false
    @Published var errorMessage: String? = nil
    
    func fetchHistory() async {
        isLoading = true
        errorMessage = nil
        do {
            let data = try await NetworkManager.shared.request(endpoint: "/conversations", method: "GET")
            let decoded = try JSONDecoder().decode([ConversationResponse].self, from: data)
            conversations = decoded
        } catch {
            errorMessage = "Failed to load past searches."
        }
        isLoading = false
    }
    
    func deleteConversation(id: Int) async {
        do {
            _ = try await NetworkManager.shared.request(endpoint: "/conversations/\(id)", method: "DELETE")
            conversations.removeAll { $0.id == id }
        } catch {
            errorMessage = "Failed to delete history item."
        }
    }
}
