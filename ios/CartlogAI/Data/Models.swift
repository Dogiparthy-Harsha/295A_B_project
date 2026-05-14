import Foundation

struct ProductItem: Codable, Identifiable {
    var id: String { url ?? UUID().uuidString }
    let title: String?
    let price: String?
    let image_url: String?
    let url: String?
    let condition: String?
    let rating: String?
}

struct SearchResults: Codable {
    let ebay: [ProductItem]?
    let amazon: [ProductItem]?
}

struct ChatResponse: Codable {
    let type: String
    let message: String
    let conversation_id: Int
    let results: SearchResults?
    let image_data: String?
}

struct AuthResponse: Codable {
    let access_token: String
    let token_type: String
}

struct WishlistItem: Codable, Identifiable {
    let id: Int
    let title: String
    let price: String?
    let image_url: String?
    let url: String
    let source: String
    let saved_at: String
}

struct ConversationResponse: Codable, Identifiable {
    let id: Int
    let title: String
    let created_at: String
}

struct UserProfile: Codable {
    let username: String
    let email: String?
    let phone_number: String?
}

struct ProfileStats: Codable {
    let total_conversations: Int
    let total_searches: Int
    let wishlist_count: Int
    let favorite_platform: String?
    let member_since: String?
    let recent_searches: [RecentSearch]?
    let top_products: [TopProduct]?
}

struct RecentSearch: Codable, Identifiable {
    var id: String { title + (created_at ?? "") }
    let title: String
    let created_at: String?
}

struct TopProduct: Codable, Identifiable {
    var id: String { title + (source ?? "") }
    let title: String
    let price: String?
    let source: String?
    let image_url: String?
}

struct ProfilePreferences: Codable {
    var device_os: String?
    var clothing_size: String?
    var shoe_size: String?
    var gender: String?
    var favorite_color: String?
    var condition_preference: String?
    var budget_range: String?
    var custom_notes: String?
}
