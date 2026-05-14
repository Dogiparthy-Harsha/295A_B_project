import Foundation
import UIKit

struct ChatMessageUi: Identifiable {
    let id = UUID()
    let role: String
    let content: String
    let imageBase64: String?
}

@MainActor
class CameraViewModel: ObservableObject {
    @Published var currentMessage: String = ""
    @Published var chatMessages: [ChatMessageUi] = []
    @Published var searchResults: SearchResults? = nil
    @Published var isProcessing: Bool = false
    @Published var error: String? = nil
    
    private var conversationId: Int? = nil
    private var conversationHistory: [[String: Any]] = []
    
    func sendTextMessage() {
        let msg = currentMessage.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !msg.isEmpty else { return }
        currentMessage = ""
        Task { await sendToBackend(message: msg, imageBase64: nil) }
    }
    
    func sendImageMessage(image: UIImage) {
        guard let data = image.jpegData(compressionQuality: 0.8) else { return }
        let base64 = data.base64EncodedString()
        let msg = currentMessage.isEmpty ? "What is this? Find it for me." : currentMessage
        currentMessage = ""
        Task { await sendToBackend(message: msg, imageBase64: base64) }
    }
    
    func clearResults() {
        searchResults = nil
        chatMessages = []
        conversationHistory = []
        conversationId = nil
        error = nil
        currentMessage = ""
    }
    
    private func sendToBackend(message: String, imageBase64: String?) async {
        isProcessing = true
        error = nil
        chatMessages.append(ChatMessageUi(role: "user", content: message, imageBase64: imageBase64))
        
        var body: [String: Any] = [
            "message": message,
            "history": conversationHistory
        ]
        if let cid = conversationId { body["conversation_id"] = cid }
        if let img = imageBase64 { body["image_data"] = img }
        
        do {
            let data = try await NetworkManager.shared.request(endpoint: "/chat", method: "POST", body: body)
            let response = try JSONDecoder().decode(ChatResponse.self, from: data)
            
            chatMessages.append(ChatMessageUi(role: "assistant", content: response.message, imageBase64: nil))
            searchResults = response.results
            conversationId = response.conversation_id
            
            if let jsonObject = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
               let history = jsonObject["history"] as? [[String: Any]] {
                conversationHistory = history
            }
        } catch {
            self.error = "Connection failed."
        }
        
        isProcessing = false
    }
}
