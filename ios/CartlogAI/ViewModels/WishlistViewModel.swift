import Foundation
import SwiftUI

@MainActor
class WishlistViewModel: ObservableObject {
    @Published var items: [WishlistItem] = []
    @Published var isLoading = false
    @Published var errorMessage: String? = nil
    
    func fetchWishlist() async {
        isLoading = true
        errorMessage = nil
        do {
            let data = try await NetworkManager.shared.request(endpoint: "/wishlist", method: "GET")
            let decoded = try JSONDecoder().decode([WishlistItem].self, from: data)
            items = decoded
        } catch {
            errorMessage = "Failed to load wishlist."
        }
        isLoading = false
    }
    
    func deleteItem(id: Int) async {
        do {
            _ = try await NetworkManager.shared.request(endpoint: "/wishlist/\(id)", method: "DELETE")
            items.removeAll { $0.id == id }
        } catch {
            errorMessage = "Failed to delete item."
        }
    }
}
